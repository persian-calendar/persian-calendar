package com.byagowi.persiancalendar.ui.calendar

import android.Manifest
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.database.ContentObserver
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.byagowi.persiancalendar.entities.CalendarEvent
import com.byagowi.persiancalendar.entities.DeviceCalendarEventsStore
import com.byagowi.persiancalendar.entities.DeviceEventInterval
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.utils.DeviceCalendarQuerySettings
import com.byagowi.persiancalendar.utils.calendarInstancesUri
import com.byagowi.persiancalendar.utils.deviceCalendarQuerySettings
import com.byagowi.persiancalendar.utils.deviceQueryEnd
import com.byagowi.persiancalendar.utils.logException
import com.byagowi.persiancalendar.utils.queryCalendarProvider
import com.byagowi.persiancalendar.utils.readDeviceEvents
import com.byagowi.persiancalendar.utils.toCivilDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.GregorianCalendar
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds

enum class CalendarProviderStatus { Loading, Ready, PermissionDenied, Error }

// Use publication identity: CalendarEvent.equals deliberately ignores device time/description.
// A fresh successful result must invalidate consumers even when those event lists compare equal.
class CalendarProviderState<T>(
    val data: T,
    val status: CalendarProviderStatus,
    val error: Throwable? = null,
    val hasResult: Boolean = status == CalendarProviderStatus.Ready,
)

private class CalendarProviderRequest<T>(
    val key: Any?,
    val refreshKey: Any?,
    val enabled: Boolean,
    val permissionGranted: Boolean,
    val debounceMillis: Long,
    val prepareQuery: () -> (CancellationSignal) -> T,
) {
    val contentKey get() = listOf(key, enabled, permissionGranted)

    // Query lambdas and the wall clock are deliberately not request identities.
    val identity get() = listOf(contentKey, refreshKey, debounceMillis)
}

private data class CalendarProviderResult<T>(
    val contentKey: Any?,
    val state: CalendarProviderState<T>,
)

/** Only the RESUMED collector owns resume reloads; recomposition never starts another owner. */
@Composable
private fun <T> rememberCalendarProviderQueryInternal(
    cache: DeviceCalendarEventsCache,
    key: Any?,
    empty: T,
    debounceMillis: Long = 0,
    enabled: Boolean = true,
    refreshKey: Any? = Unit,
    permissionGranted: () -> Boolean = { true },
    query: (CancellationSignal) -> T,
): CalendarProviderState<T> =
    rememberCalendarProviderRequest(cache, empty) {
        CalendarProviderRequest(
            key, refreshKey, enabled, permissionGranted(), debounceMillis,
            prepareQuery = { query },
        )
    }

@Composable
private fun <T> rememberCalendarProviderRequest(
    cache: DeviceCalendarEventsCache,
    empty: T,
    requestFactory: () -> CalendarProviderRequest<T>,
): CalendarProviderState<T> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val latestRequest by rememberUpdatedState(requestFactory)
    val latestRevision by rememberUpdatedState(cache.revision)
    val latestEmpty by rememberUpdatedState(empty)
    var stored by remember(lifecycle) { mutableStateOf<CalendarProviderResult<T>?>(null) }
    val currentRequest = requestFactory()

    fun emptyState(request: CalendarProviderRequest<T>) =
        CalendarProviderState(
            empty,
            when {
                !request.enabled -> CalendarProviderStatus.Ready
                !request.permissionGranted -> CalendarProviderStatus.PermissionDenied
                else -> CalendarProviderStatus.Loading
            },
        )

    // Clear private data for a different request/disabled permission even while paused, when the
    // lifecycle collector is not running. A same-request refresh preserves its last result.
    DisposableEffect(currentRequest.contentKey, lifecycle) {
        if (stored?.contentKey != currentRequest.contentKey) {
            stored = CalendarProviderResult(currentRequest.contentKey, emptyState(currentRequest))
        }
        onDispose { }
    }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            snapshotFlow { latestRequest() to latestRevision }
                .distinctUntilChangedBy { [request, revision] -> request.identity to revision }
                .collectLatest { [request, revision] ->
                    fun publish(state: CalendarProviderState<T>) {
                        // A changed input can precede collectLatest's cancellation on Main.
                        val current = latestRequest()
                        if (!current.enabled || !current.permissionGranted) {
                            stored =
                                CalendarProviderResult(
                                    current.contentKey,
                                    CalendarProviderState(
                                        latestEmpty,
                                        if (current.enabled)
                                            CalendarProviderStatus.PermissionDenied
                                        else
                                            CalendarProviderStatus.Ready,
                                    ),
                                )
                        } else if (request.identity == current.identity && revision == latestRevision) {
                            stored = CalendarProviderResult(request.contentKey, state)
                        }
                    }
                    if (!request.enabled || !request.permissionGranted) {
                        publish(
                            CalendarProviderState(
                                latestEmpty,
                                if (request.enabled) {
                                    CalendarProviderStatus.PermissionDenied
                                } else {
                                    CalendarProviderStatus.Ready
                                },
                            ),
                        )
                        return@collectLatest
                    }
                    val previous = stored?.takeIf { it.contentKey == request.contentKey }?.state
                    publish(
                        CalendarProviderState(
                            previous?.data ?: latestEmpty, CalendarProviderStatus.Loading,
                            hasResult = previous?.hasResult == true,
                        ),
                    )
                    runCatching {
                        if (request.debounceMillis > 0) delay(request.debounceMillis.milliseconds)
                        // Settings and the search reference time are sampled on Main. Only the
                        // immutable prepared query crosses the bounded I/O boundary.
                        val query = request.prepareQuery()
                        val result = queryCalendarProvider(query)
                        currentCoroutineContext().ensureActive()
                        publish(CalendarProviderState(result, CalendarProviderStatus.Ready))
                    }.onFailure { error ->
                        if (error is CancellationException) return@onFailure
                        if (error is SecurityException) {
                            publish(
                                CalendarProviderState(
                                    latestEmpty,
                                    CalendarProviderStatus.PermissionDenied,
                                    error,
                                ),
                            )
                        } else {
                            logException(error)
                            publish(
                                CalendarProviderState(
                                    latestEmpty,
                                    CalendarProviderStatus.Error,
                                    error,
                                ),
                            )
                        }
                    }
                }
        }
    }
    return stored?.takeIf { it.contentKey == currentRequest.contentKey }?.state ?: run {
        emptyState(currentRequest)
    }
}

private fun Context.hasCalendarPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.READ_CALENDAR,
    ) == PackageManager.PERMISSION_GRANTED
}

/**
 * Reads the days that have at least one device calendar event in the range, plus which of them
 * are configured as holidays. The year view needs presence, not the events themselves, so this
 * queries a minimal projection.
 */
private fun readDaysWithDeviceEvents(
    context: Context,
    startingDate: GregorianCalendar,
    duration: Duration,
    settings: DeviceCalendarQuerySettings,
    cancellationSignal: CancellationSignal?,
): DeviceEventDays {
    cancellationSignal?.throwIfCanceled()
    if (!settings.enabled) return DeviceEventDays.EMPTY

    val days = duration.inWholeDays.toInt()
    val endingDate = startingDate.deviceQueryEnd(days)
    val firstDay = Jdn(startingDate.toCivilDate())
    val lastDay = firstDay + days - 1
    val eventDays = mutableSetOf<Jdn>()
    val holidayDays = mutableSetOf<Jdn>()
    val cursor =
        context.contentResolver.query(
            calendarInstancesUri(startingDate.timeInMillis, endingDate.timeInMillis) ?: return DeviceEventDays.EMPTY,
            arrayOf(
                CalendarContract.Instances.BEGIN, // 0
                CalendarContract.Instances.END, // 1
                CalendarContract.Instances.ALL_DAY, // 2
                CalendarContract.Instances.VISIBLE, // 3
                CalendarContract.Instances.CALENDAR_ID, // 4
            ),
            null,
            null,
            CalendarContract.Instances.BEGIN + " ASC",
            cancellationSignal,
        ) ?: return DeviceEventDays.EMPTY
    cursor.use { cursor ->
        generateSequence {
            cancellationSignal?.throwIfCanceled()
            if (cursor.moveToNext()) cursor else null
        }.filter {
            it.getString(3) == "1" && it.getLong(4) !in settings.excludedIds
        }.forEach {
            val isHoliday = it.getLong(4) in settings.holidayIds
            val interval =
                DeviceEventInterval(
                    beginMillis = it.getLong(0),
                    endMillis = it.getLong(1),
                    isAllDay = it.getString(2) == "1",
                    displayTimeZone = startingDate.timeZone,
                )
            val intervalStartDay = Jdn(interval.date)
            val intervalEndDay = Jdn(interval.end.toCivilDate())
            val lastOccupiedDay =
                if (intervalEndDay > intervalStartDay) intervalEndDay else intervalStartDay
            var day = if (intervalStartDay < firstDay) firstDay else intervalStartDay
            val lastDayToMark = if (lastOccupiedDay > lastDay) lastDay else lastOccupiedDay
            while (day <= lastDayToMark) {
                if (interval.occupies(day.toCivilDate())) {
                    eventDays += day
                    if (isHoliday) holidayDays += day
                }
                day += 1
            }
        }
    }
    return DeviceEventDays(eventDays, holidayDays)
}

private const val DEVICE_EVENTS_CACHE_DAY_LIMIT = 120

private data class DeviceEventsEnvironment(
    val settings: DeviceCalendarQuerySettings,
    val permissionGranted: Boolean,
    val revision: Int,
    val generation: Int,
) {
    val canQuery get() = settings.enabled && permissionGranted
}

/** Days in a range that have device calendar events, and which of them count as holidays. */
class DeviceEventDays internal constructor(
    val days: Set<Jdn>,
    val holidays: Set<Jdn>,
) {
    companion object {
        val EMPTY = DeviceEventDays(emptySet(), emptySet())
    }
}

private enum class DeviceEventsQuery { Detailed, Presence }

private data class DeviceEventsRequest(
    val startJdn: Jdn,
    val days: Int,
    val limit: Int,
    val query: DeviceEventsQuery,
) {
    val isDay
        get() = query == DeviceEventsQuery.Detailed && days == 1 && limit == DEVICE_EVENTS_CACHE_DAY_LIMIT

    fun covers(jdn: Jdn) = (jdn - startJdn) in 0..<days
}

private fun detailedDeviceEventsRequest(startJdn: Jdn, days: Int, limit: Int) =
    DeviceEventsRequest(startJdn, days, limit, DeviceEventsQuery.Detailed)

private fun deviceEventsOfDayRequest(jdn: Jdn) =
    detailedDeviceEventsRequest(jdn, 1, DEVICE_EVENTS_CACHE_DAY_LIMIT)

private fun daysWithDeviceEventsRequest(startJdn: Jdn, days: Int) =
    DeviceEventsRequest(startJdn, days, 0, DeviceEventsQuery.Presence)

/** A cache entry: a device events store, the days that have any device event, or both. */
private class DeviceEventsResult(
    val store: DeviceCalendarEventsStore,
    val days: DeviceEventDays,
) {
    companion object {
        fun ofEvents(store: DeviceCalendarEventsStore) =
            DeviceEventsResult(store, DeviceEventDays.EMPTY)

        fun ofDays(days: DeviceEventDays) =
            DeviceEventsResult(DeviceCalendarEventsStore.empty(), days)
    }
}

private class CachedDeviceEvents(
    val state: CalendarProviderState<DeviceEventsResult>,
    val generation: Int,
)

/** A cached result is reusable when it is current and is not a transient failure to retry. */
private fun CachedDeviceEvents?.isReusable(generation: Int): Boolean =
    this != null && this.generation == generation && state.status != CalendarProviderStatus.Error

/** A preloadable LRU cache of device calendar events, keyed by the requested range. */
class DeviceCalendarEventsCache internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
) : ComponentCallbacks2 {
    private val emptyDeviceEvents = DeviceCalendarEventsStore.empty()
    private val emptyResult = DeviceEventsResult(emptyDeviceEvents, DeviceEventDays.EMPTY)
    private val entries = mutableStateMapOf<DeviceEventsRequest, CachedDeviceEvents>()
    private val accessOrder = LinkedHashMap<DeviceEventsRequest, Unit>(16, .75f, true)
    private val requests = mutableMapOf<DeviceEventsRequest, Job>()
    private var environment by mutableStateOf<DeviceEventsEnvironment?>(null)
    private val memoryPolicy = DeviceEventsCacheMemoryPolicy<DeviceEventsRequest>()
    private var isResumed = false
    private var preloadRange: DeviceEventsRequest? = null
    private var activePreloadRequest: DeviceEventsRequest? = null
    private var trimGeneration by mutableIntStateOf(0)
    private var revisionState by mutableIntStateOf(0)
    private var providerObservation: (() -> Unit)? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingInvalidation: Runnable? = null

    /** Combined provider-change and explicit-refresh revision, observed by query consumers. */
    val revision: Int get() = revisionState

    init {
        context.registerComponentCallbacks(this)
    }

    internal fun dispose() {
        stopProviderObservation()
        context.unregisterComponentCallbacks(this)
        cancelRequests()
        clearEntries()
    }

    private fun clearEntries() {
        entries.clear()
        accessOrder.clear()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> reduceMemory(clear = true)
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> reduceMemory(clear = false)
        }
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onLowMemory() = reduceMemory(clear = true)

    private fun reduceMemory(clear: Boolean) {
        memoryPolicy.onMemoryPressure()
        // Stop a range query before it can repopulate all the days we just evicted. Visible
        // consumers may re-request their own data, but speculative requests stay suspended.
        cancelRequests()
        if (clear) clearEntries() else trim()
        trimGeneration++
    }

    override fun onConfigurationChanged(newConfig: Configuration) = Unit

    /**
     * Requests [days] days of device calendar events starting at [startJdnRange]. The whole range
     * is loaded in a single provider query and split into day entries, so a row that scrolls in
     * has its final height right away.
     */
    @Suppress("ComposableNaming", "ComposeNamingUppercase")
    @Composable
    fun preloadDeviceEvents(startJdnRange: Jdn, days: Int) {
        if (days <= 0) return
        DisposableEffect(this, startJdnRange, days) {
            preloadRange = detailedDeviceEventsRequest(startJdnRange, days, DEVICE_EVENTS_CACHE_DAY_LIMIT * days)
            requestPreloadedDeviceEvents()
            onDispose { preloadRange = null }
        }
    }

    /** Observes a day's cached device events and requests it when it is missing or outdated. */
    @Composable
    fun getDeviceEventsOfDay(jdn: Jdn): CalendarProviderState<DeviceCalendarEventsStore> =
        getDeviceEvents(deviceEventsOfDayRequest(jdn)) { it.store }

    /** Observes a range's cached device events and requests it when it is missing or outdated. */
    @Composable
    fun getDeviceEventsOfDays(
        startJdn: Jdn,
        days: Int,
        limit: Int = 100,
    ): CalendarProviderState<DeviceCalendarEventsStore> =
        getDeviceEvents(detailedDeviceEventsRequest(startJdn, days, limit)) { it.store }

    /**
     * Observes the days that have at least one device calendar event in the range, and which of
     * them count as holidays, without loading the events themselves. That is all a year overview
     * needs.
     */
    @Composable
    fun getDaysWithDeviceEvents(
        startJdn: Jdn,
        days: Int,
    ): CalendarProviderState<DeviceEventDays> =
        getDeviceEvents(daysWithDeviceEventsRequest(startJdn, days)) { it.days }

    @Composable
    private fun <T> getDeviceEvents(
        request: DeviceEventsRequest,
        select: (DeviceEventsResult) -> T,
    ): CalendarProviderState<T> {
        val currentEnvironment = environment
        val cached by remember(this, request) { derivedStateOf { entries[request] } }
        DisposableEffect(this, request) {
            memoryPolicy.acquire(request)
            onDispose {
                memoryPolicy.release(request)
                trim()
            }
        }
        LaunchedEffect(this, request, currentEnvironment, trimGeneration) { requestDeviceEvents(request) }
        val state = stateOf(currentEnvironment, cached)
        return CalendarProviderState(
            select(state.data),
            state.status,
            state.error,
            state.hasResult,
        )
    }

    internal fun update(
        settings: DeviceCalendarQuerySettings,
        permissionGranted: Boolean,
    ) {
        val previous = environment
        if (previous != null && previous.settings == settings && previous.permissionGranted == permissionGranted && previous.revision == revisionState) return
        environment =
            DeviceEventsEnvironment(
                settings = settings,
                permissionGranted = permissionGranted,
                revision = revisionState,
                generation = (previous?.generation ?: 0) + 1,
            )
        cancelRequests()
        requestPreloadedDeviceEvents()
    }

    /** Invalidates cached device events and all other consumers of the provider revision. */
    fun refresh() {
        invalidate()
        requestPreloadedDeviceEvents()
    }

    /**
     * Holds requests while the app is not resumed and reloads on resume, as provider change
     * notifications do not run while the app is paused.
     */
    internal suspend fun runWhileResumed(): Unit =
        suspendCancellableCoroutine { continuation ->
            // Android has no "memory recovered" callback. Only a later foreground session with
            // a healthy memory report restores speculative loading. Missing reports fail closed.
            val memoryInfo = ActivityManager.MemoryInfo()
            val activityManager = context.getSystemService(ActivityManager::class.java)
            activityManager?.getMemoryInfo(memoryInfo)
            memoryPolicy.onResume(lowMemory = activityManager == null || memoryInfo.lowMemory)
            isResumed = true
            startProviderObservation()
            // Pausing cancels in-flight requests, including a first load which has not published
            // anything yet, so every generation is invalidated to reissue the active requests.
            // Provider change notifications do not run while paused either, so cached results may
            // be stale as well.
            invalidate()
            if (!memoryPolicy.preloadingAllowed) trim()
            continuation.invokeOnCancellation {
                isResumed = false
                stopProviderObservation()
                cancelRequests()
            }
            requestPreloadedDeviceEvents()
        }

    private fun invalidate() {
        revisionState++
        val current = environment ?: return
        environment = current.copy(revision = revisionState, generation = current.generation + 1)
        cancelRequests()
    }

    private fun scheduleInvalidation() {
        if (!isResumed || environment?.canQuery != true) return
        pendingInvalidation?.let(mainHandler::removeCallbacks)
        val runnable =
            Runnable {
                pendingInvalidation = null
                if (isResumed) invalidate()
            }
        pendingInvalidation = runnable
        mainHandler.postDelayed(runnable, 100L)
    }

    private fun startProviderObservation() {
        if (providerObservation != null) return
        val observer =
            object : ContentObserver(mainHandler) {
                override fun onChange(selfChange: Boolean) = scheduleInvalidation()
            }
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    when (intent.action) {
                        Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED,
                        Intent.ACTION_TIMEZONE_CHANGED,
                        -> scheduleInvalidation()
                    }
                }
            }
        var observing = false
        var receiving = false
        providerObservation = {
            pendingInvalidation?.let(mainHandler::removeCallbacks)
            pendingInvalidation = null
            if (observing)
                runCatching {
                    context.contentResolver.unregisterContentObserver(observer)
                }.onFailure(logException)
            if (receiving)
                runCatching {
                    context.unregisterReceiver(receiver)
                }.onFailure(logException)
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                CalendarContract.CONTENT_URI, true, observer,
            )
            observing = true
        }.onFailure(logException)
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_DATE_CHANGED)
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                },
                ContextCompat.RECEIVER_EXPORTED,
            )
            receiving = true
        }.onFailure(logException)
    }

    private fun stopProviderObservation() {
        providerObservation?.invoke()
        providerObservation = null
    }

    private fun stateOf(
        environment: DeviceEventsEnvironment?,
        cached: CachedDeviceEvents?,
    ): CalendarProviderState<DeviceEventsResult> =
        when {
            environment == null -> {
                CalendarProviderState(emptyResult, CalendarProviderStatus.Loading)
            }
            !environment.settings.enabled -> {
                CalendarProviderState(
                    emptyResult,
                    CalendarProviderStatus.Ready,
                )
            }

            !environment.permissionGranted -> {
                CalendarProviderState(
                    emptyResult,
                    CalendarProviderStatus.PermissionDenied,
                )
            }

            cached == null -> {
                CalendarProviderState(emptyResult, CalendarProviderStatus.Loading)
            }
            cached.generation == environment.generation -> {
                cached.state
            }
            // Keep the previous result while refreshing so lazy-list rows do not collapse and cancel
            // a backward fling.
            else -> {
                CalendarProviderState(
                    cached.state.data,
                    CalendarProviderStatus.Loading,
                    hasResult = cached.state.hasResult,
                )
            }
        }

    private fun requestPreloadedDeviceEvents() {
        if (!memoryPolicy.preloadingAllowed) return
        val range = preloadRange ?: return
        val environment = environment ?: return
        if (!environment.canQuery || !isResumed) return

        fun missing(offset: Int) =
            !entries[deviceEventsOfDayRequest(range.startJdn + offset)].isReusable(environment.generation)

        // Query the whole missing span at once instead of one provider query per day.
        val offsets = 0..<range.days
        val from = offsets.firstOrNull(::missing) ?: return
        val first = range.startJdn + from
        val count = offsets.reversed().first(::missing) - from + 1
        val request =
            detailedDeviceEventsRequest(
                first, count, DEVICE_EVENTS_CACHE_DAY_LIMIT * count,
            )
        if (requests.containsKey(request)) return
        activePreloadRequest = request
        val job =
            scope.launch {
                val state = loadDeviceEvents(request, environment) ?: return@launch
                currentCoroutineContext().ensureActive()
                repeat(count) { offset ->
                    val day = first + offset
                    val result =
                        if (state.status == CalendarProviderStatus.Ready) {
                            val events = state.data.store.getEvents(day.toCivilDate())
                            CalendarProviderState(
                                DeviceEventsResult.ofEvents(DeviceCalendarEventsStore(events)),
                                CalendarProviderStatus.Ready,
                            )
                        } else {
                            state
                        }
                    publish(deviceEventsOfDayRequest(day), result, environment.generation)
                }
            }
        requests[request] = job
        job.invokeOnCompletion {
            if (requests[request] === job) requests.remove(request)
            if (activePreloadRequest === request) activePreloadRequest = null
        }
    }

    private fun requestDeviceEvents(request: DeviceEventsRequest) {
        // Preloading and reading a range both count as using it, which keeps it out of eviction.
        if (entries.containsKey(request)) accessOrder[request] = Unit
        val environment = environment ?: return
        // The preload loader publishes these days in bulk, do not query them one by one as well.
        if (request.isDay && activePreloadRequest?.covers(request.startJdn) == true) return
        if (!environment.canQuery || !isResumed) return
        if (requests.containsKey(request)) return
        if (entries[request].isReusable(environment.generation)) return
        val job =
            scope.launch {
                val state = loadDeviceEvents(request, environment) ?: return@launch
                currentCoroutineContext().ensureActive()
                publish(request, state, environment.generation)
            }
        requests[request] = job
        job.invokeOnCompletion { if (requests[request] === job) requests.remove(request) }
    }

    private suspend fun loadDeviceEvents(
        request: DeviceEventsRequest,
        environment: DeviceEventsEnvironment,
    ): CalendarProviderState<DeviceEventsResult>? {
        val result =
            runCatching {
                queryCalendarProvider { signal ->
                    val start =
                        DeviceEventInterval.startOfDay(
                            request.startJdn.toCivilDate(),
                            environment.settings.timeZone,
                        )
                    when (request.query) {
                        DeviceEventsQuery.Detailed -> {
                            DeviceEventsResult.ofEvents(
                                DeviceCalendarEventsStore(
                                    readDeviceEvents(
                                        context,
                                        start,
                                        request.days.days,
                                        request.limit,
                                        settings = environment.settings,
                                        cancellationSignal = signal,
                                    ),
                                ),
                            )
                        }

                        DeviceEventsQuery.Presence -> {
                            DeviceEventsResult.ofDays(
                                readDaysWithDeviceEvents(
                                    context,
                                    start,
                                    request.days.days,
                                    environment.settings,
                                    signal,
                                ),
                            )
                        }
                    }
                }
            }
        return when (val error = result.exceptionOrNull()) {
            null -> {
                CalendarProviderState(
                    result.getOrThrow(), CalendarProviderStatus.Ready,
                )
            }

            is CancellationException -> {
                null
            }
            is SecurityException -> {
                CalendarProviderState(
                    emptyResult, CalendarProviderStatus.PermissionDenied, error,
                )
            }

            else -> {
                logException(error)
                CalendarProviderState(emptyResult, CalendarProviderStatus.Error, error)
            }
        }
    }

    private fun publish(
        request: DeviceEventsRequest,
        state: CalendarProviderState<DeviceEventsResult>,
        generation: Int,
    ) {
        // A result from before an invalidation must not overwrite a newer request's state.
        if (environment?.generation != generation) return
        entries[request] = CachedDeviceEvents(state, generation)
        accessOrder[request] = Unit
        trim()
    }

    private fun trim() {
        val maxEntries = memoryPolicy.capacity
        if (entries.size <= maxEntries) return
        val protectedRange = preloadRange.takeIf { memoryPolicy.preloadingAllowed }
        val iterator = accessOrder.entries.iterator()
        while (entries.size > maxEntries && iterator.hasNext()) {
            val request = iterator.next().key
            if (!memoryPolicy.canEvict(request)) continue
            if (memoryPolicy.preloadingAllowed && request in requests) continue
            if (request.isDay && protectedRange?.covers(request.startJdn) == true) continue
            iterator.remove()
            entries.remove(request)
        }
    }

    private fun cancelRequests() {
        requests.values.forEach { it.cancel() }
        requests.clear()
        activePreloadRequest = null
    }

    /** Generic device-calendar provider query bounded by this manager's invalidation revision. */
    @Composable
    fun <T> rememberProviderQuery(
        key: Any?,
        empty: T,
        debounceMillis: Long = 0,
        enabled: Boolean = true,
        refreshKey: Any? = Unit,
        permissionGranted: () -> Boolean = { true },
        query: (CancellationSignal) -> T,
    ): CalendarProviderState<T> =
        rememberCalendarProviderQueryInternal(
            this,
            key,
            empty,
            debounceMillis,
            enabled,
            refreshKey,
            permissionGranted,
            query,
        )

    /** Observes and caches the device-calendar search results for this manager. */
    @Composable
    fun rememberDeviceCalendarSearch(
        searchTerm: String?,
        today: Jdn,
    ): CalendarProviderState<List<CalendarEvent.DeviceCalendarEvent>> =
        rememberDeviceCalendarSearchInternal(searchTerm, today, this)
}

/**
 * Creates a [DeviceCalendarEventsCache]. It owns provider-change observation and exposes a single
 * [DeviceCalendarEventsCache.revision] for every device-calendar consumer.
 */
@Composable
fun rememberDeviceCalendarEventsCache(): DeviceCalendarEventsCache {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val cache = remember(context, scope) { DeviceCalendarEventsCache(context, scope) }
    DisposableEffect(cache) { onDispose { cache.dispose() } }
    // Settings are snapshot-backed, so sample them here and never inside the query.
    val settings = context.deviceCalendarQuerySettings()
    val permissionGranted = context.hasCalendarPermission()
    LaunchedEffect(cache, settings, permissionGranted) {
        cache.update(settings, permissionGranted)
    }
    LaunchedEffect(cache, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { cache.runWhileResumed() }
    }
    return cache
}

@Composable
private fun rememberDeviceCalendarSearchInternal(
    searchTerm: String?,
    today: Jdn,
    cache: DeviceCalendarEventsCache,
): CalendarProviderState<List<CalendarEvent.DeviceCalendarEvent>> {
    val context = LocalContext.current.applicationContext
    return rememberCalendarProviderRequest(cache, emptyList()) {
        val settings = context.deviceCalendarQuerySettings()
        CalendarProviderRequest(
            key = listOf(searchTerm, today, settings),
            refreshKey = Unit,
            enabled = !searchTerm.isNullOrBlank() && settings.enabled,
            permissionGranted = context.hasCalendarPermission(),
            debounceMillis = 250,
            prepareQuery = {
                // A new instant for each real query, never a key which causes another query.
                val now = System.currentTimeMillis()
                val start =
                    GregorianCalendar(settings.timeZone).apply {
                        timeInMillis = now
                        add(GregorianCalendar.YEAR, -1)
                    }
                val query: (CancellationSignal) -> List<CalendarEvent.DeviceCalendarEvent> =
                    { signal ->
                        readDeviceEvents(
                            context,
                            start,
                            730.days,
                            100,
                            searchTerm,
                            settings,
                            signal,
                            searchNowMillis = now,
                        )
                    }
                query
            },
        )
    }
}

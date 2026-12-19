package com.byagowi.persiancalendar.ui.calendar

/** Keep the reduced budget across queries/invalidations until a healthy foreground session. */
internal class DeviceEventsCacheMemoryPolicy<K> {
    private val readers = mutableMapOf<K, Int>()

    fun acquire(key: K) {
        readers[key] = (readers[key] ?: 0) + 1
    }

    fun release(key: K) {
        val count = readers[key] ?: return
        if (count == 1) readers.remove(key) else readers[key] = count - 1
    }

    fun canEvict(key: K) = key !in readers

    var preloadingAllowed = true
        private set

    val capacity get() = if (preloadingAllowed) 90 else 12

    fun onMemoryPressure() {
        preloadingAllowed = false
    }

    fun onResume(lowMemory: Boolean) {
        preloadingAllowed = !lowMemory
    }
}

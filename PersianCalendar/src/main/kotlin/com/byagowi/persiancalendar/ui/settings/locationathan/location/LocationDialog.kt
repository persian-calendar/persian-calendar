package com.byagowi.persiancalendar.ui.settings.locationathan.location

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.byagowi.persiancalendar.generated.citiesStore
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.ui.LocalCalendarText
import com.byagowi.persiancalendar.ui.settings.CityPicker
import com.byagowi.persiancalendar.utils.preferences
import com.byagowi.persiancalendar.utils.saveCity
import com.byagowi.persiancalendar.utils.sortCityNames

@Composable
fun LocationDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    val language = LocalCalendarText.current.language
    var showProvincesDialog by rememberSaveable { mutableStateOf(false) }
    if (showProvincesDialog)
        return ProvincesDialog(
            onDismissRequest = onDismissRequest,
            navigateUp = { showProvincesDialog = false },
        )
    val cities = remember(language) { citiesStore.values.sortCityNames(language) }
    val context = LocalContext.current
    CityPicker(
        cities, language::getCityName, language::getCountryName, onDismissRequest, modifier,
        more = if (language.isIranExclusive) ({ showProvincesDialog = true }) else null,
    ) { context.preferences.saveCity(it) }
}

@Preview
@Composable
internal fun LocationPreferenceDialogPreview() = LocationDialog {}

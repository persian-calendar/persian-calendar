package com.byagowi.persiancalendar.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.byagowi.persiancalendar.entities.CityItem
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.cancel
import com.byagowi.persiancalendar.shared.generated.resources.location
import com.byagowi.persiancalendar.shared.generated.resources.more
import com.byagowi.persiancalendar.ui.common.AppDialogWithLazyColumn
import com.byagowi.persiancalendar.ui.utils.SettingsHorizontalPaddingItem
import com.byagowi.persiancalendar.ui.utils.SettingsItemHeight
import org.jetbrains.compose.resources.stringResource

@Composable
fun CityPicker(
    cities: List<CityItem>,
    cityName: (CityItem) -> String,
    countryName: (CityItem) -> String,
    close: () -> Unit,
    modifier: Modifier = Modifier,
    searchLabel: String? = null,
    more: (() -> Unit)? = null,
    select: (CityItem) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val visible =
        remember(cities, query, cityName) {
            if (query.isBlank())
                cities
            else
                cities.filter {
                    query in it.fa || it.en.contains(query, true) || cityName(it).contains(query, true)
                }
        }
    AppDialogWithLazyColumn(
        modifier = modifier,
        onDismissRequest = close,
        title = {
            if (searchLabel == null)
                Text(stringResource(Res.string.location))
            else
                TextField(query, { query = it }, singleLine = true, label = { Text(searchLabel) })
        },
        confirmButton =
            if (more == null)
                null
            else
                ({
                    TextButton(modifier = Modifier.fillMaxWidth(), onClick = more) {
                        Text(stringResource(Res.string.more), Modifier.padding(8.dp))
                    }
                }),
        dismissButton =
            if (searchLabel == null)
                null
            else
                ({
                    TextButton(close) { Text(stringResource(Res.string.cancel)) }
                }),
    ) {
        items(visible, key = { it.key }) { city ->
            Box(
                contentAlignment = Alignment.CenterStart,
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = SettingsItemHeight.dp)
                        .fillMaxWidth()
                        .clickable {
                            close()
                            select(city)
                        }.padding(horizontal = SettingsHorizontalPaddingItem.dp),
            ) {
                Text(
                    buildAnnotatedString {
                        append(cityName(city))
                        append(" ")
                        withStyle(
                            LocalTextStyle.current.toSpanStyle().copy(
                                color = LocalContentColor.current.copy(alpha = .5f),
                            ),
                        ) { append(countryName(city)) }
                    },
                )
            }
        }
    }
}

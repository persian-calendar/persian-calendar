package com.byagowi.persiancalendar.ui.about

import android.os.Build
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.about_license_title
import com.byagowi.persiancalendar.ui.common.NavigationNavigateUpIcon
import com.byagowi.persiancalendar.ui.common.ScreenSurface
import com.byagowi.persiancalendar.ui.theme.AppTopBar
import org.jetbrains.compose.resources.stringResource

@Composable
fun SharedTransitionScope.LicensesScreen(
    modifier: Modifier = Modifier,
    navigateUp: () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            AppTopBar(
                title = { Text(stringResource(Res.string.about_license_title)) },
                navigationIcon = { NavigationNavigateUpIcon(navigateUp) },
            )
        },
    ) { paddingValues ->
        ScreenSurface(Modifier.padding(top = paddingValues.calculateTopPadding())) {
            var showPeriodicTableDialog by rememberSaveable { mutableStateOf(false) }
            if (showPeriodicTableDialog) PeriodicTableDialog { showPeriodicTableDialog = false }
            LicensesPage("API ${Build.VERSION.SDK_INT}") {
                createEasterEggClickHandler { showPeriodicTableDialog = true }
            }
        }
    }
}

package com.byagowi.persiancalendar.utils

import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.high_latitudes_angle_based
import com.byagowi.persiancalendar.shared.generated.resources.high_latitudes_night_middle
import com.byagowi.persiancalendar.shared.generated.resources.high_latitudes_one_seventh
import com.byagowi.persiancalendar.shared.generated.resources.method_egypt
import com.byagowi.persiancalendar.shared.generated.resources.method_france
import com.byagowi.persiancalendar.shared.generated.resources.method_isna
import com.byagowi.persiancalendar.shared.generated.resources.method_jafari
import com.byagowi.persiancalendar.shared.generated.resources.method_karachi
import com.byagowi.persiancalendar.shared.generated.resources.method_makkah
import com.byagowi.persiancalendar.shared.generated.resources.method_mwl
import com.byagowi.persiancalendar.shared.generated.resources.method_russia
import com.byagowi.persiancalendar.shared.generated.resources.method_singapore
import com.byagowi.persiancalendar.shared.generated.resources.method_tehran
import com.byagowi.persiancalendar.shared.generated.resources.none
import io.github.persiancalendar.praytimes.CalculationMethod
import io.github.persiancalendar.praytimes.HighLatitudesMethod
import org.jetbrains.compose.resources.StringResource

// The same order as https://praytimes.org/
val CalculationMethod.titleStringRes: StringResource
    get() =
        when (this) {
            CalculationMethod.MWL -> Res.string.method_mwl
            CalculationMethod.ISNA -> Res.string.method_isna
            CalculationMethod.Egypt -> Res.string.method_egypt
            CalculationMethod.Makkah -> Res.string.method_makkah
            CalculationMethod.Karachi -> Res.string.method_karachi
            CalculationMethod.Jafari -> Res.string.method_jafari
            CalculationMethod.Tehran -> Res.string.method_tehran
            CalculationMethod.France -> Res.string.method_france
            CalculationMethod.Russia -> Res.string.method_russia
            CalculationMethod.Singapore -> Res.string.method_singapore
        }

val HighLatitudesMethod.titleStringRes
    get(): StringResource =
        when (this) {
            HighLatitudesMethod.NightMiddle -> Res.string.high_latitudes_night_middle
            HighLatitudesMethod.AngleBased -> Res.string.high_latitudes_angle_based
            HighLatitudesMethod.OneSeventh -> Res.string.high_latitudes_one_seventh
            HighLatitudesMethod.None -> Res.string.none
        }

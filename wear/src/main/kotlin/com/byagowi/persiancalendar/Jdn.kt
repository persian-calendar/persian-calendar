package com.byagowi.persiancalendar

import androidx.compose.runtime.annotation.RememberInComposition
import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.utils.toCivilDate
import java.util.GregorianCalendar

@RememberInComposition
fun Jdn.Companion.today(): Jdn = Jdn(GregorianCalendar.getInstance().toCivilDate())

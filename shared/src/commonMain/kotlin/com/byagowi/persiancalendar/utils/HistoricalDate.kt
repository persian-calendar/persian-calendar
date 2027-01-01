package com.byagowi.persiancalendar.utils

import com.byagowi.persiancalendar.entities.Jdn
import com.byagowi.persiancalendar.entities.Numeral
import io.github.persiancalendar.calendar.PersianDate
import io.github.persiancalendar.calendar.util.julianFromJdn

// region Seleucid
// The month names come from https://w.wiki/ENrQ ماه‌های آسوری
// ابونصر فراهی در کتاب نصاب الصبیان اسامی ماه‌های رومی:
//  دو تشرین و دو کانون و پس آنگه - شباط و آذر و نیسان، ایار است
//  حزیران و تموز و آب و ایلول - نگه دارش که از من یادگار است
private val seleucidMonths =
    listOf(
        "تشرین اول", "تشرین آخر", "کانون اول", "کانون آخر", "شباط", "آذر",
        "نیسان", "ایار", "حزیران", "تموز", "آب", "ایلول",
    )

// It's called رومی or اسکندری رومی by the different sources
fun formatAsSeleucidDate(jdn: Jdn, numeral: Numeral = Numeral.PERSIAN): String {
    val [julianYear, julianMonth, dayOfMonth] = julianFromJdn(jdn.value)
    // This 311 matches https://en.wikipedia.org/wiki/Seleucid_era
    // while one other source uses 321
    val year = julianYear + 311 + if (julianMonth > 9) 1 else 0
    val month = seleucidMonths[(julianMonth + 2) % 12]
    return "${numeral.format(dayOfMonth)} $month ${numeral.format(year)}"
}
// endregion

// region Yazdegerd
// It's only one variant of Yazdegerd
// For the other variant have a look at the source:
// https://www.aoi.uzh.ch/de/islamwissenschaft/studium/tools/kalenderumrechnung/yazdigird.html
// It's called فرس قدیم or فرسی یزدگردی by the different sources
// Doesn't match what indicated on traditional calendars thus only year part is shown with tilda
// to indicate inaccuracy.
fun formatAsYazdegerdDate(jdn: Jdn, numeral: Numeral = Numeral.PERSIAN): String {
    // It needs one day offset to match with traditionally published calendars
    val daysSinceEpoch = (jdn.value - 1952063).toInt()
    return numeral.format(daysSinceEpoch / 365 + 1) + "~ یزدگردی"
}
// endregion

enum class PersianDateEpoch(private val offset: Int, private val title: String) {
    // سالنمای راستی
    // با شماره مجوز ۱۴۰۱/۱/۲۲۷۰۶ اداره فرهنگ استان تهران
    Zoroastrianism(
        offset = 2359, title = "زرتشتی",
    ),
    Madian(
        offset = 1321, title = "مادی",
    ),
    Achaemenid(
        offset = 1180, title = "هخامنشی",
    ),
    Jalali(
        offset = -457, title = "جلالی",
    );

    private fun formatYear(year: Int, numeral: Numeral) = numeral.format(year + offset)

    fun format(date: PersianDate) = format(date.year)

    fun format(year: Int?, numeral: Numeral = Numeral.PERSIAN) = (if (year == null) "" else formatYear(year, numeral) + " ") + title
}

fun alternativeEpochs(persianDate: PersianDate): String {
    return PersianDateEpoch.entries
        .filter {
            // Already displayed separately
            it != PersianDateEpoch.Jalali
        }.joinToString(persianDelimiter) {
            it.format(persianDate)
        }
}

const val persianDelimiter = " ــــ "

fun formatAsSeleucidAndYazdegerdDate(jdn: Jdn, numeral: Numeral = Numeral.PERSIAN): String =
    formatAsSeleucidDate(jdn, numeral) + " رومی" + persianDelimiter + formatAsYazdegerdDate(jdn, numeral) // +
//            persianDelimiter + numeral.format(jdn.toPersianDate().year + achaemenidOffset) + " هخامنشی" +
//            persianDelimiter + numeral.format(jdn.toPersianDate().year + madianOffset) + " مادی"

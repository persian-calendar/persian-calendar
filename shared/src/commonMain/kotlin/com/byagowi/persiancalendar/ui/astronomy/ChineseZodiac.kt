package com.byagowi.persiancalendar.ui.astronomy

import androidx.compose.runtime.Composable
import com.byagowi.persiancalendar.entities.Numeral
import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_dog
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_dragon
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_goat
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_horse
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_monkey
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_ox
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_pig
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_rabbit
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_rat
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_rooster
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_snake
import com.byagowi.persiancalendar.shared.generated.resources.animal_year_name_tiger
import com.byagowi.persiancalendar.shared.generated.resources.chinese
import com.byagowi.persiancalendar.shared.generated.resources.compatibility_best
import com.byagowi.persiancalendar.shared.generated.resources.compatibility_better
import com.byagowi.persiancalendar.shared.generated.resources.compatibility_neutral
import com.byagowi.persiancalendar.shared.generated.resources.compatibility_worse
import com.byagowi.persiancalendar.shared.generated.resources.compatibility_worst
import com.byagowi.persiancalendar.shared.generated.resources.persian_calendar_short
import com.byagowi.persiancalendar.shared.generated.resources.year_name
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac.FixedElement.EARTH
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac.FixedElement.FIRE
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac.FixedElement.METAL
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac.FixedElement.WATER
import com.byagowi.persiancalendar.ui.astronomy.ChineseZodiac.FixedElement.WOOD
import io.github.persiancalendar.calendar.PersianDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * موش و بقر و پلنگ و خرگوش شمار - زان چار چو بگذری نهنگ آید و مار
 *آنگاه به اسب و گوسفند است حساب - حمدونه و مرغ و سگ و خوک آخر کار
 *
 * From https://fa.wikipedia.org/wiki/گاه‌شماری_حیوانی
 *
 * See also: https://en.wikipedia.org/wiki/Chinese_zodiac#Signs
 */
enum class ChineseZodiac(
    private val title: StringResource,
    private val emoji: String,
    private val arabicNameToUseInPersian: String,
    private val oldEraPersianName: String, // e.g. used in https://rc.majlis.ir/fa/law/show/91137
    private val persianSpecificEmoji: String? = null,
    private val persianSpecificTitle: String? = null,
) {
    RAT(Res.string.animal_year_name_rat, "🐀", "فاره", "سیچقان ئیل"),
    OX(Res.string.animal_year_name_ox, "🐂", "بقر", "اود ئیل"),
    TIGER(Res.string.animal_year_name_tiger, "🐅", "نمر", "بارس ئیل", "🐆", "پلنگ"),
    RABBIT(Res.string.animal_year_name_rabbit, "🐇", "ارنب", "تَوِشقان ئیل"),
    DRAGON(Res.string.animal_year_name_dragon, "🐲", "تمساح\n(ثعبان)", "لوی ئیل", "🐊", "نهنگ"),
    SNAKE(Res.string.animal_year_name_snake, "🐍", "حیه", "ئیلان ئیل"),
    HORSE(Res.string.animal_year_name_horse, "🐎", "فرس", "یونت ئیل"),
    GOAT(Res.string.animal_year_name_goat, "🐐", "غنم", "قُوی ئیل", "🐑", "گوسفند"),
    MONKEY(Res.string.animal_year_name_monkey, "🐒", "حمدونه\n(قرده)", "پیچی ئیل"),
    ROOSTER(Res.string.animal_year_name_rooster, "🐓", "دجاجه"/*?داقوی*/, "تُخاقوی ئیل", "🐔", "مرغ"),
    DOG(Res.string.animal_year_name_dog, "🐕", "کلب", "ایت ئیل"),
    PIG(Res.string.animal_year_name_pig, "🐖", "خنزیر", "تُنگوز ئیل");

    @Composable
    fun format(
        withEmoji: Boolean,
        isPersian: Boolean,
        withOldEraName: Boolean = false,
    ): String =
        buildString {
            if (withEmoji) append("${resolveEmoji(isPersian)} ")
            append(resolveTitle(isPersian))
            if (withOldEraName) append(" «$oldEraPersianName»")
        }

    @Composable
    fun formatForHoroscope(isPersian: Boolean): String =
        buildString {
            val resolvedName = resolveTitle(isPersian)
            if (isPersian) {
                appendLine(if (this@ChineseZodiac == MONKEY) "$resolvedName (شادی)" else resolvedName)
                appendLine(oldEraPersianName)
                append(arabicNameToUseInPersian)
            } else {
                append(resolvedName)
            }
        }

    fun resolveEmoji(isPersian: Boolean): String =
        persianSpecificEmoji.takeIf { isPersian } ?: emoji

    @Composable
    private fun resolveTitle(isPersian: Boolean): String =
        persianSpecificTitle.takeIf { isPersian } ?: stringResource(title)

    // https://en.wikipedia.org/wiki/Chinese_zodiac#Compatibility
    infix fun compatibilityWith(other: ChineseZodiac): Compatibility {
        return when ((ordinal - other.ordinal + 12) % 12) {
            4, 8 -> {
                Compatibility.BEST
            }
            6 -> {
                Compatibility.WORSE
            }
            else -> {
                when ((ordinal + other.ordinal) % 12) {
                    1 -> Compatibility.BETTER
                    7 -> Compatibility.WORST
                    else -> Compatibility.NEUTRAL
                }
            }
        }
    }

    enum class Compatibility(val title: StringResource) {
        BEST(Res.string.compatibility_best),
        BETTER(Res.string.compatibility_better),
        NEUTRAL(Res.string.compatibility_neutral),
        WORSE(Res.string.compatibility_worse),
        WORST(Res.string.compatibility_worst),
    }

    // https://en.wikipedia.org/wiki/Chinese_zodiac#Signs
    val yinYang: YinYang get() = YinYang.entries[(ordinal + 1) % 2]

    enum class YinYang { YIN, YANG }

    val fixedElement: FixedElement get() = zodiacToElement[ordinal]

    // https://en.wikipedia.org/wiki/Wuxing_(Chinese_philosophy)
    enum class FixedElement { FIRE, WATER, WOOD, METAL, EARTH }

    val trin get() = (ordinal % 4) + 1

    companion object {
        private val zodiacToElement =
            listOf(
                WATER, EARTH, WOOD, WOOD, EARTH, FIRE, FIRE, EARTH, METAL, METAL, EARTH, WATER,
            )

        fun fromPersianCalendar(persianDate: PersianDate): ChineseZodiac =
            entries[(persianDate.year + 5).mod(12)]

        fun fromChineseCalendar(chineseYear: Int): ChineseZodiac =
            entries[(chineseYear - 1) % 12]
    }
}

@Composable
fun zodiacYearName(
    persianDate: PersianDate,
    chineseYear: Int,
    numeral: Numeral,
    spacedColon: String,
    spacedComma: String,
    isPersian: Boolean,
    persianFirst: Boolean,
    withEmoji: Boolean,
    withOldEraName: Boolean,
    inParentheses: (String, String) -> String,
): String {
    val persian =
        inParentheses(
            ChineseZodiac.fromPersianCalendar(persianDate).format(withEmoji, isPersian, withOldEraName),
            stringResource(Res.string.persian_calendar_short),
        )
    val chinese =
        inParentheses(
            ChineseZodiac.fromChineseCalendar(chineseYear).format(withEmoji, isPersian = false),
            stringResource(Res.string.chinese) + spacedComma + numeral.format(chineseYear),
        )
    val names = if (persianFirst) "$persian $chinese" else "$chinese $persian"
    return stringResource(Res.string.year_name) + spacedColon + names
}

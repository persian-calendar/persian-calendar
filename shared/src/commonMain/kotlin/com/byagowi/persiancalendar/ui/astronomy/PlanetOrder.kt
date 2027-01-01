package com.byagowi.persiancalendar.ui.astronomy

import com.byagowi.persiancalendar.shared.generated.resources.Res
import com.byagowi.persiancalendar.shared.generated.resources.astronomy_ascendant
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hour_auspicious
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hour_greatest_auspicious
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hour_greatest_inauspicious
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hour_lesser_auspicious
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hour_lesser_inauspicious
import com.byagowi.persiancalendar.shared.generated.resources.planetary_hour_mixed
import io.github.cosinekitty.astronomy.Body
import org.jetbrains.compose.resources.StringResource

data class Planet(val body: Body, val stringRes: StringResource)

// https://en.wikipedia.org/wiki/Planetary_hours
val chaldeanOrder =
    listOf(
        Planet(Body.Saturn, stringRes = Res.string.planetary_hour_greatest_inauspicious),
        Planet(Body.Jupiter, stringRes = Res.string.planetary_hour_greatest_auspicious),
        Planet(Body.Mars, stringRes = Res.string.planetary_hour_lesser_inauspicious),
        Planet(Body.Sun, stringRes = Res.string.planetary_hour_auspicious),
        Planet(Body.Venus, stringRes = Res.string.planetary_hour_lesser_auspicious),
        Planet(Body.Mercury, stringRes = Res.string.planetary_hour_mixed),
        Planet(Body.Moon, stringRes = Res.string.astronomy_ascendant),
    )

// This is different level of sky that is used in Astronomy screen in geocentric mode,
// a bit unrelated here but actually this is the same as chaldeanOrder but reversed, who knew
// سنایی، فی صفة الافلاک:
// فلک تاسع است بر ز افلاک - کین فلکها بود درو چو مغاک
// فلک ثامن است جای بروج - واندر آن هفت را دخول و خروج
// فلک سابع است آنِ کیوانست - که مر او را بسان ایوانست
// فلک سادس است زاوش را - که دهنده است دانش و هُش را
// فلک خامس آنِ بهرامست - آنکه در فعل و رای خودکامست
// فلک رابع آنِ خورشیدست - که به ملک اندر آن چو جمشیدست
// فلک ثالث آنِ ناهیدست - زهره کز نور او جهان شیدست
// فلک ثانی آنِ تیر آمد - آن عُطارد که وی دبیر آمد
// فلک اوّل آنِ ماه آمد - که اثیر اندر آن پناه آمد
val geocentricPlanetsList =
    chaldeanOrder
        .asReversed()
        .map { it.body }
        // Already drawn
        .filter { it != Body.Moon && it != Body.Sun }

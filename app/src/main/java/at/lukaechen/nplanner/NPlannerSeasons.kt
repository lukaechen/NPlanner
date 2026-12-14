package at.lukaechen.nplanner

import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.YearMonth
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val PI_F = Math.PI.toFloat()

/**
 * Limited seasonal moments. Overlays drift over the top of the app like the winter snow; gauges are
 * fill-up progress displays that can be picked on the Today screen while their season runs.
 * Enum order is the priority when two overlays (or two gauges) fall on the same day.
 */
internal enum class NpSeason(val gauge: Boolean, @StringRes val label: Int, @StringRes val devLabel: Int, val styleKey: String = "") {
    BIRTHDAY(false, R.string.np_season_birthday, R.string.np_season_birthday_confetti),
    NEW_YEAR(false, R.string.np_season_new_year, R.string.np_season_new_year),
    HALLOWEEN(false, R.string.np_season_halloween, R.string.np_season_halloween),
    METEORS(false, R.string.np_season_meteors, R.string.np_season_meteors),
    SPRING(false, R.string.np_season_spring, R.string.np_season_spring),
    AUTUMN(false, R.string.np_season_autumn, R.string.np_season_autumn),
    EASTER(true, R.string.np_season_easter, R.string.np_season_easter, "easter"),
    SUMMER(true, R.string.np_season_summer, R.string.np_season_summer, "summer");

    fun matches(date: LocalDate, birthday: MonthDay?): Boolean = when (this) {
        BIRTHDAY -> birthday != null && (MonthDay.from(date) == birthday ||
            // 29 February birthdays are celebrated on the 28th in common years.
            (birthday == MonthDay.of(2, 29) && !date.isLeapYear && date.monthValue == 2 && date.dayOfMonth == 28))
        NEW_YEAR -> (date.monthValue == 12 && date.dayOfMonth == 31) || (date.monthValue == 1 && date.dayOfMonth == 1)
        HALLOWEEN -> date.monthValue == 10 && date.dayOfMonth == 31
        // Perseids peak around 12/13 August (IMO).
        METEORS -> date.monthValue == 8 && date.dayOfMonth in 10..14
        SPRING -> date.monthValue in 3..4
        AUTUMN -> date.monthValue in 10..11
        // Good Friday to Easter Monday.
        EASTER -> npEasterSunday(date.year).let { !date.isBefore(it.minusDays(2)) && !date.isAfter(it.plusDays(1)) }
        SUMMER -> date.monthValue in 6..8
    }
}

/** Easter Sunday in the Gregorian calendar (anonymous algorithm, Meeus/Jones/Butcher). */
internal fun npEasterSunday(year: Int): LocalDate {
    val a = year % 19; val b = year / 100; val c = year % 100
    val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
    val h = (19 * a + b - d - g + 15) % 30; val i = c / 4; val k = c % 4
    val l = (32 + 2 * e + 2 * i - h - k) % 7; val m = (a + 11 * h + 22 * l) / 451
    val month = (h + l - 7 * m + 114) / 31
    val day = (h + l - 7 * m + 114) % 31 + 1
    return LocalDate.of(year, month, day)
}

internal fun npSeasonForStyle(key: String): NpSeason? = NpSeason.values().firstOrNull { it.gauge && it.styleKey == key }

internal enum class NpEffectMode { AUTO, ON, OFF }

/** Effect modes, birthday and the seasonal progress choice, stored in the app's preferences (so they are backed up). */
internal class NpSeasonState(private val prefs: SharedPreferences) {
    private val modes = mutableStateMapOf<NpSeason, NpEffectMode>().apply {
        NpSeason.values().forEach { season ->
            put(season, NpEffectMode.values().firstOrNull { it.name == prefs.getString(modeKey(season), null) } ?: NpEffectMode.AUTO)
        }
    }
    var birthday by mutableStateOf(loadBirthday())
        private set
    /** Seasonal display picked on its tile; it wins while its season runs. */
    private var picked by mutableStateOf(prefs.getString(KEY_GAUGE_PICKED, "") ?: "")
    /** "SUMMER-2027" = another display was picked during that season, so the gauge stays off until the next one. */
    private var declined by mutableStateOf(prefs.getStringSet(KEY_GAUGE_DECLINED_SET, null).orEmpty().toSet())

    fun mode(season: NpSeason): NpEffectMode = modes[season] ?: NpEffectMode.AUTO

    fun setMode(season: NpSeason, mode: NpEffectMode) {
        modes[season] = mode
        prefs.edit().putString(modeKey(season), mode.name).apply()
    }

    fun isActive(season: NpSeason, date: LocalDate): Boolean = when (mode(season)) {
        NpEffectMode.ON -> true
        NpEffectMode.OFF -> false
        NpEffectMode.AUTO -> season.matches(date, birthday?.let { MonthDay.from(it) })
    }

    /** Every overlay that runs today; several can run at once (e.g. snow and fireworks). */
    fun overlays(date: LocalDate): List<NpSeason> = NpSeason.values().filter { !it.gauge && isActive(it, date) }

    /** Seasonal progress displays that can be picked today (both at once when forced in the developer options). */
    fun availableGauges(date: LocalDate): List<NpSeason> = NpSeason.values().filter { it.gauge && isActive(it, date) }

    /** Seasonal display shown today: the picked one, else the first one that was not turned down this season. */
    fun gauge(date: LocalDate): NpSeason? {
        val available = availableGauges(date)
        return available.firstOrNull { it.styleKey == picked } ?: available.firstOrNull { declineKey(it, date) !in declined }
    }

    /** [styleKey] = a seasonal display was picked; null = a regular display was picked. */
    fun choose(date: LocalDate, styleKey: String?) {
        val keys = availableGauges(date).map { declineKey(it, date) }.toSet()
        if (styleKey != null) { picked = styleKey; declined = declined - keys } else { picked = ""; declined = declined + keys }
        prefs.edit().putString(KEY_GAUGE_PICKED, picked).putStringSet(KEY_GAUGE_DECLINED_SET, declined).apply()
    }

    fun updateBirthday(value: LocalDate?) {
        birthday = value
        val edit = prefs.edit().remove(KEY_BIRTHDAY_OLD)
        if (value == null) edit.remove(KEY_BIRTHDAY) else edit.putString(KEY_BIRTHDAY, value.toString())
        edit.apply()
    }

    private fun loadBirthday(): LocalDate? =
        prefs.getString(KEY_BIRTHDAY, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            // 0.99.12 stored only day and month.
            ?: prefs.getString(KEY_BIRTHDAY_OLD, null)?.let { runCatching { MonthDay.parse(it).atYear(2000) }.getOrNull() }

    private fun declineKey(season: NpSeason, date: LocalDate) = "${season.name}-${date.year}"

    private companion object {
        fun modeKey(season: NpSeason) = "season_mode_${season.name}"
        const val KEY_BIRTHDAY = "birthday_date"
        const val KEY_BIRTHDAY_OLD = "birthday_month_day"
        const val KEY_GAUGE_PICKED = "season_gauge_picked"
        const val KEY_GAUGE_DECLINED_SET = "season_gauge_declined_set"
    }
}

// ---------- Overlays ----------

/** Deterministic pseudo random 0..1, so every burst, meteor and bat gets a stable spot per cycle. */
private fun seasonNoise(a: Int, b: Int): Float {
    val v = sin(a * 12.9898f + b * 78.233f) * 43758.547f
    return v - floor(v)
}

/**
 * Seasonal overlay over the top of the app, built like the winter snow: one 120 s loop, every motion completes
 * a whole number of passes per loop, read only while drawing. Ndot = dot clusters, NType = thin strokes and shapes.
 */
@Composable
internal fun NpSeasonOverlay(season: NpSeason, glyphStyle: Boolean, modifier: Modifier = Modifier) {
    val time = rememberInfiniteTransition(label = "season_overlay").animateFloat(
        initialValue = 0f, targetValue = 120f,
        animationSpec = infiniteRepeatable(animation = tween(120_000, easing = LinearEasing)),
        label = "season_time"
    )
    val palette = NPlannerAppearance.palette
    val ink = palette.foreground
    val accent = palette.accent
    // Dot clusters read fainter than strokes, so the Ndot variant gets more alpha (as with the snow).
    val alpha = if (glyphStyle) { if (palette.dark) .42f else .32f } else { if (palette.dark) .30f else .22f }
    val bandHeight = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() } + 150.dp
    Canvas(modifier.fillMaxWidth().height(bandHeight).clipToBounds()) {
        val t = time.value
        when (season) {
            NpSeason.NEW_YEAR -> drawFireworks(t, glyphStyle, ink, accent, alpha)
            NpSeason.SPRING -> drawPetals(t, glyphStyle, ink, accent, alpha)
            NpSeason.AUTUMN -> drawLeaves(t, glyphStyle, ink, accent, alpha)
            NpSeason.METEORS -> drawMeteors(t, glyphStyle, ink, alpha)
            NpSeason.HALLOWEEN -> drawBats(t, glyphStyle, ink, alpha)
            NpSeason.BIRTHDAY -> drawConfetti(t, glyphStyle, ink, accent, palette.muted, alpha)
            else -> Unit
        }
    }
}

/** Falling pieces like the snow: [draw] gets index, position, fade (0..1) and the loop angle. */
private inline fun DrawScope.drifting(t: Float, count: Int, durations: FloatArray, swayDp: Float,
    draw: (index: Int, at: Offset, fade: Float, wave: Float) -> Unit) {
    val margin = 12.dp.toPx()
    val usable = (size.width - margin * 2f).coerceAtLeast(0f)
    val wave = t / 120f * 2f * PI_F
    for (index in 0 until count) {
        val duration = durations[index % durations.size]
        val fall = (t / duration + (index * .381966f) % 1f) % 1f
        val fade = minOf(fall / .15f, (1f - fall) / .30f, 1f)
        val x = margin + usable * ((index * .618034f + .13f) % 1f) + sin(wave * (13 + index % 4) + index) * swayDp.dp.toPx()
        val y = fall * (size.height + 20.dp.toPx()) - 10.dp.toPx()
        draw(index, Offset(x, y), fade, wave)
    }
}

/** New Year's Eve: three shells rise and burst, one in red now and then. */
private fun DrawScope.drawFireworks(t: Float, dots: Boolean, ink: Color, accent: Color, alpha: Float) {
    val periods = floatArrayOf(4f, 5f, 6f) // divide 120 s, so the loop joins cleanly
    val strong = (alpha * 1.5f).coerceAtMost(.7f)
    for (i in periods.indices) {
        val shifted = t + i * 1.7f
        val cycle = floor(shifted / periods[i]).toInt()
        val p = shifted / periods[i] - cycle
        val center = Offset(size.width * (.18f + .64f * seasonNoise(cycle, i)), size.height * (.32f + .26f * seasonNoise(i, cycle + 7)))
        val color = if ((cycle + i) % 3 == 0) accent else ink
        if (p < .22f) {
            val r = p / .22f
            val head = Offset(center.x, size.height + (center.y - size.height) * (1f - (1f - r) * (1f - r)))
            if (dots) for (k in 0..2) {
                drawCircle(color.copy(alpha = strong * (1f - k * .3f)), (1.3f - k * .25f).dp.toPx(), head + Offset(0f, k * 4.dp.toPx()))
            } else drawLine(color.copy(alpha = strong), head, head + Offset(0f, 11.dp.toPx()), .9.dp.toPx(), StrokeCap.Round)
        } else if (p < .9f) {
            val b = (p - .22f) / .68f
            val spread = 1f - (1f - b) * (1f - b) * (1f - b)
            val radius = (24f + 10f * seasonNoise(cycle, i + 3)).dp.toPx() * spread
            val middle = center + Offset(0f, b * b * 7.dp.toPx())
            val fade = strong * (1f - b)
            val rays = 14
            for (k in 0 until rays) {
                val angle = k * 2f * PI_F / rays + cycle * .37f
                val dir = Offset(cos(angle), sin(angle))
                val tip = middle + dir * radius
                if (dots) {
                    drawCircle(color.copy(alpha = fade), 1.4.dp.toPx(), tip)
                    drawCircle(color.copy(alpha = fade * .55f), 1.05.dp.toPx(), tip - dir * (radius * .22f))
                    drawCircle(color.copy(alpha = fade * .25f), .8.dp.toPx(), tip - dir * (radius * .44f))
                } else drawLine(color.copy(alpha = fade), tip - dir * (radius * .34f), tip, .9.dp.toPx(), StrokeCap.Round)
            }
            if (b < .15f) drawCircle(color.copy(alpha = strong * (1f - b / .15f)), 3.dp.toPx(), middle)
        }
    }
}

/** Spring: blossom petals tumbling down, some tinted red. */
private fun DrawScope.drawPetals(t: Float, dots: Boolean, ink: Color, accent: Color, alpha: Float) {
    drifting(t, if (dots) 14 else 12, floatArrayOf(10f, 12f, 15f, 20f), 9f) { index, at, fade, wave ->
        val color = (if (index % 4 == 1) accent else ink).copy(alpha = fade * alpha)
        val len = (3.2f + (index % 3) * .6f).dp.toPx()
        // Turning petals show their edge now and then.
        val width = len * .62f * (.35f + .65f * abs(cos(wave * (6 + index % 3) + index)))
        val turn = (wave * (3 + index % 3) + index) * 57.3f
        if (dots) {
            // Dot-matrix sprites: every third one a whole blossom, the rest single petals that flip.
            if (index % 3 == 0) drawDotSprite(NP_BLOSSOM, at, 1.3.dp.toPx(), .6.dp.toPx(), ink.copy(alpha = fade * alpha), turn * .3f)
            else drawDotSprite(NP_PETAL, at, 1.5.dp.toPx(), .65.dp.toPx(), color, turn, width / (len * .62f))
        } else {
            // Line style: notched sakura petals that flip, every third a five-petal blossom.
            val unit = 1.dp.toPx()
            withTransform({ translate(at.x, at.y); rotate(turn, Offset.Zero); scale(unit, unit, Offset.Zero) }) {
                if (index % 3 == 0) {
                    val blossom = ink.copy(alpha = fade * alpha * .8f)
                    repeat(5) { k -> rotate(k * 72f, Offset.Zero) { translate(0f, -3.2f) { drawPath(NP_PETAL_SMALL, blossom) } } }
                } else scale(width / (len * .62f), 1f, Offset.Zero) { drawPath(NP_PETAL_PATH, color) }
            }
        }
    }
}

/** Sakura petal with the notch at the tip, [l] long and [w] wide, in dp units around the origin. */
private fun petalPath(l: Float, w: Float) = Path().apply {
    moveTo(0f, l)
    cubicTo(-w * .9f, l * .55f, -w * 1.1f, -l * .35f, -w * .45f, -l)
    lineTo(0f, -l * .68f)
    lineTo(w * .45f, -l)
    cubicTo(w * 1.1f, -l * .35f, w * .9f, l * .55f, 0f, l)
    close()
}
private val NP_PETAL_PATH = petalPath(3.6f, 2.6f)
private val NP_PETAL_SMALL = petalPath(2.6f, 1.9f)

/** Maple leaf (right half mirrored) and a lanceolate leaf, in dp units around the origin. */
private val NP_MAPLE_PATH = Path().apply {
    val half = listOf(0f to -1f, .13f to -.6f, .36f to -.76f, .3f to -.42f, .8f to -.52f, .6f to -.24f,
        .86f to -.06f, .5f to .02f, .58f to .3f, .2f to .2f, .06f to .42f)
    val points = half + half.drop(1).reversed().map { (x, y) -> -x to y }
    points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * 8f, y * 8f) else lineTo(x * 8f, y * 8f) }
    close()
}
private val NP_LEAF_PATH = Path().apply {
    moveTo(0f, -7f)
    cubicTo(4.32f, -3.5f, 3.96f, 3.5f, 0f, 5.25f)
    cubicTo(-3.96f, 3.5f, -4.32f, -3.5f, 0f, -7f)
    close()
}

/** Autumn: a few leaves drifting wide, maple and lanceolate silhouettes with veins. */
private fun DrawScope.drawLeaves(t: Float, dots: Boolean, ink: Color, accent: Color, alpha: Float) {
    drifting(t, 9, floatArrayOf(15f, 20f, 24f, 30f), 15f) { index, at, fade, wave ->
        val color = (if (index % 3 == 2) accent else ink).copy(alpha = fade * alpha)
        val len = (6f + (index % 3) * 1.2f).dp.toPx()
        val tumble = sin(wave * (5 + index % 3) + index) * 60f + index * 40f
        if (dots) {
            drawDotSprite(NP_LEAVES[index % NP_LEAVES.size], at, 1.5.dp.toPx(), .65.dp.toPx(), color, tumble)
            return@drifting
        }
        // Line style: filled silhouettes with darker veins, maple and lanceolate leaves alternating.
        val unit = len / 6f
        val veinWidth = .6f / unit * 1.dp.toPx()
        withTransform({ translate(at.x, at.y); rotate(tumble, Offset.Zero); scale(unit, unit, Offset.Zero) }) {
            drawPath(if (index % 2 == 0) NP_MAPLE_PATH else NP_LEAF_PATH, color.copy(alpha = color.alpha * .55f))
            fun vein(x0: Float, y0: Float, x1: Float, y1: Float) =
                drawLine(color, Offset(x0, y0), Offset(x1, y1), veinWidth, StrokeCap.Round)
            if (index % 2 == 0) {
                vein(0f, 7f, 0f, -5f)
                for (side in floatArrayOf(-1f, 1f)) { vein(0f, 0f, side * 4.5f, -3f); vein(0f, 1.5f, side * 3.6f, 1.6f) }
            } else {
                vein(0f, 8f, 0f, -5.5f)
                for (y in floatArrayOf(-2.5f, .5f, 3.5f)) for (side in floatArrayOf(-1f, 1f)) vein(0f, y + 1.5f, side * 2.4f, y - .3f)
            }
        }
    }
}

/** Perseids: faint twinkling stars and now and then a shooting star. */
private fun DrawScope.drawMeteors(t: Float, dots: Boolean, ink: Color, alpha: Float) {
    for (k in 0 until 9) {
        val p = Offset(size.width * seasonNoise(k, 1), size.height * (.12f + .7f * seasonNoise(k, 2)))
        val period = 6f + (k % 4) * 2f
        val twinkle = .55f + .45f * sin(t / period * 2f * PI_F + k)
        val color = ink.copy(alpha = alpha * .6f * twinkle)
        if (dots) drawCircle(color, 1.dp.toPx(), p)
        else {
            val arm = 1.8.dp.toPx()
            drawLine(color, p - Offset(arm, 0f), p + Offset(arm, 0f), .7.dp.toPx(), StrokeCap.Round)
            drawLine(color, p - Offset(0f, arm), p + Offset(0f, arm), .7.dp.toPx(), StrokeCap.Round)
        }
    }
    val periods = floatArrayOf(6f, 8f, 10f)
    val dir = Offset(-cos(.5f), sin(.5f))
    for (i in periods.indices) {
        val shifted = t + i * 2.3f
        val cycle = floor(shifted / periods[i]).toInt()
        val p = shifted / periods[i] - cycle
        if (p >= .2f) continue
        val m = p / .2f
        val start = Offset(size.width * (.35f + .6f * seasonNoise(cycle, i)), size.height * (.08f + .3f * seasonNoise(i, cycle + 3)))
        val head = start + dir * (90.dp.toPx() * m)
        val trail = 46.dp.toPx() * (m * 3f).coerceAtMost(1f)
        val fade = (alpha * 1.6f).coerceAtMost(.75f) * sin(m * PI_F)
        if (dots) {
            for (k in 0..8) {
                val a = fade * (1f - k / 9f)
                drawCircle(ink.copy(alpha = a), (1.4f - k * .09f).dp.toPx(), head - dir * (trail * k / 8f))
            }
        } else {
            val tail = head - dir * trail
            drawLine(Brush.linearGradient(listOf(ink.copy(alpha = 0f), ink.copy(alpha = fade)), start = tail, end = head),
                tail, head, 1.dp.toPx(), StrokeCap.Round)
            drawCircle(ink.copy(alpha = fade), 1.2.dp.toPx(), head)
        }
    }
}

/** Halloween: four small bats gliding across, wings flapping slowly. Subtle, no vignette. */
private fun DrawScope.drawBats(t: Float, dots: Boolean, ink: Color, alpha: Float) {
    val periods = floatArrayOf(20f, 24f, 30f, 40f)
    val color = ink.copy(alpha = alpha * .95f)
    for (i in periods.indices) {
        val p = ((t + i * 7f) / periods[i]) % 1f
        val travel = size.width + 40.dp.toPx()
        val x = if (i % 2 == 0) -20.dp.toPx() + travel * p else size.width + 20.dp.toPx() - travel * p
        val y = size.height * (.24f + .15f * i) + sin(p * 2f * PI_F * 3f + i) * 8.dp.toPx()
        val body = Offset(x, y)
        val s = (7f + (i % 2) * 1.5f).dp.toPx()
        val lift = sin(t * 2f * PI_F * 1.5f + i * 1.3f)
        if (dots) {
            // Dot-matrix bat with three wing frames: up, glide, down.
            val frame = when { lift > .45f -> 0; lift < -.45f -> 2; else -> 1 }
            drawDotSprite(NP_BAT[frame], body, (1.3f + (i % 2) * .2f).dp.toPx(), .55.dp.toPx(), color, 0f)
            continue
        }
        for (side in floatArrayOf(-1f, 1f)) {
            fun pt(px: Float, py: Float) = body + Offset(side * px * s, py * s)
            val shoulder = pt(.35f, -.18f - lift * .12f)
            val tip = pt(1f, -.05f - lift * .45f)
            val b1 = pt(.72f, .18f - lift * .2f)
            val b2 = pt(.48f, .08f - lift * .1f)
            val b3 = pt(.22f, .2f)
            run {
                val wing = Path().apply {
                    moveTo(body.x, body.y - .1f * s)
                    lineTo(shoulder.x, shoulder.y); lineTo(tip.x, tip.y); lineTo(b1.x, b1.y)
                    lineTo(b2.x, b2.y); lineTo(b3.x, b3.y); lineTo(body.x, body.y + .15f * s)
                    close()
                }
                drawPath(wing, color)
            }
        }
        run {
            drawOval(color, topLeft = body - Offset(.11f * s, .25f * s), size = Size(.22f * s, .5f * s))
            for (side in floatArrayOf(-1f, 1f)) drawLine(color, body + Offset(side * .06f * s, -.2f * s),
                body + Offset(side * .1f * s, -.36f * s), .8.dp.toPx(), StrokeCap.Round)
        }
    }
}

/** Pixel sprites for the Ndot overlays: '#' = dot, '.' = gap. */
private val NP_PETAL = arrayOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val NP_BLOSSOM = arrayOf("..#.#..", ".##.##.", "###.###", "...#...", "###.###", ".##.##.", "..#.#..")
private val NP_LEAVES = arrayOf(
    arrayOf("....#....", "..#.#.#..", ".#######.", "..#####..", "#########", ".#######.", "...###...", "....#....", "....#...."),
    arrayOf(".....##", "...####", "..##.##", ".##.###", "##.###.", "#.##...", "#......")
)
private val NP_BAT = arrayOf(
    arrayOf("#...............#", "##.....#.#.....##", ".##....###....##.", "..###.#####.###..", "...###########...",
        "....#.#####.#....", ".......###......."),
    arrayOf(".......#.#.......", "#......###......#", "##....#####....##", "###..#######..###", "#################",
        ".###.#######.###.", "..#...#####...#..", ".......###......."),
    arrayOf(".......#.#.......", ".......###.......", "......#####......", "...###########...", ".#####.###.#####.",
        "##.#...###...#.##", "#...............#")
)

/** Draws a pixel sprite as dots around [center], turned by [degrees]; [scaleX] squeezes it for a flip. */
private fun DrawScope.drawDotSprite(rows: Array<String>, center: Offset, pitch: Float, radius: Float, color: Color,
    degrees: Float, scaleX: Float = 1f) {
    val angle = degrees / 57.29578f
    val c = cos(angle)
    val s = sin(angle)
    val midX = (rows[0].length - 1) / 2f
    val midY = (rows.size - 1) / 2f
    rows.forEachIndexed { j, row ->
        row.forEachIndexed { i, ch ->
            if (ch == '#') {
                val lx = (i - midX) * pitch * scaleX
                val ly = (j - midY) * pitch
                drawCircle(color, radius, center + Offset(lx * c - ly * s, lx * s + ly * c))
            }
        }
    }
}

/** Birthday: confetti strips spinning down. */
private fun DrawScope.drawConfetti(t: Float, dots: Boolean, ink: Color, accent: Color, muted: Color, alpha: Float) {
    val strong = (alpha * 1.25f).coerceAtMost(.6f)
    drifting(t, 18, floatArrayOf(6f, 8f, 10f, 12f), 5f) { index, at, fade, wave ->
        val color = when (index % 3) { 0 -> ink; 1 -> accent; else -> muted }.copy(alpha = fade * strong)
        val flip = (.15f + .85f * abs(cos(wave * (30 + (index % 5) * 4) + index)))
        val len = 3.2.dp.toPx() * flip
        rotate(degrees = index * 47f + wave * (8 + index % 3) * 57.3f, pivot = at) {
            if (dots) for (k in -1..1) drawCircle(color, .95.dp.toPx(), at + Offset(0f, k * len))
            else drawRect(color, topLeft = at - Offset(1.1.dp.toPx(), len), size = Size(2.2.dp.toPx(), len * 2f))
        }
    }
}

// ---------- Settings ----------

/** User setting: the birthday for the confetti. */
@Composable
internal fun NpBirthdaySettings(state: NpSeasonState) {
    val palette = NPlannerAppearance.palette
    var editing by remember { mutableStateOf(false) }
    Surface(color = palette.panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = npHapticClick { editing = true }).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(npString(R.string.np_season_birthday_label), color = palette.foreground, fontSize = NpType.BodyLarge, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                val pattern = if (npLocale().language == "de") "d. MMMM yyyy" else "MMMM d, yyyy"
                Text(state.birthday?.format(DateTimeFormatter.ofPattern(pattern, npLocale())) ?: npString(R.string.np_season_birthday_none),
                    color = palette.muted, fontSize = NpType.Caption)
                Text(npString(R.string.np_season_birthday_desc), color = palette.muted, fontSize = NpType.Caption, lineHeight = 16.sp)
            }
            if (state.birthday != null) NpDialogButton(onClick = { state.updateBirthday(null) }, kind = NpButtonKind.Quiet,
                label = npString(R.string.np_season_birthday_remove))
        }
    }
    if (editing) NpBirthdayDialog(state.birthday, onDismiss = { editing = false }) { picked ->
        state.updateBirthday(picked)
        editing = false
    }
}

/** Birthday entry with three wheels (day, month, year), faster than paging through a calendar. */
@Composable
private fun NpBirthdayDialog(initial: LocalDate?, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val palette = NPlannerAppearance.palette
    val thisYear = LocalDate.now().year
    val firstYear = 1900
    val start = initial ?: LocalDate.of(2000, 1, 1)
    val day = rememberLazyListState(initialFirstVisibleItemIndex = start.dayOfMonth - 1)
    val month = rememberLazyListState(initialFirstVisibleItemIndex = start.monthValue - 1)
    val year = rememberLazyListState(initialFirstVisibleItemIndex = (start.year - firstYear).coerceIn(0, thisYear - firstYear))
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = palette.panel, shape = NpRadius.Large) {
            Column(Modifier.padding(22.dp)) {
                NpDialogTitle(npString(R.string.np_season_birthday_label))
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SetNumberWheel(npString(R.string.np_season_day), day, 31, Modifier.weight(1f)) { (it + 1).toString() }
                    SetNumberWheel(npString(R.string.np_season_month), month, 12, Modifier.weight(1.2f)) {
                        java.time.Month.of(it + 1).getDisplayName(java.time.format.TextStyle.SHORT, npLocale()).trimEnd('.')
                    }
                    SetNumberWheel(npString(R.string.np_season_year), year, thisYear - firstYear + 1, Modifier.weight(1.4f)) { (firstYear + it).toString() }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NpDialogButton(onClick = onDismiss, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca))
                    NpDialogButton(onClick = {
                        val ym = YearMonth.of(firstYear + centeredWheelIndex(year), centeredWheelIndex(month) + 1)
                        // 31 in a shorter month becomes its last day.
                        onPick(ym.atDay((centeredWheelIndex(day) + 1).coerceAtMost(ym.lengthOfMonth())))
                    }, kind = NpButtonKind.Primary, label = npString(R.string.np_594308426372))
                }
            }
        }
    }
}

/** Developer section "Effekte": folds open; every effect gets Auto / On / Off, and several can run at once. */
@Composable
internal fun NpEffectsDevSettings(state: NpSeasonState, snowMode: WinterSnowMode, onSnowModeChange: (WinterSnowMode) -> Unit) {
    val palette = NPlannerAppearance.palette
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "effects_chevron")
    Surface(color = palette.panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = npHapticClick { open = !open }).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(npString(R.string.np_season_effects_title), color = palette.foreground, fontSize = NpType.BodyLarge, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(npString(R.string.np_season_effects_desc), color = palette.muted, fontSize = NpType.Caption, lineHeight = 16.sp)
                }
                val ink = palette.foreground
                Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ = turn }) {
                    val w = size.width
                    drawLine(ink, Offset(w * .25f, w * .4f), Offset(w * .5f, w * .65f), 1.6.dp.toPx(), StrokeCap.Round)
                    drawLine(ink, Offset(w * .5f, w * .65f), Offset(w * .75f, w * .4f), 1.6.dp.toPx(), StrokeCap.Round)
                }
            }
            AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val labels = listOf(npString(R.string.np_season_auto), npString(R.string.np_99690d58d4ab), npString(R.string.np_6997e3eb2872))
                    EffectModeRow(npString(R.string.np_0d3ca969fdf9), labels, snowMode.ordinal) { onSnowModeChange(WinterSnowMode.values()[it]) }
                    NpSeason.values().forEach { season ->
                        EffectModeRow(npString(season.devLabel), labels, state.mode(season).ordinal) { state.setMode(season, NpEffectMode.values()[it]) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectModeRow(label: String, choices: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = NPlannerAppearance.palette.foreground, fontSize = NpType.Body)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEachIndexed { index, choice ->
                ChoiceChip(choice, selected == index, Modifier.weight(1f)) { onSelect(index) }
            }
        }
    }
}

package at.lukaechen.nplanner

import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.animation.core.LinearEasing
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
internal enum class NpSeason(val gauge: Boolean, @StringRes val label: Int, val styleKey: String = "") {
    BIRTHDAY(false, R.string.np_season_birthday),
    NEW_YEAR(false, R.string.np_season_new_year),
    HALLOWEEN(false, R.string.np_season_halloween),
    METEORS(false, R.string.np_season_meteors),
    SPRING(false, R.string.np_season_spring),
    AUTUMN(false, R.string.np_season_autumn),
    EASTER(true, R.string.np_season_easter, "easter"),
    SUMMER(true, R.string.np_season_summer, "summer");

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

/** Settings and developer switches for the seasonal moments, stored in the app's preferences (so they are backed up). */
internal class NpSeasonState(private val prefs: SharedPreferences) {
    var enabled by mutableStateOf(prefs.getBoolean(KEY_ENABLED, true))
        private set
    var birthday by mutableStateOf(prefs.getString(KEY_BIRTHDAY, null)?.let { runCatching { MonthDay.parse(it) }.getOrNull() })
        private set
    /** Developer switches: a forced season behaves as if today were in it. */
    var forced by mutableStateOf(prefs.getStringSet(KEY_FORCED, null).orEmpty()
        .mapNotNull { name -> NpSeason.values().firstOrNull { it.name == name } }.toSet())
        private set
    /** "SUMMER-2027" = the user picked another display during that season; a new season offers the gauge again. */
    private var gaugeDeclined by mutableStateOf(prefs.getString(KEY_GAUGE_DECLINED, "") ?: "")

    fun isActive(season: NpSeason, date: LocalDate): Boolean =
        season in forced || (enabled && season.matches(date, birthday))

    fun overlay(date: LocalDate): NpSeason? = NpSeason.values().firstOrNull { !it.gauge && isActive(it, date) }

    /** Seasonal gauge that can be picked today, if any. */
    fun availableGauge(date: LocalDate): NpSeason? = NpSeason.values().firstOrNull { it.gauge && isActive(it, date) }

    /** Seasonal gauge shown today: on by default when its season starts, until another display is picked. */
    fun gauge(date: LocalDate): NpSeason? = availableGauge(date)?.takeIf { gaugeDeclined != declineKey(it, date) }

    fun useGauge(date: LocalDate, use: Boolean) {
        val season = availableGauge(date) ?: return
        gaugeDeclined = if (use) "" else declineKey(season, date)
        prefs.edit().putString(KEY_GAUGE_DECLINED, gaugeDeclined).apply()
    }

    fun updateEnabled(value: Boolean) {
        enabled = value
        prefs.edit().putBoolean(KEY_ENABLED, value).apply()
    }

    fun updateBirthday(value: MonthDay?) {
        birthday = value
        val edit = prefs.edit()
        if (value == null) edit.remove(KEY_BIRTHDAY) else edit.putString(KEY_BIRTHDAY, value.toString())
        edit.apply()
    }

    fun setForced(season: NpSeason, on: Boolean) {
        forced = if (on) forced + season else forced - season
        prefs.edit().putStringSet(KEY_FORCED, forced.map { it.name }.toSet()).apply()
    }

    private fun declineKey(season: NpSeason, date: LocalDate) = "${season.name}-${date.year}"

    private companion object {
        const val KEY_ENABLED = "seasonal_effects"
        const val KEY_BIRTHDAY = "birthday_month_day"
        const val KEY_FORCED = "season_dev_force"
        const val KEY_GAUGE_DECLINED = "season_gauge_declined"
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
        rotate(degrees = (wave * (3 + index % 3) + index) * 57.3f, pivot = at) {
            if (dots) {
                val r = .85.dp.toPx()
                drawCircle(color, r * 1.15f, at + Offset(0f, -len))
                drawCircle(color, r, at + Offset(-width, 0f))
                drawCircle(color, r, at + Offset(width, 0f))
                drawCircle(color, r * .9f, at + Offset(0f, len * .85f))
            } else drawOval(color, topLeft = at - Offset(width, len), size = Size(width * 2f, len * 2f))
        }
    }
}

/** Autumn: a few leaves drifting wide, outline and midrib only. */
private fun DrawScope.drawLeaves(t: Float, dots: Boolean, ink: Color, accent: Color, alpha: Float) {
    drifting(t, 9, floatArrayOf(15f, 20f, 24f, 30f), 15f) { index, at, fade, wave ->
        val color = (if (index % 3 == 2) accent else ink).copy(alpha = fade * alpha)
        val len = (6f + (index % 3) * 1.2f).dp.toPx()
        val tumble = sin(wave * (5 + index % 3) + index) * 60f + index * 40f
        rotate(degrees = tumble, pivot = at) {
            val base = at - Offset(len, 0f)
            val tip = at + Offset(len, 0f)
            val upper = at + Offset(0f, -len * .75f)
            val lower = at + Offset(0f, len * .75f)
            fun curve(c: Offset, s: Float) = base * ((1f - s) * (1f - s)) + c * (2f * (1f - s) * s) + tip * (s * s)
            if (dots) {
                val r = .9.dp.toPx()
                drawCircle(color, r * 1.1f, base)
                drawCircle(color, r * 1.1f, tip)
                for (s in floatArrayOf(.25f, .5f, .75f)) {
                    drawCircle(color, r, curve(upper, s))
                    drawCircle(color, r, curve(lower, s))
                    drawCircle(color.copy(alpha = color.alpha * .55f), r * .75f, base + (tip - base) * s)
                }
            } else {
                val leaf = Path().apply {
                    moveTo(base.x, base.y)
                    quadraticTo(upper.x, upper.y, tip.x, tip.y)
                    quadraticTo(lower.x, lower.y, base.x, base.y)
                    close()
                }
                drawPath(leaf, color, style = Stroke(.9.dp.toPx(), join = StrokeJoin.Round))
                drawLine(color, base - Offset(len * .35f, 0f), tip, .8.dp.toPx(), StrokeCap.Round)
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
        for (side in floatArrayOf(-1f, 1f)) {
            fun pt(px: Float, py: Float) = body + Offset(side * px * s, py * s)
            val shoulder = pt(.35f, -.18f - lift * .12f)
            val tip = pt(1f, -.05f - lift * .45f)
            val b1 = pt(.72f, .18f - lift * .2f)
            val b2 = pt(.48f, .08f - lift * .1f)
            val b3 = pt(.22f, .2f)
            if (dots) {
                val r = .9.dp.toPx()
                listOf(shoulder, tip, b1, b3, (shoulder + tip) / 2f, (tip + b1) / 2f).forEach { drawCircle(color, r, it) }
            } else {
                val wing = Path().apply {
                    moveTo(body.x, body.y - .1f * s)
                    lineTo(shoulder.x, shoulder.y); lineTo(tip.x, tip.y); lineTo(b1.x, b1.y)
                    lineTo(b2.x, b2.y); lineTo(b3.x, b3.y); lineTo(body.x, body.y + .15f * s)
                    close()
                }
                drawPath(wing, color)
            }
        }
        if (dots) {
            drawCircle(color, 1.1.dp.toPx(), body - Offset(0f, .12f * s))
            drawCircle(color, 1.dp.toPx(), body + Offset(0f, .14f * s))
        } else {
            drawOval(color, topLeft = body - Offset(.11f * s, .25f * s), size = Size(.22f * s, .5f * s))
            for (side in floatArrayOf(-1f, 1f)) drawLine(color, body + Offset(side * .06f * s, -.2f * s),
                body + Offset(side * .1f * s, -.36f * s), .8.dp.toPx(), StrokeCap.Round)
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

// ---------- Seasonal gauges ----------

/** Egg outline, a little narrower at the top. */
private fun eggPath(c: Offset, rx: Float, ry: Float) = Path().apply {
    moveTo(c.x, c.y - ry)
    cubicTo(c.x + rx * .75f, c.y - ry, c.x + rx, c.y - ry * .1f, c.x + rx, c.y + ry * .2f)
    cubicTo(c.x + rx, c.y + ry * .75f, c.x + rx * .55f, c.y + ry, c.x, c.y + ry)
    cubicTo(c.x - rx * .55f, c.y + ry, c.x - rx, c.y + ry * .75f, c.x - rx, c.y + ry * .2f)
    cubicTo(c.x - rx, c.y - ry * .1f, c.x - rx * .75f, c.y - ry, c.x, c.y - ry)
    close()
}

/** Point on the egg contour; [a] = 0 at the top, clockwise. */
private fun eggPoint(c: Offset, rx: Float, ry: Float, a: Float): Offset {
    val narrow = if (cos(a) > 0f) .82f + .18f * (1f - cos(a)) else 1f
    return c + Offset(sin(a) * rx * narrow, -cos(a) * ry)
}

/** Sparkles rising after the last goal, shared by both gauges. */
private fun DrawScope.celebrationSparks(from: Offset, c: Float, ink: Color, accent: Color) {
    val rise = ((c - .3f) / .7f).coerceIn(0f, 1f)
    if (rise <= 0f || rise >= 1f) return
    repeat(10) { k ->
        val dx = (k - 4.5f) * 6.dp.toPx() + sin(rise * 6f + k) * 4.dp.toPx()
        drawCircle((if (k % 3 == 0) accent else ink).copy(alpha = 1f - rise), 1.3.dp.toPx(),
            from + Offset(dx * rise, -(8f + 30f * rise + (k % 3) * 6f).dp.toPx() * rise))
    }
}

/** Easter: every goal drops an egg into the basket; the last goal ties a red bow on the handle. */
@Composable
internal fun ProgressEasterBasket(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean) {
    val (fill, celebration) = rememberGoalProgress(done, total)
    val glow = rememberStepGlow(done)
    val dotStyle = LocalDotHeadings.current
    val complete = total > 0 && done >= total
    val palette = NPlannerAppearance.palette
    val ink = palette.foreground
    val accent = palette.accent
    val bg = palette.background
    val track = npNeutral(0xFF3A3A3A)
    Column(Modifier.fillMaxWidth()) {
        GoalProgressHeader(done, total, ndot, animateCount)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val n = total.coerceIn(1, 12)
            val lit = if (total == 0) n.toFloat() else fill.value / total.coerceAtLeast(1) * n
            val cx = size.width / 2f
            val bottom = size.height - 6.dp.toPx()
            val rimY = size.height - 58.dp.toPx()
            val topHalf = 62.dp.toPx()
            val bottomHalf = 46.dp.toPx()
            val c = celebration.value
            val wiggle = if (c < 1f) sin(c * PI_F * 6f) * (1f - c) * 4f else 0f
            rotate(wiggle, Offset(cx, bottom)) {
                // Handle: half ellipse from rim to rim, behind the eggs.
                val handleTop = 6.dp.toPx()
                val hx = topHalf - 8.dp.toPx()
                val hy = rimY - handleTop
                if (dotStyle) {
                    val steps = 26
                    for (k in 0..steps) {
                        val a = PI_F + PI_F * k / steps
                        drawCircle(ink, 1.2.dp.toPx(), Offset(cx + cos(a) * hx, rimY + sin(a) * hy))
                    }
                } else drawArc(ink, 180f, 180f, false, Offset(cx - hx, rimY - hy), Size(hx * 2f, hy * 2f),
                    style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))

                // Egg slots: a mound of 5 + 4 + 3, filled centre-out from the bottom row.
                val gap = 22.dp.toPx()
                val slots = listOf(0f, -1f, 1f, -2f, 2f).map { Offset(cx + it * gap, rimY - 2.dp.toPx()) } +
                    listOf(-.5f, .5f, -1.5f, 1.5f).map { Offset(cx + it * gap, rimY - 16.dp.toPx()) } +
                    listOf(0f, -1f, 1f).map { Offset(cx + it * gap, rimY - 29.dp.toPx()) }
                val rx = 8.dp.toPx()
                val ry = 10.5.dp.toPx()
                val g = glow.value
                val newest = (lit.toInt() - 1).coerceAtLeast(0)
                for (i in 0 until n) {
                    val home = slots[i]
                    val v = (lit - i).coerceIn(0f, 1f)
                    if (v <= 0f) {
                        // Empty place: faint outline of the egg still to come.
                        if (dotStyle) for (k in 0 until 10) drawCircle(track, .8.dp.toPx(), eggPoint(home, rx, ry, k * 2f * PI_F / 10))
                        else drawPath(eggPath(home, rx, ry), track.copy(alpha = .6f), style = Stroke(.8.dp.toPx()))
                        continue
                    }
                    val drop = (1f - easeOutBack(v)) * 24.dp.toPx()
                    val pop = if (i == newest && g < 1f) 1f + .25f * sin(g * PI_F) else 1f
                    val center = home - Offset(0f, drop)
                    val color = (if (i % 3 == 2) accent else ink).copy(alpha = v.coerceIn(0f, 1f))
                    rotate(((i % 3) - 1) * 10f, center) {
                        val ex = rx * pop
                        val ey = ry * pop
                        if (dotStyle) {
                            for (k in 0 until 12) drawCircle(color, 1.1.dp.toPx(), eggPoint(center, ex, ey, k * 2f * PI_F / 12))
                            // Decoration: a row (or a diagonal) of dots across the middle.
                            for (k in -1..1) drawCircle(color.copy(alpha = color.alpha * .6f), .9.dp.toPx(),
                                center + Offset(k * ex * .45f, if (i % 2 == 0) 0f else k * ey * .2f))
                        } else {
                            val egg = eggPath(center, ex, ey)
                            drawPath(egg, color)
                            clipPath(egg) {
                                val deco = bg.copy(alpha = .85f)
                                val sw = 1.2.dp.toPx()
                                when (i % 3) {
                                    0 -> {
                                        drawLine(deco, center + Offset(-ex, -ey * .1f), center + Offset(ex, -ey * .1f), sw)
                                        drawLine(deco, center + Offset(-ex, ey * .22f), center + Offset(ex, ey * .22f), sw)
                                    }
                                    1 -> {
                                        val zig = Path().apply {
                                            moveTo(center.x - ex, center.y)
                                            for (k in 1..6) lineTo(center.x - ex + k * ex / 3f, center.y + (if (k % 2 == 1) -1f else 1f) * ey * .14f)
                                        }
                                        drawPath(zig, deco, style = Stroke(sw, join = StrokeJoin.Round))
                                    }
                                    else -> for (k in -1..1) drawCircle(deco, 1.3.dp.toPx(), center + Offset(k * ex * .45f, ey * .05f))
                                }
                            }
                        }
                    }
                }

                // Basket front covers the lower half of the bottom row.
                val front = Path().apply {
                    moveTo(cx - topHalf, rimY); lineTo(cx + topHalf, rimY)
                    lineTo(cx + bottomHalf, bottom); lineTo(cx - bottomHalf, bottom); close()
                }
                drawPath(front, bg)
                fun halfAt(y: Float) = topHalf + (bottomHalf - topHalf) * ((y - rimY) / (bottom - rimY))
                if (dotStyle) {
                    // Weave as a staggered dot grid, every other dot dimmer.
                    var row = 0
                    var y = rimY
                    while (y <= bottom + .5f) {
                        val half = halfAt(y)
                        val step = 6.dp.toPx()
                        var x = -half + (if (row % 2 == 0) 0f else step / 2f)
                        var col = 0
                        while (x <= half + .5f) {
                            val strongDot = row == 0 || (row + col) % 2 == 0
                            drawCircle(ink.copy(alpha = if (strongDot) 1f else .45f), (if (row == 0) 1.3f else 1f).dp.toPx(), Offset(cx + x, y))
                            x += step; col++
                        }
                        y += 5.dp.toPx(); row++
                    }
                } else {
                    drawPath(front, ink, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
                    drawLine(ink, Offset(cx - topHalf - 2.dp.toPx(), rimY), Offset(cx + topHalf + 2.dp.toPx(), rimY), 2.4.dp.toPx(), StrokeCap.Round)
                    val weave = ink.copy(alpha = .5f)
                    for (k in 1..2) {
                        val y = rimY + (bottom - rimY) * k / 3f
                        drawLine(weave, Offset(cx - halfAt(y), y), Offset(cx + halfAt(y), y), 1.dp.toPx())
                    }
                    for (k in 1..6) {
                        val f = k / 7f
                        drawLine(weave, Offset(cx - topHalf + 2f * topHalf * f, rimY), Offset(cx - bottomHalf + 2f * bottomHalf * f, bottom), 1.dp.toPx())
                    }
                }

                // Bow on the handle once every goal is done.
                if (complete) {
                    val bloom = if (c < 1f) easeOutBack((c / .45f).coerceIn(0f, 1f)).coerceAtLeast(0f) else 1f
                    val knot = Offset(cx, handleTop)
                    val loop = 6.dp.toPx() * bloom
                    for (side in floatArrayOf(-1f, 1f)) {
                        val loopCenter = knot + Offset(side * loop * .95f, 0f)
                        rotate(side * 20f, loopCenter) {
                            if (dotStyle) for (k in 0 until 8) {
                                val a = k * 2f * PI_F / 8
                                drawCircle(accent, 1.1.dp.toPx(), loopCenter + Offset(cos(a) * loop, sin(a) * loop * .6f))
                            } else drawOval(accent, topLeft = loopCenter - Offset(loop, loop * .6f), size = Size(loop * 2f, loop * 1.2f),
                                style = Stroke(1.6.dp.toPx()))
                        }
                        val tail = knot + Offset(side * loop * .7f, loop * 1.5f)
                        if (dotStyle) { drawCircle(accent, 1.dp.toPx(), (knot + tail) / 2f); drawCircle(accent, 1.dp.toPx(), tail) }
                        else drawLine(accent, knot, tail, 1.6.dp.toPx(), StrokeCap.Round)
                    }
                    drawCircle(accent, 2.2.dp.toPx() * bloom, knot)
                    if (c < 1f) celebrationSparks(Offset(cx, rimY - 30.dp.toPx()), c, ink, accent)
                }
            }
        }
    }
}

/** Summer: every goal adds a scoop to the sundae; the last goal drops a cherry on top. */
@Composable
internal fun ProgressSundae(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean) {
    val (fill, celebration) = rememberGoalProgress(done, total)
    val glow = rememberStepGlow(done)
    val dotStyle = LocalDotHeadings.current
    val complete = total > 0 && done >= total
    val palette = NPlannerAppearance.palette
    val ink = palette.foreground
    val muted = palette.muted
    val accent = palette.accent
    val bg = palette.background
    val track = npNeutral(0xFF3A3A3A)
    Column(Modifier.fillMaxWidth()) {
        GoalProgressHeader(done, total, ndot, animateCount)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val n = total.coerceIn(1, 6)
            val lit = if (total == 0) n.toFloat() else fill.value / total.coerceAtLeast(1) * n
            val cx = size.width / 2f
            val footY = size.height - 4.dp.toPx()
            val stemTop = size.height - 22.dp.toPx()
            val rimY = size.height - 52.dp.toPx()
            val rimHalf = 46.dp.toPx()
            val r = 13.dp.toPx()
            // Scoop pyramid 3 + 2 + 1, bottom row centre-out.
            val slots = listOf(Offset(cx, rimY - 2.dp.toPx()), Offset(cx - 24.dp.toPx(), rimY - 2.dp.toPx()), Offset(cx + 24.dp.toPx(), rimY - 2.dp.toPx()),
                Offset(cx - 12.dp.toPx(), rimY - 21.dp.toPx()), Offset(cx + 12.dp.toPx(), rimY - 21.dp.toPx()),
                Offset(cx, rimY - 40.dp.toPx()))
            val g = glow.value
            val newest = (lit.toInt() - 1).coerceAtLeast(0)

            fun scoop(i: Int) {
                val home = slots[i]
                val v = (lit - i).coerceIn(0f, 1f)
                if (v <= 0f) {
                    if (dotStyle) for (k in 0 until 12) {
                        val a = k * 2f * PI_F / 12
                        drawCircle(track, .8.dp.toPx(), home + Offset(cos(a), sin(a)) * r)
                    } else drawCircle(track.copy(alpha = .6f), r, home, style = Stroke(.8.dp.toPx()))
                    return
                }
                val drop = (1f - easeOutBack(v)) * 28.dp.toPx()
                val pop = if (i == newest && g < 1f) 1f + .2f * sin(g * PI_F) else 1f
                val center = home - Offset(0f, drop)
                val rr = r * pop
                // Two flavours: light and grey.
                val color = (if (i % 2 == 0) ink else muted).copy(alpha = v)
                if (dotStyle) {
                    for (k in 0 until 14) {
                        val a = k * 2f * PI_F / 14
                        drawCircle(color, 1.2.dp.toPx(), center + Offset(cos(a), sin(a)) * (rr * .9f))
                    }
                    for (k in 0 until 7) {
                        val a = k * 2f * PI_F / 7 + .3f
                        drawCircle(color.copy(alpha = color.alpha * .6f), 1.dp.toPx(), center + Offset(cos(a), sin(a)) * (rr * .5f))
                    }
                    drawCircle(color.copy(alpha = color.alpha * .6f), 1.dp.toPx(), center)
                } else {
                    // A thin background ring keeps neighbouring scoops apart.
                    drawCircle(bg, rr + 1.4.dp.toPx(), center)
                    drawCircle(color, rr, center)
                    for (k in -2..2) drawCircle(color, rr * .26f, center + Offset(k * rr * .36f, rr * .8f))
                }
            }

            for (i in 0 until minOf(n, 3)) scoop(i)

            // Glass: bowl filled with the background so the bottom scoops sit inside it, then stem and foot.
            val bowl = Path().apply {
                moveTo(cx - rimHalf, rimY)
                cubicTo(cx - rimHalf + 2.dp.toPx(), rimY + 24.dp.toPx(), cx - 18.dp.toPx(), stemTop, cx, stemTop)
                cubicTo(cx + 18.dp.toPx(), stemTop, cx + rimHalf - 2.dp.toPx(), rimY + 24.dp.toPx(), cx + rimHalf, rimY)
                close()
            }
            drawPath(bowl, bg)
            if (dotStyle) {
                fun bowlPoint(s: Float, side: Float): Offset {
                    // Cubic Bezier of one bowl half, s = 0 at the rim.
                    val p0 = Offset(cx + side * rimHalf, rimY)
                    val p1 = Offset(cx + side * (rimHalf - 2.dp.toPx()), rimY + 24.dp.toPx())
                    val p2 = Offset(cx + side * 18.dp.toPx(), stemTop)
                    val p3 = Offset(cx, stemTop)
                    val u = 1f - s
                    return p0 * (u * u * u) + p1 * (3f * u * u * s) + p2 * (3f * u * s * s) + p3 * (s * s * s)
                }
                for (side in floatArrayOf(-1f, 1f)) for (k in 0..10) drawCircle(ink, 1.1.dp.toPx(), bowlPoint(k / 10f, side))
                var x = -rimHalf
                while (x <= rimHalf + .5f) { drawCircle(ink, 1.2.dp.toPx(), Offset(cx + x, rimY)); x += 5.dp.toPx() }
                var y = stemTop
                while (y <= footY) { drawCircle(ink, 1.1.dp.toPx(), Offset(cx, y)); y += 4.dp.toPx() }
                for (k in -4..4) drawCircle(ink, 1.1.dp.toPx(), Offset(cx + k * 4.dp.toPx(), footY))
            } else {
                drawPath(bowl, ink, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
                drawLine(ink, Offset(cx, stemTop), Offset(cx, footY), 1.6.dp.toPx(), StrokeCap.Round)
                drawLine(ink, Offset(cx - 16.dp.toPx(), footY), Offset(cx + 16.dp.toPx(), footY), 1.8.dp.toPx(), StrokeCap.Round)
                // Glass highlight.
                drawArc(ink.copy(alpha = .35f), 110f, 50f, false, Offset(cx - rimHalf + 8.dp.toPx(), rimY - 10.dp.toPx()),
                    Size(30.dp.toPx(), 30.dp.toPx()), style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
            }

            for (i in 3 until n) scoop(i)

            // Cherry on the highest scoop once every goal is done.
            if (complete) {
                val c = celebration.value
                val top = slots.take(n).minWithOrNull(compareBy<Offset> { it.y }.thenBy { abs(it.x - cx) }) ?: slots[0]
                val land = if (c < 1f) easeOutBack((c / .45f).coerceIn(0f, 1f)) else 1f
                val cherry = top - Offset(0f, r + 4.dp.toPx() + (1f - land) * 40.dp.toPx())
                val cr = 5.dp.toPx()
                val stemEnd = cherry + Offset(5.dp.toPx(), -9.dp.toPx())
                if (dotStyle) {
                    for (k in 0 until 8) {
                        val a = k * 2f * PI_F / 8
                        drawCircle(accent, 1.1.dp.toPx(), cherry + Offset(cos(a), sin(a)) * cr)
                    }
                    drawCircle(accent, 1.4.dp.toPx(), cherry)
                    for (k in 1..3) drawCircle(ink, .9.dp.toPx(), cherry + (stemEnd - cherry) * (k / 3f) + Offset(0f, -cr * .3f))
                } else {
                    val stem = Path().apply {
                        moveTo(cherry.x, cherry.y - cr * .8f)
                        quadraticTo(cherry.x + 1.dp.toPx(), stemEnd.y + 2.dp.toPx(), stemEnd.x, stemEnd.y)
                    }
                    drawPath(stem, ink, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(accent, cr, cherry)
                    drawCircle(bg.copy(alpha = .5f), 1.2.dp.toPx(), cherry + Offset(-cr * .35f, -cr * .35f))
                }
                if (c < 1f) celebrationSparks(cherry, c, ink, accent)
            }
        }
    }
}

/** Small tile previews for the progress style picker. */
@Composable
internal fun MiniEasterBasket(filled: Color, track: Color) {
    Canvas(Modifier.width(36.dp).height(28.dp)) {
        val cx = size.width / 2f
        val rimY = size.height * .58f
        for (k in -1..1) drawOval(if (k == 1) track else filled, topLeft = Offset(cx + k * 8.dp.toPx() - 3.5.dp.toPx(), rimY - 7.dp.toPx()),
            size = Size(7.dp.toPx(), 9.dp.toPx()))
        val front = Path().apply {
            moveTo(cx - 15.dp.toPx(), rimY); lineTo(cx + 15.dp.toPx(), rimY)
            lineTo(cx + 11.dp.toPx(), size.height - 1.dp.toPx()); lineTo(cx - 11.dp.toPx(), size.height - 1.dp.toPx()); close()
        }
        drawPath(front, filled, style = Stroke(1.4.dp.toPx(), join = StrokeJoin.Round))
        drawArc(filled, 180f, 180f, false, Offset(cx - 11.dp.toPx(), 1.dp.toPx()), Size(22.dp.toPx(), (rimY - 1.dp.toPx()) * 2f),
            style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
internal fun MiniSundae(filled: Color, track: Color) {
    Canvas(Modifier.width(30.dp).height(28.dp)) {
        val cx = size.width / 2f
        val rimY = size.height * .52f
        drawCircle(filled, 5.dp.toPx(), Offset(cx - 5.dp.toPx(), rimY - 2.dp.toPx()))
        drawCircle(filled, 5.dp.toPx(), Offset(cx + 5.dp.toPx(), rimY - 2.dp.toPx()))
        drawCircle(track, 5.dp.toPx(), Offset(cx, rimY - 9.dp.toPx()))
        val bowl = Path().apply {
            moveTo(cx - 12.dp.toPx(), rimY)
            quadraticTo(cx, rimY + 18.dp.toPx(), cx + 12.dp.toPx(), rimY)
            close()
        }
        drawPath(bowl, filled, style = Stroke(1.4.dp.toPx(), join = StrokeJoin.Round))
        drawLine(filled, Offset(cx, rimY + 9.dp.toPx()), Offset(cx, size.height - 1.dp.toPx()), 1.4.dp.toPx())
        drawLine(filled, Offset(cx - 6.dp.toPx(), size.height - 1.dp.toPx()), Offset(cx + 6.dp.toPx(), size.height - 1.dp.toPx()), 1.4.dp.toPx(), StrokeCap.Round)
    }
}

// ---------- Settings ----------

/** User setting: seasonal effects on/off and the birthday for the confetti. */
@Composable
internal fun NpSeasonSettings(state: NpSeasonState, ndot: FontFamily) {
    val palette = NPlannerAppearance.palette
    var pickBirthday by remember { mutableStateOf(false) }
    Surface(color = palette.panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Column(Modifier.padding(16.dp)) {
            val title = npString(R.string.np_season_title)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(title, color = palette.foreground, fontSize = NpType.BodyLarge, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(npString(R.string.np_season_desc), color = palette.muted, fontSize = NpType.Caption, lineHeight = 16.sp)
                }
                Switch(checked = state.enabled, onCheckedChange = { state.updateEnabled(it) },
                    modifier = Modifier.semantics { contentDescription = title })
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).clickable(onClick = npHapticClick { pickBirthday = true }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(npString(R.string.np_season_birthday_label), color = palette.foreground, fontSize = NpType.Body)
                    Text(state.birthday?.format(DateTimeFormatter.ofPattern(if (npLocale().language == "de") "d. MMMM" else "MMMM d", npLocale()))
                        ?: npString(R.string.np_season_birthday_none), color = palette.muted, fontSize = NpType.Caption)
                }
                if (state.birthday != null) NpDialogButton(onClick = { state.updateBirthday(null) }, kind = NpButtonKind.Quiet,
                    label = npString(R.string.np_season_birthday_remove))
            }
        }
    }
    if (pickBirthday) {
        // Only month and day count; the picker starts in the current year.
        val today = LocalDate.now()
        val start = state.birthday?.atYear(today.year) ?: today
        NpDatePickerDialog(start, LocalDate.of(today.year, 1, 1), ndot, onDismiss = { pickBirthday = false }) { picked ->
            state.updateBirthday(MonthDay.from(picked))
            pickBirthday = false
        }
    }
}

/** Developer switches: force each season to test its effect or progress display. */
@Composable
internal fun NpSeasonDevSettings(state: NpSeasonState) {
    val palette = NPlannerAppearance.palette
    Surface(color = palette.panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(npString(R.string.np_season_dev_title), color = palette.foreground, fontSize = NpType.BodyLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(npString(R.string.np_season_dev_desc), color = palette.muted, fontSize = NpType.Caption, lineHeight = 16.sp)
            Spacer(Modifier.height(6.dp))
            NpSeason.values().forEach { season ->
                val label = npString(season.label)
                Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = palette.foreground, fontSize = NpType.Body, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    Switch(checked = season in state.forced, onCheckedChange = { state.setForced(season, it) },
                        modifier = Modifier.semantics { contentDescription = label })
                }
            }
        }
    }
}

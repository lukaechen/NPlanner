package at.lukaechen.nplanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.provider.Settings
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Widgets are always dark, like NothingOS widgets: card #1B1B1B as measured on the home screen, ink and red from the app. */
internal object NpWidgetColors {
    val bg = Color(0xFF1B1B1B)
    val ink = Color(0xFFE8E7E2)
    val muted = Color(0xFF929292)
    val dim = Color(0xFF7A7A7A)
    val accent = Color(0xFFF2554B)
    // A step lighter than in the app, so unlit parts stay visible on the grey card.
    fun track(style: String) = Color(when (style) { "bars" -> 0xFF363636; "orbit" -> 0xFF3E3E3E; else -> 0xFF464646 })
    fun level(level: Int) = Color(when (level) { 4 -> 0xFFE8E7E2; 3 -> 0xFF8A8A8A; 2 -> 0xFF666666; 1 -> 0xFF484848; else -> 0xFF333333 })
}

/** One entry of a task widget: a goal of today with its done state. */
internal data class NpWidgetGoal(val rule: Rule, val count: Int, val target: Int, val done: Boolean, val time: Int?) {
    val optional: Boolean get() = rule.optional
    /** Small label on the right: time, or progress for repeated and weekly goals. */
    val chip: String? get() = when (rule.kind) {
        RuleKind.FIXED -> fmt(rule.timeMin)
        RuleKind.INTERVAL, RuleKind.WEEKLY -> "$count/$target"
        else -> null
    }
}

internal class NpWidgetWorkout(val id: String, val name: String, val kind: WorkoutKind, val exercises: Int, val lastDone: Long)

/** Everything the widgets show, read from the same store as the app. Cheap: the store keeps all rows in memory. */
internal class NpWidgetData(private val context: Context) {
    init { NPlannerAppearance.ensureInitialized(context) }
    val prefs = NPlannerStore.get(context)
    val date: LocalDate = LocalDate.now()
    val nowMin = minuteOfDay()
    val rules: List<Rule> = prefs.getString("rules", null)?.let { runCatching { npParseRules(it) }.getOrNull() }.orEmpty()
    val day = NpDay(prefs, rules, date)
    val testMode = prefs.getBoolean("test_mode_multi_weekly", false)
    val dotHeadings = prefs.getBoolean("use_ndot_headings", false)
    /** Card of the widgets: translucent when Nothing OS uses its Frosted Glass style (widgets cannot blur). */
    val card: Int = if (npFrosted(context)) R.drawable.np_widget_bg_frost else R.drawable.np_widget_bg
    private val classicFont = prefs.getString("classic_heading_font", "ntype") ?: "ntype"
    val progressStyle: String = NpSeasonState(prefs).gauge(date)?.styleKey ?: (prefs.getString("progress_style", "bars") ?: "bars")
    private val offset = prefs.getInt("constellation_offset", 0)
    val historyDots = prefs.getString("history_style", "dots") == "dots"
    val progress: TodayProgress = day.progress()

    /** Required daily goals, then weekly goals still open this week (or ticked today), then optional ones. Paused ones are left out. */
    val goals: List<NpWidgetGoal> by lazy(LazyThreadSafetyMode.NONE) {
        fun daily(r: Rule): NpWidgetGoal {
            val c = day.doneCount(r)
            return NpWidgetGoal(r, c, totalOf(r), c >= totalOf(r), nextTime(r, c))
        }
        fun weekly(r: Rule) = NpWidgetGoal(r, day.doneCount(r), totalOf(r), day.doneTodayForWeekly(r), null)
        val weeklyOpen = day.weeklyRules.filter { !day.isWeeklyPaused(it) && (day.doneTodayForWeekly(it) || day.doneCount(it) < totalOf(it)) }
        day.dailyRules.filterNot { it.optional }.map(::daily) + weeklyOpen.filterNot { it.optional }.map(::weekly) +
            day.dailyRules.filter { it.optional }.map(::daily) + weeklyOpen.filter { it.optional }.map(::weekly)
    }

    /** Same "next" as the status line on Today; without a timed goal, the first open one. */
    val nextGoal: NpWidgetGoal? by lazy(LazyThreadSafetyMode.NONE) {
        val required = day.dailyRules.filterNot { it.optional }
        val timed = nextTimedGoal(required, { day.doneCount(it) }, nowMin)
        timed?.let { (rule, _) -> goals.firstOrNull { it.rule.id == rule.id } } ?: goals.firstOrNull { !it.done }
    }

    /** The goals after [nextGoal], for the larger sizes. */
    fun goalsAfterNext(limit: Int): List<NpWidgetGoal> {
        val next = nextGoal ?: return emptyList()
        return goals.filter { !it.done && it.rule.id != next.rule.id }
            .sortedBy { it.time ?: Int.MAX_VALUE }.take(limit)
    }

    val status: String get() = todayStatus(progress.total - progress.done,
        nextTimedGoal(day.dailyRules.filterNot { it.optional }, { day.doneCount(it) }, nowMin))

    fun constellation(): NpConstellation = npConstellations[constellationFor(date, offset)]

    /**
     * Today's constellation cropped to its own stars, plus its width : height. The app's 2.2:1 box leaves wide
     * margins around most figures, which made them small in a widget.
     */
    val croppedConstellation: Pair<NpConstellation, Float> by lazy(LazyThreadSafetyMode.NONE) {
        val c = constellation()
        val minX = c.stars.minOf { it.x }; val maxX = c.stars.maxOf { it.x }
        val minY = c.stars.minOf { it.y }; val maxY = c.stars.maxOf { it.y }
        val dx = maxX - minX
        val dy = maxY - minY
        if (dx < .01f || dy < .01f) c to 2.2f
        else NpConstellation(c.name, c.stars.map { androidx.compose.ui.geometry.Offset((it.x - minX) / dx, (it.y - minY) / dy) },
            c.brightness, c.lines) to (dx * 2.2f / dy).coerceIn(.6f, 2.2f)
    }
    fun flower(): NpFlower = npFlowers[flowerFor(date, offset)]

    /** Caption above the figure: the constellation or flower of the day, else nothing. */
    fun figureName(): String? = when (progressStyle) {
        "stars" -> npString(constellation().name)
        "plant" -> npString(flower().name)
        else -> null
    }

    /** Heading font of the settings: Ndot 47, NType 82 or Literata Light. Ndot lacks Ä and ß, so those fall back. */
    fun headingTypeface(text: String = ""): Typeface {
        if (dotHeadings && !text.npNeedsClassicFont()) return context.resources.getFont(R.font.ndot_47)
        if (classicFont == "ntype") {
            val id = context.resources.getIdentifier("ntype_82", "font", context.packageName)
            if (id != 0) return context.resources.getFont(id)
        }
        return context.resources.getFont(R.font.literata_light)
    }

    // ---------- Training ----------

    val activeWorkoutId: String? = prefs.getString("active_workout", null)

    /** Workouts in the user's order, with their last finished session. */
    val workouts: List<NpWidgetWorkout> by lazy(LazyThreadSafetyMode.NONE) {
        val exerciseIds = runCatching {
            val a = JSONArray(prefs.getString("exercises_v1", "[]") ?: "[]")
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("id") }.toSet()
        }.getOrDefault(emptySet())
        val last = HashMap<String, Long>()
        (prefs.withPrefix("workout_session:").values + prefs.withPrefix("amrap_session:").values).forEach { value ->
            val o = runCatching { JSONObject(value as String) }.getOrNull() ?: return@forEach
            val id = o.optString("workoutId")
            last[id] = max(last[id] ?: 0L, o.optLong("endedAt"))
        }
        runCatching {
            val a = JSONArray(prefs.getString("workouts_v1", "[]") ?: "[]")
            (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                val ids = o.optJSONArray("exerciseIds") ?: JSONArray()
                NpWidgetWorkout(o.optString("id"), o.optString("name", "Workout").ifBlank { "Workout" },
                    runCatching { WorkoutKind.valueOf(o.optString("kind", "CLASSIC")) }.getOrDefault(WorkoutKind.CLASSIC),
                    (0 until ids.length()).count { ids.optString(it) in exerciseIds }, last[o.optString("id")] ?: 0L)
            }
        }.getOrDefault(emptyList())
    }

    /** The running workout, else the one trained longest ago (never trained first): a simple rotation. */
    val nextWorkout: NpWidgetWorkout? by lazy(LazyThreadSafetyMode.NONE) {
        workouts.firstOrNull { it.id == activeWorkoutId }
            ?: workouts.filter { it.exercises > 0 }.minByOrNull { it.lastDone }
    }

    fun workoutSubtitle(w: NpWidgetWorkout): String {
        val base = (if (w.kind == WorkoutKind.AMRAP) "AMRAP · " else "") + "${w.exercises} ${npString(R.string.np_bd0ffd87acdf)}"
        val state = when {
            w.id == activeWorkoutId -> npString(R.string.np_541a5354f7dd)
            w.lastDone > 0L -> npString(R.string.np_430eac225b64,
                java.text.SimpleDateFormat("d. MMM", npLocale()).format(java.util.Date(w.lastDone)))
            else -> npString(R.string.np_7abd52ad1ccd)
        }
        return "$base · $state"
    }
}

// ---------- Bitmap rendering ----------

// Undocumented Nothing OS setting, same check as in NCalendar: anything but 2 (or no access) means solid.
private fun npFrosted(context: Context): Boolean =
    runCatching { Settings.Secure.getInt(context.contentResolver, "nt_theme_style", 0) == 2 }.getOrDefault(false)

/** Device density, capped so that large widgets stay well below the system's bitmap limit for widgets. */
internal fun npWidgetDensity(context: Context): Float = min(context.resources.displayMetrics.density, 2.25f)

/** Draws [block] into a new bitmap of [wDp] x [hDp]; inside, 1.dp is one dp on screen. */
internal fun npRenderBitmap(context: Context, wDp: Float, hDp: Float, block: DrawScope.() -> Unit): Bitmap {
    val d = npWidgetDensity(context)
    val w = (wDp * d).roundToInt().coerceIn(1, 2400)
    val h = (hDp * d).roundToInt().coerceIn(1, 2400)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = androidx.compose.ui.graphics.Canvas(bitmap.asImageBitmap())
    CanvasDrawScope().draw(Density(d, 1f), LayoutDirection.Ltr, canvas, Size(w.toFloat(), h.toFloat())) { block() }
    return bitmap
}

/** Draws [block] scaled into the box: it sees a canvas [designH] x [minW] dp, like in the app. */
internal fun DrawScope.npFit(left: Float, top: Float, w: Float, h: Float, designH: Float, minW: Float, block: DrawScope.() -> Unit) {
    if (w <= 0f || h <= 0f) return
    val s = min(h / designH, w / minW) // px per design dp
    // Exactly the design width, centred: a wider canvas would stretch figures that fill their width (constellations).
    val drawW = minW * s
    val drawH = designH * s
    val canvas = drawContext.canvas
    canvas.save()
    canvas.translate(left + (w - drawW) / 2f, top + (h - drawH) / 2f)
    CanvasDrawScope().draw(Density(s, 1f), layoutDirection, canvas, Size(drawW, drawH)) { block() }
    canvas.restore()
}

internal fun npPaint(typeface: Typeface, sizePx: Float, color: Color, spacingEm: Float = 0f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    this.typeface = typeface; textSize = sizePx; this.color = color.toArgb(); letterSpacing = spacingEm
}

/** Largest text size that fits [text] into [maxW] x [maxH] px (cap height for digits). */
internal fun npFitTextSize(text: String, typeface: Typeface, maxW: Float, maxH: Float, spacingEm: Float = 0f): Float {
    val p = npPaint(typeface, 100f, Color.White, spacingEm)
    val w = p.measureText(text).coerceAtLeast(1f)
    val capH = -p.fontMetrics.ascent * .78f
    return min(100f * maxW / w, 100f * maxH / capH).coerceAtLeast(1f)
}

/** Draws text with its baseline at [y]; returns the width. */
internal fun DrawScope.npText(text: String, x: Float, y: Float, paint: Paint, align: Paint.Align = Paint.Align.LEFT): Float {
    paint.textAlign = align
    drawContext.canvas.nativeCanvas.drawText(text, x, y, paint)
    return paint.measureText(text)
}

/** Small uppercase label in the system font, like the app's captions. Cut with an ellipsis when too long. */
internal fun DrawScope.npCaption(text: String, x: Float, y: Float, maxW: Float, color: Color = NpWidgetColors.muted,
    align: Paint.Align = Paint.Align.LEFT, sizeDp: Float = 11f, ellipsize: Boolean = true) {
    val p = npPaint(Typeface.DEFAULT, sizeDp * density, color, .12f)
    var t = text.uppercase(npLocale())
    if (p.measureText(t) > maxW) {
        // A cut "ERLEDI…" reads worse than no label.
        if (!ellipsize) return
        while (t.isNotEmpty() && p.measureText("$t…") > maxW) t = t.dropLast(1)
        t = "$t…"
    }
    npText(t, x, y, p, align)
}

/** "3/5" like the app's count: done in white, slash and total dimmed. Fits into the box; returns the used width. */
internal fun DrawScope.npCount(done: Int, total: Int, typeface: Typeface, x: Float, baseline: Float, maxW: Float, maxH: Float,
    align: Paint.Align = Paint.Align.LEFT): Float {
    val a = "$done"
    val b = "/$total"
    val size = npFitTextSize(a + b, typeface, maxW, maxH)
    val pa = npPaint(typeface, size, NpWidgetColors.ink)
    val pb = npPaint(typeface, size, NpWidgetColors.dim)
    val wa = pa.measureText(a)
    val width = wa + pb.measureText(b)
    val start = when (align) { Paint.Align.CENTER -> x - width / 2f; Paint.Align.RIGHT -> x - width; else -> x }
    npText(a, start, baseline, pa)
    npText(b, start + wa, baseline, pb)
    return width
}

/** Today's progress display (bars, ring, constellation, plant or a seasonal one) drawn into a box. */
/** Design height and smallest design width (dp) of today's figure: the drawing's own size without empty margins. */
internal fun npGaugeDesign(data: NpWidgetData): Pair<Float, Float> = when (data.progressStyle) {
    "orbit" -> 156f to 156f
    // 112 dp high with 8 dp padding around the figure.
    "stars" -> 112f to 96f * data.croppedConstellation.second + 16f
    "plant" -> 140f to 84f
    "easter" -> 140f to 136f
    "summer" -> 140f to 100f
    else -> 38f to 60f
}

internal fun DrawScope.npDrawGauge(data: NpWidgetData, left: Float, top: Float, w: Float, h: Float) {
    val style = data.progressStyle
    val done = data.progress.done
    val total = data.progress.total
    val g = NpGaugeIn(done, total, mutableFloatStateOf(done.toFloat()), mutableFloatStateOf(1f), mutableFloatStateOf(1f), npStill,
        data.dotHeadings, NpWidgetColors.ink, NpWidgetColors.accent, NpWidgetColors.muted, NpWidgetColors.track(style), NpWidgetColors.bg)
    val (dh, dw) = npGaugeDesign(data)
    when (style) {
        "orbit" -> npFit(left, top, w, h, dh, dw) {
            drawProgressOrbit(g, mutableFloatStateOf(if (total == 0) 1f else done.toFloat() / total))
        }
        "stars" -> npFit(left, top, w, h, dh, dw) { drawProgressConstellation(g, data.croppedConstellation.first) }
        "plant" -> npFit(left, top, w, h, dh, dw) { drawProgressPlant(g, data.flower()) }
        "easter" -> npFit(left, top, w, h, dh, dw) { drawProgressEasterBasket(g) }
        "summer" -> npFit(left, top, w, h, dh, dw) { drawProgressSundae(g) }
        else -> {
            // Bars stretch to the box width at normal size, like in the app.
            val bh = min(h, 38f * density)
            val canvas = drawContext.canvas
            canvas.save()
            canvas.translate(left, top + (h - bh) / 2f)
            CanvasDrawScope().draw(this, layoutDirection, canvas, Size(w, bh)) { drawProgressBars(g) }
            canvas.restore()
        }
    }
}

/** Breaks [text] at spaces into at most [maxLines] lines no wider than [maxW]; null when it does not fit. */
internal fun npWrap(text: String, paint: Paint, maxW: Float, maxLines: Int): List<String>? {
    val lines = mutableListOf<String>()
    var cur = ""
    for (word in text.split(' ')) {
        val next = if (cur.isEmpty()) word else "$cur $word"
        if (paint.measureText(next) <= maxW) cur = next
        else {
            if (cur.isEmpty() || lines.size + 1 >= maxLines) return null
            lines += cur; cur = word
            if (paint.measureText(cur) > maxW) return null
        }
    }
    if (cur.isNotEmpty()) lines += cur
    return lines
}

/** Percent in the middle of the ring, in the heading font. */
private fun DrawScope.npOrbitPercent(data: NpWidgetData, left: Float, top: Float, w: Float, h: Float) {
    val total = data.progress.total
    val pct = if (total == 0) 100 else (data.progress.done * 100f / total).roundToInt()
    val ring = min(w, h)
    if (ring < 52f * density) return
    val face = data.headingTypeface()
    val size = npFitTextSize("$pct%", face, ring * .5f, ring * .22f)
    val cx = left + w / 2f
    val cy = top + h / 2f
    val p = npPaint(face, size, NpWidgetColors.ink)
    val ps = npPaint(face, size * .45f, NpWidgetColors.muted)
    val wn = p.measureText("$pct")
    val wp = ps.measureText("%")
    val x = cx - (wn + wp) / 2f
    val base = cy + size * .36f
    npText("$pct", x, base, p)
    npText("%", x + wn, base, ps)
}

/** Daily progress widget, drawn as one picture so the heading font and the figures look exactly like in the app. */
internal fun npRenderProgress(context: Context, data: NpWidgetData, wDp: Float, hDp: Float): Bitmap = npRenderBitmap(context, wDp, hDp) {
    val u = density
    val W = size.width
    val H = size.height
    val small = wDp < 100f || hDp < 100f
    val pad = (if (small) 8f else 14f) * u
    val face = data.headingTypeface()
    val done = data.progress.done
    val total = data.progress.total
    val style = data.progressStyle
    val caption = if (data.progress.complete) npString(R.string.np_595b69683dcf) else npString(R.string.np_71f43d0f0475)
    val innerW = W - pad * 2
    val innerH = H - pad * 2
    fun gauge(l: Float, t: Float, w: Float, h: Float) {
        npDrawGauge(data, l, t, w, h)
        if (style == "orbit") npOrbitPercent(data, l, t, w, h)
    }
    when {
        // 1 x 1: the figure alone (the ring shows its percent); bars become a count with a thin bar below.
        wDp < 100f && hDp < 100f -> {
            if (style == "bars") {
                npCount(done, total, face, W / 2f, pad + innerH * .55f, innerW, innerH * .5f, Paint.Align.CENTER)
                gauge(pad, pad + innerH * .62f, innerW, innerH * .38f)
            } else if (style == "orbit") {
                gauge(pad, pad, innerW, innerH)
            } else {
                gauge(pad, pad, innerW, innerH * .74f)
                npCount(done, total, face, W / 2f, H - pad, innerW, innerH * .2f, Paint.Align.CENTER)
            }
        }
        // Wide and low (2x1, 3x1, 4x2 ...): figure left, count and caption right; bars run under the count.
        W > H * 1.6f -> {
            if (style == "bars") {
                val countH = min(innerH * .5f, 56f * u)
                npCount(done, total, face, pad, pad + countH, innerW * .6f, countH)
                if (innerH > 70f * u) npCaption(caption, W - pad, pad + 11f * u, innerW * .4f, align = Paint.Align.RIGHT, ellipsize = false)
                gauge(pad, pad + countH + 4f * u, innerW, innerH - countH - 4f * u)
            } else {
                val (dh, dw) = npGaugeDesign(data)
                val fig = min(innerH * dw / dh, innerW * .6f)
                gauge(pad, pad, fig, innerH)
                val tx = pad + fig + 12f * u
                val tw = W - pad - tx
                val countH = min(innerH * .42f, 52f * u)
                val mid = pad + innerH / 2f
                npCount(done, total, face, tx, mid + countH * .35f, tw, countH)
                val captionY = mid + countH * .35f + 18f * u
                if (captionY <= H - pad / 2f) npCaption(caption, tx, captionY, tw, ellipsize = false)
                data.figureName()?.takeIf { innerH > 60f * u }?.let { npCaption(it, tx, mid - countH * .65f - 6f * u, tw, NpWidgetColors.dim, ellipsize = false) }
            }
        }
        // Square and tall: count and caption on top, the figure fills the rest, status line at the bottom when there is room.
        else -> {
            // Narrow and tall (1x2, 1x3): everything centred, count as wide as the widget allows.
            val narrow = innerW < innerH * .75f
            var top: Float
            if (narrow) {
                val countH = min(innerH * .22f, 64f * u).coerceAtLeast(14f * u)
                npCount(done, total, face, W / 2f, pad + countH, innerW, countH, Paint.Align.CENTER)
                npCaption(caption, W / 2f, pad + countH + 16f * u, innerW, align = Paint.Align.CENTER, ellipsize = false)
                top = pad + countH + 26f * u
                data.figureName()?.takeIf { innerH > 120f * u }?.let {
                    npCaption(it, W / 2f, top + 11f * u, innerW, NpWidgetColors.dim, Paint.Align.CENTER, ellipsize = false); top += 18f * u
                }
            } else {
                val countH = min(innerH * .2f, 56f * u).coerceAtLeast(14f * u)
                val countW = npCount(done, total, face, pad, pad + countH, innerW * .62f, countH)
                npCaption(caption, W - pad, pad + countH, innerW - countW - 8f * u, align = Paint.Align.RIGHT, ellipsize = false)
                top = pad + countH + 6f * u
                data.figureName()?.takeIf { innerH > 120f * u }?.let {
                    npCaption(it, pad, top + 11f * u, innerW, NpWidgetColors.dim, ellipsize = false); top += 18f * u
                }
            }
            var bottom = H - pad
            if (hDp >= 170f) {
                // Status line wraps onto up to two lines; when it still does not fit (narrow widget) it is left out, never cut.
                val p = npPaint(Typeface.DEFAULT, 13f * u, NpWidgetColors.muted)
                val lines = npWrap(data.status, p, innerW, 2)
                if (lines != null) {
                    val lineH = 17f * u
                    lines.forEachIndexed { i, l -> npText(l, pad, bottom - (lines.size - 1 - i) * lineH, p) }
                    bottom -= lines.size * lineH + 8f * u
                }
            }
            gauge(pad, top, innerW, bottom - top)
        }
    }
}

/** History widget: days as dots in the grey ramp of the app's history, white = all required goals done, red ring = today. */
internal fun npRenderHistory(context: Context, data: NpWidgetData, wDp: Float, hDp: Float): Bitmap = npRenderBitmap(context, wDp, hDp) {
    val u = density
    val W = size.width
    val H = size.height
    val pad = (if (wDp < 100f || hDp < 100f) 8f else 14f) * u
    val innerW = W - pad * 2
    var top = pad
    val header = hDp >= 100f && wDp >= 100f
    if (header) top += 20f * u
    val areaH = H - pad - top
    val maxPitch = 18f * u
    val grid = hDp >= 100f
    val days: List<Pair<LocalDate, Offset>>
    val pitch: Float
    if (grid) {
        // Weeks as columns, Monday on top, like a contribution calendar; the current week is the right column.
        pitch = min(areaH / 7f, maxPitch)
        val weeks = floor(innerW / pitch).toInt().coerceAtLeast(1)
        val monday = data.date.minusDays((data.date.dayOfWeek.value - 1).toLong()).minusWeeks((weeks - 1).toLong())
        val left = pad + (innerW - weeks * pitch) / 2f
        val gridTop = top + (areaH - pitch * 7f) / 2f
        days = (0 until weeks * 7).map { i ->
            val d = monday.plusDays(i.toLong())
            d to Offset(left + (i / 7) * pitch + pitch / 2f, gridTop + (i % 7) * pitch + pitch / 2f)
        }.filter { !it.first.isAfter(data.date) }
    } else {
        pitch = min(areaH, maxPitch)
        val n = floor(innerW / pitch).toInt().coerceAtLeast(1)
        val left = pad + (innerW - n * pitch) / 2f
        days = (0 until n).map { i -> data.date.minusDays((n - 1 - i).toLong()) to Offset(left + i * pitch + pitch / 2f, top + areaH / 2f) }
    }
    var full = 0
    days.forEach { (d, c) ->
        val status = data.day.readDayStatus(d)
        if (status.level == 4) full++
        val color = NpWidgetColors.level(status.level)
        if (data.historyDots) drawCircle(color, pitch * .34f, c)
        else { val s = pitch * .72f; drawRoundRect(color, c - Offset(s / 2f, s / 2f), Size(s, s), CornerRadius(s * .25f)) }
        if (d == data.date) drawCircle(NpWidgetColors.accent, pitch * .46f, c, style = Stroke(1.2f * u))
    }
    if (header) {
        npCaption(npString(R.string.np_8cac2fd9ab83), pad, pad + 11f * u, innerW * .6f)
        npCaption(npString(R.string.np_widget_full_days, full, days.size), W - pad, pad + 11f * u, innerW * .4f, align = Paint.Align.RIGHT)
    }
}

/** A short text in the heading font as a picture (Glance text cannot use the app's fonts). */
internal fun npHeadingBitmap(context: Context, data: NpWidgetData, text: String, maxWDp: Float, maxHDp: Float,
    color: Color = NpWidgetColors.ink): Pair<Bitmap, Pair<Float, Float>> {
    val face = data.headingTypeface(text)
    val d = npWidgetDensity(context)
    val size = npFitTextSize(text, face, maxWDp * d, maxHDp * d)
    val p = npPaint(face, size, color)
    val fm = p.fontMetrics
    val wPx = p.measureText(text).coerceAtLeast(1f)
    val hPx = (fm.descent - fm.ascent).coerceAtLeast(1f)
    val wDp = wPx / d + 1f
    val hDp = hPx / d
    val bmp = npRenderBitmap(context, wDp, hDp) { npText(text, 0f, -fm.ascent, p) }
    return bmp to (wDp to hDp)
}

/** Count "3/5" in the heading font as a picture. */
internal fun npCountBitmap(context: Context, data: NpWidgetData, maxWDp: Float, maxHDp: Float): Pair<Bitmap, Pair<Float, Float>> {
    val face = data.headingTypeface()
    val d = npWidgetDensity(context)
    val text = "${data.progress.done}/${data.progress.total}"
    val size = npFitTextSize(text, face, maxWDp * d, maxHDp * d)
    val p = npPaint(face, size, NpWidgetColors.ink)
    val fm = p.fontMetrics
    val wDp = p.measureText(text) / d + 1f
    val hDp = (fm.descent - fm.ascent) / d
    val bmp = npRenderBitmap(context, wDp, hDp) {
        npCount(data.progress.done, data.progress.total, face, 0f, -fm.ascent, this.size.width, Float.MAX_VALUE)
    }
    return bmp to (wDp to hDp)
}

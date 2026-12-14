package at.lukaechen.nplanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val PI_G = Math.PI.toFloat()

// ---------- Dot helpers (Ndot variants) ----------

/** Dots every [gap] along a polyline; [skip] hides dots that something in front covers. */
private fun DrawScope.dotsAlong(points: List<Offset>, gap: Float, radius: Float, color: Color, skip: ((Offset) -> Boolean)? = null) {
    var next = 0f
    var walked = 0f
    for (k in 0 until points.size - 1) {
        val a = points[k]
        val b = points[k + 1]
        val len = (b - a).getDistance()
        if (len == 0f) continue
        while (next <= walked + len) {
            val p = a + (b - a) * ((next - walked) / len)
            if (skip?.invoke(p) != true) drawCircle(color, radius, p)
            next += gap
        }
        walked += len
    }
}

private fun ellipsePoints(center: Offset, rx: Float, ry: Float, from: Float, to: Float, steps: Int = 60): List<Offset> =
    List(steps + 1) { k -> val a = from + (to - from) * k / steps; center + Offset(cos(a) * rx, sin(a) * ry) }

/**
 * Fills a shape with concentric dotted contours (outer contour first, then smaller copies, then a centre dot),
 * so round shapes stay round in the dot style. [contour] gives the outline at a scale (1 = full size) in local
 * coordinates; [colorAt] picks a colour per dot (local position, ring index) or null for a gap.
 */
private fun DrawScope.ringFill(center: Offset, degrees: Float, contour: (Float) -> List<Offset>, rings: Int, gap: Float,
    radius: Float, colorAt: (Offset, Int) -> Color?, hide: ((Offset) -> Boolean)? = null) {
    val angle = degrees / 57.29578f
    val c = cos(angle)
    val s = sin(angle)
    fun place(local: Offset, ring: Int) {
        val world = center + Offset(local.x * c - local.y * s, local.x * s + local.y * c)
        if (hide?.invoke(world) == true) return
        colorAt(local, ring)?.let { drawCircle(it, radius, world) }
    }
    for (ring in 0 until rings) {
        val pts = contour(1f - ring.toFloat() / rings)
        var length = 0f
        for (k in 0 until pts.size - 1) length += (pts[k + 1] - pts[k]).getDistance()
        val count = (length / gap).toInt().coerceAtLeast(1)
        var walked = 0f
        var index = 0
        for (k in 0 until pts.size - 1) {
            val a = pts[k]
            val b = pts[k + 1]
            val len = (b - a).getDistance()
            if (len == 0f) continue
            while (index < count && index * length / count <= walked + len) {
                place(a + (b - a) * ((index * length / count - walked) / len), ring)
                index++
            }
            walked += len
        }
    }
    place(Offset.Zero, rings)
}

/** Egg in local coordinates: a little narrower at the top. */
private fun eggContains(local: Offset, rx: Float, ry: Float): Boolean {
    val v = local.y / ry
    val u = local.x / (rx * (.9f + .1f * v))
    return u * u + v * v <= 1f
}

private fun eggContour(rx: Float, ry: Float): (Float) -> List<Offset> = { s ->
    List(49) { k ->
        val a = k / 48f * 2f * PI_G
        val v = -cos(a)
        Offset(sin(a) * (.9f + .1f * v) * rx * s, v * ry * s)
    }
}

private fun toLocal(p: Offset, center: Offset, degrees: Float): Offset {
    val angle = -degrees / 57.29578f
    val d = p - center
    return Offset(d.x * cos(angle) - d.y * sin(angle), d.x * sin(angle) + d.y * cos(angle))
}

/** Egg outline for the NType variant. */
private fun eggPath(c: Offset, rx: Float, ry: Float) = Path().apply {
    moveTo(c.x, c.y - ry)
    cubicTo(c.x + rx * .72f, c.y - ry, c.x + rx, c.y - ry * .15f, c.x + rx, c.y + ry * .2f)
    cubicTo(c.x + rx, c.y + ry * .75f, c.x + rx * .55f, c.y + ry, c.x, c.y + ry)
    cubicTo(c.x - rx * .55f, c.y + ry, c.x - rx, c.y + ry * .75f, c.x - rx, c.y + ry * .2f)
    cubicTo(c.x - rx, c.y - ry * .15f, c.x - rx * .72f, c.y - ry, c.x, c.y - ry)
    close()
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

// ---------- Easter basket ----------

private class Egg(val center: Offset, val home: Offset, val v: Float, val rx: Float, val ry: Float, val tilt: Float)

/** Easter: every goal drops an egg into a wicker basket; the last goal ties a red bow on the handle. */
@Composable
internal fun ProgressEasterBasket(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean) {
    val (fill, celebration) = rememberGoalProgress(done, total)
    val glow = rememberStepGlow(done)
    val dotStyle = LocalDotHeadings.current
    val complete = total > 0 && done >= total
    val palette = NPlannerAppearance.palette
    val ink = palette.foreground
    val accent = palette.accent
    val muted = palette.muted
    val bg = palette.background
    val track = npNeutral(0xFF3A3A3A)
    Column(Modifier.fillMaxWidth()) {
        GoalProgressHeader(done, total, ndot, animateCount)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val u = 1.dp.toPx()
            val n = total.coerceIn(1, 12)
            val lit = if (total == 0) n.toFloat() else fill.value / total.coerceAtLeast(1) * n
            val cx = size.width / 2f
            val rim = 92f * u
            val hw = 64f * u
            val depth = 40f * u
            val handleTop = 6f * u
            val c = celebration.value
            fun bowlBottom(x: Float): Float {
                val t = (abs(x - cx) / hw).coerceAtMost(1f)
                return rim + depth * (1f - t.pow(2.6f)).pow(1f / 2.6f)
            }
            // Egg mound 5 + 4 + 3, filled centre-out from the bottom row.
            val homes = listOf(0f, -1f, 1f, -2f, 2f).map { Offset(cx + it * 24f * u, rim - 9f * u) } +
                listOf(-.5f, .5f, -1.5f, 1.5f).map { Offset(cx + it * 24f * u, rim - 25f * u) } +
                listOf(0f, -1f, 1f).map { Offset(cx + it * 24f * u, rim - 40f * u) }
            val newest = (lit.toInt() - 1).coerceAtLeast(0)
            val g = glow.value
            val eggs = List(n) { i ->
                val v = (lit - i).coerceIn(0f, 1f)
                val pop = if (i == newest && g < 1f) 1f + .25f * sin(g * PI_G) else 1f
                Egg(homes[i] - Offset(0f, (1f - easeOutBack(v)) * 26f * u), homes[i], v, 10f * u * pop, 13f * u * pop, ((i % 3) - 1) * 9f)
            }
            // Four egg looks: base colour and band colour.
            fun look(i: Int): Pair<Color, Color> = when (i % 4) { 0 -> ink to accent; 1 -> accent to ink; 2 -> ink to muted; else -> muted to accent }
            val hx = hw - 8f * u
            val hy = rim - handleTop
            val bottomPts = List(51) { k -> val x = cx - hw + 2f * hw * k / 50; Offset(x, bowlBottom(x)) }
            val bowl = Path().apply { moveTo(cx - hw, rim); bottomPts.forEach { lineTo(it.x, it.y) }; close() }
            val bloom = if (!complete) 0f else if (c < 1f) easeOutBack((c / .45f).coerceIn(0f, 1f)).coerceAtLeast(0f) else 1f
            val knot = Offset(cx, handleTop + 2f * u)
            val loop = 6f * u * bloom

            if (dotStyle) {
                // Handle: two dotted strands.
                dotsAlong(ellipsePoints(Offset(cx, rim), hx, hy, PI_G, 2f * PI_G, 80), 3f * u, 1.15f * u, ink)
                dotsAlong(ellipsePoints(Offset(cx, rim), hx - 3.5f * u, hy - 3.5f * u, PI_G, 2f * PI_G, 80), 3f * u, .8f * u, ink.copy(alpha = .45f))
                fun coveredByFront(i: Int, p: Offset, margin: Float): Boolean = (0 until i).any { j ->
                    val e = eggs[j]
                    e.v > 0f && eggContains(toLocal(p, e.center, e.tilt), e.rx + margin, e.ry + margin)
                }
                for (i in n - 1 downTo 0) {
                    val e = eggs[i]
                    if (e.v <= 0f) {
                        val ghost = eggContour(10f * u, 13f * u)(1f).map { p ->
                            val a = e.tilt / 57.29578f
                            e.home + Offset(p.x * cos(a) - p.y * sin(a), p.x * sin(a) + p.y * cos(a))
                        }
                        dotsAlong(ghost, 3.2f * u, .8f * u, track) { coveredByFront(i, it, u) }
                        continue
                    }
                    val (base, band) = look(i)
                    ringFill(e.center, e.tilt, eggContour(e.rx, e.ry), 3, 2.7f * u, u, { p, ring ->
                        val isBand = when (i % 4) {
                            0 -> abs(p.y + e.ry * .05f) < 1.9f * u
                            1 -> abs(abs(p.y - e.ry * .05f) - e.ry * .3f) < 1.6f * u
                            2 -> ring == 0 && p.y < e.ry * .3f
                            else -> abs(p.y - p.x * .5f) < 1.8f * u
                        }
                        (if (isBand) band else base).copy(alpha = e.v * (if (isBand || ring == 0) 1f else .6f))
                    }) { coveredByFront(i, it, 1.4f * u) }
                }
                // Straw: three dots per blade.
                for (k in 0 until 22) {
                    val x = cx - hw + 4f * u + k * (2f * hw - 8f * u) / 21f
                    val h = (5f + ((k * 7) % 5) * 1.3f) * u
                    val lean = ((k % 3) - 1) * 2.5f * u
                    for (s in 1..3) { val t = s / 3f; drawCircle(ink.copy(alpha = .55f), .75f * u, Offset(x + lean * t * t, rim - 2f * u - h * t)) }
                }
                drawPath(bowl, bg)
                dotsAlong(bottomPts, 3f * u, 1.15f * u, ink)
                // Wicker: four curved rows plus short over-under strokes.
                for (r in 0 until 4) {
                    val y0 = rim + 3f * u + r * (depth - 3f * u) / 4f
                    val y1 = y0 + (depth - 3f * u) / 4f
                    val row = List(31) { k -> val x = cx - hw + 2f * hw * k / 30; val t = (x - cx) / hw; Offset(x, y1 + 4f * u * (1f - t * t)) }
                        .filter { it.y < bowlBottom(it.x) - 2f * u }
                    dotsAlong(row, 3f * u, .8f * u, ink.copy(alpha = .5f))
                    for (j in 0 until 9) {
                        if ((j + r) % 2 == 1) continue
                        val xa = cx - hw + (j + .3f) * 2f * hw / 9f
                        val xb = cx - hw + (j + .7f) * 2f * hw / 9f
                        val ym = (y0 + y1) / 2f + u
                        if (ym > bowlBottom(xa) - 3f * u || ym > bowlBottom(xb) - 3f * u) continue
                        for (s in 0..2) drawCircle(ink.copy(alpha = .5f), .8f * u, Offset(xa + (xb - xa) * s / 2f, ym + if (s == 1) 1.2f * u else 0f))
                    }
                }
                // Rim: two dotted lines with a dimmer rope between.
                drawRect(bg, Offset(cx - hw - 3f * u, rim - 3.5f * u), Size(2f * hw + 6f * u, 7f * u))
                for (dy in floatArrayOf(-3.2f, 3.2f)) dotsAlong(listOf(Offset(cx - hw - 2f * u, rim + dy * u), Offset(cx + hw + 2f * u, rim + dy * u)), 3f * u, 1.1f * u, ink)
                dotsAlong(listOf(Offset(cx - hw, rim), Offset(cx + hw, rim)), 3f * u, .8f * u, ink.copy(alpha = .5f))
                if (complete) {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val a = side * 20f / 57.29578f
                        val o = knot + Offset(side * loop, 0f)
                        dotsAlong(ellipsePoints(Offset.Zero, loop, loop * .62f, 0f, 2f * PI_G, 30).map { p ->
                            o + Offset(p.x * cos(a) - p.y * sin(a), p.x * sin(a) + p.y * cos(a))
                        }, 2.6f * u, .95f * u, accent)
                        dotsAlong(listOf(knot, knot + Offset(side * loop * .7f, loop * 1.6f)), 2.6f * u, .95f * u, accent)
                    }
                    drawCircle(accent, 2.3f * u * bloom, knot)
                }
            } else {
                // Handle: wicker with two strands.
                drawArc(ink, 180f, 180f, false, Offset(cx - hx, rim - hy), Size(hx * 2f, hy * 2f), style = Stroke(1.6f * u, cap = StrokeCap.Round))
                val inner = 3.5f * u
                drawArc(ink.copy(alpha = .45f), 180f, 180f, false, Offset(cx - hx + inner, rim - hy + inner), Size((hx - inner) * 2f, (hy - inner) * 2f),
                    style = Stroke(u, cap = StrokeCap.Round))
                for (i in n - 1 downTo 0) {
                    val e = eggs[i]
                    if (e.v <= 0f) {
                        rotate(e.tilt, e.home) {
                            drawPath(eggPath(e.home, 10f * u, 13f * u), track, style = Stroke(.9f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5f * u, 2.5f * u))))
                        }
                        continue
                    }
                    val (base, band) = look(i)
                    rotate(e.tilt, e.center) {
                        val egg = eggPath(e.center, e.rx, e.ry)
                        drawPath(egg, base.copy(alpha = e.v))
                        clipPath(egg) {
                            val deco = (if (band == muted) bg else band).copy(alpha = .9f * e.v)
                            val ex = e.rx
                            val ey = e.ry
                            val at = e.center
                            when (i % 4) {
                                0 -> drawPath(Path().apply {
                                    moveTo(at.x - ex, at.y)
                                    for (k in 1..6) lineTo(at.x - ex + k * ex / 3f, at.y + (if (k % 2 == 1) -1f else 1f) * ey * .14f)
                                }, deco, style = Stroke(1.3f * u, join = StrokeJoin.Round))
                                1 -> for (yy in floatArrayOf(-.12f, .22f)) drawLine(deco, Offset(at.x - ex, at.y + yy * ey), Offset(at.x + ex, at.y + yy * ey), 1.3f * u)
                                2 -> for ((a, b) in listOf(-.4f to -.25f, .35f to -.1f, -.1f to .3f, .45f to .45f, -.5f to .55f))
                                    drawCircle(deco, 1.3f * u, Offset(at.x + a * ex, at.y + b * ey))
                                else -> drawLine(deco, Offset(at.x - ex, at.y + ey * .05f), Offset(at.x + ex, at.y + ey * .05f), 3f * u)
                            }
                            Unit
                        }
                        drawPath(egg, bg, style = Stroke(u))
                    }
                }
                // Straw in front of the bottom eggs.
                for (k in 0 until 22) {
                    val x = cx - hw + 4f * u + k * (2f * hw - 8f * u) / 21f
                    val h = (5f + ((k * 7) % 5) * 1.3f) * u
                    val lean = ((k % 3) - 1) * 2.5f * u
                    drawPath(Path().apply { moveTo(x, rim - 2f * u); quadraticTo(x + lean * .3f, rim - 2f * u - h * .6f, x + lean, rim - 2f * u - h) },
                        ink.copy(alpha = .55f), style = Stroke(.9f * u, cap = StrokeCap.Round))
                }
                drawPath(bowl, bg)
                clipPath(bowl) {
                    val weave = ink.copy(alpha = .5f)
                    for (r in 0 until 4) {
                        val y0 = rim + 3f * u + r * (depth - 3f * u) / 4f
                        val y1 = y0 + (depth - 3f * u) / 4f
                        drawPath(Path().apply { moveTo(cx - hw, y1); quadraticTo(cx, y1 + 4f * u, cx + hw, y1) }, weave, style = Stroke(u))
                        for (j in 0 until 9) {
                            if ((j + r) % 2 == 1) continue
                            val xa = cx - hw + (j + .25f) * 2f * hw / 9f
                            val xb = cx - hw + (j + .75f) * 2f * hw / 9f
                            val ym = (y0 + y1) / 2f + u
                            drawPath(Path().apply { moveTo(xa, ym); quadraticTo((xa + xb) / 2f, ym + 1.5f * u, xb, ym) }, weave,
                                style = Stroke(u, cap = StrokeCap.Round))
                        }
                    }
                }
                drawPath(bowl, ink, style = Stroke(1.6f * u, join = StrokeJoin.Round))
                // Rim: rope band.
                val rimTopLeft = Offset(cx - hw - 3f * u, rim - 3.5f * u)
                val rimSize = Size(2f * hw + 6f * u, 7f * u)
                drawRoundRect(bg, rimTopLeft, rimSize, CornerRadius(3.5f * u))
                drawRoundRect(ink, rimTopLeft, rimSize, CornerRadius(3.5f * u), style = Stroke(1.6f * u))
                val rope = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(rimTopLeft.x, rimTopLeft.y,
                    rimTopLeft.x + rimSize.width, rimTopLeft.y + rimSize.height, CornerRadius(3.5f * u))) }
                clipPath(rope) {
                    var x = cx - hw - 6f * u
                    while (x < cx + hw + 6f * u) { drawLine(ink.copy(alpha = .5f), Offset(x, rim + 3.5f * u), Offset(x + 4f * u, rim - 3.5f * u), u); x += 4f * u }
                }
                if (complete) {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val o = knot + Offset(side * loop, 0f)
                        rotate(side * 20f, o) {
                            drawOval(accent, Offset(o.x - loop, o.y - loop * .62f), Size(loop * 2f, loop * 1.24f), style = Stroke(1.6f * u))
                        }
                        drawLine(accent, knot, knot + Offset(side * loop * .7f, loop * 1.6f), 1.6f * u, StrokeCap.Round)
                    }
                    drawCircle(accent, 2.3f * u * bloom, knot)
                }
            }
            if (complete && c < 1f) celebrationSparks(Offset(cx, rim - 40f * u), c, ink, accent)
        }
    }
}

// ---------- Sundae ----------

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
            if (dotStyle) drawDotSundae(total, fill.value, celebration.value, glow.value, complete, ink, muted, accent, bg, track)
            else drawLineSundae(total, fill.value, celebration.value, glow.value, complete, ink, muted, accent, bg, track)
        }
    }
}

/** NType sundae: filled scoops in a stroked coupe glass. */
private fun DrawScope.drawLineSundae(total: Int, fill: Float, c: Float, g: Float, complete: Boolean,
    ink: Color, muted: Color, accent: Color, bg: Color, track: Color) {
    val n = total.coerceIn(1, 6)
    val lit = if (total == 0) n.toFloat() else fill / total.coerceAtLeast(1) * n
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
    val newest = (lit.toInt() - 1).coerceAtLeast(0)
    fun scoop(i: Int) {
        val home = slots[i]
        val v = (lit - i).coerceIn(0f, 1f)
        if (v <= 0f) { drawCircle(track.copy(alpha = .6f), r, home, style = Stroke(.8.dp.toPx())); return }
        val pop = if (i == newest && g < 1f) 1f + .2f * sin(g * PI_G) else 1f
        val center = home - Offset(0f, (1f - easeOutBack(v)) * 28.dp.toPx())
        val rr = r * pop
        val color = (if (i % 2 == 0) ink else muted).copy(alpha = v)
        // A thin background ring keeps neighbouring scoops apart.
        drawCircle(bg, rr + 1.4.dp.toPx(), center)
        drawCircle(color, rr, center)
        for (k in -2..2) drawCircle(color, rr * .26f, center + Offset(k * rr * .36f, rr * .8f))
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
    drawPath(bowl, ink, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
    drawLine(ink, Offset(cx, stemTop), Offset(cx, footY), 1.6.dp.toPx(), StrokeCap.Round)
    drawLine(ink, Offset(cx - 16.dp.toPx(), footY), Offset(cx + 16.dp.toPx(), footY), 1.8.dp.toPx(), StrokeCap.Round)
    // Glass highlight.
    drawArc(ink.copy(alpha = .35f), 110f, 50f, false, Offset(cx - rimHalf + 8.dp.toPx(), rimY - 10.dp.toPx()),
        Size(30.dp.toPx(), 30.dp.toPx()), style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
    for (i in 3 until n) scoop(i)
    if (complete) {
        val top = slots.take(n).minWithOrNull(compareBy<Offset> { it.y }.thenBy { abs(it.x - cx) }) ?: slots[0]
        val land = if (c < 1f) easeOutBack((c / .45f).coerceIn(0f, 1f)) else 1f
        val cherry = top - Offset(0f, r + 4.dp.toPx() + (1f - land) * 40.dp.toPx())
        val cr = 5.dp.toPx()
        val stemEnd = cherry + Offset(5.dp.toPx(), -9.dp.toPx())
        drawPath(Path().apply {
            moveTo(cherry.x, cherry.y - cr * .8f)
            quadraticTo(cherry.x + 1.dp.toPx(), stemEnd.y + 2.dp.toPx(), stemEnd.x, stemEnd.y)
        }, ink, style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(accent, cr, cherry)
        drawCircle(bg.copy(alpha = .5f), 1.2.dp.toPx(), cherry + Offset(-cr * .35f, -cr * .35f))
        if (c < 1f) celebrationSparks(cherry, c, ink, accent)
    }
}

/** Scoop outline in local coordinates: round on top, scalloped drips underneath. */
private fun scoopContour(r: Float): (Float) -> List<Offset> = { s ->
    List(61) { k ->
        val a = -PI_G / 2f + k / 60f * 2f * PI_G
        val y = sin(a)
        val rr = r * s * (if (y > .2f) 1f + .09f * abs(cos(a * 4f)) * y else 1f)
        Offset(cos(a) * rr, y * rr)
    }
}

/** Ndot sundae: scoops as concentric dot rings in a dotted coupe glass. */
private fun DrawScope.drawDotSundae(total: Int, fill: Float, c: Float, g: Float, complete: Boolean,
    ink: Color, muted: Color, accent: Color, bg: Color, track: Color) {
    val u = 1.dp.toPx()
    val n = total.coerceIn(1, 6)
    val lit = if (total == 0) n.toFloat() else fill / total.coerceAtLeast(1) * n
    val cx = size.width / 2f
    val foot = size.height - 4f * u
    val stemTop = size.height - 22f * u
    val rim = size.height - 52f * u
    val hw = 48f * u
    val r = 12.5f * u
    val slots = listOf(Offset(cx, rim - 5f * u), Offset(cx - 27f * u, rim - 4f * u), Offset(cx + 27f * u, rim - 4f * u),
        Offset(cx - 13.5f * u, rim - 25f * u), Offset(cx + 13.5f * u, rim - 25f * u), Offset(cx, rim - 46f * u))
    val newest = (lit.toInt() - 1).coerceAtLeast(0)
    val centers = List(n) { i -> slots[i] - Offset(0f, (1f - easeOutBack((lit - i).coerceIn(0f, 1f))) * 28f * u) }
    val radii = List(n) { i -> r * (if (i == newest && g < 1f) 1f + .2f * sin(g * PI_G) else 1f) }
    fun litOf(i: Int) = (lit - i).coerceIn(0f, 1f)
    fun inScoop(i: Int, p: Offset, margin: Float): Boolean {
        val d = p - centers[i]
        val rr = radii[i]
        if (d.x * d.x + d.y * d.y <= (rr + margin) * (rr + margin)) return true
        return d.y > 0f && abs(d.x) < rr * .95f + margin && d.y < rr * (.95f + .12f * cos(d.x / rr * 7.5f)) + margin
    }
    fun bowlPoint(s: Float, side: Float): Offset {
        val p0 = Offset(cx + side * hw, rim)
        val p1 = Offset(cx + side * (hw - 2f * u), rim + 24f * u)
        val p2 = Offset(cx + side * 18f * u, stemTop)
        val p3 = Offset(cx, stemTop)
        val q = 1f - s
        return p0 * (q * q * q) + p1 * (3f * q * q * s) + p2 * (3f * q * s * s) + p3 * (s * s * s)
    }
    val left = List(41) { bowlPoint(it / 40f, -1f) }
    fun scoop(i: Int, bottomRow: Boolean) {
        val hidden: (Offset) -> Boolean = { p -> (bottomRow && p.y > rim + u) || (i + 1 until n).any { j -> litOf(j) > 0f && inScoop(j, p, 1.4f * u) } }
        if (litOf(i) <= 0f) {
            dotsAlong(ellipsePoints(slots[i], r, r, 0f, 2f * PI_G, 40), 3.2f * u, .8f * u, track, hidden)
            return
        }
        val flavour = if (i % 2 == 0) ink else muted
        ringFill(centers[i], 0f, scoopContour(radii[i]), 4, 2.7f * u, u, { _, ring -> flavour.copy(alpha = litOf(i) * (if (ring == 0) 1f else .7f)) }, hidden)
    }
    for (i in 0 until minOf(n, 3)) scoop(i, true)
    // Glass: dotted rim and bowl, faint dots for the glass below the scoops, then stem and foot.
    dotsAlong(left + List(41) { bowlPoint(1f - it / 40f, 1f) }, 3f * u, 1.15f * u, ink)
    dotsAlong(listOf(Offset(cx - hw, rim), Offset(cx + hw, rim)), 3f * u, 1.15f * u, ink)
    var y = rim + 3f * u
    while (y < stemTop - u) {
        // Half width of the bowl at this height, read off the left curve.
        val half = left.zipWithNext().firstOrNull { (a, b) -> y in a.y..b.y }?.let { (a, b) ->
            val t = (y - a.y) / (b.y - a.y).coerceAtLeast(.001f)
            cx - (a.x + (b.x - a.x) * t)
        } ?: 0f
        var x = -half + 3f * u
        while (x < half - 2f * u) { drawCircle(ink.copy(alpha = .14f), .7f * u, Offset(cx + x, y)); x += 3f * u }
        y += 3f * u
    }
    dotsAlong(listOf(Offset(cx, stemTop), Offset(cx, foot)), 3f * u, 1.15f * u, ink)
    dotsAlong(listOf(Offset(cx - 16f * u, foot), Offset(cx + 16f * u, foot)), 3f * u, 1.15f * u, ink)
    for (i in 3 until n) scoop(i, false)
    if (complete) {
        val top = slots.take(n).minWithOrNull(compareBy<Offset> { it.y }.thenBy { abs(it.x - cx) }) ?: slots[0]
        val land = if (c < 1f) easeOutBack((c / .45f).coerceIn(0f, 1f)) else 1f
        val cherry = top - Offset(0f, r + 4f * u + (1f - land) * 40f * u)
        ringFill(cherry, 0f, { s -> ellipsePoints(Offset.Zero, 5f * u * s, 5f * u * s, -PI_G / 2f, 1.5f * PI_G, 30) }, 2, 2.4f * u, .95f * u,
            { _, _ -> accent })
        dotsAlong(List(11) { k -> val t = k / 10f; cherry + Offset(5f * u * t * t, -5f * u - 9f * u * t) }, 2.4f * u, .8f * u, ink)
        if (c < 1f) celebrationSparks(cherry, c, ink, accent)
    }
}

// ---------- Tile icons ----------

/** Tile icon: a small dotted basket with three eggs. */
@Composable
internal fun MiniEasterBasket(filled: Color, track: Color) {
    Canvas(Modifier.width(36.dp).height(28.dp)) {
        val u = 1.dp.toPx()
        val cx = size.width / 2f
        val rim = 16f * u
        dotsAlong(ellipsePoints(Offset(cx, rim), 12f * u, 14f * u, PI_G, 2f * PI_G, 30), 2.6f * u, .85f * u, filled)
        listOf(-7f to filled, 0f to track, 7f to filled).forEach { (dx, color) ->
            translate(cx + dx * u, rim - 3f * u) { drawPath(eggPath(Offset.Zero, 3.4f * u, 4.4f * u), color) }
        }
        dotsAlong(listOf(Offset(cx - 16f * u, rim), Offset(cx + 16f * u, rim)), 2.6f * u, 1f * u, filled)
        dotsAlong(ellipsePoints(Offset(cx, rim), 14f * u, 10.5f * u, 0f, PI_G, 30), 2.6f * u, .9f * u, filled)
        dotsAlong(listOf(Offset(cx - 11f * u, rim + 5f * u), Offset(cx + 11f * u, rim + 5f * u)), 2.6f * u, .6f * u, filled.copy(alpha = .6f))
    }
}

/** Tile icon: a small dotted coupe with two scoops and a cherry. */
@Composable
internal fun MiniSundae(filled: Color, track: Color) {
    Canvas(Modifier.width(32.dp).height(28.dp)) {
        val u = 1.dp.toPx()
        val cx = size.width / 2f
        val rim = 15f * u
        drawCircle(filled, 5f * u, Offset(cx - 5f * u, rim - 2f * u))
        drawCircle(track, 5f * u, Offset(cx + 5f * u, rim - 2f * u))
        drawCircle(filled, 2f * u, Offset(cx - 3f * u, rim - 9.5f * u))
        dotsAlong(listOf(Offset(cx - 13f * u, rim), Offset(cx + 13f * u, rim)), 2.6f * u, 1f * u, filled)
        dotsAlong(ellipsePoints(Offset(cx, rim), 13f * u, 7f * u, 0f, PI_G, 30), 2.6f * u, .9f * u, filled)
        dotsAlong(listOf(Offset(cx, rim + 7f * u), Offset(cx, size.height - 1.5f * u)), 2.6f * u, .9f * u, filled)
        dotsAlong(listOf(Offset(cx - 6f * u, size.height - 1.5f * u), Offset(cx + 6f * u, size.height - 1.5f * u)), 2.6f * u, .9f * u, filled)
    }
}

package at.lukaechen.nplanner

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.toArgb
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.Year
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ---------- Animierte Navigationsleiste ----------

internal enum class NavGlyph { TODAY, HISTORY, TRAINING, SETUP }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GlyphNav(
    pagerState: androidx.compose.foundation.pager.PagerState,
    directTarget: Int?,
    compact: Boolean,
    backdrop: GraphicsLayer?,
    backdropOrigin: () -> Offset,
    select: (Int) -> Unit,
    modifier: Modifier
) {
    val glyphs = listOf(NavGlyph.TODAY, NavGlyph.HISTORY, NavGlyph.TRAINING, NavGlyph.SETUP)
    val navHaptic = LocalHapticFeedback.current
    val navContext = LocalContext.current

    val targetFraction = if (directTarget != null) {
        directTarget.toFloat()
    } else {
        (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 3f)
    }
    val pillFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (directTarget != null) {
            tween(durationMillis = 260, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
        },
        label = "nav_pill_slide"
    )

    val navWidth by animateDpAsState(if (compact) 264.dp else 322.dp, tween(220), label = "nav_width")
    val navHeight by animateDpAsState(if (compact) 52.dp else 62.dp, tween(220), label = "nav_height")
    val navBottom by animateDpAsState(if (compact) 30.dp else 24.dp, tween(220), label = "nav_bottom")
    val minBottom = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() } + 8.dp
    val shape = RoundedCornerShape(percent = 50)
    val dark = Bg.luminance() < .5f
    val highlight = if (dark) Color.White else Color(0xFF333335)
    Surface(
        modifier = modifier.padding(bottom = maxOf(navBottom, minBottom)).width(navWidth).height(navHeight),
        color = Color.Transparent,
        shape = shape,
        border = androidx.compose.foundation.BorderStroke(1.dp, highlight.copy(alpha = .23f)),
        shadowElevation = 0.dp
    ) {
        Box(Modifier.fillMaxSize().clip(shape)) {
            if (backdrop != null) {
                var navOrigin by remember { mutableStateOf(Offset.Zero) }
                Canvas(
                    Modifier.matchParentSize()
                        .onGloballyPositioned { navOrigin = it.positionInRoot() }
                        .blur(16.dp)
                ) {
                    val offset = navOrigin - backdropOrigin()
                    translate(left = -offset.x, top = -offset.y) { drawLayer(backdrop) }
                }
            }
            val tint = if (dark) Color(0xFF242429) else Color(0xFFF2F2F1)
            val opacity = if (backdrop == null) .85f else .62f
            Box(Modifier.matchParentSize().background(tint.copy(alpha = opacity)))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp)
            ) {
                val spacing = 4.dp
                val pillWidth = (maxWidth - spacing * 3) / 4f
                val pillOffset = (pillWidth + spacing) * pillFraction

                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(pillWidth)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp)
                        .clip(CircleShape)
                        .background(White)
                )

                Row(
                    modifier = Modifier.fillMaxSize().selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    glyphs.forEachIndexed { i, glyph ->
                        val navLabel = when (glyph) {
                            NavGlyph.TODAY -> npString(R.string.np_1ab33097cd8e)
                            NavGlyph.HISTORY -> npString(R.string.np_0a38b4f1511d)
                            NavGlyph.TRAINING -> npString(R.string.np_b6fe7f5e7917)
                            NavGlyph.SETUP -> npString(R.string.np_3e5af3d1b00c)
                        }
                        val interactionSource = remember { MutableInteractionSource() }
                        val distance = kotlin.math.abs(pillFraction - i).coerceIn(0f, 1f)
                        val activeWeight = 1f - distance
                        val activeTab = directTarget ?: pagerState.currentPage
                        val iconScale by animateFloatAsState(
                            targetValue = if (activeTab == i) 1.06f else 0.96f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "nav_icon_scale"
                        )
                        val iconColor = androidx.compose.ui.graphics.lerp(
                            npNeutral(0xFF969696),
                            Bg,
                            activeWeight
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .selectable(
                                    selected = activeTab == i,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                        triggerHaptic(navContext, navHaptic, HapticStyle.TICK)
                                        select(i)
                                    }
                                .semantics { contentDescription = navLabel },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier.graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            ) {
                                NavIcon(glyph, iconColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NavIcon(glyph: NavGlyph, color: Color) {
    Canvas(Modifier.size(27.dp)) {
        val w = 1.8.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1, y1), Offset(x2, y2), w, StrokeCap.Round)
        when (glyph) {
            NavGlyph.TODAY -> {
                drawCircle(color, size.width * .36f, Offset(cx, cy), style = Stroke(w))
                line(size.width * .30f, size.height * .52f, size.width * .44f, size.height * .66f)
                line(size.width * .44f, size.height * .66f, size.width * .72f, size.height * .35f)
            }
            NavGlyph.HISTORY -> {
                val l = size.width * .16f
                val t = size.height * .22f
                val r = size.width * .84f
                val b = size.height * .82f
                drawRoundRect(color, Offset(l, t), Size(r - l, b - t), CornerRadius(4.dp.toPx()), style = Stroke(w))
                line(l, size.height * .40f, r, size.height * .40f)
                line(size.width * .34f, size.height * .15f, size.width * .34f, size.height * .29f)
                line(size.width * .66f, size.height * .15f, size.width * .66f, size.height * .29f)
                val xs = listOf(.31f, .50f, .69f)
                val ys = listOf(.54f, .69f)
                ys.forEach { y -> xs.forEach { x -> drawCircle(color, 1.35.dp.toPx(), Offset(size.width * x, size.height * y)) } }
            }
            NavGlyph.TRAINING -> {
                // Minimalistische Hantel-Glyphe
                line(size.width * .30f, cy, size.width * .70f, cy)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(size.width * .21f, size.height * .32f),
                    size = Size(3.2.dp.toPx(), size.height * .36f),
                    cornerRadius = CornerRadius(1.6.dp.toPx())
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(size.width * .13f, size.height * .38f),
                    size = Size(2.6.dp.toPx(), size.height * .24f),
                    cornerRadius = CornerRadius(1.3.dp.toPx())
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(size.width * .79f - 3.2.dp.toPx(), size.height * .32f),
                    size = Size(3.2.dp.toPx(), size.height * .36f),
                    cornerRadius = CornerRadius(1.6.dp.toPx())
                )
                drawRoundRect(
                    color = color,
                    topLeft = Offset(size.width * .87f - 2.6.dp.toPx(), size.height * .38f),
                    size = Size(2.6.dp.toPx(), size.height * .24f),
                    cornerRadius = CornerRadius(1.3.dp.toPx())
                )
            }
            NavGlyph.SETUP -> {
                val ring = size.width * .285f
                val hub = size.width * .105f
                drawCircle(color, ring, Offset(cx, cy), style = Stroke(w))
                drawCircle(color, hub, Offset(cx, cy), style = Stroke(w))
                repeat(8) { i ->
                    val a = Math.toRadians((i * 45.0) - 90.0)
                    val ca = cos(a).toFloat()
                    val sa = sin(a).toFloat()
                    val tangentX = -sa
                    val tangentY = ca
                    val inner = size.width * .31f
                    val outer = size.width * .405f
                    val half = 1.8.dp.toPx()
                    val p1 = Offset(cx + ca * inner + tangentX * half, cy + sa * inner + tangentY * half)
                    val p2 = Offset(cx + ca * outer + tangentX * half, cy + sa * outer + tangentY * half)
                    val p3 = Offset(cx + ca * outer - tangentX * half, cy + sa * outer - tangentY * half)
                    val p4 = Offset(cx + ca * inner - tangentX * half, cy + sa * inner - tangentY * half)
                    val path = Path().apply {
                        moveTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        lineTo(p3.x, p3.y)
                        lineTo(p4.x, p4.y)
                        close()
                    }
                    drawPath(path, color)
                }
            }
        }
    }
}

// ---------- Mini-Vorschauen & Einstellungen ----------

@Composable
internal fun MiniBars(filled: Color, track: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i -> Box(Modifier.width(22.dp).height(6.dp).background(if (i == 0) filled else track, CircleShape)) }
    }
}

@Composable
internal fun MiniRing(filled: Color, track: Color) {
    Canvas(Modifier.size(34.dp)) {
        val s = 3.dp.toPx()
        val inset = s / 2f
        val sz = Size(size.width - s, size.height - s)
        val gap = 14f
        val sweep = (360f / 3f) - gap
        repeat(3) { i ->
            drawArc(
                color = if (i == 0) filled else track,
                startAngle = -90f + gap / 2f + i * 120f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = sz,
                style = Stroke(s, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun MiniConstellation(filled: Color, track: Color) {
    Canvas(Modifier.width(48.dp).height(24.dp)) {
        // Cassiopeia's W, drawn small.
        val pts = listOf(.05f to .30f, .28f to .85f, .50f to .50f, .72f to .90f, .95f to .20f).map { Offset(it.first * size.width, it.second * size.height) }
        for (i in 0 until 4) dottedLine(if (i < 2) filled else track, pts[i], pts[i + 1], .6.dp.toPx(), 3.dp.toPx())
        pts.forEachIndexed { i, p -> drawCircle(if (i < 3) filled else track, (if (i < 3) 2.2f else 1.6f).dp.toPx(), p) }
    }
}

@Composable
internal fun MiniPlant(filled: Color, track: Color) {
    Canvas(Modifier.width(30.dp).height(28.dp)) {
        val cx = size.width / 2f
        var h = 2.dp.toPx()
        while (h < size.height - 2.dp.toPx()) { drawCircle(if (h < size.height * .7f) filled else track, 1.dp.toPx(), Offset(cx, size.height - h)); h += 3.dp.toPx() }
        listOf(-1f to .35f, 1f to .55f).forEach { (side, y) ->
            for (k in 1..3) drawCircle(filled, 1.1.dp.toPx(), Offset(cx + side * k * 3.5.dp.toPx(), size.height * (1f - y) - k * 1.5.dp.toPx()))
        }
    }
}

@Composable
internal fun MiniHistoryDots(filled: Color, track: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(2) { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(4) { c ->
                    val active = (r == 0 && c < 3) || (r == 1 && c == 1)
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(if (active) filled else track, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiniHistoryCalendar(filled: Color, track: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(2) { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(4) { c ->
                    val active = (r == 0 && c < 3) || (r == 1 && c == 1)
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(if (active) filled else track)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProgressStyleTile(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    preview: @Composable (Color, Color) -> Unit
) {
    val fg = if (selected) Bg else White
    Surface(
        modifier = modifier.height(86.dp).clickable(onClick = onClick),
        color = if (selected) White else Panel2,
        shape = NpRadius.Medium
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            preview(if (selected) Bg else White, if (selected) Color(0xFFB5B4AF) else npNeutral(0xFF4A4A4A))
            Spacer(Modifier.height(10.dp))
            Text(label, color = fg, fontSize = NpType.Body, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)
        }
    }
}

@Composable
internal fun WinterSnowSettings(mode: WinterSnowMode, onModeChange: (WinterSnowMode) -> Unit) {
    val german = npLocale().language == "de"
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(npString(R.string.np_0d3ca969fdf9), color = White,
                fontSize = NpType.BodyLarge, fontWeight = FontWeight.Medium)
            Text(
                npString(R.string.np_8cea63e0110b),
                color = Muted, fontSize = NpType.Caption, lineHeight = 16.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val choices = listOf(
                    WinterSnowMode.AUTO to "Auto",
                    WinterSnowMode.ON to npString(R.string.np_99690d58d4ab),
                    WinterSnowMode.OFF to npString(R.string.np_6997e3eb2872)
                )
                choices.forEach { (choice, label) ->
                    ChoiceChip(label, mode == choice, Modifier.weight(1f)) { onModeChange(choice) }
                }
            }
        }
    }
}

@Composable
internal fun WinterSnowOverlay(glyphStyle: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "winter_snow")
    // Each particle completes an integer number of passes per loop, so the loop joins cleanly.
    val time = transition.animateFloat(
        initialValue = 0f, targetValue = 120f,
        animationSpec = infiniteRepeatable(animation = tween(120_000, easing = LinearEasing)),
        label = "snow_drift"
    )
    val ink = White
    val darkBackground = Bg.luminance() < .5f
    val bandHeight = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() } + 140.dp
    Canvas(modifier.fillMaxWidth().height(bandHeight).clipToBounds()) {
        val elapsed = time.value
        val margin = 12.dp.toPx()
        val usableWidth = (size.width - margin * 2f).coerceAtLeast(0f)
        // Ndot flakes are dot clusters and read fainter than strokes, so they get more, bigger, brighter flakes.
        val flakeCount = if (glyphStyle) 17 else 13
        for (index in 0 until flakeCount) {
            val duration = when (index % 4) { 0 -> 12f; 1 -> 15f; 2 -> 20f; else -> 24f }
            val fall = (elapsed / duration + (index * .381966f) % 1f) % 1f
            val fade = minOf(fall / .15f, (1f - fall) / .30f, 1f)
            val alpha = if (glyphStyle) { if (darkBackground) .42f else .30f } else { if (darkBackground) .28f else .20f }
            val tint = ink.copy(alpha = fade * alpha)
            val radius = (2.7f + (index % 4) * .55f).dp.toPx() * (if (glyphStyle) 1.15f else 1f)
            val wave = elapsed / 120f * (2f * Math.PI.toFloat())
            val x = margin + usableWidth * ((index * .618034f + .13f) % 1f) +
                sin(wave * (13 + index % 4) + index) * 7.dp.toPx()
            val y = fall * (size.height + radius * 2f) - radius
            val middle = Offset(x, y)
            val turn = if (glyphStyle) index * .23f else wave * (2 + index % 3) + index * .31f
            val strokeWidth = .65.dp.toPx()
            val dotRadius = (radius * .17f).coerceAtLeast(.7.dp.toPx())
            if (glyphStyle) drawCircle(tint, dotRadius, middle)
            for (arm in 0 until 6) {
                val angle = turn + arm * (Math.PI.toFloat() / 3f)
                val ray = Offset(cos(angle), sin(angle))
                if (glyphStyle) {
                    drawCircle(tint, dotRadius, middle + ray * (radius * .51f))
                    drawCircle(tint, dotRadius, middle + ray * radius)
                } else {
                    drawLine(tint, middle, middle + ray * radius, strokeWidth, StrokeCap.Round)
                    val branch = middle + ray * (radius * .66f)
                    for (side in -1..1 step 2) {
                        val fork = angle + side * .74f
                        val end = branch + Offset(cos(fork), sin(fork)) * (radius * .37f)
                        drawLine(tint, branch, end, strokeWidth, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetupScreen(
    ndot: FontFamily,
    rules: List<Rule>,
    useDotHeadings: Boolean,
    onHeadingStyleChange: (Boolean) -> Unit,
    progressStyle: String,
    animateCount: Boolean,
    onAnimateCountChange: (Boolean) -> Unit,
    rewardSounds: Boolean,
    onRewardSoundsChange: (Boolean) -> Unit,
    constellation: Int,
    flower: Int,
    onConstellationShift: (Boolean) -> Unit,
    onProgressStyleChange: (String) -> Unit,
    historyDots: Boolean,
    onHistoryStyleChange: (Boolean) -> Unit,
    winterSnowMode: WinterSnowMode,
    seasons: NpSeasonState,
    onWinterSnowModeChange: (WinterSnowMode) -> Unit,
    testMode: Boolean,
    onTestModeChange: (Boolean) -> Unit,
    onMove: (Int, Int) -> Unit,
    onEdit: (Rule) -> Unit,
    onAdd: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val today = LocalDate.now()
    val density = LocalDensity.current
    val latestRules by rememberUpdatedState(rules)
    val latestOnMove by rememberUpdatedState(onMove)
    val settleScope = rememberCoroutineScope()
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableFloatStateOf(with(density) { 68.dp.toPx() }) }
    val itemSpacingPx = with(density) { 10.dp.toPx() }

    val draggedFromIndex = remember(draggedId, rules) {
        draggedId?.let { id -> rules.indexOfFirst { it.id == id }.takeIf { it >= 0 } }
    }
    val targetDropIndex = remember(draggedFromIndex, dragOffsetY, itemHeightPx, rules.size) {
        if (draggedFromIndex == null) null
        else {
            val step = (itemHeightPx + itemSpacingPx).coerceAtLeast(1f)
            val deltaSlots = (dragOffsetY / step).roundToInt()
            (draggedFromIndex + deltaSlots).coerceIn(0, rules.lastIndex)
        }
    }

    Screen(ndot, npString(R.string.np_b0bae95080a9), npString(R.string.np_5fbb9f0b064b),
        npString(R.string.np_b86312ffdb86), headerGap = 8.dp) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(npString(R.string.np_2af464a2d2d7), color = Muted, fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 1.7.sp)
            val addLabel = npString(R.string.np_d3f17f2059da)
            IconButton(
                onClick = npHapticClick(onAdd),
                modifier = Modifier.size(48.dp).semantics { contentDescription = addLabel }
            ) {
                Box(Modifier.size(36.dp).background(White, CircleShape), contentAlignment = Alignment.Center) {
                    WeeklyStepGlyph(Bg, plus = true)
                }
            }
        }

        if (rules.isEmpty()) {
            Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                EmptyState(npString(R.string.np_adf9b9b52535), Modifier.padding(18.dp))
            }
        } else {
            rules.forEachIndexed { index, rule -> key(rule.id) {
                val isDragging = draggedId == rule.id
                // Restabstand zwischen Finger und Zielplatz, gleitet nach dem Loslassen auf 0.
                val settleY = remember { Animatable(0f) }
                val stepPx = itemHeightPx + itemSpacingPx

                val targetShiftPx = when {
                    isDragging || draggedFromIndex == null || targetDropIndex == null -> 0f
                    draggedFromIndex < targetDropIndex && index in (draggedFromIndex + 1)..targetDropIndex -> -stepPx
                    draggedFromIndex > targetDropIndex && index in targetDropIndex until draggedFromIndex -> stepPx
                    else -> 0f
                }
                // Nach dem Ablegen springen die Nachbarn sofort zurück: das Layout hat sie bereits umsortiert.
                val animatedShiftY by animateFloatAsState(
                    targetValue = targetShiftPx,
                    animationSpec = if (draggedId == null) snap() else tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "reorder_shift"
                )

                Surface(
                    color = if (isDragging) Panel2 else Panel,
                    shape = NpRadius.Medium,
                    shadowElevation = if (isDragging) 12.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .onSizeChanged { size ->
                            if (size.height > 0) itemHeightPx = size.height.toFloat()
                        }
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else (if (draggedId == null) 0f else animatedShiftY) + settleY.value
                            scaleX = if (isDragging) 1.025f else 1f
                            scaleY = if (isDragging) 1.025f else 1f
                        }
                        .pointerInput(rule.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    settleScope.launch(start = CoroutineStart.UNDISPATCHED) { settleY.snapTo(0f) }
                                    draggedId = rule.id
                                    dragOffsetY = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragEnd = {
                                    val fromIdx = latestRules.indexOfFirst { it.id == rule.id }
                                    if (fromIdx >= 0) {
                                        val step = (itemHeightPx + itemSpacingPx).coerceAtLeast(1f)
                                        val toIdx = (fromIdx + (dragOffsetY / step).roundToInt()).coerceIn(0, latestRules.lastIndex)
                                        val residual = dragOffsetY - (toIdx - fromIdx) * step
                                        settleScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            settleY.snapTo(residual)
                                            settleY.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
                                        }
                                        if (toIdx != fromIdx) {
                                            latestOnMove(fromIdx, toIdx)
                                        }
                                    }
                                    draggedId = null
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    val residual = dragOffsetY
                                    settleScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        settleY.snapTo(residual)
                                        settleY.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
                                    }
                                    draggedId = null
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetY += dragAmount.y
                                }
                            )
                        }
                ) {
                    // Tap opens the editor (delete lives there, with a confirmation); long press drags.
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onEdit(rule) }
                            .heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(rule.name, color = White, fontSize = NpType.BodyLarge)
                            Spacer(Modifier.height(2.dp))
                            Text(scheduleLabel(rule), color = Muted, fontSize = NpType.Caption)
                        }
                    }
                }
            } }
        }

        if (rules.size > 1) {
            Text(
                npString(R.string.np_3839958189dd),
                color = Muted,
                fontSize = NpType.Caption,
                modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp)
            )
        }

        SectionLabel(npString(R.string.np_b8331e795763), topPadding = 24.dp, bottomPadding = 10.dp)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(npString(R.string.np_29db02be308f), fontSize = NpType.BodyLarge, color = White, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(npString(R.string.np_ed3994287ff4), fontSize = NpType.Caption, color = Muted, lineHeight = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to npString(R.string.np_2cc58a112d0a), true to npString(R.string.np_db4262bdee36)).forEach { (dot, label) ->
                            Surface(
                                modifier = Modifier.weight(1f).clickable { onHeadingStyleChange(dot) },
                                color = if (useDotHeadings == dot) White else Panel2,
                                shape = NpRadius.Small
                            ) {
                                Text(
                                    text = (if (useDotHeadings == dot) "✓  " else "") + label,
                                    color = if (useDotHeadings == dot) Bg else White,
                                    fontSize = NpType.Body,
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    DisplayTitle(npString(R.string.np_42c1112fd679), ndot, fontSize = NpType.Headline)
                }
            }
            NPlannerColorModeSettings()
            Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(npString(R.string.np_27afe8e47ea3), fontSize = NpType.BodyLarge, color = White, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(npString(R.string.np_e35fa12ca640), fontSize = NpType.Caption, color = Muted, lineHeight = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    val styleTiles: List<Triple<String, String, @Composable (Color, Color) -> Unit>> = listOf<Triple<String, String, @Composable (Color, Color) -> Unit>>(
                        Triple("bars", npString(R.string.np_e51bd6be1fe7)) { fg, track -> MiniBars(fg, track) },
                        Triple("orbit", npString(R.string.np_78ba515b2614)) { fg, track -> MiniRing(fg, track) },
                        Triple("stars", npString(R.string.np_dc7da3b779f6)) { fg, track -> MiniConstellation(fg, track) },
                        Triple("plant", npString(R.string.np_481023b600b2)) { fg, track -> MiniPlant(fg, track) }) +
                        // Easter basket / sundae can be picked only while their season runs (or is forced in the developer options).
                        listOfNotNull(seasons.availableGauge(today)?.let { season ->
                            Triple<String, String, @Composable (Color, Color) -> Unit>(season.styleKey, npString(season.label)) { fg, track ->
                                if (season == NpSeason.EASTER) MiniEasterBasket(fg, track) else MiniSundae(fg, track)
                            }
                        })
                    val activeGauge = seasons.gauge(today)?.styleKey
                    // Unknown stored values fall back to bars, so exactly one tile is always selected.
                    val selectedStyle = activeGauge ?: progressStyle.takeIf { s -> styleTiles.any { it.first == s } } ?: "bars"
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        styleTiles.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { (key, label, preview) ->
                                    ProgressStyleTile(label, selectedStyle == key, Modifier.weight(1f), {
                                        val seasonal = npSeasonForStyle(key) != null
                                        seasons.useGauge(today, seasonal)
                                        if (!seasonal) onProgressStyleChange(key)
                                    }, preview)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val german = npLocale().language == "de"
                        val animationLabel = npString(R.string.np_385486d5bc36)
                        Text(animationLabel, color = White, fontSize = NpType.Body,
                            modifier = Modifier.weight(1f).padding(end = 8.dp))
                        Switch(checked = animateCount, onCheckedChange = onAnimateCountChange,
                            modifier = Modifier.semantics { contentDescription = animationLabel })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val soundLabel = npString(R.string.np_f3198bb4f7c9)
                        Text(soundLabel, color = White, fontSize = NpType.Body, modifier = Modifier.weight(1f).padding(end = 8.dp))
                        Switch(checked = rewardSounds, onCheckedChange = onRewardSoundsChange,
                            modifier = Modifier.semantics { contentDescription = soundLabel })
                    }
                }
            }
            Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(npString(R.string.np_418ebf21947a), fontSize = NpType.BodyLarge, color = White, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(npString(R.string.np_349e9979c0db), fontSize = NpType.Caption, color = Muted, lineHeight = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProgressStyleTile(npString(R.string.np_b6dafaa1c8b5), historyDots, Modifier.weight(1f), { onHistoryStyleChange(true) }) { fg, track -> MiniHistoryDots(fg, track) }
                        ProgressStyleTile(npString(R.string.np_33fe92f625e5), !historyDots, Modifier.weight(1f), { onHistoryStyleChange(false) }) { fg, track -> MiniHistoryCalendar(fg, track) }
                    }
                }
            }
            NPlannerLanguageSettings()
        }
        SectionLabel(npString(R.string.np_c8b0363f9a47),
            topPadding = 24.dp, bottomPadding = 10.dp)
        NPlannerDriveBackupSettings()
        SectionLabel(npString(R.string.np_9028b65aa0a5), topPadding = 24.dp, bottomPadding = 10.dp)
        WinterSnowSettings(winterSnowMode, onWinterSnowModeChange)
        NpSeasonSettings(seasons, ndot)
        NpSeasonDevSettings(seasons)
        // Developer option: switch today's motif; only offered for the styles that have one (Sternbild, Pflanze).
        if (progressStyle == "stars" || progressStyle == "plant") {
        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(npString(R.string.np_4937169313bd), color = White, fontSize = NpType.BodyLarge, fontWeight = FontWeight.Medium)
                Text(npString(if (progressStyle == "stars") npConstellations[constellation].name else npFlowers[flower].name), color = Muted, fontSize = NpType.Caption)
                FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NpDialogButton(onClick = { onConstellationShift(true) }, kind = NpButtonKind.Quiet, label = npString(R.string.np_124e06d5cf98))
                    NpDialogButton(onClick = { onConstellationShift(false) }, kind = NpButtonKind.Quiet, label = npString(R.string.np_36831f963b7b))
                }
            }
        }
        }
        // Test mode is a developer tool: hidden until the version line is tapped 7 times (stays visible while on).
        var versionTaps by remember { mutableIntStateOf(0) }
        val unlockTestMode = npActionWithHaptics(HapticStyle.CONFIRM) { versionTaps = 7 }
        if (testMode || versionTaps >= 7) {
        Spacer(Modifier.height(10.dp))
        Surface(
            color = Panel,
            shape = NpRadius.Medium,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onTestModeChange(!testMode) }
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(npString(R.string.np_4711c2206922), fontSize = NpType.BodyLarge, color = White, fontWeight = FontWeight.Medium)
                    Text(
                        if (testMode) npString(R.string.np_709bae28f41d)
                        else npString(R.string.np_05942485fc9b),
                        fontSize = NpType.Caption,
                        color = Muted
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = testMode,
                    onCheckedChange = onTestModeChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Bg,
                        checkedTrackColor = Red,
                        uncheckedThumbColor = White,
                        uncheckedTrackColor = Panel2
                    )
                )
            }
        }
        }

        HorizontalDivider(color = npNeutral(0xFF242424), modifier = Modifier.padding(top = 20.dp))
        Text(
            "${npString(R.string.np_69a89741235d)} $NPLANNER_VERSION",
            color = npNeutral(0xFFB6B6B6),
            fontFamily = FontFamily.Default,
            fontSize = NpType.Caption,
            letterSpacing = 1.3.sp,
            modifier = Modifier.fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    if (versionTaps < 7 && ++versionTaps == 7) unlockTestMode()
                }
                .padding(top = 16.dp, bottom = 10.dp),
            textAlign = TextAlign.Center
        )
    }
}

/** Compact pill for filter rows: white when active, panel grey otherwise. */
@Composable
internal fun NpFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.height(36.dp).clip(RoundedCornerShape(percent = 50)).background(if (selected) White else Panel)
        .semantics { this.selected = selected }
        .clickable(role = Role.Button, onClick = npHapticClick(onClick)).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center) {
        Text(label, color = if (selected) Bg else White, fontSize = NpType.Caption,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
    }
}

@Composable
internal fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = if (selected) onClick else npHapticClick(onClick)),
        color = if (selected) White else Panel2,
        shape = NpRadius.Small
    ) {
        Box(Modifier.heightIn(min = 44.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                color = if (selected) Bg else White,
                fontSize = NpType.Body,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun TimeBox(label: String, minutes: Int, ndot: FontFamily, modifier: Modifier, onClick: () -> Unit) {
    Surface(modifier = modifier.clickable(onClick = npHapticClick(onClick)), color = Panel2, shape = NpRadius.Medium) {
        Column(Modifier.padding(horizontal = 19.dp, vertical = 14.dp)) {
            Text(label, color = Muted, fontSize = NpType.Caption)
            DisplayTitle(fmt(minutes), ndot, Modifier.padding(top = 4.dp), NpType.Headline)
        }
    }
}

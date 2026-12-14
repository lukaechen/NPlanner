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

internal data class HistoricalTask(val name: String, val done: Int, val target: Int, val optional: Boolean)

internal data class CalendarWeeklyEntry(
    val id: String?, val name: String, val count: Int, val target: Int,
    val checked: Boolean, val paused: Boolean
) {
    fun toSnapshotJson(): JSONArray = JSONArray().put(name).put(count).put(target).put(1).put(
        JSONObject().put("kind", "weekly").put("id", id).put("checked", checked).put("paused", paused)
    )
}

internal data class DaySnapshot(
    val date: LocalDate,
    val done: Int,
    val total: Int,
    val dailyRules: List<Rule>,
    val weeklyEntries: List<CalendarWeeklyEntry>,
    val historicalTasks: List<HistoricalTask> = emptyList()
) {
    val state: DayCompletionState
        get() = when {
            total > 0 && done >= total -> DayCompletionState.ALL
            done > 0 || weeklyEntries.any { it.checked } -> DayCompletionState.PARTIAL
            else -> DayCompletionState.NONE
        }
}

/** [ratio] = share of required goals done (0..1), used for the history intensity ramp. */
internal data class HistoryDay(val date: LocalDate, val state: DayCompletionState, val ratio: Float = 0f) {
    val level: Int get() = when (state) {
        DayCompletionState.ALL -> 4
        DayCompletionState.NONE -> 0
        DayCompletionState.PARTIAL -> when { ratio >= .67f -> 3; ratio >= .34f -> 2; else -> 1 }
    }
}

/** Five-step monochrome ramp: nothing done (0) up to all required goals (4). Red stays reserved for today. */
internal fun historyLevelColor(level: Int): Color = when (level) {
    4 -> White
    // Partial days stay clearly below white, so complete days stand out.
    3 -> npNeutral(0xFF828282)
    2 -> npNeutral(0xFF5E5E5E)
    1 -> npNeutral(0xFF404040)
    else -> npNeutral(0xFF2B2B2B)
}

internal enum class DayCompletionState { ALL, PARTIAL, NONE }

@Composable
internal fun DisplayTitle(
    text: String,
    ndot: FontFamily,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = NpType.Display
) {
    // Ndot lacks Ä/ä/ß: such titles (e.g. user-named exercises) use the classic font as a whole.
    val useDot = LocalDotHeadings.current && !text.npNeedsClassicFont()
    Text(
        text = text,
        modifier = modifier,
        color = White,
        fontFamily = if (useDot) ndot else LocalClassicHeadings.current,
        fontWeight = if (useDot) FontWeight.Normal else FontWeight.Light,
        fontSize = fontSize,
        lineHeight = fontSize * 1.12f,
        letterSpacing = if (useDot) 1.sp else (-0.8).sp
    )
}

@Composable
internal fun DisplayCount(
    done: Int, total: Int, ndot: FontFamily, fontSize: TextUnit, animate: Boolean = false
) {
    val useDot = LocalDotHeadings.current
    val family = if (useDot) ndot else LocalClassicHeadings.current
    val weight = if (useDot) FontWeight.Normal else FontWeight.Light
    val spacing = if (useDot) 1.sp else (-0.8).sp
    val digitSlots = maxOf(1, total.toString().length, done.toString().length)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The classic font needs its natural line metrics before the slots are clipped.
    val digitStyle = TextStyle(fontFamily = family, fontWeight = weight, fontSize = fontSize,
        lineHeight = if (useDot) fontSize else TextUnit.Unspecified,
        letterSpacing = spacing, fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = !useDot))
    val slashStyle = digitStyle.copy(letterSpacing = 0.sp)
    val numberWidth = with(density) {
        ('0'..'9').maxOf { measurer.measure(it.toString(), style = digitStyle, maxLines = 1).size.width }
            .times(digitSlots).toDp() + 2.dp
    }
    val slashWidth = with(density) {
        measurer.measure("/", style = slashStyle, maxLines = 1).size.width.toDp() +
            fontSize.toPx().toDp() * (if (useDot) .30f else .14f)
    }
    val verticalInset = if (useDot) 0.dp else 2.dp
    // Total and slash: 0x7A gives 4.7:1 on dark and 3.5:1 on light background (0x5A was 2.9 / 2.3).
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Box(Modifier.width(numberWidth).clipToBounds().padding(vertical = verticalInset),
            contentAlignment = Alignment.CenterEnd) {
            CountWheelNumber(done, White, digitStyle, animate, Alignment.CenterEnd)
        }
        Box(Modifier.width(slashWidth).clipToBounds().padding(vertical = verticalInset),
            contentAlignment = Alignment.Center) {
            Text("/", color = npNeutral(0xFF7A7A7A), style = slashStyle, maxLines = 1, softWrap = false)
        }
        Box(Modifier.width(numberWidth).clipToBounds().padding(vertical = verticalInset),
            contentAlignment = Alignment.CenterStart) {
            CountWheelNumber(total, npNeutral(0xFF7A7A7A), digitStyle, animate, Alignment.CenterStart)
        }
    }
}

@Composable
internal fun CountWheelNumber(
    number: Int, color: Color, style: TextStyle, animate: Boolean, alignment: Alignment
) {
    if (!animate) {
        Text(number.toString(), color = color, style = style, maxLines = 1, softWrap = false)
        return
    }
    var current by remember { mutableIntStateOf(number) }
    var outgoing by remember { mutableIntStateOf(number) }
    val position = remember { Animatable(1f) }
    LaunchedEffect(number) {
        if (number != current) {
            outgoing = current
            current = number
            position.snapTo(0f)
            position.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
    }
    val direction = if (current >= outgoing) 1f else -1f
    Box(Modifier.clearAndSetSemantics { contentDescription = number.toString() }, contentAlignment = alignment) {
        if (current != outgoing && position.value < 1f) {
            Text(outgoing.toString(), color = color, style = style, maxLines = 1, softWrap = false,
                modifier = Modifier.graphicsLayer {
                    val fraction = position.value
                    translationY = -direction * size.height * .57f * fraction
                    rotationX = direction * 24f * fraction
                    cameraDistance = 32.dp.toPx()
                    alpha = 1f - fraction
                })
        }
        Text(current.toString(), color = color, style = style, maxLines = 1, softWrap = false,
            modifier = Modifier.graphicsLayer {
                val remaining = 1f - position.value
                translationY = direction * size.height * .57f * remaining
                rotationX = -direction * 24f * remaining
                cameraDistance = 32.dp.toPx()
                alpha = position.value
            })
    }
}

@Composable
internal fun Screen(
    ndot: FontFamily,
    eyebrow: String,
    title: String,
    subtitle: String,
    scrollable: Boolean = true,
    compactHeader: Boolean = false,
    headerGap: Dp = if (compactHeader) 8.dp else 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .padding(horizontal = 22.dp)
        .padding(top = if (compactHeader) 8.dp else 12.dp)
    Column(if (scrollable) base.imePadding().verticalScroll(LocalPageScroll.current ?: rememberScrollState()) else base) {
        NpEyebrow(eyebrow)
        DisplayTitle(
            text = title,
            ndot = ndot,
            modifier = Modifier.padding(top = if (compactHeader) 4.dp else 7.dp),
            fontSize = NpType.Display
        )
        Text(subtitle, color = Muted, fontSize = NpType.Body)
        Spacer(Modifier.height(headerGap))
        content()
        if (scrollable) FloatingNavScrollClearance()
    }
}

@Composable
internal fun FloatingNavScrollClearance() {
    // Scrollable space, never a fixed strip over the page.
    val systemBottom = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    Spacer(Modifier.height(maxOf(24.dp, systemBottom + 8.dp) + 62.dp + 12.dp))
}

internal data class TodayProgress(val done: Int, val total: Int) {
    val complete: Boolean get() = total > 0 && done == total
}

// Only the mandatory entries shown in Today's progress count towards its celebration.
// A weekly goal requires today's checkmark, not completion of the whole week.
internal fun calculateTodayProgress(
    daily: List<Rule>,
    weekly: List<Rule>,
    count: (Rule) -> Int,
    checkedToday: (Rule) -> Boolean,
    pausedToday: (Rule) -> Boolean
): TodayProgress {
    val mandatoryDaily = daily.filterNot { it.optional }
    val mandatoryWeekly = weekly.filter { !it.optional && (checkedToday(it) || pausedToday(it) || count(it) < totalOf(it)) }
    return TodayProgress(
        done = mandatoryDaily.count { count(it) >= totalOf(it) } + mandatoryWeekly.count { checkedToday(it) || pausedToday(it) },
        total = mandatoryDaily.size + mandatoryWeekly.size
    )
}

@Composable
internal fun TodayScreen(
    ndot: FontFamily,
    date: LocalDate,
    rules: List<Rule>,
    weekly: List<Rule>,
    count: (Rule) -> Int,
    doneTodayWeekly: (Rule) -> Boolean,
    pausedTodayWeekly: (Rule) -> Boolean,
    onToggleWeeklyPause: (Rule) -> Unit,
    testMode: Boolean,
    onStepWeeklyRule: (Rule, Int) -> Unit,
    onToggle: (Rule) -> Unit,
    nowMin: Int,
    progressStyle: String,
    constellation: Int,
    flower: Int,
    animateCount: Boolean,
    tick: Int
) {
    val mandatoryDaily = remember(rules) { rules.filterNot { it.optional } }
    val optionalDaily = remember(rules) { rules.filter { it.optional } }

    val todayProgress = remember(rules, weekly, date, tick) {
        calculateTodayProgress(rules, weekly, count, doneTodayWeekly, pausedTodayWeekly)
    }
    val totalToday = todayProgress.total
    val doneToday = todayProgress.done
    val open = totalToday - doneToday
    var completionAnimationKey by remember { mutableIntStateOf(0) }
    var wasComplete by remember { mutableStateOf(false) }
    LaunchedEffect(doneToday, totalToday) {
        val complete = totalToday > 0 && doneToday >= totalToday
        if (complete && !wasComplete) completionAnimationKey++
        wasComplete = complete
    }
    val next = remember(mandatoryDaily, date, tick, nowMin) {
        mandatoryDaily
            .filter { count(it) < totalOf(it) }
            .mapNotNull { r -> nextTime(r, count(r))?.let { t -> r to t } }
            .filter { it.second >= nowMin }
            .minByOrNull { it.second }
    }
    val status = when {
        open == 0 -> npString(R.string.np_d0e1ef5286dc)
        next != null -> npString(R.string.np_9886f3aa23b9 , fmt(next.second), next.first.name)
        else -> npString(R.string.np_8ad305b002c2 , open, if (open == 1) npString(R.string.np_bc96c191b7dd) else npString(R.string.np_72062a54a368))
    }

    Screen(
        ndot = ndot,
        eyebrow = npString(R.string.np_6354d998d12d),
        title = npString(R.string.np_2ae2ac311151),
        subtitle = date.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", npLocale())),
        scrollable = false,
        headerGap = 6.dp
    ) {
        when (progressStyle) {
            "orbit" -> ProgressOrbit(doneToday, totalToday, status, ndot, animateCount)
            "stars", "plant", "easter", "summer" -> {
                when (progressStyle) {
                    "stars" -> ProgressConstellation(doneToday, totalToday, ndot, animateCount, constellation)
                    "easter" -> ProgressEasterBasket(doneToday, totalToday, ndot, animateCount)
                    "summer" -> ProgressSundae(doneToday, totalToday, ndot, animateCount)
                    else -> ProgressPlant(doneToday, totalToday, ndot, animateCount, flower)
                }
                Text(status, color = Muted, fontSize = NpType.Body, modifier = Modifier.padding(top = 12.dp))
            }
            else -> {
            ProgressBars(doneToday, totalToday, ndot, animateCount)
            Text(status, color = Muted, fontSize = NpType.Body, modifier = Modifier.padding(top = 12.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (doneToday == totalToday) {
                AnimatedContent(targetState = completionAnimationKey, label = "day_complete_text") {
                    Column(Modifier.fillMaxWidth().padding(top = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        DisplayTitle(npString(R.string.np_1c4b1bd8a17f), ndot, fontSize = NpType.Headline)
                        Text(npString(R.string.np_eef51c581083), color = Muted, fontSize = NpType.Body,
                            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                    }
                }
            } else if (mandatoryDaily.isNotEmpty()) {
                SectionLabel(
                    npString(R.string.np_c710983cc05f),
                    topPadding = 26.dp,
                    bottomPadding = 12.dp
                )
                Column(Modifier.clip(NpRadius.Medium).background(Panel)) {
                    mandatoryDaily.forEachIndexed { index, rule ->
                        val c = count(rule)
                        val total = totalOf(rule)
                        val subtitle = when (rule.kind) {
                            RuleKind.INTERVAL -> npString(R.string.np_71f872465895, everyLabel(rule.everyMin), c, total)
                            RuleKind.ONE_TIME -> scheduleLabel(rule)
                            else -> dayLabel(rule.days)
                        }
                        val chip = when (rule.kind) {
                            RuleKind.FIXED -> fmt(rule.timeMin)
                            RuleKind.INTERVAL -> rule.slots().getOrNull(c)?.let { fmt(it) }
                            else -> null
                        }
                        key(rule.id) {
                            TaskRow(
                                rule = rule,
                                checked = c >= total,
                                subtitle = subtitle,
                                chip = chip,
                                chipHighlight = next?.first === rule
                            ) { onToggle(rule) }
                        }
                        if (index < mandatoryDaily.lastIndex) {
                            HorizontalDivider(color = npNeutral(0xFF282828), modifier = Modifier.padding(start = 64.dp))
                        }
                    }
                }
            }

            if (optionalDaily.isNotEmpty()) {
                SectionLabel(
                    npString(R.string.np_f16dba575b22),
                    topPadding = 20.dp,
                    bottomPadding = 10.dp
                )
                Column(Modifier.clip(NpRadius.Medium).background(Panel)) {
                    optionalDaily.forEachIndexed { index, rule ->
                        val c = count(rule)
                        val total = totalOf(rule)
                        val subtitle = when (rule.kind) {
                            RuleKind.INTERVAL -> npString(R.string.np_abcb9e72e069, npString(R.string.np_71f872465895, everyLabel(rule.everyMin), c, total))
                            RuleKind.ONE_TIME -> npString(R.string.np_abcb9e72e069, scheduleLabel(rule))
                            else -> npString(R.string.np_abcb9e72e069, dayLabel(rule.days))
                        }
                        val chip = when (rule.kind) {
                            RuleKind.FIXED -> fmt(rule.timeMin)
                            RuleKind.INTERVAL -> rule.slots().getOrNull(c)?.let { fmt(it) }
                            else -> null
                        }
                        key(rule.id) {
                            TaskRow(
                                rule = rule,
                                checked = c >= total,
                                subtitle = subtitle,
                                chip = chip,
                                chipHighlight = false
                            ) { onToggle(rule) }
                        }
                        if (index < optionalDaily.lastIndex) {
                            HorizontalDivider(color = npNeutral(0xFF282828), modifier = Modifier.padding(start = 64.dp))
                        }
                    }
                }
            }

            if (weekly.isNotEmpty()) {
                WeeklyCard(
                    weekly = weekly,
                    tick = tick,
                    ruleCount = count,
                    doneTodayWeekly = doneTodayWeekly,
                    pausedTodayWeekly = pausedTodayWeekly,
                    onToggleWeeklyPause = onToggleWeeklyPause,
                    testMode = testMode,
                    onStepRule = onStepWeeklyRule
                )
            }
            FloatingNavScrollClearance()
        }
    }
}

@Composable
internal fun ProgressBars(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean) {
    // One animated value, read only while drawing: the bar animates without recomposing anything.
    val fill = remember { Animatable(done.toFloat()) }
    LaunchedEffect(done) { fill.animateTo(done.toFloat(), NpFollowSpring) }
    val completed = total > 0 && done >= total
    val celebration = remember { Animatable(1f) }
    LaunchedEffect(completed) { if (completed) { celebration.snapTo(0f); celebration.animateTo(1f, tween(2750, easing = LinearEasing)) } }
    val glow = rememberStepGlow(done)
    val ink = White
    val accent = Red
    val track = npNeutral(0xFF2A2A2A)
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            DisplayCount(done, total, ndot, NpType.Hero, animate = animateCount)
            Text(if (completed) npString(R.string.np_595b69683dcf) else npString(R.string.np_71f43d0f0475), color = Muted, fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 2.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        Spacer(Modifier.height(16.dp))
        Canvas(Modifier.fillMaxWidth().height(38.dp)) {
            val n = total.coerceAtLeast(1)
            val gap = (if (n > 10) 4.dp else 6.dp).toPx()
            val h = 10.dp.toPx()
            val segW = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
            val top = (size.height - h) / 2f
            val corner = CornerRadius(minOf(h, segW) / 2f)
            val lit = if (total == 0) n.toFloat() else fill.value
            val c = celebration.value
            val g = glow.value
            repeat(n) { i ->
                val left = i * (segW + gap)
                if (g < 1f && i == done - 1) {
                    // Soft halo around the segment that was just filled.
                    val grow = 2.dp.toPx() + 6.dp.toPx() * g
                    drawRoundRect(ink.copy(alpha = (1f - g) * .28f), Offset(left - grow, top - grow),
                        Size(segW + grow * 2, h + grow * 2), CornerRadius(minOf(h, segW) / 2f + grow))
                }
                val f = (lit - i).coerceIn(0f, 1f)
                val color = if (completed && c < .88f) {
                    val phase = ((c * 8f - i * .46f) % 2f + 2f) % 2f
                    androidx.compose.ui.graphics.lerp(ink, accent, if (phase < 1f) phase else 2f - phase)
                } else ink
                drawRoundRect(track, Offset(left, top), Size(segW, h), corner)
                if (f > 0f) {
                    // Continuous fill inside the segment: no stepping, smooth at any frame rate.
                    clipRect(left, top, left + segW * f, top + h) {
                        drawRoundRect(color, Offset(left, top), Size(segW, h), corner)
                    }
                }
            }
            if (completed && c < .82f) {
                val burst = ((c - .18f) / .58f).coerceIn(0f, 1f)
                repeat(20) { i ->
                    val base = (i + .5f) / 20f
                    val stagger = (i % 5) * .04f
                    val q = ((burst - stagger) / (1f - stagger)).coerceIn(0f, 1f)
                    if (q > 0f && q < 1f) {
                        val dir = if (i % 2 == 0) -1f else 1f
                        val x = size.width * base + sin(i * 2.1).toFloat() * q * 8.dp.toPx()
                        val y = size.height / 2 + dir * (5.dp.toPx() + q * 14.dp.toPx())
                        if (i % 4 == 0) drawRoundRect(accent.copy(alpha = 1f - q), Offset(x - 3.dp.toPx(), y), Size(6.dp.toPx(), 2.dp.toPx()), CornerRadius(1.dp.toPx()))
                        else drawCircle(ink.copy(alpha = 1f - q), if (i % 3 == 0) 1.8.dp.toPx() else 1.1.dp.toPx(), Offset(x, y))
                    }
                }
            }
        }
    }
}
/** Progress fill follows taps with a spring: a new tap mid-animation keeps the current speed instead of restarting. */
internal val NpFollowSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

/** 0 to 1 after each newly finished goal (1 = idle); drives a short glow on the new piece of progress. */
@Composable
internal fun rememberStepGlow(done: Int): Animatable<Float, AnimationVector1D> {
    val glow = remember { Animatable(1f) }
    var previous by remember { mutableIntStateOf(done) }
    LaunchedEffect(done) {
        val grew = done > previous
        previous = done
        if (grew) { glow.snapTo(0f); glow.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
    }
    return glow
}

/** Shared state for the two goal-based styles: animated fill (in goals) and a one-shot completion animation. */
@Composable
internal fun rememberGoalProgress(done: Int, total: Int): Pair<Animatable<Float, AnimationVector1D>, Animatable<Float, AnimationVector1D>> {
    val fill = remember { Animatable(done.toFloat()) }
    LaunchedEffect(done) { fill.animateTo(done.toFloat(), NpFollowSpring) }
    val complete = total > 0 && done >= total
    val celebration = remember { Animatable(1f) }
    var previouslyComplete by remember { mutableStateOf(complete) }
    LaunchedEffect(complete) {
        // Plays only when the last goal is ticked off, not every time the page opens.
        val justCompleted = complete && !previouslyComplete
        previouslyComplete = complete
        if (justCompleted) { celebration.snapTo(0f); celebration.animateTo(1f, tween(2200, easing = LinearEasing)) }
        else celebration.snapTo(1f)
    }
    return fill to celebration
}

@Composable
internal fun GoalProgressHeader(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
        DisplayCount(done, total, ndot, NpType.Hero, animate = animateCount)
        Text(if (total > 0 && done >= total) npString(R.string.np_595b69683dcf) else npString(R.string.np_71f43d0f0475), color = Muted,
            fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 2.sp, modifier = Modifier.padding(bottom = 6.dp))
    }
}

/** Index of today's constellation; [offset] comes from the developer options (next / shuffle). */
internal fun constellationFor(date: LocalDate, offset: Int): Int = Math.floorMod(date.toEpochDay() + offset, npConstellations.size.toLong()).toInt()

/** Nothing-style dotted line: small dots every few dp instead of a solid stroke. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.dottedLine(color: Color, from: Offset, to: Offset, radius: Float, gap: Float,
    progress: Float = 1f) {
    // Dots sit at fixed spots along the whole line; [progress] reveals them in order and fades the newest one in,
    // so a growing line never shifts its dots (that shifting looked choppy).
    val length = (to - from).getDistance()
    val count = (length / gap).toInt().coerceAtLeast(1)
    val reach = progress.coerceIn(0f, 1f) * count
    for (k in 0..count) {
        val a = (reach - k + 1f).coerceIn(0f, 1f)
        if (a <= 0f) break
        drawCircle(color.copy(alpha = color.alpha * a), radius * (.6f + .4f * a), from + (to - from) * (k / count.toFloat()))
    }
}

/** Constellation: the goals light up today's constellation star by star, joined by dotted lines. */
@Composable
internal fun ProgressConstellation(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean, constellation: Int) {
    val (fill, celebration) = rememberGoalProgress(done, total)
    val glow = rememberStepGlow(done)
    val complete = total > 0 && done >= total
    val shape = npConstellations[constellation.coerceIn(0, npConstellations.lastIndex)]
    // Ndot: dotted lines on a dot grid; NType: thin solid lines, no grid.
    val dotStyle = LocalDotHeadings.current
    val ink = White
    val accent = Red
    val track = npNeutral(0xFF3A3A3A)
    Column(Modifier.fillMaxWidth()) {
        GoalProgressHeader(done, total, ndot, animateCount)
        Text(npString(shape.name).uppercase(npLocale()), color = Muted, fontFamily = FontFamily.Default,
            fontSize = NpType.Caption, letterSpacing = 2.sp, modifier = Modifier.padding(top = 10.dp))
        Canvas(Modifier.fillMaxWidth().height(112.dp).padding(top = 6.dp)) {
            // Faint dot grid behind the stars, like a dot-matrix display.
            val grid = 12.dp.toPx()
            var gy = if (dotStyle) grid / 2f else size.height
            while (gy < size.height) { var gx = grid / 2f; while (gx < size.width) { drawCircle(track.copy(alpha = .35f), .6.dp.toPx(), Offset(gx, gy)); gx += grid }; gy += grid }
            val pad = 8.dp.toPx()
            val bh = size.height - pad * 2
            val bw = minOf(size.width - pad * 2, bh * 2.2f)
            val left = (size.width - bw) / 2f
            val pts = shape.stars.map { Offset(left + it.x * bw, pad + it.y * bh) }
            val m = pts.size
            // Goals map onto the stars by share, so any number of goals fills the whole figure.
            val lit = if (total == 0) m.toFloat() else fill.value / total.coerceAtLeast(1) * m
            fun on(i: Int) = (lit - i).coerceIn(0f, 1f)
            val dot = .9.dp.toPx()
            // Wide dot spacing: big figures (Eridanus has 30 stars) would otherwise turn into a cloud of dots.
            val gap = 7.dp.toPx()
            shape.lines.forEach { (a, b) ->
                val lo = minOf(a, b); val hi = maxOf(a, b)
                val f = if (on(lo) >= 1f) on(hi) else 0f
                if (dotStyle) {
                    dottedLine(track, pts[lo], pts[hi], dot * .8f, gap)
                    if (f > 0f) dottedLine(ink, pts[lo], pts[hi], dot, gap, f)
                } else {
                    drawLine(track, pts[lo], pts[hi], .8.dp.toPx(), StrokeCap.Round)
                    if (f > 0f) drawLine(ink, pts[lo], pts[lo] + (pts[hi] - pts[lo]) * f, 1.2.dp.toPx(), StrokeCap.Round)
                }
            }
            val head = if (complete || total == 0) -1 else lit.toInt().coerceAtMost(m - 1)
            val g = glow.value
            val newest = (lit.toInt() - 1).coerceIn(0, m - 1)
            if (g < 1f && done > 0) drawCircle(ink.copy(alpha = (1f - g) * .3f), (6f + 10f * g).dp.toPx(), pts[newest])
            pts.forEachIndexed { i, p ->
                val v = on(i)
                // Star size follows its real brightness, so the main stars carry the figure and faint ones stay small.
                val b = shape.brightness[i]
                val r = ((1.2f + 2.6f * b) * (.75f + .25f * v)).dp.toPx()
                // Everything fades instead of switching: unlit star (dot or ring) -> white star, next star red -> white.
                if (v < 1f) {
                    if (dotStyle) drawCircle(track.copy(alpha = 1f - v), (1f + 1.6f * b).dp.toPx(), p)
                    else drawCircle(track.copy(alpha = 1f - v), (1.6f + 1.6f * b).dp.toPx(), p, style = Stroke(.9.dp.toPx()))
                }
                if (i == head) {
                    drawCircle(androidx.compose.ui.graphics.lerp(accent, ink, v), maxOf(r, 3.dp.toPx()), p)
                    drawCircle(accent.copy(alpha = .4f * (1f - v)), 7.dp.toPx(), p, style = Stroke(1.dp.toPx()))
                } else if (v > 0f) {
                    drawCircle(ink.copy(alpha = v), r, p)
                }
            }
            val c = celebration.value
            if (complete && c < 1f) {
                // 1) a red spark runs from star to star, 2) every star pulses, 3) sparks leave the last star.
                val run = (c / .45f).coerceIn(0f, 1f) * (m - 1)
                val seg = run.toInt().coerceAtMost(m - 2)
                if (c < .5f) drawCircle(accent, 4.dp.toPx(), pts[seg] + (pts[seg + 1] - pts[seg]) * (run - seg))
                val pulse = ((c - .4f) / .35f).coerceIn(0f, 1f)
                if (pulse > 0f && pulse < 1f) pts.forEachIndexed { i, p ->
                    val q = ((pulse - i * .03f) / .7f).coerceIn(0f, 1f)
                    if (q > 0f && q < 1f) drawCircle(ink.copy(alpha = 1f - q), (5f + 12f * q).dp.toPx(), p, style = Stroke(1.dp.toPx()))
                }
                val burst = ((c - .55f) / .45f).coerceIn(0f, 1f)
                if (burst > 0f && burst < 1f) repeat(10) { k ->
                    val a = k * (2f * Math.PI.toFloat() / 10f)
                    drawCircle((if (k % 3 == 0) accent else ink).copy(alpha = 1f - burst), 1.6.dp.toPx(),
                        pts.last() + Offset(cos(a), sin(a)) * (6f + 26f * burst).dp.toPx())
                }
            }
        }
    }
}

/** Overshooting ease for the blooming flower. */
internal fun easeOutBack(t: Float): Float { val x = t - 1f; return 1f + 2.70158f * x * x * x + 1.70158f * x * x }

/** One flower design of the plant style: [kind] picks the head, [leaf] the leaf width, [curve] the stem's bend in dp. */
internal class NpFlower(val name: Int, val kind: Int, val leaf: Float, val curve: Float)

/** The plant style blooms in a different flower every day (same day offset as the constellation). */
internal val npFlowers = listOf(
    NpFlower(R.string.np_e96e293bf28c, 0, .26f, 5f),
    NpFlower(R.string.np_2cf8c80b4328, 1, .30f, 5f),
    NpFlower(R.string.np_e7d861bf0bde, 2, .18f, 3f),
    NpFlower(R.string.np_fd171138f16e, 3, .28f, 6f),
    NpFlower(R.string.np_0bfa84004752, 4, .38f, 4f),
    NpFlower(R.string.np_70543f6dfd83, 5, .13f, 2f))

internal fun flowerFor(date: LocalDate, offset: Int): Int = Math.floorMod(date.toEpochDay() + offset, npFlowers.size.toLong()).toInt()

/** Flower head at [head]; Ndot draws it from dots, NType with filled shapes. [bloom]/[inner] run 0..1 while opening. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFlowerHead(kind: Int, head: Offset, bloom: Float, inner: Float, sway: Float,
    dotStyle: Boolean, ink: Color, accent: Color) {
    val u = 1.dp.toPx()
    val turn = sway * .05f
    fun polar(a: Float, r: Float) = head + Offset(cos(a), sin(a)) * r
    val pi = Math.PI.toFloat()
    when (kind) {
        0 -> { // Daisy: twelve thin rays.
            repeat(12) { k ->
                val a = k * pi / 6f + turn
                if (dotStyle) listOf(5f to 1f, 8.5f to 1.2f, 12f to 1.3f).forEach { (r, d) -> drawCircle(ink, d * u * bloom, polar(a, r * u * bloom)) }
                else drawLine(ink, polar(a, 4f * u * bloom), polar(a, 11.5f * u * bloom), 2.4f * u * bloom, StrokeCap.Round)
            }
            drawCircle(accent, 2.8f * u * inner, head)
        }
        2 -> { // Tulip: closed cup with three tips.
            val cup = listOf(-7f to -2f, -3.5f to -7f, 0f to -2f, 3.5f to -7f, 7f to -2f).map { (x, y) -> head + Offset(x, y) * u * bloom }
            if (dotStyle) {
                for (k in 0..8) drawCircle(ink, 1.3f * u * bloom, polar(k * pi / 8f, 7f * u * bloom))
                cup.forEach { drawCircle(ink, 1.3f * u * bloom, it) }
                cup.zipWithNext().forEach { (a, b) -> drawCircle(ink.copy(alpha = .7f), .9f * u * bloom, (a + b) / 2f) }
            } else {
                val path = Path().apply {
                    moveTo(cup[0].x, cup[0].y)
                    cup.drop(1).forEach { lineTo(it.x, it.y) }
                    quadraticTo(head.x + 8f * u * bloom, head.y + 8f * u * bloom, head.x, head.y + 8f * u * bloom)
                    quadraticTo(head.x - 8f * u * bloom, head.y + 8f * u * bloom, cup[0].x, cup[0].y)
                    close()
                }
                drawPath(path, ink)
            }
            drawCircle(accent, 1.8f * u * inner, cup[2])
        }
        3 -> { // Star flower: five pointed petals.
            val tips = List(10) { k -> polar(-pi / 2f + k * pi / 5f + turn, (if (k % 2 == 0) 12f else 4.5f) * u * bloom) }
            if (dotStyle) tips.indices.forEach { k ->
                val a = tips[k]; val b = tips[(k + 1) % 10]
                drawCircle(ink, (if (k % 2 == 0) 1.5f else 1f) * u * bloom, a)
                for (t in 1..2) drawCircle(ink.copy(alpha = .8f), .9f * u * bloom, a + (b - a) * (t / 3f))
            } else {
                drawPath(Path().apply { moveTo(tips[0].x, tips[0].y); tips.drop(1).forEach { lineTo(it.x, it.y) }; close() }, ink)
                drawCircle(Bg, 2.8f * u * inner, head)
            }
            drawCircle(accent, 2f * u * inner, head)
        }
        4 -> { // Sunflower: seed disc in a spiral, short petals around it.
            repeat(16) { k ->
                val a = k * pi / 8f + turn
                if (dotStyle) drawCircle(ink, 1.5f * u * bloom, polar(a, 10.5f * u * bloom))
                else drawLine(ink, polar(a, 8f * u * bloom), polar(a, 12.5f * u * bloom), 2.6f * u * bloom, StrokeCap.Round)
            }
            if (!dotStyle) drawCircle(Bg, 7f * u * inner, head)
            repeat(21) { k ->
                // Golden-angle spiral, like real sunflower seeds.
                val r = sqrt((k + .5f) / 21f) * 6f * u * inner
                drawCircle(if (k == 0) accent else ink, (if (k == 0) 1.6f else .8f) * u * inner, polar(k * 2.39996f, r))
            }
        }
        5 -> { // Lavender: a spike of small florets, starting right at the stem tip (it is tall, so it sits lower).
            val base = head + Offset(0f, 7f * u * bloom)
            for (k in 0..5) {
                val y = -k * 3.4f * u * bloom
                val w = (2.8f - k * .3f) * u * bloom
                val r = (if (dotStyle) 1.3f else 1.9f - k * .15f) * u * bloom
                drawCircle(ink, r, base + Offset(-w, y)); drawCircle(ink, r, base + Offset(w, y))
                if (dotStyle) drawCircle(ink.copy(alpha = .6f), .8f * u * bloom, base + Offset(0f, y - 1.7f * u * bloom))
            }
            if (!dotStyle) drawLine(ink, base, base - Offset(0f, 18f * u * bloom), 1.4f * u, StrokeCap.Round)
            drawCircle(accent, 2f * u * inner, base - Offset(0f, 20f * u * bloom))
        }
        else -> { // Round petals.
            if (dotStyle) repeat(8) { k ->
                // Two dotted petal rings, inner one slightly later, so the flower opens in layers.
                val a = k * (pi / 4f) + turn
                drawCircle(ink, 2.2f * u * bloom, polar(a, 10f * u * bloom))
                val b = a + pi / 8f
                drawCircle(ink.copy(alpha = .7f), 1.4f * u * inner, polar(b, 5.5f * u * inner))
            } else {
                repeat(6) { k -> drawCircle(ink, 4.2f * u * bloom, polar(k * (pi / 3f) + turn, 7f * u * bloom)) }
                drawCircle(Bg, 3.6f * u * inner, head)
            }
            drawCircle(accent, 2.8f * u, head)
        }
    }
}

/** Plant: a stem grows with the day, every goal adds a leaf; the last goal makes it bloom above the leaves. */
@Composable
internal fun ProgressPlant(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean, flower: Int) {
    val design = npFlowers[flower.coerceIn(0, npFlowers.lastIndex)]
    val (fill, celebration) = rememberGoalProgress(done, total)
    val glow = rememberStepGlow(done)
    // Ndot: everything built from dots; NType: smooth strokes and filled shapes.
    val dotStyle = LocalDotHeadings.current
    // Slow breeze; like every animation here it is read only while drawing.
    val breeze = rememberInfiniteTransition(label = "plant_breeze").animateFloat(0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "plant_sway")
    val complete = total > 0 && done >= total
    val ink = White
    val accent = Red
    val track = npNeutral(0xFF3A3A3A)
    Column(Modifier.fillMaxWidth()) {
        GoalProgressHeader(done, total, ndot, animateCount)
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val n = total.coerceIn(1, 10)
            val lit = if (total == 0) n.toFloat() else fill.value / total.coerceAtLeast(1) * n
            val cx = size.width / 2f
            val ground = size.height - 10.dp.toPx()
            val maxH = size.height - 36.dp.toPx()
            val step = 4.dp.toPx()
            val sway = sin(breeze.value)
            // Ground: dotted mound (Ndot) or a thin arc (NType).
            if (dotStyle) for (k in -7..7) {
                drawCircle(track, (if (k % 2 == 0) 1.1f else .8f).dp.toPx(), Offset(cx + k * 5.dp.toPx(), ground + (k * k) * .09f * 1.dp.toPx()))
            } else drawArc(track, 200f, 140f, false, Offset(cx - 40.dp.toPx(), ground - 2.dp.toPx()), Size(80.dp.toPx(), 40.dp.toPx()),
                style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round))
            val grown = maxH * (.08f + .92f * (lit / n).coerceIn(0f, 1f))
            fun stem(h: Float): Offset {
                val t = h / maxH
                return Offset(cx + sin(t * 3.2f) * design.curve.dp.toPx() + sway * t * t * 4.dp.toPx(), ground - h)
            }
            if (dotStyle) {
                // Fixed dot spots; the tip dot fades in, so the stem grows smoothly instead of in jumps.
                var h = 0f
                while (h <= maxH) {
                    val a = ((grown - h) / step + 1f).coerceIn(0f, 1f)
                    if (a > 0f) drawCircle(ink.copy(alpha = a), (1.5f * (1f - h / maxH * .35f)).dp.toPx() * (.6f + .4f * a), stem(h))
                    else drawCircle(track.copy(alpha = .45f), .7.dp.toPx(), stem(h))
                    h += step
                }
            } else {
                val rest = Path().apply { moveTo(stem(grown).x, stem(grown).y); var h = grown; while (h < maxH) { h += 3f; lineTo(stem(h).x, stem(h).y) } }
                drawPath(rest, track.copy(alpha = .5f), style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
                val body = Path().apply { moveTo(stem(0f).x, stem(0f).y); var h = 0f; while (h < grown) { h = minOf(h + 3f, grown); lineTo(stem(h).x, stem(h).y) } }
                drawPath(body, ink, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
            }
            val g = glow.value
            val newest = (lit.toInt() - 1).coerceAtLeast(0)
            for (i in 0 until n) {
                // Leaves stay in the lower 70 % of the stem, so the flower always opens above them.
                val attach = maxH * (.08f + .62f * (i + .5f) / n)
                val side = if (i % 2 == 0) -1f else 1f
                val v = (lit - i).coerceIn(0f, 1f)
                val base = stem(attach)
                if (v <= 0f) { drawCircle(track, 1.dp.toPx(), base + Offset(side * 3.dp.toPx(), 0f)); continue }
                // New leaf pops slightly bigger and settles; leaves sway a little with the breeze.
                val pop = if (i == newest && g < 1f) 1f + .3f * sin(g * Math.PI.toFloat()) else 1f
                val len = 18.dp.toPx() * v * pop * (1f - i / (n * 3f))
                val tilt = .40f + sway * .08f * side
                val dir = Offset(side * cos(tilt), -sin(tilt))
                val normal = Offset(-dir.y, dir.x)
                if (dotStyle) {
                    // Leaf outline as dots: midrib plus two curved edges meeting at the tip.
                    for (k in 0..5) {
                        val t = k / 5f
                        val mid = base + dir * (len * t)
                        val width = sin(t * Math.PI.toFloat()) * len * design.leaf
                        drawCircle(ink.copy(alpha = .55f), .8.dp.toPx(), mid)
                        if (k in 1..4) {
                            drawCircle(ink, 1.2.dp.toPx(), mid + normal * width)
                            drawCircle(ink, 1.2.dp.toPx(), mid - normal * width)
                        }
                    }
                    drawCircle(ink, 1.3.dp.toPx(), base + dir * len)
                } else {
                    val tip = base + dir * len
                    val c1 = base + dir * (len * .5f) + normal * (len * design.leaf * 1.35f)
                    val c2 = base + dir * (len * .5f) - normal * (len * design.leaf * 1.35f)
                    val leaf = Path().apply { moveTo(base.x, base.y); quadraticTo(c1.x, c1.y, tip.x, tip.y); quadraticTo(c2.x, c2.y, base.x, base.y); close() }
                    drawPath(leaf, ink)
                }
            }
            // Short bare neck between the last leaf and the bud/flower.
            val top = stem(grown)
            val c = celebration.value
            if (!complete) {
                // Red bud at the tip, breathing gently: the next goal.
                if (total > 0) drawCircle(accent, (2.6f + .5f * sin(breeze.value * 2f)).dp.toPx(), top)
            } else {
                val bloom = if (c < 1f) easeOutBack((c / .45f).coerceIn(0f, 1f)) else 1f
                val inner = if (c < 1f) easeOutBack(((c - .1f) / .45f).coerceIn(0f, 1f)) else 1f
                // Flower sits on top of the stem, above every leaf.
                val head = top - Offset(0f, 9.dp.toPx() * bloom.coerceIn(0f, 1f))
                if (!dotStyle) drawLine(ink, top, head, 1.8.dp.toPx(), StrokeCap.Round)
                drawFlowerHead(design.kind, head, bloom.coerceAtLeast(0f), inner.coerceAtLeast(0f), sway, dotStyle, ink, accent)
                if (c < 1f) {
                    // Pollen drifting up from the flower.
                    val rise = ((c - .3f) / .7f).coerceIn(0f, 1f)
                    if (rise > 0f && rise < 1f) repeat(10) { k ->
                        val dx = (k - 4.5f) * 5.dp.toPx() + sin(rise * 6f + k) * 4.dp.toPx()
                        drawCircle((if (k % 3 == 0) accent else ink).copy(alpha = 1f - rise), 1.3.dp.toPx(),
                            head + Offset(dx * rise, -(8f + 30f * rise + (k % 3) * 6f).dp.toPx() * rise))
                    }
                }
            }
        }
    }
}

/** Empty state: small dim dot-matrix mark plus text. */
@Composable
internal fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(22.dp)) {
            val step = size.minDimension / 4f
            repeat(4) { r -> repeat(4) { c ->
                // Hollow square of dots: an "empty" matrix.
                val edge = r == 0 || r == 3 || c == 0 || c == 3
                drawCircle(if (edge) Muted.copy(alpha = .55f) else Muted.copy(alpha = .15f), step * .22f,
                    Offset(step * (c + .5f), step * (r + .5f)))
            } }
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = Muted, fontSize = NpType.Body)
    }
}

@Composable
internal fun ProgressOrbit(done: Int, total: Int, status: String, ndot: FontFamily, animateCount: Boolean = false) {
    val complete = total > 0 && done >= total
    val target = if (total == 0) 1f else done.toFloat() / total
    // One animated value, read only in the draw phase: the ring animates without recomposing the screen.
    val progress = remember { Animatable(target) }
    LaunchedEffect(target) { progress.animateTo(target, NpFollowSpring) }
    val celebration = remember { Animatable(1f) }
    var previouslyComplete by remember { mutableStateOf(complete) }
    LaunchedEffect(complete) {
        val justCompleted = complete && !previouslyComplete
        previouslyComplete = complete
        if (justCompleted) {
            if (animateCount) kotlinx.coroutines.delay(240L)
            celebration.snapTo(0f)
            celebration.animateTo(1f, tween(1850, easing = LinearEasing))
        } else {
            celebration.snapTo(1f)
        }
    }
    val ink = White
    val accent = Red
    val track = npNeutral(0xFF333333)
    val useDot = LocalDotHeadings.current
    val percentStyle = TextStyle(
        fontFamily = if (useDot) ndot else LocalClassicHeadings.current,
        fontWeight = if (useDot) FontWeight.Normal else FontWeight.Light,
        fontSize = NpType.Display,
        fontFeatureSettings = "tnum",
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(156.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val p = progress.value.coerceIn(0f, 1f)
                val c = celebration.value
                val celebrating = complete && c < .88f
                // Bezel of radial ticks: done ticks grow and turn white, the current one is red.
                val ticks = 60
                val outer = size.minDimension / 2f - 1.dp.toPx()
                val tickStroke = 2.2.dp.toPx()
                val shortTick = 6.dp.toPx()
                val longTick = 11.dp.toPx()
                val lit = p * ticks
                val head = if (complete) -1 else lit.toInt().coerceAtMost(ticks - 1)
                // Goal boundaries (2–12 goals) get a tiny gap marker, so the ring still reads per goal.
                val boundaries = if (total in 2..12) (0 until total).map { (it * ticks.toFloat() / total).roundToInt() }.toSet() else emptySet()
                repeat(ticks) { i ->
                    val f = (lit - i).coerceIn(0f, 1f)
                    val color = when {
                        i == head -> accent
                        celebrating -> {
                            val phase = ((c * 8f - i * .12f) % 2f + 2f) % 2f
                            androidx.compose.ui.graphics.lerp(ink, accent, if (phase < 1f) phase else 2f - phase)
                        }
                        else -> androidx.compose.ui.graphics.lerp(track, ink, f)
                    }
                    val len = if (i == head) longTick + 3.dp.toPx() else shortTick + (longTick - shortTick) * f
                    val a = Math.toRadians(-90.0 + i * 360.0 / ticks)
                    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                    if (i in boundaries && i != head) {
                        drawCircle(if (f > 0f || celebrating) color else track, tickStroke * .6f, center + dir * (outer - longTick - 6.dp.toPx()))
                    }
                    if (useDot) {
                        // Ndot: the bezel becomes a dot matrix; lit ticks get a second dot, the current one a third.
                        val r = tickStroke * .62f
                        drawCircle(color, r, center + dir * (outer - r))
                        if (len > shortTick + 1f) drawCircle(color, r, center + dir * (outer - r - len * .55f))
                        if (i == head) drawCircle(color, r, center + dir * (outer - r - len))
                    } else drawLine(color, center + dir * outer, center + dir * (outer - len), tickStroke, StrokeCap.Round)
                }
                if (celebrating) {
                    // The glyph stays in place. Only the individual dots light up.
                    val pattern = listOf(
                        -5 to 0, -4 to 1, -3 to 2, -2 to 3, -1 to 4,
                        0 to 3, 1 to 2, 2 to 1, 3 to 0, 4 to -1, 5 to -2, 6 to -3
                    )
                    val step = size.minDimension * .045f
                    val fade = ((.88f - c) / .12f).coerceIn(0f, 1f)
                    pattern.forEachIndexed { index, (x, y) ->
                        val lighting = ((c - index * .035f) / .10f).coerceIn(0f, 1f)
                        if (lighting > 0f) {
                            val tip = ((1f - lighting) * 1.4f).coerceIn(0f, 1f)
                            drawCircle(androidx.compose.ui.graphics.lerp(ink, accent, tip), step * .37f,
                                Offset(center.x + (x - .5f) * step, center.y + (y - .5f) * step), alpha = lighting * fade)
                        }
                    }
                }
            }
            // Hidden while the completion glyph plays; read in the layer, so no recomposition per frame.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = if (complete && celebration.value < .88f) 0f else 1f }
            ) {
                Text(
                    buildAnnotatedString {
                        append("${(target * 100).roundToInt()}")
                        withStyle(SpanStyle(fontSize = NpType.Title, color = Muted)) { append("%") }
                    },
                    color = ink,
                    style = percentStyle,
                    maxLines = 1
                )
                Text(npString(R.string.np_1ab33097cd8e).uppercase(npLocale()), color = Muted, fontFamily = FontFamily.Default,
                    fontSize = NpType.Caption, letterSpacing = 2.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(if (complete) npString(R.string.np_595b69683dcf) else npString(R.string.np_71f43d0f0475),
                color = Muted, fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 2.sp)
            Spacer(Modifier.height(2.dp))
            DisplayCount(done, total, ndot, NpType.Headline, animate = animateCount)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.width(28.dp).height(1.dp).background(npNeutral(0xFF333333)))
            Spacer(Modifier.height(10.dp))
            Text(status, color = White, fontSize = NpType.Body, lineHeight = 18.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun CheckCircle(checked: Boolean, optional: Boolean = false) {
    val fillProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "check_circle_anim"
    )
    // Reward burst when a task gets ticked off (not on first show): a ring and six dots fly out.
    val burst = remember { Animatable(1f) }
    var wasChecked by remember { mutableStateOf(checked) }
    LaunchedEffect(checked) {
        val ticked = checked && !wasChecked
        wasChecked = checked
        // Unticking mid-burst must end the burst, or the ring would freeze around the task.
        if (ticked) { burst.snapTo(0f); burst.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) } else burst.snapTo(1f)
    }
    Canvas(Modifier.size(32.dp)) {
        val b = burst.value
        if (b < 1f) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r0 = size.minDimension / 2f
            drawCircle(White.copy(alpha = (1f - b) * .7f), r0 + 12.dp.toPx() * b, c, style = Stroke(1.5.dp.toPx() * (1f - b) + .5f))
            repeat(6) { k ->
                val a = k * (Math.PI.toFloat() / 3f) - Math.PI.toFloat() / 2f
                drawCircle((if (k == 0) Red else White).copy(alpha = 1f - b), 1.6.dp.toPx(),
                    c + Offset(cos(a), sin(a)) * (r0 + 4.dp.toPx() + 14.dp.toPx() * b))
            }
        }
        val strokePx = 1.7.dp.toPx()
        val radius = (size.minDimension - strokePx) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        if (checked) {
            drawCircle(
                color = White,
                radius = (size.minDimension / 2f) * fillProgress.coerceAtLeast(0.85f),
                center = center
            )
            val checkPath = Path().apply {
                moveTo(size.width * 0.30f, size.height * 0.52f)
                lineTo(size.width * 0.44f, size.height * 0.65f)
                lineTo(size.width * 0.71f, size.height * 0.36f)
            }
            drawPath(
                path = checkPath,
                color = Bg,
                style = Stroke(
                    width = 2.3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        } else {
            // Empty circle ≥3:1 against panel in both modes (0x5A was 2.5 / 2.5).
            drawCircle(
                color = if (optional) npNeutral(0xFF454545) else npNeutral(0xFF7A7A7A),
                radius = radius,
                center = center,
                style = Stroke(width = strokePx)
            )
            if (optional) {
                drawCircle(
                    color = npNeutral(0xFF7A7A7A),
                    radius = 2.dp.toPx(),
                    center = center
                )
            }
        }
    }
}

@Composable
internal fun TaskRow(
    rule: Rule,
    checked: Boolean,
    subtitle: String = dayLabel(rule.days),
    chip: String? = null,
    chipHighlight: Boolean = false,
    compact: Boolean = false,
    click: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 56.dp else 64.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { click() })
            .padding(horizontal = 15.dp, vertical = if (compact) 6.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckCircle(checked = checked, optional = rule.optional)
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f).heightIn(min = if (compact) 38.dp else 44.dp), contentAlignment = Alignment.CenterStart) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    rule.name,
                    color = if (checked) Muted else White,
                    fontSize = NpType.Title,
                    lineHeight = 20.sp,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
                Text(
                    subtitle,
                    color = Muted,
                    fontSize = NpType.Caption,
                    lineHeight = 14.sp,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
        if (chip != null) {
            Text(
                chip,
                color = if (chipHighlight) White else Muted,
                fontFamily = FontFamily.Default,
                fontSize = NpType.Body,
                modifier = if (chipHighlight)
                    Modifier.clip(NpRadius.Small).background(Panel2).padding(horizontal = 10.dp, vertical = 6.dp)
                else
                    Modifier.padding(end = 10.dp)
            )
        }
    }
}

@Composable
internal fun WeeklyCard(
    weekly: List<Rule>,
    tick: Int,
    ruleCount: (Rule) -> Int,
    doneTodayWeekly: (Rule) -> Boolean,
    pausedTodayWeekly: (Rule) -> Boolean,
    onToggleWeeklyPause: (Rule) -> Unit,
    testMode: Boolean,
    onStepRule: (Rule, Int) -> Unit,
    compact: Boolean = false
) {
    key(tick) {
        Surface(
            color = Panel,
            shape = NpRadius.Medium,
            modifier = Modifier.fillMaxWidth().padding(top = if (compact) 10.dp else 14.dp)
        ) {
            Column {
                weekly.forEachIndexed { index, rule ->
                    val target = totalOf(rule)
                    val count = ruleCount(rule).coerceIn(0, target)
                    val checkedToday = doneTodayWeekly(rule)
                    val paused = pausedTodayWeekly(rule)
                    val canDec = if (testMode) count > 0 else (checkedToday && count > 0)
                    val canInc = if (testMode) count < target else (!checkedToday && count < target)
                    WeeklyRow(
                        rule = rule,
                        count = count,
                        target = target,
                        checkedToday = checkedToday,
                        testMode = testMode,
                        canDec = !paused && canDec,
                        canInc = !paused && canInc,
                        paused = paused,
                        canPause = !checkedToday && count < target,
                        onTogglePause = { onToggleWeeklyPause(rule) },
                        compact = compact,
                        onStep = { delta -> onStepRule(rule, delta) }
                    )
                    if (index < weekly.lastIndex) {
                        HorizontalDivider(color = npNeutral(0xFF282828), modifier = Modifier.padding(start = 19.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeeklyRow(
    rule: Rule,
    count: Int,
    target: Int,
    checkedToday: Boolean,
    testMode: Boolean,
    canDec: Boolean,
    canInc: Boolean,
    paused: Boolean,
    canPause: Boolean,
    onTogglePause: () -> Unit,
    compact: Boolean = false,
    onStep: (Int) -> Unit
) {
    val weekDone = count >= target
    val optSuffix = if (rule.optional) npString(R.string.np_f7fb4627b990) else ""
    val german = npLocale().language == "de"
    val statusText = when {
        paused -> npString(R.string.np_c3d9640af515)
        weekDone -> npString(R.string.np_d9da98f8078e , target, optSuffix)
        checkedToday && !testMode -> npString(R.string.np_0acd32441928 , target, optSuffix)
        testMode -> npString(R.string.np_e4e95c845760 , target, optSuffix)
        else -> npString(R.string.np_21199640e8ea , target, optSuffix)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 19.dp, vertical = if (compact) 11.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                rule.name,
                color = if (weekDone || (checkedToday && !testMode)) Muted else White,
                fontSize = NpType.Title
            )
            Text(
                statusText,
                color = Muted,
                fontSize = NpType.Caption
            )
            val emptyDot = npNeutral(0xFF333333)
            val filledDot = Red
            val progressLabel = npString(R.string.np_984306dc4a1f, count, target)
            Canvas(Modifier.fillMaxWidth().padding(top = if (compact) 6.dp else 9.dp).height(6.dp)
                .semantics { contentDescription = progressLabel }) {
                val pitch = minOf(12.dp.toPx(), size.width / target.coerceAtLeast(1))
                val radius = minOf(3.dp.toPx(), pitch * .32f)
                repeat(target) { idx ->
                    drawCircle(if (idx < count) filledDot else emptyDot, radius,
                        Offset(radius + idx * pitch, center.y))
                }
            }

        }
        Spacer(Modifier.width(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeeklyActionButton(
                label = if (paused) (npString(R.string.np_b32d21a9632d))
                    else (npString(R.string.np_32de9f7db414)),
                enabled = paused || canPause,
                selected = paused,
                onClick = onTogglePause
            ) { ink ->
                Canvas(Modifier.size(18.dp)) {
                    val w = size.width
                    val h = size.height
                    val stroke = 1.8.dp.toPx()
                    if (paused) {
                        drawLine(ink, Offset(w * .30f, h * .22f), Offset(w * .30f, h * .78f), stroke, StrokeCap.Round)
                        drawLine(ink, Offset(w * .70f, h * .22f), Offset(w * .70f, h * .78f), stroke, StrokeCap.Round)
                    } else {
                        val arrow = Path().apply {
                            moveTo(w * .19f, h * .21f)
                            lineTo(w * .61f, h * .50f)
                            lineTo(w * .19f, h * .79f)
                            close()
                        }
                        drawPath(arrow, ink)
                        drawLine(ink, Offset(w * .79f, h * .22f), Offset(w * .79f, h * .78f), stroke, StrokeCap.Round)
                    }
                }
            }
            WeeklyActionButton(
                label = npString(R.string.np_5e92ce23146f),
                enabled = canDec, onClick = { onStep(-1) }
            ) { ink -> WeeklyStepGlyph(ink, plus = false) }
            WeeklyActionButton(
                label = npString(R.string.np_675693f389ec),
                enabled = canInc, primary = true, onClick = { onStep(1) }
            ) { ink -> WeeklyStepGlyph(ink, plus = true) }
        }
    }
}

@Composable
internal fun WeeklyActionButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    selected: Boolean = false,
    primary: Boolean = false,
    glyph: @Composable (Color) -> Unit
) {
    val fill = when {
        selected -> White
        primary && enabled -> White
        else -> Panel2
    }
    val ink = when {
        selected -> Bg
        !enabled -> Muted.copy(alpha = .55f)
        primary -> Bg
        else -> White
    }
    Box(
        Modifier.size(48.dp)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(34.dp).background(fill, CircleShape), contentAlignment = Alignment.Center) {
            glyph(ink)
        }
    }
}

@Composable
internal fun WeeklyStepGlyph(ink: Color, plus: Boolean) {
    Canvas(Modifier.size(16.dp)) {
        val stroke = 1.8.dp.toPx()
        drawLine(ink, Offset(size.width * .20f, center.y), Offset(size.width * .80f, center.y), stroke, StrokeCap.Round)
        if (plus) drawLine(ink, Offset(center.x, size.height * .20f), Offset(center.x, size.height * .80f), stroke, StrokeCap.Round)
    }
}

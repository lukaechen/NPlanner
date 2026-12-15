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

// ---------- Rueckblick (Monat & Jahr: stumpfe 365-Punkte-Matrix im Punkte-Modus) ----------

@Composable
internal fun HistoryScreen(
    ndot: FontFamily,
    today: LocalDate,
    historyDots: Boolean,
    statusFor: (LocalDate) -> HistoryDay,
    snapshotFor: (LocalDate) -> DaySnapshot,
    historyRules: List<Rule>,
    doneCountFor: (Rule, LocalDate) -> Int,
    onHapticTick: () -> Unit,
    tick: Int
) {
    var yearScope by remember { mutableStateOf(false) }
    val firstMonth = YearMonth.of(FIRST_HISTORY_YEAR, 1)
    var currentMonth by remember { mutableStateOf(maxOf(firstMonth, YearMonth.from(today))) }
    var currentYear by remember { mutableIntStateOf(maxOf(FIRST_HISTORY_YEAR, today.year)) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    val subtitle = if (yearScope) {
        npString(R.string.np_606a26e6f91d , currentYear)
    } else {
        currentMonth.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", npLocale()))
    }

    Screen(
        ndot = ndot,
        eyebrow = npString(R.string.np_47ed0cee9663),
        title = npString(R.string.np_8cac2fd9ab83),
        subtitle = subtitle
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChoiceChip(npString(R.string.np_da13625eeb37), !yearScope, Modifier.width(82.dp)) {
                    if (yearScope) {
                        selectedDate = null
                        yearScope = false
                        onHapticTick()
                    }
                }
                ChoiceChip(npString(R.string.np_956a6e5ab6c7), yearScope, Modifier.width(82.dp)) {
                    if (!yearScope) {
                        selectedDate = null
                        yearScope = true
                        currentYear = currentMonth.year
                        onHapticTick()
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                val canGoBack = if (yearScope) currentYear > FIRST_HISTORY_YEAR else currentMonth > firstMonth
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canGoBack, role = Role.Button) {
                            selectedDate = null
                            if (yearScope) currentYear -= 1 else currentMonth = currentMonth.minusMonths(1)
                            onHapticTick()
                        }
                        .semantics { contentDescription = npString(R.string.np_a76fe14fb61b) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(if (canGoBack) Panel else npNeutral(0xFF101010)),
                        contentAlignment = Alignment.Center
                    ) { NpIconGlyph(NpIcon.Back, if (canGoBack) White else npNeutral(0xFF3A3A3A), Modifier.size(16.dp).clearAndSetSemantics {}) }
                }

                val canGoNext = if (yearScope) currentYear < today.year else currentMonth < YearMonth.from(today)
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canGoNext, role = Role.Button) {
                            selectedDate = null
                            if (yearScope) currentYear += 1 else currentMonth = currentMonth.plusMonths(1)
                            onHapticTick()
                        }
                        .semantics { contentDescription = npString(R.string.np_31a9fb6d646f) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(if (canGoNext) Panel else npNeutral(0xFF101010)),
                        contentAlignment = Alignment.Center
                    ) { NpIconGlyph(NpIcon.Forward, if (canGoNext) White else npNeutral(0xFF3A3A3A), Modifier.size(16.dp).clearAndSetSemantics {}) }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (!yearScope) {
            val monthSnapshots = remember(currentMonth, today, historyRules, tick) {
                (1..currentMonth.lengthOfMonth()).map { day ->
                    statusFor(currentMonth.atDay(day))
                }
            }
            val perfectDays = monthSnapshots.count { !it.date.isAfter(today) && it.state == DayCompletionState.ALL }
            val activeDays = monthSnapshots.count { !it.date.isAfter(today) && it.state != DayCompletionState.NONE }

            Surface(
                color = Panel,
                shape = NpRadius.Medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            currentMonth.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", npLocale())).uppercase(npLocale()),
                            color = White,
                            fontFamily = FontFamily.Default,
                            fontSize = NpType.Caption,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            npString(R.string.np_c14c5be3b07e , perfectDays, activeDays),
                            color = Muted,
                            fontFamily = FontFamily.Default,
                            fontSize = NpType.Caption
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    if (!historyDots) {
                        Row(Modifier.fillMaxWidth()) {
                            listOf("MO", "DI", "MI", "DO", "FR", "SA", "SO").forEach { wd ->
                                Text(
                                    wd,
                                    color = Muted,
                                    fontFamily = FontFamily.Default,
                                    fontSize = NpType.Caption,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    val firstWeekdayOffset = currentMonth.atDay(1).dayOfWeek.value - 1
                    val totalCells = firstWeekdayOffset + currentMonth.lengthOfMonth()
                    val rows = (totalCells + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(if (historyDots) 10.dp else 8.dp)) {
                        repeat(rows) { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(7) { col ->
                                    val cellIdx = row * 7 + col
                                    val dayNum = cellIdx - firstWeekdayOffset + 1
                                    if (dayNum in 1..currentMonth.lengthOfMonth()) {
                                        val cellDate = currentMonth.atDay(dayNum)
                                        val snap = monthSnapshots[dayNum - 1]
                                        val isFuture = cellDate.isAfter(today)
                                        val isSelected = cellDate == selectedDate
                                        val isToday = cellDate == today

                                        MonthDayCell(
                                            dayNum = dayNum,
                                            state = if (isFuture) null else snap.state,
                                            ratio = snap.ratio,
                                            level = snap.level,
                                            useDots = historyDots,
                                            isToday = isToday,
                                            isSelected = isSelected,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = !isFuture) {
                                                    selectedDate = cellDate
                                                    onHapticTick()
                                                }
                                        )
                                    } else {
                                        Spacer(Modifier.weight(1f).height(if (historyDots) 30.dp else 38.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HistoryLegend()
                }
            }

            selectedDate?.takeIf { YearMonth.from(it) == currentMonth && !it.isAfter(today) }?.let { day ->
                val snap = remember(day, today, historyRules, tick) { snapshotFor(day) }
                Spacer(Modifier.height(14.dp))
                DayDetailCard(snap, day == today, doneCountFor, ndot)
            }
        } else {
            // Jahresrueckblick
            val yearData = remember(currentYear, today, historyRules, tick) {
                var allCount = 0
                var partialCount = 0
                var noneCount = 0
                val daysInYear = Year.of(currentYear).length()
                val allYearSnaps = (1..daysInYear).map { dayOfYear ->
                    val d = LocalDate.ofYearDay(currentYear, dayOfYear)
                    val s = statusFor(d)
                    if (!d.isAfter(today)) {
                        when (s.state) {
                            DayCompletionState.ALL -> allCount++
                            DayCompletionState.PARTIAL -> partialCount++
                            DayCompletionState.NONE -> noneCount++
                        }
                    }
                    s
                }
                allYearSnaps to Triple(allCount, partialCount, noneCount)
            }

            val (allYearSnaps, counts) = yearData
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniYearStat(npString(R.string.np_dba8c7f0f351), "${counts.first}", White, Modifier.weight(1f), ndot)
                MiniYearStat(npString(R.string.np_fae16c3927d1), "${counts.second}", npNeutral(0xFF7A7A7A), Modifier.weight(1f), ndot)
                MiniYearStat(npString(R.string.np_8f075c7e5cba), "${counts.third}", Muted, Modifier.weight(1f), ndot)
            }

            Spacer(Modifier.height(12.dp))

            if (historyDots) {
                // Stumpfe 365/366-Punkte-Matrix ohne Monate, ohne Zahlen und ohne Kalender-Raster
                val cols = 19
                val rows = (allYearSnaps.size + cols - 1) / cols
                Surface(
                    color = Panel,
                    shape = NpRadius.Medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(rows) { r ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    repeat(cols) { c ->
                                        val idx = r * cols + c
                                        if (idx < allYearSnaps.size) {
                                            val snap = allYearSnaps[idx]
                                            val isFuture = snap.date.isAfter(today)
                                            val isSelected = snap.date == selectedDate
                                            val isToday = snap.date == today
                                            val dotColor = if (isFuture) npNeutral(0xFF141414) else historyLevelColor(snap.level)
                                            val dotScale = when { isFuture -> .44f; snap.level == 4 -> .86f; else -> .5f + .04f * snap.level }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(CircleShape)
                                                    .then(
                                                        when {
                                                            isSelected -> Modifier.border(1.dp, White, CircleShape)
                                                            isToday -> Modifier.border(1.5.dp, Red, CircleShape)
                                                            else -> Modifier
                                                        }
                                                    )
                                                    .clickable(enabled = !isFuture) {
                                                        selectedDate = snap.date
                                                        onHapticTick()
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    Modifier
                                                        .fillMaxSize(dotScale)
                                                        .background(dotColor, CircleShape)
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.weight(1f).aspectRatio(1f))
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        HistoryLegend()
                    }
                }

                selectedDate?.takeIf { it.year == currentYear && !it.isAfter(today) }?.let { day ->
                    val snap = remember(day, today, historyRules, tick) { snapshotFor(day) }
                    Spacer(Modifier.height(12.dp))
                    DayDetailCard(snap, day == today, doneCountFor, ndot)
                }
            } else {
                val monthsList = remember(currentYear, allYearSnaps) {
                    (1..12).map { month ->
                        val ym = YearMonth.of(currentYear, month)
                        val start = ym.atDay(1).dayOfYear - 1
                        ym to allYearSnaps.subList(start, start + ym.lengthOfMonth())
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    monthsList.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { (ym, snaps) ->
                                YearMonthCard(
                                    ym = ym,
                                    snaps = snaps,
                                    today = today,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            currentMonth = ym
                                            selectedDate = null
                                            yearScope = false
                                            onHapticTick()
                                        }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                HistoryLegend()
            }
        }
        TaskStatsCard(historyRules, today, doneCountFor)
    }
}

/** How often each recurring goal was done in the last 30 days (days it applied on). */
@Composable
internal fun TaskStatsCard(rules: List<Rule>, today: LocalDate, doneCountFor: (Rule, LocalDate) -> Int) {
    val stats = remember(rules, today) { taskStats(rules, today, 30) { r, d -> doneCountFor(r, d) >= totalOf(r) } }
    if (stats.isEmpty()) return
    SectionLabel(npString(R.string.np_stats_title), topPadding = 24.dp, bottomPadding = 10.dp)
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            stats.forEach { s ->
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.name, color = White, fontSize = NpType.Body, modifier = Modifier.weight(1f).padding(end = 8.dp), maxLines = 1)
                        Text(npString(R.string.np_stats_row, s.done, s.total, "${s.percent} %"), color = Muted, fontSize = NpType.Caption)
                    }
                    LinearProgressIndicator(progress = { s.done.toFloat() / s.total }, color = White, trackColor = Bg,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp))
                }
            }
        }
    }
}

@Composable
internal fun MonthDayCell(
    dayNum: Int,
    state: DayCompletionState?,
    ratio: Float,
    level: Int,
    useDots: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    if (useDots) {
        val dotColor = if (state == null) npNeutral(0xFF141414) else historyLevelColor(level)
        // Size grows with the level, so the month reads as a heat map even without color.
        val dotSize = when { state == null -> 5.dp; level == 4 -> 16.dp; else -> 8.dp + 1.dp * level }
        Box(
            modifier = modifier
                .height(30.dp)
                .clip(CircleShape)
                .background(if (isSelected) Panel2 else Color.Transparent)
                .then(
                    if (isToday) Modifier.border(1.5.dp, Red, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(dotSize)
                    .background(dotColor, CircleShape)
            )
        }
    } else {
        val bgColor = when (state) {
            DayCompletionState.ALL -> White
            DayCompletionState.PARTIAL -> Panel2
            DayCompletionState.NONE -> npNeutral(0xFF121212)
            null -> Color.Transparent
        }
        val textColor = when (state) {
            DayCompletionState.ALL -> Bg
            DayCompletionState.PARTIAL -> White
            DayCompletionState.NONE -> Muted
            null -> npNeutral(0xFF333333)
        }
        Box(
            modifier = modifier
                .height(38.dp)
                .clip(NpRadius.Small)
                .background(bgColor)
                .then(
                    when {
                        isSelected -> Modifier.border(1.5.dp, White, NpRadius.Small)
                        isToday -> Modifier.border(1.5.dp, Red, NpRadius.Small)
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "${dayNum}",
                    color = textColor,
                    fontFamily = FontFamily.Default,
                    fontSize = NpType.Body,
                    fontWeight = if (state == DayCompletionState.ALL || isToday) FontWeight.Medium else FontWeight.Normal,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
                if (state == DayCompletionState.PARTIAL) {
                    // Mini meter: how much of the day's required goals was done.
                    Spacer(Modifier.height(3.dp))
                    Box(Modifier.width(14.dp).height(2.dp).clip(CircleShape).background(npNeutral(0xFF3A3A3A))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(ratio.coerceIn(.15f, 1f)).background(historyLevelColor(level)))
                    }
                }
            }
        }
    }
}

@Composable
internal fun YearMonthCard(
    ym: YearMonth,
    snaps: List<HistoryDay>,
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val monthName = ym.atDay(1).format(DateTimeFormatter.ofPattern("MMM", npLocale())).uppercase(npLocale())
    val perfect = snaps.count { !it.date.isAfter(today) && it.state == DayCompletionState.ALL }
    val offset = ym.atDay(1).dayOfWeek.value - 1
    val totalCells = offset + ym.lengthOfMonth()
    val rows = (totalCells + 6) / 7

    Surface(
        color = Panel,
        shape = NpRadius.Medium,
        modifier = modifier
    ) {
        Column(Modifier.padding(13.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    monthName,
                    color = White,
                    fontFamily = FontFamily.Default,
                    fontSize = NpType.Caption,
                    letterSpacing = 1.4.sp
                )
                Text(
                    "${perfect}/${ym.lengthOfMonth()}",
                    color = Muted,
                    fontFamily = FontFamily.Default,
                    fontSize = NpType.Caption
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(rows) { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(7) { c ->
                            val idx = r * 7 + c
                            val d = idx - offset + 1
                            if (d in 1..ym.lengthOfMonth()) {
                                val s = snaps[d - 1]
                                val isFuture = s.date.isAfter(today)
                                val cellColor = if (isFuture) npNeutral(0xFF141414) else historyLevelColor(s.level)
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxSize(if (!isFuture && s.level == 4) .96f else .62f)
                                            .clip(CircleShape)
                                            .background(cellColor)
                                    )
                                }
                            } else {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MiniYearStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier,
    ndot: FontFamily
) {
    Surface(modifier, color = Panel, shape = NpRadius.Medium) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            NpEyebrow(label, dotColor = accent)
            Spacer(Modifier.height(6.dp))
            DisplayTitle(value, ndot, fontSize = NpType.Headline)
        }
    }
}

@Composable
internal fun HistoryLegend() {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Scale from "no goal" to "all required goals", plus today's red ring.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(npString(R.string.np_b730f7bffbc0), color = Muted, fontSize = NpType.Caption)
            (0..4).forEach { level -> Box(Modifier.size(8.dp).background(historyLevelColor(level), CircleShape)) }
            Text(npString(R.string.np_f77edaf1cc27), color = Muted, fontSize = NpType.Caption)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).border(1.5.dp, Red, CircleShape))
            Text(npString(R.string.np_1ab33097cd8e), color = Muted, fontSize = NpType.Caption)
        }
    }
}

@Composable
internal fun DayDetailCard(
    snap: DaySnapshot,
    isToday: Boolean,
    doneCountFor: (Rule, LocalDate) -> Int,
    ndot: FontFamily
) {
    val label = if (isToday) {
        npString(R.string.np_97043bacc3aa , snap.date.format(DateTimeFormatter.ofPattern("d. MMMM", npLocale())).uppercase(npLocale()))
    } else {
        snap.date.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", npLocale())).uppercase(npLocale())
    }
    val statusBadge = when (snap.state) {
        DayCompletionState.ALL -> npString(R.string.np_aa4654cc6edd)
        DayCompletionState.PARTIAL -> npString(R.string.np_fae16c3927d1)
        DayCompletionState.NONE -> npString(R.string.np_15815f5956d2)
    }
    val badgeColor = when (snap.state) {
        DayCompletionState.ALL -> White
        DayCompletionState.PARTIAL -> White
        DayCompletionState.NONE -> Muted
    }

    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label, color = Muted, fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 1.4.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(statusBadge, color = badgeColor, fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 1.4.sp)
                }
                DisplayCount(snap.done, snap.total, ndot, NpType.Headline)
            }

            if (snap.historicalTasks.isNotEmpty()) {
                HorizontalDivider(color = npNeutral(0xFF282828), modifier = Modifier.padding(vertical = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snap.historicalTasks.forEach { item ->
                        val isDone = item.done >= item.target
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(if (isDone) White else npNeutral(0xFF333333), CircleShape))
                            Spacer(Modifier.width(10.dp))
                            Text(item.name + if (item.optional) npString(R.string.np_f1a3cf2f741b) else "", color = if (isDone) White else Muted,
                                fontSize = NpType.Body, modifier = Modifier.weight(1f))
                            Text(if (isDone) "✓" else "${item.done}/${item.target}",
                                color = if (isDone) White else Muted, fontSize = NpType.Body)
                        }
                    }
                }
            } else if (snap.dailyRules.isNotEmpty()) {
                HorizontalDivider(color = npNeutral(0xFF282828), modifier = Modifier.padding(vertical = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snap.dailyRules.forEach { r ->
                        val isDone = doneCountFor(r, snap.date) >= totalOf(r)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .background(if (isDone) White else npNeutral(0xFF333333), CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                if (r.optional) npString(R.string.np_4c8fecf40cb0 , r.name) else r.name,
                                color = if (isDone) White else Muted,
                                fontSize = NpType.Body,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (isDone) "✓" else "–",
                                color = if (isDone) White else Muted,
                                fontFamily = FontFamily.Default,
                                fontSize = NpType.Body
                            )
                        }
                    }
                }
            }
            if (snap.weeklyEntries.isNotEmpty()) {
                HorizontalDivider(color = npNeutral(0xFF282828), modifier = Modifier.padding(vertical = 12.dp))
                val german = npLocale().language == "de"
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snap.weeklyEntries.forEach { goal ->
                        val status = when {
                            goal.paused -> npString(R.string.np_09b952c164dd)
                            goal.checked -> "\u2713  ${goal.count}/${goal.target}"
                            else -> "${goal.count}/${goal.target}"
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).background(if (goal.checked) White else npNeutral(0xFF333333), CircleShape))
                            Spacer(Modifier.width(10.dp))
                            Text(goal.name, color = White, fontSize = NpType.Body, modifier = Modifier.weight(1f))
                            Text(status, color = if (goal.checked) White else Muted, fontSize = NpType.Body)
                        }
                    }
                }
            }
        }
    }
}

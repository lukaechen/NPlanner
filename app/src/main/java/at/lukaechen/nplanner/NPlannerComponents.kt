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

internal enum class NpIcon { Minus, Plus, Back, Forward, Filter }

/** Line icons drawn in the app's stroke style, instead of text glyphs. */
@Composable
internal fun NpIconGlyph(icon: NpIcon, tint: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, Offset(w * x1, h * y1), Offset(w * x2, h * y2), stroke.width, StrokeCap.Round)
        when (icon) {
            NpIcon.Minus -> line(.2f, .5f, .8f, .5f)
            NpIcon.Plus -> { line(.2f, .5f, .8f, .5f); line(.5f, .2f, .5f, .8f) }
            NpIcon.Back -> drawPath(Path().apply { moveTo(w * .62f, h * .2f); lineTo(w * .32f, h * .5f); lineTo(w * .62f, h * .8f) }, tint, style = stroke)
            NpIcon.Forward -> drawPath(Path().apply { moveTo(w * .38f, h * .2f); lineTo(w * .68f, h * .5f); lineTo(w * .38f, h * .8f) }, tint, style = stroke)
            NpIcon.Filter -> {
                line(.15f, .28f, .85f, .28f); line(.15f, .5f, .85f, .5f); line(.15f, .72f, .85f, .72f)
                drawCircle(Panel2, w * .09f, Offset(w * .35f, h * .28f)); drawCircle(tint, w * .09f, Offset(w * .35f, h * .28f), style = stroke)
                drawCircle(Panel2, w * .09f, Offset(w * .65f, h * .5f)); drawCircle(tint, w * .09f, Offset(w * .65f, h * .5f), style = stroke)
                drawCircle(Panel2, w * .09f, Offset(w * .45f, h * .72f)); drawCircle(tint, w * .09f, Offset(w * .45f, h * .72f), style = stroke)
            }
        }
    }
}

/** Round 44 dp icon button (48 dp touch target). */
@Composable
internal fun NpIconButton(icon: NpIcon, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = npHapticClick(onClick))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(if (enabled) Panel2 else npNeutral(0xFF101010)), contentAlignment = Alignment.Center) {
            NpIconGlyph(icon, if (enabled) White else npNeutral(0xFF3A3A3A))
        }
    }
}

/** Tap grid for pickers. Values <= 0 with an empty label are blank cells; [marked] gets a red ring (today/now). */
@Composable
internal fun PickerGrid(
    items: List<Int>, columns: Int, selected: Int, label: (Int) -> String,
    enabled: (Int) -> Boolean = { true }, marked: (Int) -> Boolean = { false }, onSelect: (Int) -> Unit
) {
    val tick = npHapticClick {}
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { v ->
                    val text = label(v)
                    if (text.isEmpty()) Spacer(Modifier.weight(1f).height(40.dp)) else {
                    val isSelected = v == selected
                    val isEnabled = enabled(v)
                    Box(
                        Modifier.weight(1f).height(40.dp).clip(NpRadius.Small)
                            .background(if (isSelected) White else Panel2)
                            .then(if (!isSelected && marked(v)) Modifier.border(1.5.dp, Red, NpRadius.Small) else Modifier)
                            .clickable(enabled = isEnabled, role = Role.Button) { tick(); onSelect(v) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text, color = when { isSelected -> Bg; isEnabled -> White; else -> npNeutral(0xFF3A3A3A) },
                            fontSize = NpType.Body, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
                    }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** App-style time picker: hour and minute wheels with tick haptics, same wheels as in Training. */
@Composable
internal fun NpTimePickerDialog(title: String, initial: Int, ndot: FontFamily, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val start = initial.coerceIn(0, 1439)
    val hours = rememberLazyListState(initialFirstVisibleItemIndex = start / 60)
    val minutes = rememberLazyListState(initialFirstVisibleItemIndex = start % 60)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Panel, shape = NpRadius.Large) {
            Column(Modifier.padding(22.dp)) {
                NpDialogTitle(title)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SetNumberWheel(npString(R.string.np_fe290bdd1e87), hours, 24, Modifier.weight(1f)) { "%02d".format(it) }
                    Text(":", color = Muted, fontFamily = workoutNumberFont(), fontSize = NpType.Headline,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 22.dp))
                    SetNumberWheel(npString(R.string.np_c1335d3e7a03), minutes, 60, Modifier.weight(1f)) { "%02d".format(it) }
                }
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NpDialogButton(onClick = onDismiss, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca))
                    NpDialogButton(onClick = { onPick(centeredWheelIndex(hours) * 60 + centeredWheelIndex(minutes)) },
                        kind = NpButtonKind.Primary, label = npString(R.string.np_594308426372))
                }
            }
        }
    }
}

/** App-style date picker: month grid, days before [min] disabled, today ringed red. */
@Composable
internal fun NpDatePickerDialog(initial: LocalDate, min: LocalDate, ndot: FontFamily, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    var picked by remember { mutableStateOf(maxOf(initial, min)) }
    var month by remember { mutableStateOf(YearMonth.from(picked)) }
    val today = LocalDate.now()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Panel, shape = NpRadius.Large) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
                NpDialogTitle(npString(R.string.np_50e47039eca7))
                DisplayTitle(picked.format(DateTimeFormatter.ofPattern("EEE, d. MMM yyyy", npLocale())), ndot,
                    Modifier.padding(top = 12.dp), NpType.Headline)
                Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    NpIconButton(NpIcon.Back, npString(R.string.np_a76fe14fb61b), enabled = month > YearMonth.from(min)) { month = month.minusMonths(1) }
                    Text(month.atDay(1).format(DateTimeFormatter.ofPattern("MMMM yyyy", npLocale())).uppercase(npLocale()),
                        color = White, fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 1.6.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    NpIconButton(NpIcon.Forward, npString(R.string.np_31a9fb6d646f)) { month = month.plusMonths(1) }
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    java.time.DayOfWeek.values().forEach { d ->
                        Text(d.getDisplayName(java.time.format.TextStyle.SHORT, npLocale()).take(2).uppercase(npLocale()),
                            color = Muted, fontSize = NpType.Caption, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val offset = month.atDay(1).dayOfWeek.value - 1
                PickerGrid(
                    items = List(offset) { -it } + (1..month.lengthOfMonth()).toList(),
                    columns = 7,
                    selected = if (YearMonth.from(picked) == month) picked.dayOfMonth else -100,
                    label = { if (it > 0) "$it" else "" },
                    enabled = { !month.atDay(it).isBefore(min) },
                    marked = { month.atDay(it) == today }
                ) { picked = month.atDay(it) }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NpDialogButton(onClick = onDismiss, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca))
                    NpDialogButton(onClick = { onPick(picked) }, kind = NpButtonKind.Primary, label = npString(R.string.np_594308426372))
                }
            }
        }
    }
}

@Composable
internal fun NewTaskDialog(
    ndot: FontFamily,
    initialRule: Rule? = null,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (Rule) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var name by remember(initialRule?.id) { mutableStateOf(initialRule?.name.orEmpty()) }
    var kind by remember(initialRule?.id) { mutableStateOf(initialRule?.kind ?: RuleKind.ALLDAY) }
    var timeMin by remember(initialRule?.id) { mutableIntStateOf(initialRule?.timeMin ?: 8 * 60) }
    var timed by remember(initialRule?.id) { mutableStateOf(initialRule?.timed ?: false) }
    var every by remember(initialRule?.id) { mutableIntStateOf(initialRule?.everyMin ?: 120) }
    var startMin by remember(initialRule?.id) { mutableIntStateOf(initialRule?.fromMin ?: 8 * 60) }
    var endMin by remember(initialRule?.id) { mutableIntStateOf(initialRule?.toMin ?: 20 * 60) }
    var weeklyText by remember(initialRule?.id) { mutableStateOf((initialRule?.weeklyTarget ?: 3).toString()) }
    var oneTimeDate by remember(initialRule?.id) { mutableStateOf(initialRule?.oneTimeDate?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()) }
    var days by remember(initialRule?.id) { mutableStateOf(initialRule?.days ?: (1..7).toSet()) }
    var optional by remember(initialRule?.id) { mutableStateOf(initialRule?.optional ?: false) }
    var confirmDelete by remember { mutableStateOf(false) }

    var timePick by remember { mutableStateOf<Triple<String, Int, (Int) -> Unit>?>(null) }
    var datePick by remember { mutableStateOf(false) }
    var repeatUnit by remember(initialRule?.id) { mutableStateOf(initialRule?.repeatUnit ?: "") }
    var repeatEvery by remember(initialRule?.id) { mutableIntStateOf(initialRule?.repeatEvery ?: 1) }
    var repeatFrom by remember(initialRule?.id) { mutableStateOf(initialRule?.repeatFrom?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString()) }
    var repeatPick by remember { mutableStateOf(false) }
    fun pick(title: String, initial: Int, set: (Int) -> Unit) { timePick = Triple(title, initial, set) }
    timePick?.let { (title, initial, set) ->
        NpTimePickerDialog(title, initial, ndot, onDismiss = { timePick = null }) { set(it); timePick = null }
    }
    if (repeatPick) {
        NpDatePickerDialog(runCatching { LocalDate.parse(repeatFrom) }.getOrDefault(LocalDate.now()), LocalDate.now().minusYears(5), ndot, onDismiss = { repeatPick = false }) {
            repeatFrom = it.toString(); repeatPick = false
        }
    }
    if (datePick) {
        val initial = runCatching { LocalDate.parse(oneTimeDate) }.getOrDefault(LocalDate.now())
        // Same lower bound as before: from yesterday on.
        NpDatePickerDialog(initial, LocalDate.now().minusDays(1), ndot, onDismiss = { datePick = false }) {
            oneTimeDate = it.toString(); datePick = false
        }
    }

    val weeklyTarget = (weeklyText.toIntOrNull() ?: 0).coerceIn(1, 14)
    val valid = name.isNotBlank() &&
        (kind != RuleKind.INTERVAL || endMin >= startMin) &&
        (kind != RuleKind.ONE_TIME || runCatching { LocalDate.parse(oneTimeDate) }.isSuccess) &&
        (kind != RuleKind.WEEKLY || weeklyText.toIntOrNull() in 1..14) &&
        (kind == RuleKind.WEEKLY || kind == RuleKind.ONE_TIME || days.isNotEmpty())
    val slotCount = Rule("", "", days, kind = RuleKind.INTERVAL, everyMin = every, fromMin = startMin, toMin = endMin).slots().size
    val repeatable = kind == RuleKind.FIXED || kind == RuleKind.ALLDAY
    fun tick() = triggerHaptic(context, haptic, HapticStyle.TICK)

    // Full screen like the exercise editor: heading-font name, only the fields of the chosen kind, frosted bar.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        NpDialogSystemBars()
        Surface(Modifier.fillMaxSize(), color = Bg) {
            val backdrop = rememberGraphicsLayer()
            val blurFooter = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocalView.current.isHardwareAccelerated
            var backdropPosition by remember { mutableStateOf(Offset.Zero) }
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                Column(Modifier.fillMaxSize().then(if (blurFooter) Modifier
                    .onGloballyPositioned { backdropPosition = it.positionInRoot() }
                    .drawWithContent {
                        backdrop.record { this@drawWithContent.drawContent() }
                        drawLayer(backdrop)
                    } else Modifier).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        NpEyebrow(if (initialRule == null) npString(R.string.np_060813ffb8c9) else npString(R.string.np_98b1ae520a0a), Modifier.weight(1f))
                        if (onDelete != null) IconButton(onClick = npHapticClick { confirmDelete = true }, modifier = Modifier.size(48.dp)
                            .semantics { contentDescription = npString(R.string.np_ffa5a8a7e21d) }) { WorkoutActionIcon(WorkoutAction.DELETE, Red) }
                        SessionControlButton("close", npString(R.string.np_4ab2a0890502), onDismiss)
                    }
                    val nameStyle = TextStyle(color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Headline, lineHeight = NpType.Headline * 1.15f)
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        if (name.isEmpty()) Text(npString(R.string.np_a0b60ec855e9), style = nameStyle.copy(color = Muted.copy(alpha = .55f)))
                        androidx.compose.foundation.text.BasicTextField(name, { name = it.take(60) }, maxLines = 2,
                            textStyle = nameStyle, cursorBrush = androidx.compose.ui.graphics.SolidColor(White),
                            modifier = Modifier.fillMaxWidth())
                    }
                    Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(1.dp).background(Muted.copy(alpha = .35f)))

                    SectionLabel(npString(R.string.np_abfe09c3932d))
                    val taskKindOptions = listOf(
                        RuleKind.FIXED to npString(R.string.np_b0b30059851a),
                        RuleKind.INTERVAL to npString(R.string.np_6c03c59685ba),
                        RuleKind.ALLDAY to npString(R.string.np_e5721c734beb),
                        RuleKind.ONE_TIME to npString(R.string.np_7ba1f7ddbcf7),
                        RuleKind.WEEKLY to npString(R.string.np_d56d73957fc5)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        taskKindOptions.chunked(3).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                rowItems.forEach { (k, label) ->
                                    ChoiceChip(label, kind == k, Modifier.weight(1f)) { kind = k; tick() }
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    when (kind) {
                        RuleKind.FIXED -> {
                            SectionLabel(npString(R.string.np_b3acd2792395))
                            TimeBox(npString(R.string.np_b0b30059851a), timeMin, ndot, Modifier.fillMaxWidth()) { pick(npString(R.string.np_b0b30059851a), timeMin) { timeMin = it } }
                        }
                        RuleKind.INTERVAL -> {
                            SectionLabel(npString(R.string.np_b8f128a679b7))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(30 to npString(R.string.np_c7618bdb3fde), 60 to npString(R.string.np_d3a004e65a59), 120 to npString(R.string.np_c2c726a4f959), 240 to npString(R.string.np_0d949b4e9677)).forEach { (m, l) ->
                                    ChoiceChip(l, every == m, Modifier.weight(1f)) { every = m; tick() }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                TimeBox(npString(R.string.np_a4b078f9eb7b), startMin, ndot, Modifier.weight(1f)) { pick(npString(R.string.np_a4b078f9eb7b), startMin) { startMin = it } }
                                TimeBox(npString(R.string.np_0afaa0e566a1), endMin, ndot, Modifier.weight(1f)) { pick(npString(R.string.np_0afaa0e566a1), endMin) { endMin = it } }
                            }
                            Text(
                                if (endMin >= startMin) npString(R.string.np_9587a83db38f, slotCount) else npString(R.string.np_8e4bdae0da46),
                                color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        RuleKind.ALLDAY -> {}
                        RuleKind.ONE_TIME -> {
                            SectionLabel(npString(R.string.np_629e7ea016d4))
                            val due = runCatching { LocalDate.parse(oneTimeDate) }.getOrDefault(LocalDate.now())
                            Surface(Modifier.fillMaxWidth().clickable(onClick = npHapticClick { datePick = true }), color = Panel, shape = NpRadius.Medium) {
                                Column(Modifier.padding(horizontal = 19.dp, vertical = 14.dp)) {
                                    Text(npString(R.string.np_0aee3fb2b5a9), color = Muted, fontSize = NpType.Caption)
                                    DisplayTitle(due.format(DateTimeFormatter.ofPattern("EEE, d. MMM yyyy", npLocale())), ndot, Modifier.padding(top = 4.dp), NpType.Headline)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChoiceChip(npString(R.string.np_onetime_allday), !timed, Modifier.weight(1f)) { timed = false; tick() }
                                ChoiceChip(npString(R.string.np_onetime_time), timed, Modifier.weight(1f)) { timed = true; tick() }
                            }
                            if (timed) {
                                Spacer(Modifier.height(10.dp))
                                TimeBox(npString(R.string.np_b0b30059851a), timeMin, ndot, Modifier.fillMaxWidth()) { pick(npString(R.string.np_b0b30059851a), timeMin) { timeMin = it } }
                            }
                        }
                        RuleKind.WEEKLY -> {
                            SectionLabel(npString(R.string.np_5c4529318bde))
                            NpNumberStepper(npString(R.string.np_5c4529318bde), weeklyText, { weeklyText = it }, 1f, 1f, 14f)
                        }
                    }

                    if (repeatable) {
                        SectionLabel(npString(R.string.np_repeat_title))
                        val options = listOf(Triple("", 1, R.string.np_repeat_weekly), Triple("WEEK", 2, R.string.np_repeat_2weeks),
                            Triple("MONTH", 1, R.string.np_repeat_month), Triple("YEAR", 1, R.string.np_repeat_year))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            options.forEach { (unit, every, label) ->
                                ChoiceChip(npString(label), repeatUnit == unit && repeatEvery == every, Modifier.weight(1f)) {
                                    repeatUnit = unit; repeatEvery = every; tick()
                                }
                            }
                        }
                        if (repeatUnit.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            val from = runCatching { LocalDate.parse(repeatFrom) }.getOrDefault(LocalDate.now())
                            Surface(Modifier.fillMaxWidth().clickable(onClick = npHapticClick { repeatPick = true }), color = Panel, shape = NpRadius.Medium) {
                                Column(Modifier.padding(horizontal = 19.dp, vertical = 14.dp)) {
                                    Text(npString(R.string.np_repeat_from), color = Muted, fontSize = NpType.Caption)
                                    DisplayTitle(from.format(DateTimeFormatter.ofPattern("EEE, d. MMM yyyy", npLocale())), ndot, Modifier.padding(top = 4.dp), NpType.Headline)
                                }
                            }
                        }
                    }
                    if (kind != RuleKind.WEEKLY && kind != RuleKind.ONE_TIME && repeatUnit != "MONTH" && repeatUnit != "YEAR") {
                        SectionLabel(npString(R.string.np_950c2621787f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf(npString(R.string.np_91e885d8e5af), npString(R.string.np_fe564f789dc6), npString(R.string.np_6b7439b40105), npString(R.string.np_22bdf47be3fd), npString(R.string.np_aa77f314fab0), npString(R.string.np_50cf95cee822), npString(R.string.np_26c0ca793e8f)).forEachIndexed { i, d ->
                                val on = (i + 1) in days
                                Box(
                                    Modifier.size(38.dp).clip(CircleShape).background(if (on) White else Panel)
                                        .clickable { days = if (on) days - (i + 1) else days + (i + 1); tick() },
                                    contentAlignment = Alignment.Center
                                ) { Text(d, color = if (on) Bg else White, fontSize = NpType.Body) }
                            }
                        }
                    }

                    SectionLabel(npString(R.string.np_3d943e57f928))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip(npString(R.string.np_44e89254df74), !optional, Modifier.weight(1f)) { optional = false; tick() }
                        ChoiceChip(npString(R.string.np_9ff8f89a6660), optional, Modifier.weight(1f)) { optional = true; tick() }
                    }
                    Spacer(Modifier.height(120.dp))
                }
                FrostedActionBar(if (blurFooter) backdrop else null, { backdropPosition },
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).padding(bottom = 28.dp)) {
                    FrostedBarAction(npString(R.string.np_07af7cb30fca), "close", false, true, onDismiss)
                    FrostedBarAction(if (initialRule == null) npString(R.string.np_846460c3195a) else npString(R.string.np_70b73bbc118d), "check", true, valid) {
                        onSave(
                            Rule(
                                id = initialRule?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                days = if (kind == RuleKind.WEEKLY || (repeatable && (repeatUnit == "MONTH" || repeatUnit == "YEAR"))) (1..7).toSet() else if (kind == RuleKind.ONE_TIME) emptySet() else days,
                                kind = kind,
                                timeMin = timeMin,
                                everyMin = every,
                                fromMin = startMin,
                                toMin = endMin,
                                weeklyTarget = if (kind == RuleKind.WEEKLY) weeklyTarget else 1,
                                oneTimeDate = if (kind == RuleKind.ONE_TIME) oneTimeDate else "",
                                timed = kind == RuleKind.ONE_TIME && timed,
                                repeatUnit = if (repeatable) repeatUnit else "",
                                repeatEvery = if (repeatable && repeatUnit.isNotEmpty()) repeatEvery else 1,
                                repeatFrom = if (repeatable && repeatUnit.isNotEmpty()) repeatFrom else "",
                                archived = initialRule?.archived ?: false,
                                optional = optional,
                                createdDate = initialRule?.createdDate.orEmpty()
                            )
                        )
                    }
                }
            }
        }
    }
    if (confirmDelete && onDelete != null) AlertDialog(onDismissRequest = { confirmDelete = false }, containerColor = Panel, shape = NpRadius.Large,
        properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        title = { NpDialogTitle(npString(R.string.np_312271269f9c)) },
        text = { Text(npString(R.string.np_112b7703e5da), color = Muted) },
        confirmButton = { NpDialogButton(onClick = { confirmDelete = false; onDelete() }, kind = NpButtonKind.Destructive, label = npString(R.string.np_ffa5a8a7e21d)) },
        dismissButton = { NpDialogButton(onClick = { confirmDelete = false }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca)) })
}

@Composable
internal fun SectionLabel(
    text: String,
    topPadding: Dp = 26.dp,
    bottomPadding: Dp = 12.dp
) {
    NpEyebrow(text, Modifier.padding(top = topPadding, bottom = bottomPadding))
}

/** Dialog heading in the user's heading font. With [eyebrow], the shared heading row sits above it. */
@Composable
internal fun NpDialogTitle(text: String, eyebrow: String? = null) {
    if (eyebrow != null) Column {
        NpEyebrow(eyebrow)
        Spacer(Modifier.height(6.dp))
        DisplayTitle(text, LocalNdot.current, fontSize = NpType.Headline)
    } else Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(Red, CircleShape))
        Spacer(Modifier.width(8.dp))
        DisplayTitle(text, LocalNdot.current, fontSize = NpType.Headline)
    }
}

internal enum class NpButtonKind { Primary, Destructive, Quiet }

/** One button style for every dialog: white pill = main action, red pill = destructive, quiet text = cancel/close. */
@Composable
internal fun NpDialogButton(onClick: () -> Unit, kind: NpButtonKind, label: String, enabled: Boolean = true) {
    val click = npActionWithHaptics(when (kind) {
        NpButtonKind.Primary -> HapticStyle.CONFIRM
        NpButtonKind.Destructive -> HapticStyle.DELETE
        NpButtonKind.Quiet -> HapticStyle.TICK
    }, onClick)
    // Quiet = flat frosted pill exactly like the nav bar: one tint, one hairline, no gradient.
    val dark = Bg.luminance() < .5f
    val glassEdge = (if (dark) Color.White else Color(0xFF333335)).copy(alpha = .23f)
    val glassFill = SolidColor((if (dark) Color(0xFF242429) else Color(0xFFF2F2F1)).copy(alpha = .85f))
    val bg = when (kind) { NpButtonKind.Primary -> SolidColor(White); NpButtonKind.Destructive -> SolidColor(Red); NpButtonKind.Quiet -> glassFill }
    val fg = when (kind) { NpButtonKind.Primary -> Bg; NpButtonKind.Destructive -> Color.White; NpButtonKind.Quiet -> White }
    val pill = RoundedCornerShape(percent = 50)
    Box(
        Modifier
            .padding(start = 8.dp)
            .heightIn(min = 44.dp)
            .alpha(if (enabled) 1f else .38f)
            .clip(pill)
            .background(bg)
            .then(if (kind == NpButtonKind.Quiet) Modifier.border(1.dp, glassEdge, pill) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = click)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = NpType.Body, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

internal fun dayLabel(days: Set<Int>): String =
    if (days.size == 7) npString(R.string.np_3e286c337675) else days.sorted().joinToString(" · ") { listOf(npString(R.string.np_91e885d8e5af), npString(R.string.np_fe564f789dc6), npString(R.string.np_6b7439b40105), npString(R.string.np_22bdf47be3fd), npString(R.string.np_aa77f314fab0), npString(R.string.np_50cf95cee822), npString(R.string.np_26c0ca793e8f))[it - 1] }

/** A full-screen dialog has its own window, so it needs its own status and navigation bar icon colours. */
@Composable
internal fun NpDialogSystemBars() {
    val view = LocalView.current
    val light = NPlannerAppearance.palette.background.luminance() > .36f
    SideEffect {
        val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window ?: return@SideEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}

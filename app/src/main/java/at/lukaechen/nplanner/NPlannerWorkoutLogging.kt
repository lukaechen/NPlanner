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

internal const val MAX_SET_WEIGHT_KG = 500
internal const val QUARTERS_PER_KG = 4
internal const val MAX_SET_WEIGHT_TICKS = MAX_SET_WEIGHT_KG * QUARTERS_PER_KG
internal const val MAX_SET_REPS = 500

internal class SetWheelState(
    val weight: LazyListState,
    val repetitions: LazyListState
) {
    val weightKg: Float get() = centeredWheelIndex(weight).toFloat() / QUARTERS_PER_KG
    val reps: Int get() = centeredWheelIndex(repetitions) + 1
    fun isMoving(withWeight: Boolean): Boolean = repetitions.isScrollInProgress ||
        (withWeight && weight.isScrollInProgress)
}

@Composable
internal fun rememberSetWheelState(initialWeight: Float, initialReps: Int): SetWheelState {
    val ticks = ((if (initialWeight.isFinite()) initialWeight else 0f)
        .coerceIn(0f, MAX_SET_WEIGHT_KG.toFloat()) * QUARTERS_PER_KG).roundToInt()
    val weight = rememberLazyListState(initialFirstVisibleItemIndex = ticks)
    val reps = rememberLazyListState(initialFirstVisibleItemIndex = initialReps.coerceIn(1, MAX_SET_REPS) - 1)
    return remember(weight, reps) { SetWheelState(weight, reps) }
}

internal fun centeredWheelIndex(list: LazyListState): Int {
    val info = list.layoutInfo
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    return info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2f - center) }?.index
        ?: list.firstVisibleItemIndex
}

// A gesture started on a wheel stays there, even when it hits its bounds.
internal object SetWheelScrollBoundary : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        Offset(0f, available.y)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(0f, available.y)
}

internal fun playSetWheelTick(view: android.view.View, vibrator: Vibrator?) {
    if (!view.isHapticFeedbackEnabled || !view.isAttachedToWindow || !view.hasWindowFocus()) return
    if (vibrator != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val played = runCatching {
            val effect = VibrationEffect.createOneShot(7L, 30)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(effect, android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_TOUCH))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
            }
        }.isSuccess
        if (played) return
    }
    view.performHapticFeedback(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
    else android.view.HapticFeedbackConstants.TEXT_HANDLE_MOVE)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SetNumberWheel(
    label: String,
    list: LazyListState,
    count: Int,
    modifier: Modifier = Modifier,
    valueLabel: (Int) -> String
) {
    val rowHeight = 38.dp
    val selectedIndex by remember(list) { derivedStateOf { centeredWheelIndex(list) } }
    val view = LocalView.current
    val snap = rememberSnapFlingBehavior(lazyListState = list)
    val maxVelocity = with(LocalDensity.current) { 1450.dp.toPx() }
    val fling = remember(snap, maxVelocity) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val scroll = this
                return with(snap) { scroll.performFling(initialVelocity.coerceIn(-maxVelocity, maxVelocity)) }
            }
        }
    }
    val scope = rememberCoroutineScope()
    val vibrator = remember(view) {
        val context = view.context
        @Suppress("DEPRECATION") // no replacement for reading the user's haptics choice
        if (android.provider.Settings.System.getInt(context.contentResolver,
            android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0 ||
            context.checkSelfPermission(android.Manifest.permission.VIBRATE) != android.content.pm.PackageManager.PERMISSION_GRANTED) null
        else {
            @Suppress("DEPRECATION")
            val motor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            else context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            motor?.takeIf { it.hasVibrator() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && it.hasAmplitudeControl() }
        }
    }
    LaunchedEffect(list, view, vibrator) {
        var previous = centeredWheelIndex(list)
        snapshotFlow { centeredWheelIndex(list) }.collect { index ->
            if (index != previous && list.isScrollInProgress) playSetWheelTick(view, vibrator)
            previous = index
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val secondary = Muted
        val primary = White
        Text(label, color = secondary, fontSize = NpType.Body, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(rowHeight * 3).clip(NpRadius.Small)
            .nestedScroll(SetWheelScrollBoundary), contentAlignment = Alignment.Center) {
            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(rowHeight)
                .background(primary.copy(alpha = 0.075f), NpRadius.Small))
            LazyColumn(state = list, flingBehavior = fling,
                contentPadding = PaddingValues(vertical = rowHeight), modifier = Modifier.fillMaxSize()) {
                items(count) { index ->
                    val isSelected = index == selectedIndex
                    val emphasize by animateFloatAsState(if (isSelected) 1f else 0f, tween(125), label = "wheelFocus")
                    Box(Modifier.fillMaxWidth().height(rowHeight)
                        .semantics { this.selected = isSelected }
                        .clickable { scope.launch { list.animateScrollToItem(index) } },
                        contentAlignment = Alignment.Center) {
                        Text(valueLabel(index), color = primary, fontFamily = workoutNumberFont(),
                            fontSize = NpType.Headline, fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum"), maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                alpha = 0.32f + 0.68f * emphasize
                                scaleX = 0.78f + 0.22f * emphasize
                                scaleY = scaleX
                            })
                    }
                }
            }
        }

    }
}

@Composable
internal fun StrengthSetWheels(wheels: SetWheelState, withWeight: Boolean) {
    val locale = npLocale()
    val german = locale.language == "de"
    val separator = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
    val fractions = listOf("00", "25", "50", "75")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (withWeight) {
            SetNumberWheel(npString(R.string.np_237d426ca60f), wheels.weight,
                MAX_SET_WEIGHT_TICKS + 1, Modifier.weight(1.25f)) { ticks ->
                "${ticks / QUARTERS_PER_KG}$separator${fractions[ticks % QUARTERS_PER_KG]}"
            }
        }
        SetNumberWheel(npString(R.string.np_153aa01039aa), wheels.repetitions,
            MAX_SET_REPS, Modifier.weight(1f)) { (it + 1).toString() }
    }
}

@Composable
internal fun QuickWorkoutSet(
    exercise: Exercise, workout: Workout, today: String, lastLog: ExerciseLog?,
    onSave: (ExerciseLog) -> Unit, editing: ExerciseLog? = null,
    startingStrengthSet: Boolean = false,
    directLogging: Boolean = false
) {
    val weighted = exercise.kind == ExerciseKind.WEIGHT
    val strength = weighted || exercise.kind == ExerciseKind.BODYWEIGHT
    val wheels = if (strength) key(exercise.id, workout.id, editing?.id) {
        rememberSetWheelState(
            editing?.weightKg ?: lastLog?.weightKg ?: workout.targetWeights[exercise.id] ?: exercise.targetWeightKg,
            editing?.reps?.takeIf { it > 0 } ?: lastLog?.reps?.takeIf { it > 0 } ?: workout.amrapTargets[exercise.id] ?: exercise.targetReps
        )
    } else null
    val initialSeconds = editing?.seconds ?: lastLog?.seconds?.takeIf { it > 0 } ?: exercise.targetSeconds.coerceAtLeast(0)
    var minutes by remember(exercise.id, workout.id, editing?.id) { mutableStateOf((initialSeconds / 60).toString()) }
    var seconds by remember(exercise.id, workout.id, editing?.id) { mutableStateOf((initialSeconds % 60).toString().padStart(2, '0')) }
    var distance by remember(exercise.id, workout.id, editing?.id) { mutableStateOf((editing ?: lastLog)?.distanceKm?.takeIf { it > 0f }?.toString() ?: "") }
    val secondsPart = seconds.toIntOrNull() ?: -1
    val duration = (minutes.toIntOrNull() ?: 0) * 60 + secondsPart.coerceAtLeast(0)
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        if (wheels != null) {
            StrengthSetWheels(wheels, weighted)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(3) }, label = { Text(npString(R.string.np_497af2bfa633)) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(seconds, { seconds = it.filter(Char::isDigit).take(2) }, label = { Text(npString(R.string.np_3655e933dceb)) }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            if (exercise.kind == ExerciseKind.CARDIO) {
                OutlinedTextField(distance, { distance = it.take(8) }, label = { Text(npString(R.string.np_4760da9619a0)) }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                val kmPreview = distance.replace(',', '.').toFloatOrNull() ?: 0f
                if (kmPreview > 0f && duration > 0) {
                    val pace = (duration / kmPreview).roundToInt(); val speed = kmPreview / (duration / 3600f)
                    Text("%d:%02d min/km · Ø %.2f km/h".format(npLocale(), pace / 60, pace % 60, speed), color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        val parsedKm = distance.replace(',', '.').toFloatOrNull()
        val km = parsedKm ?: 0f
        val valid = when (exercise.kind) {
            ExerciseKind.WEIGHT, ExerciseKind.BODYWEIGHT -> wheels != null && !wheels.isMoving(weighted)
            ExerciseKind.TIMED -> duration in 1..86400 && secondsPart in 0..59
            ExerciseKind.CARDIO -> duration in 1..86400 && secondsPart in 0..59 && (distance.isBlank() || parsedKm != null) && km in 0f..1000f
            ExerciseKind.AMRAP -> false
        }
        Button(onClick = {
            if (valid && wheels?.isMoving(weighted) != true) {
                val base = editing ?: ExerciseLog(UUID.randomUUID().toString(), exercise.id, today, workoutId = workout.id)
                val changed = when (exercise.kind) {
                    ExerciseKind.WEIGHT -> {
                        val picked = wheels?.weightKg ?: 0f
                        val prior = editing?.weightKg
                        val weight = if (prior != null && prior.isFinite() && prior in 0f..MAX_SET_WEIGHT_KG.toFloat() &&
                            picked == (prior * QUARTERS_PER_KG).roundToInt().toFloat() / QUARTERS_PER_KG) prior else picked
                        base.copy(weightKg = weight, reps = wheels?.reps ?: base.reps)
                    }
                    ExerciseKind.BODYWEIGHT -> base.copy(reps = wheels?.reps ?: base.reps)
                    ExerciseKind.TIMED -> base.copy(seconds = duration)
                    ExerciseKind.CARDIO -> base.copy(seconds = duration, distanceKm = km)
                    ExerciseKind.AMRAP -> base
                }
                onSave(changed)
            }
        }, enabled = valid, shape = NpRadius.Small,
            colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(46.dp)) {
            Text(when {
                editing != null -> npString(R.string.np_70b73bbc118d)
                directLogging && strength -> npString(R.string.np_f31b77ee81d2)
                startingStrengthSet -> npString(R.string.np_4d5975d4a344)
                exercise.kind == ExerciseKind.CARDIO -> "+ EINTRAG"
                else -> "+ SATZ"
            }, fontSize = NpType.Body)
        }
    }
}

internal fun workoutMonotonicNow(): Long = android.os.SystemClock.elapsedRealtime()
internal data class WorkoutTiming(val active: Long, val rest: Long, val preparation: Long, val total: Long)
internal fun workoutTimeBreakdown(total: Long, active: Long, rest: Long): WorkoutTiming {
    val safeTotal = total.coerceAtLeast(0L)
    val safeActive = active.coerceIn(0L, safeTotal)
    val safeRest = rest.coerceIn(0L, safeTotal - safeActive)
    return WorkoutTiming(safeActive, safeRest, safeTotal - safeActive - safeRest, safeTotal)
}

internal enum class WorkoutLoggingMode { LOG, LIVE }

internal fun isCardioOnly(workout: Workout, exercises: List<Exercise>): Boolean =
    workout.kind != WorkoutKind.AMRAP && workout.exerciseIds.isNotEmpty() &&
        workout.exerciseIds.all { id -> exercises.any { it.id == id && it.kind == ExerciseKind.CARDIO } }

internal fun measuredSetRest(start: Long, deadline: Long, now: Long): Long =
    if (start > 0L && deadline > start) (minOf(deadline, now) - start).coerceAtLeast(0L) else 0L

/** [onRest] gets the milliseconds left of the rest, or 0 when no rest is running (for the notification). */
internal class PhoneSetFlow(private val prefs: android.content.SharedPreferences, restoreRest: Boolean, private val onRest: (Long) -> Unit = {}) {
    val restDeadlineState = mutableLongStateOf(if (restoreRest) prefs.getLong("workout_rest_deadline_v77", 0L) else 0L)
    val frozenRestState = mutableLongStateOf(if (restoreRest) prefs.getLong("workout_rest_frozen_v77", 0L) else 0L)
    private var activeMs by mutableLongStateOf(prefs.getLong("workout_set_ms_v75", 0L))
    private var restMs by mutableLongStateOf(prefs.getLong("workout_rest_ms_v75", 0L))
    private var activeSince by mutableLongStateOf(0L)
    private var restSince by mutableLongStateOf(prefs.getLong("workout_rest_since_v77", 0L))
    var restExercise by mutableStateOf(prefs.getString("workout_rest_exercise_v77", null))
    fun startActive() { if (activeSince == 0L) activeSince = workoutMonotonicNow() }
    fun stopActive() {
        if (activeSince == 0L) return
        activeMs += (workoutMonotonicNow() - activeSince).coerceAtLeast(0L)
        activeSince = 0L
        prefs.edit().putLong("workout_set_ms_v75", activeMs).apply()
    }
    fun acceptRest(exerciseId: String, seconds: Int, now: Long) {
        val next = now + seconds * 1000L
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
            restExercise = exerciseId
            updateRest(now, restDeadlineState.longValue, next, frozenRestState.longValue)
            restDeadlineState.longValue = next
            restFor = null
        }
    }
    fun updateRest(now: Long, previousDeadline: Long, nextDeadline: Long, frozen: Long) {
        restMs += measuredSetRest(restSince, previousDeadline, now)
        restSince = if (nextDeadline > now) now else 0L
        if (restSince == 0L && frozen == 0L) restExercise = null
        prefs.edit().putLong("workout_rest_ms_v75", restMs)
            .putLong("workout_rest_since_v77", restSince)
            .putLong("workout_rest_deadline_v77", nextDeadline)
            .putLong("workout_rest_frozen_v77", frozen)
            .putString("workout_rest_exercise_v77", restExercise).apply()
        onRest(if (nextDeadline > now) nextDeadline - now else 0L)
    }
    fun times(startedAt: Long, deadline: Long, now: Long = workoutMonotonicNow()): WorkoutTiming {
        val started = prefs.getLong("workout_mono_start_v75", -1L)
        val total = if (startedAt <= 0L) 0L else if (started in 0L..now) now - started
            else (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
        val active = activeMs + if (activeSince > 0L) (now - activeSince).coerceAtLeast(0L) else 0L
        val rest = restMs + measuredSetRest(restSince, deadline, now)
        return workoutTimeBreakdown(total, active, rest)
    }
    var running by mutableStateOf<ExerciseLog?>(null)
    var draft by mutableStateOf<ExerciseLog?>(null)
    var restFor by mutableStateOf<String?>(null)
}

@Composable
internal fun PhoneSetAction(label: String, enabled: Boolean, action: () -> Unit) {
    Button(onClick = npHapticClick(action), enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp),
        shape = NpRadius.Small,
        colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg)) { Text(label) }
}

@Composable
internal fun WorkoutExerciseStack(
    workout: Workout,
    exercises: List<Exercise>,
    logs: List<ExerciseLog>,
    today: String,
    isActive: Boolean,
    loggingMode: WorkoutLoggingMode,
    onStartRest: (String, Int) -> Unit,
    setFlow: PhoneSetFlow,
    restDeadline: Long,
    frozenRest: Long,
    workoutPaused: Boolean,
    onPlan: (Exercise, Float, Int) -> Unit,
    sessionId: String,
    scrollState: ScrollState,
    viewportTop: Float,
    viewportBottom: Float,
    onReorder: (List<String>) -> Unit,
    onSelect: (Exercise) -> Unit,
    onQuickLog: (ExerciseLog) -> Unit,
    onRemoveExercise: ((String) -> Unit)? = null
) {
    val restInProgress = restDeadline > 0L || frozenRest > 0L
    var order by remember(workout.id) { mutableStateOf(exercises.map { it.id }) }
    var draggedId by remember(workout.id) { mutableStateOf<String?>(null) }
    var pointerY by remember { mutableFloatStateOf(0f) }
    var grabOffset by remember { mutableFloatStateOf(0f) }
    var listTop by remember { mutableFloatStateOf(0f) }
    var expandedId by remember(workout.id, sessionId, isActive) {
        mutableStateOf(if (isActive) setFlow.running?.exerciseId ?: setFlow.restFor ?: setFlow.restExercise ?: exercises.firstOrNull()?.id else null)
    }
    val german = npLocale().language == "de"
    val preferences = NPlannerStore.get(LocalContext.current)
    val setsByExercise = remember(logs, workout.id, sessionId, isActive) {
        if (isActive) logs.filter { it.workoutId == workout.id && it.sessionId == sessionId }.groupBy { it.exerciseId }
        else emptyMap()
    }
    val heights = remember(workout.id) { mutableStateMapOf<String, Int>() }
    val latestExercises by rememberUpdatedState(exercises)
    val latestReorder by rememberUpdatedState(onReorder)
    val latestSelect by rememberUpdatedState(onSelect)
    val density = LocalDensity.current
    val gap = with(density) { 10.dp.toPx() }
    val defaultHeight = with(density) { 84.dp.toPx() }
    val edge = with(density) { 48.dp.toPx() }
    val latestViewportTop by rememberUpdatedState(viewportTop)
    val latestViewportBottom by rememberUpdatedState(viewportBottom)
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(exercises.map { it.id }, draggedId) {
        if (draggedId == null) order = exercises.map { it.id }
    }
    fun topOf(id: String): Float {
        var y = 0f
        for (item in order) {
            if (item == id) return y
            y += (heights[item]?.toFloat() ?: defaultHeight) + gap
        }
        return y
    }
    fun moveAtPointer() {
        val id = draggedId ?: return
        val from = order.indexOf(id)
        if (from < 0) return
        val center = pointerY - listTop - grabOffset + (heights[id]?.toFloat() ?: defaultHeight) / 2f
        var to = from
        if (from < order.lastIndex) {
            val next = order[from + 1]
            if (center > topOf(next) + (heights[next]?.toFloat() ?: defaultHeight) / 2f) to = from + 1
        }
        if (to == from && from > 0) {
            val previous = order[from - 1]
            if (center < topOf(previous) + (heights[previous]?.toFloat() ?: defaultHeight) / 2f) to = from - 1
        }
        if (to != from) order = order.toMutableList().apply { add(to, removeAt(from)) }
    }
    LaunchedEffect(draggedId) {
        if (draggedId != null) {
            while (true) {
                val top = latestViewportTop
                val bottom = latestViewportBottom
                val speed = when {
                    bottom <= top -> 0f
                    pointerY < top + edge -> -((top + edge - pointerY) / edge).coerceIn(0f, 1f) * 16f
                    pointerY > bottom - edge -> ((pointerY - bottom + edge) / edge).coerceIn(0f, 1f) * 16f
                    else -> 0f
                }
                if (speed != 0f) {
                    val moved = scrollState.scrollBy(speed)
                    // The next layout updates listTop; pointer stays in screen coordinates.
                    if (moved != 0f) moveAtPointer()
                }
                delay(16)
            }
        }
    }
    Column(Modifier.fillMaxWidth().onGloballyPositioned { listTop = it.positionInRoot().y },
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        order.forEachIndexed { index, id ->
            val ex = exercises.firstOrNull { it.id == id } ?: return@forEachIndexed
            key(id) {
                val dragging = draggedId == id
                val translation = if (dragging) pointerY - listTop - grabOffset - topOf(id) else 0f
                val ownLogs = setsByExercise[id].orEmpty()
                val lastLog = ownLogs.lastOrNull() ?: if (ex.kind == ExerciseKind.CARDIO || ex.kind == ExerciseKind.TIMED)
                    logs.lastOrNull { it.exerciseId == id } else null
                val expanded = expandedId == id
                Surface(
                    modifier = Modifier.fillMaxWidth().onSizeChanged { heights[id] = it.height }
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer { translationY = translation; scaleX = if (dragging) 1.015f else 1f; scaleY = if (dragging) 1.015f else 1f },
                    color = if (dragging || expanded) Panel2 else Panel,
                    shape = NpRadius.Medium,
                    shadowElevation = if (dragging) 8.dp else 0.dp
                ) {
                    Column {
                        Row(
                            Modifier.fillMaxWidth().then(if (exercises.size > 1) Modifier.pointerInput(id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { local ->
                                        if (draggedId == null) {
                                            grabOffset = local.y
                                            pointerY = listTop + topOf(id) + local.y
                                            draggedId = id
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                        }
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (draggedId == id) { pointerY += amount.y; moveAtPointer() }
                                    },
                                    onDragEnd = {
                                        if (draggedId == id) {
                                            val valid = latestExercises.map { it.id }.toSet()
                                            val finalOrder = order.filter { it in valid }
                                            if (finalOrder.size == valid.size && finalOrder != latestExercises.map { it.id }) latestReorder(finalOrder)
                                            draggedId = null
                                        }
                                    },
                                    onDragCancel = { order = latestExercises.map { it.id }; draggedId = null }
                                )
                            } else Modifier).clickable(
                                onClick = npHapticClick {
                                    val lockedId = setFlow.running?.exerciseId ?: setFlow.restFor
                                    if (lockedId == null) expandedId = if (expanded) null else id
                                    else expandedId = lockedId
                                }
                            ).heightIn(min = 76.dp).padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Position badge: solid once sets are logged, ringed while open, quiet otherwise.
                            val done = isActive && ownLogs.isNotEmpty()
                            Box(Modifier.size(32.dp).clip(CircleShape)
                                .background(if (done) White else Color.Transparent)
                                .border(1.dp, when { done -> White; expanded -> White; else -> Muted.copy(alpha = .45f) }, CircleShape),
                                contentAlignment = Alignment.Center) {
                                Text("${index + 1}", color = when { done -> Bg; expanded -> White; else -> Muted },
                                    fontFamily = workoutNumberFont(), fontSize = NpType.Body, style = TextStyle(fontFeatureSettings = "tnum"))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(ex.name, color = White, fontSize = NpType.Title, lineHeight = 21.sp,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) { ExerciseKindIcon(ex.kind) }
                                    Spacer(Modifier.width(6.dp))
                                    val runningHere = isActive && setFlow.running?.exerciseId == id
                                    Text(when {
                                            runningHere -> npString(R.string.np_631cf68cea67)
                                            isActive && ownLogs.isNotEmpty() -> npString(R.string.np_1221f3fe1563, ownLogs.size)
                                            else -> exerciseSummary(ex)
                                        },
                                        color = when { runningHere -> Red; isActive && ownLogs.isNotEmpty() -> White; else -> Muted }, fontSize = NpType.Caption,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            val arrowRotation by animateFloatAsState(if (expanded) 180f else 0f,
                                animationSpec = tween(160), label = "exerciseChevron")
                            Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ = arrowRotation }) {
                                val path = Path().apply {
                                    moveTo(size.width*.22f,size.height*.38f)
                                    lineTo(size.width*.50f,size.height*.66f)
                                    lineTo(size.width*.78f,size.height*.38f)
                                }
                                drawPath(path, White, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                        if (expanded) {
                            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                                if (isActive && ex.kind != ExerciseKind.AMRAP) {
                                    val running = setFlow.running
                                    val pending = setFlow.restFor
                                    val strength = ex.kind == ExerciseKind.WEIGHT || ex.kind == ExerciseKind.BODYWEIGHT
                                    when {
                                        loggingMode == WorkoutLoggingMode.LOG -> {
                                            QuickWorkoutSet(ex, workout, today, lastLog,
                                                onSave = onQuickLog, directLogging = true)
                                        }
                                        running != null && running.exerciseId == id -> {
                                            Text(npString(R.string.np_631cf68cea67), color = Red,
                                                fontSize = NpType.Caption, letterSpacing = 1.3.sp)
                                            DisplayTitle(logSummary(ex, running), workoutNumberFont(), fontSize = NpType.Headline)
                                            PhoneSetAction(npString(R.string.np_83c1ced922b9), !workoutPaused) {
                                                if (setFlow.running?.id == running.id) {
                                                    setFlow.stopActive()
                                                    setFlow.running = null
                                                    setFlow.restFor = id
                                                    onQuickLog(running)
                                                }
                                            }
                                            TextButton(onClick = {
                                                setFlow.stopActive()
                                                setFlow.draft = running
                                                setFlow.running = null
                                            }) { Text(npString(R.string.np_56f3e16d6fb7), color = Muted) }
                                        }
                                        pending == id -> {
                                            val restKey = "rest_target:${workout.id}:$id"
                                            val initial = preferences.getInt(restKey, 60).takeIf { it > 0 }?.coerceIn(5, 600) ?: 60
                                            val wheel = rememberLazyListState(initialFirstVisibleItemIndex = ((initial + 2) / 5).coerceIn(1, 120) - 1)
                                            SetNumberWheel(npString(R.string.np_a52db6aecbe1), wheel, 120, Modifier.fillMaxWidth()) {
                                                workoutClockLabel((it + 1) * 5000L)
                                            }
                                            PhoneSetAction(npString(R.string.np_bf709898b14b),
                                                !wheel.isScrollInProgress && !workoutPaused) {
                                                if (setFlow.restFor == id && !wheel.isScrollInProgress && !workoutPaused) {
                                                    val seconds = (centeredWheelIndex(wheel) + 1) * 5
                                                    onStartRest(id, seconds)
                                                    preferences.edit().putInt(restKey, seconds).apply()
                                                }
                                            }
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                SessionControlButton("skip", npString(R.string.np_1f05d3973569)) {
                                                    if (setFlow.restFor == id) setFlow.restFor = null
                                                }
                                            }
                                        }
                                        running != null || pending != null || restInProgress || workoutPaused -> {
                                            Text(when {
                                                workoutPaused -> npString(R.string.np_0c869ae27f72)
                                                restInProgress -> npString(R.string.np_6698247ba0a7)
                                                else -> npString(R.string.np_653dcd9064af)
                                            }, color = Muted, fontSize = NpType.Body)
                                        }
                                        strength -> {
                                            val seed = setFlow.draft?.takeIf { it.exerciseId == id } ?: lastLog
                                            QuickWorkoutSet(ex, workout, today, seed, onSave = { log ->
                                                if (setFlow.running == null && setFlow.restFor == null) {
                                                    setFlow.draft = null
                                                    setFlow.running = log
                                                    setFlow.startActive()
                                                }
                                            }, startingStrengthSet = true)
                                        }
                                        else -> QuickWorkoutSet(ex, workout, today, lastLog, onSave = onQuickLog)
                                    }
                                    LiveExerciseSets(workout, ex, ownLogs, today, onQuickLog)
                                } else if (!isActive && ex.kind in listOf(ExerciseKind.WEIGHT, ExerciseKind.BODYWEIGHT)) {
                                    val weighted = ex.kind == ExerciseKind.WEIGHT
                                    val wheels = rememberSetWheelState(workout.targetWeights[id] ?: ex.targetWeightKg,
                                        workout.amrapTargets[id] ?: ex.targetReps)
                                    StrengthSetWheels(wheels, weighted)
                                    val restKey = "rest_target:${workout.id}:$id"
                                    var restSeconds by remember(restKey) { mutableIntStateOf(preferences.getInt(restKey, 0).coerceIn(0, 600)) }
                                    var editRest by remember(restKey) { mutableStateOf(false) }
                                    TextButton(onClick = { editRest = true }) {
                                        Text(if (restSeconds == 0) (npString(R.string.np_413ecf58772f))
                                            else (npString(R.string.np_3951719550b4)) + workoutClockLabel(restSeconds * 1000L), color = Muted)
                                    }
                                    if (editRest) RestSecondsDialog(restSeconds, onDismiss = { editRest = false }) { seconds ->
                                        preferences.edit().putInt(restKey, seconds).apply()
                                        restSeconds = seconds
                                        editRest = false
                                    }
                                    Button(onClick = npHapticClick { if (!wheels.isMoving(weighted)) onPlan(ex, wheels.weightKg, wheels.reps) },
                                        enabled = !wheels.isMoving(weighted), modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg)) {
                                        Text(npString(R.string.np_bdcad68bb717))
                                    }
                                } else Text(exerciseSummary(ex), color = Muted, fontSize = NpType.Body)
                                // Secondary actions live here instead of crowding the row header.
                                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExerciseCardAction(npString(R.string.np_e643fc8f64d5), White,
                                        enabled = setFlow.running == null && setFlow.restFor == null) { latestSelect(ex) }
                                    if (onRemoveExercise != null) {
                                        ExerciseCardAction(npString(R.string.np_ec0e83297e1f, ex.name), Red) { onRemoveExercise(id) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal class RecordEntry(val exercise: Exercise, val value: String, val date: String, val trend: List<Float>)

/** Best value per training day, oldest first, in the unit the record is measured in. */
internal fun recordTrend(ex: Exercise, logs: List<ExerciseLog>): List<Float> =
    logs.groupBy { it.date }.toSortedMap().values.map { day ->
        day.maxOf { log -> when (ex.kind) {
            ExerciseKind.WEIGHT -> log.weightKg
            ExerciseKind.CARDIO -> log.seconds.toFloat()
            ExerciseKind.TIMED -> if (ex.targetReps > 1) log.reps.toFloat() else log.seconds.toFloat()
            else -> log.reps.toFloat()
        } }
    }

/** Gain from the first training day to the best day, e.g. "+10 kg"; null when there is nothing to compare yet. */
internal fun recordGainText(ex: Exercise, trend: List<Float>): String? {
    if (trend.size < 2) return null
    val delta = (trend.maxOrNull() ?: 0f) - trend.first()
    if (delta <= 0f) return null
    return "+" + when (ex.kind) {
        ExerciseKind.WEIGHT -> fmtKg(delta)
        ExerciseKind.CARDIO -> npString(R.string.np_0e961ac28402, (delta / 60f).roundToInt())
        ExerciseKind.TIMED -> if (ex.targetReps > 1) npString(R.string.np_6a8982ba88d0, delta.roundToInt())
            else npString(R.string.np_7f854c57c3cb, delta.roundToInt())
        else -> npString(R.string.np_6a8982ba88d0, delta.roundToInt())
    }
}

/** One number tile in the exercise page: label, value in the heading font, optional NEU marker and gain. */
@Composable
internal fun ExerciseStat(label: String, value: String, modifier: Modifier, note: String? = null) {
    Surface(color = Panel, shape = NpRadius.Medium, modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
            }
            Text(value.uppercase(npLocale()), color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Title,
                lineHeight = 20.sp, maxLines = 2, modifier = Modifier.padding(top = 8.dp))
            if (note != null) Text(note, color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Record tile: name, then the number big with its unit set apart, record date and gain on one line. No graphic. */
@Composable
internal fun RecordTile(entry: RecordEntry, modifier: Modifier, onClick: () -> Unit) {
    Surface(modifier.height(156.dp).clip(NpRadius.Medium).clickable(onClick = npHapticClick(onClick)),
        color = Panel, shape = NpRadius.Medium) {
        Column(Modifier.padding(14.dp)) {
            Text(entry.exercise.name, color = White, fontSize = NpType.Body, fontWeight = FontWeight.Medium, maxLines = 2,
                overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
            Spacer(Modifier.weight(1f))
            RecordValue(entry.value, 30.sp)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(recordDateLabel(entry.date), color = Muted, fontSize = NpType.Caption, maxLines = 1, modifier = Modifier.weight(1f))
                recordGainText(entry.exercise, entry.trend)?.let { GainPill(it) }
            }
        }
    }
}

/** Record value split into the leading number (heading font, big) and the rest as a small muted unit, e.g. "80" + "KG × 8". */
@Composable
internal fun RecordValue(value: String, size: TextUnit) {
    val number = value.substringBefore(' ')
    val unit = value.substringAfter(' ', "").uppercase(npLocale())
    Row(verticalAlignment = Alignment.Bottom) {
        DisplayTitle(number.uppercase(npLocale()), LocalNdot.current, Modifier.weight(1f, fill = false), size)
        if (unit.isNotEmpty()) Text(unit, color = Muted, fontSize = NpType.Body, letterSpacing = .6.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, bottom = (size.value * .14f).dp))
    }
}

/** Short date of a record day, e.g. "12. Dez" or with year. */
internal fun recordDateLabel(date: String, withYear: Boolean = false): String =
    runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern(if (withYear) "d. MMM yyyy" else "d. MMM", npLocale())) }
        .getOrDefault(date)

/** Small pill with this exercise's gain since its first training day. */
@Composable
internal fun GainPill(text: String, modifier: Modifier = Modifier) {
    Surface(color = Panel2, shape = CircleShape, modifier = modifier) {
        Row(Modifier.padding(start = 7.dp, end = 9.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(8.dp)) {
                drawPath(Path().apply { moveTo(size.width / 2f, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, White)
            }
            Spacer(Modifier.width(5.dp))
            Text(text, color = White, fontSize = NpType.Caption, maxLines = 1)
        }
    }
}

/** 40 dp round top-bar button on a dark disc (48 dp touch target). */
@Composable
internal fun TopBarCircle(description: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape)
        .clickable(role = Role.Button, onClick = npHapticClick(onClick))
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) { icon() }
    }
}

/** Three dots, drawn instead of the "⋮" text glyph. */
@Composable
internal fun MoreGlyph(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        listOf(.22f, .5f, .78f).forEach { x -> drawCircle(tint, 1.6.dp.toPx(), Offset(size.width * x, size.height / 2f)) }
    }
}

/** Workout card: name in the heading font, one status line, round start button for one-tap live training. */
@Composable
internal fun WorkoutPlanCard(name: String, subtitle: String, running: Boolean, canStart: Boolean,
    onOpen: () -> Unit, onStartLog: (() -> Unit)?, onStartLive: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth().clip(NpRadius.Medium).clickable(onClick = npHapticClick(onOpen)),
        color = Panel, shape = NpRadius.Medium) {
        Row(Modifier.heightIn(min = 84.dp).padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                DisplayTitle(name.uppercase(npLocale()), LocalNdot.current, fontSize = NpType.Title)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (running) {
                        Box(Modifier.size(6.dp).background(Red, CircleShape))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(subtitle, color = Muted, fontSize = NpType.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (canStart) {
                Spacer(Modifier.width(12.dp))
                if (onStartLog != null) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Panel2)
                        .clickable(role = Role.Button, onClick = npActionWithHaptics(HapticStyle.CONFIRM, onStartLog))
                        .semantics { contentDescription = npString(R.string.np_440c156b2409) },
                        contentAlignment = Alignment.Center) {
                        SessionControlGlyph("log", White)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Box(Modifier.size(52.dp).clip(CircleShape).background(White)
                    .clickable(role = Role.Button, onClick = npActionWithHaptics(HapticStyle.CONFIRM, onStartLive))
                    .semantics { contentDescription = npString(R.string.np_edca60b8e2fc) },
                    contentAlignment = Alignment.Center) {
                    SessionControlGlyph("play", Bg)
                }
            }
        }
    }
}

/** One card shape for Training lists: title, one muted line, and a number with its unit on the right. */
@Composable
internal fun TrainingListCard(title: String, subtitle: String, value: String, unit: String,
    modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(modifier.fillMaxWidth().clip(NpRadius.Medium).clickable(onClick = npHapticClick(onClick)),
        color = Panel, shape = NpRadius.Medium) {
        Row(Modifier.heightIn(min = 76.dp).padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = White, fontSize = NpType.Title, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Muted, fontSize = NpType.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(value, color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Headline,
                    maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
                Text(unit.uppercase(npLocale()), color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp)
            }
            Spacer(Modifier.width(10.dp))
            NpIconGlyph(NpIcon.Forward, Muted, Modifier.size(16.dp))
        }
    }
}

/** Quiet pill for actions inside an expanded exercise card. */
@Composable
internal fun ExerciseCardAction(label: String, ink: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 40.dp).clip(NpRadius.Small).background(Bg)
            .alpha(if (enabled) 1f else .38f)
            .clickable(enabled = enabled, role = Role.Button, onClick = npHapticClick(onClick))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = ink, fontSize = NpType.Caption, letterSpacing = .6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
internal fun LiveExerciseSets(workout: Workout, current: Exercise, ownSets: List<ExerciseLog>,
    today: String, onQuickLog: (ExerciseLog) -> Unit) {
    val german = npLocale().language == "de"
    var editingId by remember(workout.id, current.id) { mutableStateOf<String?>(null) }
    if (ownSets.isNotEmpty()) {
        Text(npString(R.string.np_25883816748a, ownSets.size), color = Muted,
            fontSize = NpType.Caption, letterSpacing = 1.2.sp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ownSets.forEachIndexed { index, log ->
                key(log.id) {
                    val setLabel = npString(R.string.np_67c4677dcedc, index + 1)
                    val canEdit = current.kind != ExerciseKind.AMRAP
                    Surface(color = Bg, shape = NpRadius.Small,
                        modifier = Modifier.fillMaxWidth().clickable(enabled = canEdit,
                            onClick = npHapticClick { editingId = log.id })) {
                        Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(setLabel, color = Muted, fontSize = NpType.Body)
                            Text(logSummary(current, log), color = White, fontSize = NpType.Body,
                                modifier = Modifier.weight(1f))
                            if (canEdit) Box(Modifier.semantics {
                                contentDescription = npString(R.string.np_e02c09df69bc)
                            }) { WorkoutActionIcon(WorkoutAction.EDIT, Muted) }
                        }
                    }
                }
            }
        }
    }

    val editingIndex = ownSets.indexOfFirst { it.id == editingId }
    if (editingIndex >= 0 && current.kind != ExerciseKind.AMRAP) {
        val log = ownSets[editingIndex]
        key(log.id) {
            Dialog(onDismissRequest = { editingId = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Panel, shape = NpRadius.Large) {
                    Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        Text(npString(R.string.np_6f4a90fae838, editingIndex + 1),
                            color = White, fontSize = NpType.Title, fontWeight = FontWeight.Medium)
                        Text(current.name, color = Muted, fontSize = NpType.Body)
                        Spacer(Modifier.height(12.dp))
                        QuickWorkoutSet(current, workout, today, log, onSave = { corrected ->
                            onQuickLog(corrected)
                            editingId = null
                        }, editing = log)
                        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp)) {
                            NpDialogButton(onClick = { editingId = null }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SessionControlGlyph(symbol: String, ink: Color = White) {
    Canvas(Modifier.size(20.dp)) {
        fun pt(x: Float, y: Float) = Offset(size.width * x, size.height * y)
        fun line(x: Float, y: Float, ex: Float, ey: Float) {
            drawLine(ink, pt(x, y), pt(ex, ey), 1.7.dp.toPx(), StrokeCap.Round)
        }
        when (symbol) {
            "back" -> { line(.72f,.22f,.33f,.50f); line(.33f,.50f,.72f,.78f) }
            "close" -> { line(.27f,.27f,.73f,.73f); line(.73f,.27f,.27f,.73f) }
            "plus" -> { line(.22f,.50f,.78f,.50f); line(.50f,.22f,.50f,.78f) }
            "pause" -> { line(.34f,.23f,.34f,.77f); line(.66f,.23f,.66f,.77f) }
            "check" -> { line(.19f,.50f,.42f,.72f); line(.42f,.72f,.81f,.30f) }
            "edit" -> {
                drawPath(Path().apply { moveTo(size.width*.20f,size.height*.79f); lineTo(size.width*.26f,size.height*.59f)
                    lineTo(size.width*.70f,size.height*.15f); lineTo(size.width*.85f,size.height*.30f); lineTo(size.width*.41f,size.height*.74f); close() },
                    ink, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                line(.63f,.22f,.78f,.37f)
            }
            "move" -> {
                line(.31f,.18f,.31f,.80f); line(.31f,.18f,.14f,.35f); line(.31f,.18f,.48f,.35f)
                line(.69f,.20f,.69f,.82f); line(.69f,.82f,.52f,.65f); line(.69f,.82f,.86f,.65f)
            }
            "cardio" -> {
                line(.10f,.55f,.29f,.55f); line(.29f,.55f,.41f,.25f)
                line(.41f,.25f,.56f,.76f); line(.56f,.76f,.69f,.49f); line(.69f,.49f,.90f,.49f)
            }
            "log" -> {
                line(.13f,.29f,.22f,.39f); line(.22f,.39f,.39f,.20f)
                line(.51f,.31f,.87f,.31f)
                line(.15f,.56f,.34f,.56f); line(.51f,.56f,.87f,.56f)
                line(.15f,.81f,.34f,.81f); line(.51f,.81f,.87f,.81f)
            }
            "timer" -> {
                drawCircle(ink, size.minDimension * .32f, pt(.50f,.56f), style = Stroke(1.7.dp.toPx()))
                line(.50f,.23f,.50f,.10f); line(.39f,.10f,.61f,.10f)
                line(.73f,.29f,.82f,.20f); line(.50f,.56f,.50f,.40f)
            }
            "skip" -> {
                drawPath(Path().apply {
                    moveTo(size.width * .20f, size.height * .18f)
                    lineTo(size.width * .68f, size.height * .50f)
                    lineTo(size.width * .20f, size.height * .82f)
                    close()
                }, ink)
                line(.80f,.21f,.80f,.79f)
            }
            "stop" -> drawRoundRect(ink, pt(.26f,.26f), Size(size.width * .48f,size.height * .48f), CornerRadius(1.7.dp.toPx()))
            "play" -> drawPath(Path().apply {
                moveTo(size.width * .32f,size.height * .18f)
                lineTo(size.width * .78f,size.height * .5f)
                lineTo(size.width * .32f,size.height * .82f)
                close()
            }, ink)
        }
    }
}

@Composable
internal fun SessionControlButton(symbol: String, label: String, onClick: () -> Unit) {
    IconButton(onClick = npHapticClick(onClick), modifier = Modifier.size(48.dp).semantics { contentDescription = label }) {
        SessionControlGlyph(symbol)
    }
}

@Composable
internal fun WorkoutTimeTile(label: String, ms: Long, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = NpRadius.Small) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(label, color = Muted, fontSize = NpType.Caption)
            Text(workoutClockLabel(ms), color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Title, maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"))
        }
    }
}

@Composable
internal fun workoutNumberFont(): FontFamily {
    return if (LocalDotHeadings.current) LocalNdot.current else LocalClassicHeadings.current
}

/** Total time of the running workout for the Training banner, ticking once per second. */
@Composable
internal fun RunningWorkoutTime(start: Long, flow: PhoneSetFlow) {
    var now by remember(start) { mutableLongStateOf(workoutMonotonicNow()) }
    LaunchedEffect(start) { while (true) { now = workoutMonotonicNow(); delay(1000L) } }
    Text(workoutClockLabel(flow.times(start, 0L, now).total), color = White, fontFamily = workoutNumberFont(),
        fontSize = NpType.Title, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
}

@Composable
internal fun WorkoutElapsedClock(start: Long, flow: PhoneSetFlow) {
    var now by remember(start) { mutableLongStateOf(workoutMonotonicNow()) }
    LaunchedEffect(start) { while (true) { now = workoutMonotonicNow(); delay(1000L) } }
    WorkoutTimeTile(npString(R.string.np_2a8a291a83fb),
        flow.times(start, 0L, now).total, Modifier.fillMaxWidth())
}

/** Row of separate floating buttons; each one is its own frosted pill like the navigation bar. */
internal val LocalFrostedBackdrop = compositionLocalOf<Pair<GraphicsLayer?, () -> Offset>> { null to { Offset.Zero } }

@Composable
internal fun FrostedActionBar(backdrop: GraphicsLayer?, backdropOrigin: () -> Offset, modifier: Modifier,
    content: @Composable RowScope.() -> Unit) {
    CompositionLocalProvider(LocalFrostedBackdrop provides (backdrop to backdropOrigin)) {
        Row(modifier.widthIn(max = 380.dp).fillMaxWidth().height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/** One floating button: primary = solid white pill with symbol (like the active nav tab), otherwise plain frosted text pill like the nav bar. */
@Composable
internal fun RowScope.FrostedBarAction(label: String, symbol: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val (backdrop, backdropOrigin) = LocalFrostedBackdrop.current
    val shape = RoundedCornerShape(percent = 50)
    val dark = Bg.luminance() < .5f
    val highlight = if (dark) Color.White else Color(0xFF333335)
    val tint = if (dark) Color(0xFF242429) else Color(0xFFF2F2F1)
    val ink = when { !enabled -> npNeutral(0xFF5A5A5A); primary -> Bg; else -> White }
    Surface(Modifier.weight(1f).fillMaxHeight(), color = Color.Transparent, shape = shape,
        border = if (primary && enabled) null else androidx.compose.foundation.BorderStroke(1.dp, highlight.copy(alpha = .23f))) {
        Box(Modifier.fillMaxSize().clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = npHapticClick(onClick)),
            contentAlignment = Alignment.Center) {
            if (primary && enabled) Box(Modifier.matchParentSize().background(White))
            else {
                if (backdrop != null) {
                    var origin by remember { mutableStateOf(Offset.Zero) }
                    Canvas(Modifier.matchParentSize().onGloballyPositioned { origin = it.positionInRoot() }.blur(16.dp)) {
                        // Opaque base like the nav bar's recorded Bg: the editors record their content without a
                        // background, so without it the sharp content below shows through the semi-transparent tint.
                        drawRect(Bg)
                        val offset = origin - backdropOrigin()
                        translate(left = -offset.x, top = -offset.y) { drawLayer(backdrop) }
                    }
                }
                Box(Modifier.matchParentSize().background(tint.copy(alpha = if (backdrop == null) .85f else .62f)))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (primary) {
                    SessionControlGlyph(symbol, ink)
                    Spacer(Modifier.width(8.dp))
                }
                Text(label, color = ink, fontSize = NpType.Body, fontWeight = FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun LiveWorkoutClock(start: Long, restDeadline: Long, flow: PhoneSetFlow) {
    val german = npLocale().language == "de"
    var now by remember(start) { mutableLongStateOf(workoutMonotonicNow()) }
    LaunchedEffect(start) { while (true) { now = workoutMonotonicNow(); delay(200L) } }
    val t = flow.times(start, restDeadline, now)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WorkoutTimeTile(npString(R.string.np_16a766caf92d), t.active, Modifier.weight(1f))
            WorkoutTimeTile(npString(R.string.np_d066842d6959), t.rest + t.preparation, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WorkoutTimeTile(npString(R.string.np_2a8a291a83fb), t.total, Modifier.weight(1f))
        }
    }
}
@Composable
internal fun RestSecondsDialog(initial: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val german = npLocale().language == "de"
    val wheel = rememberLazyListState(initialFirstVisibleItemIndex = (initial / 5).coerceIn(0, 120))
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Panel, shape = NpRadius.Large) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                NpDialogTitle(npString(R.string.np_a52db6aecbe1))
                Spacer(Modifier.height(8.dp))
                SetNumberWheel(npString(R.string.np_f6e58177bf91), wheel, 121, Modifier.fillMaxWidth()) {
                    if (it == 0) (npString(R.string.np_6997e3eb2872)) else workoutClockLabel(it * 5000L)
                }
                Button(onClick = { if (!wheel.isScrollInProgress) onSave(centeredWheelIndex(wheel) * 5) },
                    enabled = !wheel.isScrollInProgress, modifier = Modifier.fillMaxWidth()) {
                    Text(npString(R.string.np_594308426372))
                }
            }
        }
    }
}

@Composable
internal fun RestTimerStrip(deadline: Long, onChange: (Long) -> Unit) {
    if (deadline <= 0L) return
    val german = npLocale().language == "de"
    var remaining by remember(deadline) { mutableLongStateOf(((deadline - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L) + 999L) / 1000L * 1000L) }
    val baseDuration = remember(deadline) { remaining.coerceAtLeast(1L) }
    val fraction = remember(deadline) { mutableFloatStateOf(1f) }
    var editing by remember { mutableStateOf(false) }
    LaunchedEffect(deadline) {
        while (remaining > 0L) {
            withFrameNanos { }
            val left = (deadline - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            fraction.floatValue = (left.toFloat() / baseDuration).coerceIn(0f, 1f)
            remaining = if (left == 0L) 0L else ((left + 999L) / 1000L) * 1000L
        }
        editing = false
    }
    val timeLabel = workoutClockLabel(remaining)
    val editLabel = npString(R.string.np_19ccdd6d0cd1, timeLabel)
    val skipLabel = npString(R.string.np_8a817d9980c3)
    val filledInk = Red
    val emptyInk = Muted.copy(alpha = .30f)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(timeLabel, color = White, fontSize = NpType.Headline, fontFamily = workoutNumberFont(),
                style = TextStyle(fontFeatureSettings = "tnum"), maxLines = 1,
                modifier = Modifier.heightIn(min = 48.dp)
                    .semantics { contentDescription = editLabel }
                    .clickable(onClick = npHapticClick { editing = true }))
            Canvas(Modifier.fillMaxWidth().height(9.dp)) {
                val count = (size.width / 7.dp.toPx()).toInt().coerceIn(1, 40)
                val step = size.width / count
                val radius = minOf(2.2.dp.toPx(), step * .34f)
                val progress = fraction.floatValue * count
                for (i in 0 until count) {
                    val point = Offset(step * (i + .5f), size.height / 2f)
                    val fill = (progress - i).coerceIn(0f, 1f)
                    drawCircle(emptyInk, radius, point)
                    if (fill > 0f) drawCircle(filledInk.copy(alpha = fill), radius, point)
                }
            }
        }
        WeeklyActionButton(label = skipLabel, enabled = remaining > 0L,
            onClick = npHapticClick { onChange(0L) }, primary = true) { ink ->
            SessionControlGlyph("skip", ink)
        }
    }
    if (editing) RestSecondsDialog(((remaining + 4999L) / 5000L * 5L).toInt(), onDismiss = { editing = false }) { seconds ->
        onChange(if (seconds == 0) 0L else android.os.SystemClock.elapsedRealtime() + seconds * 1000L)
        editing = false
    }
}

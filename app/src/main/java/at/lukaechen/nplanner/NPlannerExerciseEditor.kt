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

@Composable
internal fun WorkoutSheetDialog(
    ndot: FontFamily,
    todayStr: String,
    workout: Workout,
    exercises: List<Exercise>,
    logs: List<ExerciseLog>,
    onDismiss: () -> Unit,
    onSelectExercise: (Exercise) -> Unit,
    isActive: Boolean,
    startedAt: Long,
    pausedAt: Long,
    onTogglePause: () -> Unit,
    restDeadline: Long,
    setFlow: PhoneSetFlow,
    onRestDeadline: (Long) -> Unit,
    onStartSetRest: (String, Int) -> Unit,
    frozenRest: Long,
    onPlan: (Exercise, Float, Int) -> Unit,
    sessionId: String,
    loggingMode: WorkoutLoggingMode,
    onStartWorkout: (WorkoutLoggingMode) -> Unit,
    onFinishWorkout: () -> Unit,
    onAddExistingExercise: () -> Unit,
    onRenameWorkout: (String) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onReorderExercises: (List<String>) -> Unit,
    onQuickLog: (ExerciseLog) -> Unit,
    onDeleteWorkout: () -> Unit,
    onEditWorkout: () -> Unit
) {
    val german = npLocale().language == "de"
    var confirmFinish by remember(workout.id, sessionId) { mutableStateOf(false) }
    var confirmDelete by remember(workout.id) { mutableStateOf(false) }
    var renameWorkout by remember(workout.id) { mutableStateOf(false) }
    var renameText by remember(workout.id, workout.name) { mutableStateOf(workout.name) }
    val scroll = rememberScrollState()
    var viewportTop by remember { mutableFloatStateOf(0f) }
    var viewportBottom by remember { mutableFloatStateOf(0f) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        NpDialogSystemBars()
        Surface(Modifier.fillMaxSize(), color = Bg) {
            // Same header as the app's pages: eyebrow, display title, muted subtitle.
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 22.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    NpEyebrow(when {
                        isActive && pausedAt > 0L -> npString(R.string.np_9935dfb5a4d3)
                        isActive -> npString(R.string.np_3d6849f8dec5)
                        else -> npString(R.string.np_115e71776c64)
                    }, Modifier.weight(1f), dotColor = if (isActive && pausedAt == 0L) Red else Muted)
                    SessionControlButton("close", npString(R.string.np_4ab2a0890502), onDismiss)
                }
                DisplayTitle(workout.name.uppercase(npLocale()), ndot, fontSize = NpType.Display,
                    modifier = Modifier.semantics {
                        contentDescription = npString(R.string.np_5bd731e7619c)
                    }.clickable(enabled = !isActive, onClick = npHapticClick {
                        renameText = workout.name
                        renameWorkout = true
                    }))
                if (!isActive) {
                    Text(npString(R.string.np_40119a2c9c19, exercises.size), color = Muted, fontSize = NpType.Body,
                        modifier = Modifier.padding(top = 2.dp))
                }
                if (isActive) {
                    Spacer(Modifier.height(10.dp))
                    if (loggingMode == WorkoutLoggingMode.LIVE) LiveWorkoutClock(startedAt, restDeadline, setFlow)
                    else WorkoutElapsedClock(startedAt, setFlow)
                }
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    NpEyebrow(npString(R.string.np_a001ef56f69c), Modifier.weight(1f), dotColor = White)
                    SessionControlButton("plus", npString(R.string.np_100f6c24201b), onAddExistingExercise)
                    if (!isActive) {
                        IconButton(onClick = npHapticClick(onEditWorkout), modifier = Modifier.size(48.dp)
                            .semantics { contentDescription = npString(R.string.np_104f3bfdc340) }) { WorkoutActionIcon(WorkoutAction.EDIT) }
                        IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(48.dp)
                            .semantics { contentDescription = npString(R.string.np_081c6a21268a) }) { WorkoutActionIcon(WorkoutAction.DELETE, Red) }
                    }
                }
                if (isActive && (restDeadline > 0L || frozenRest > 0L)) {
                    Surface(Modifier.fillMaxWidth().padding(bottom = 8.dp), color = Panel,
                        shape = NpRadius.Small) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                            Text(npString(R.string.np_02c4dcd4fc46), color = Red,
                                fontSize = NpType.Caption, letterSpacing = 1.2.sp)
                            if (restDeadline > 0L) RestTimerStrip(restDeadline, onRestDeadline)
                            else Text(workoutClockLabel(((frozenRest + 999L) / 1000L) * 1000L),
                                color = White, fontSize = NpType.Headline, fontFamily = workoutNumberFont())
                        }
                    }
                }
                val backdrop = rememberGraphicsLayer()
                val blurFooter = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocalView.current.isHardwareAccelerated
                var backdropPosition by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().then(if (blurFooter) Modifier
                    .onGloballyPositioned { backdropPosition = it.positionInRoot() }
                    .drawWithContent {
                        backdrop.record { this@drawWithContent.drawContent() }
                        drawLayer(backdrop)
                    } else Modifier).onGloballyPositioned {
                    viewportTop = it.positionInRoot().y
                    viewportBottom = viewportTop + it.size.height
                }.verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isActive && workout.note.isNotBlank()) Text(workout.note, color = Muted, fontSize = NpType.Body)
                    if (exercises.isEmpty()) EmptyState(npString(R.string.np_71482b1a8014))
                    else WorkoutExerciseStack(workout, exercises, logs, todayStr, isActive, loggingMode,
                        onStartSetRest, setFlow, restDeadline, frozenRest, pausedAt > 0L, onPlan,
                        sessionId, scroll, viewportTop, viewportBottom, onReorderExercises, onSelectExercise, onQuickLog,
                        onRemoveExercise = if (isActive) null else onRemoveExercise)
                    Spacer(Modifier.height(120.dp))
                }
                // Floating frosted action bar in the style of the app's navigation bar.
                FrostedActionBar(if (blurFooter) backdrop else null, { backdropPosition },
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp)) {
                    when {
                        !isActive && workout.kind == WorkoutKind.AMRAP ->
                            FrostedBarAction(npString(R.string.np_bca3386909f2), "timer", true, exercises.isNotEmpty()) {
                                onStartWorkout(WorkoutLoggingMode.LIVE)
                            }
                        !isActive && isCardioOnly(workout, exercises) ->
                            FrostedBarAction(npString(R.string.np_a95cc916d900), "cardio", true, true) {
                                onStartWorkout(WorkoutLoggingMode.LOG)
                            }
                        !isActive -> {
                            FrostedBarAction(npString(R.string.np_440c156b2409), "log", false, exercises.isNotEmpty()) {
                                onStartWorkout(WorkoutLoggingMode.LOG)
                            }
                            FrostedBarAction(npString(R.string.np_edca60b8e2fc), "timer", true, exercises.isNotEmpty()) {
                                onStartWorkout(WorkoutLoggingMode.LIVE)
                            }
                        }
                        else -> {
                            if (loggingMode == WorkoutLoggingMode.LIVE) {
                                FrostedBarAction(if (pausedAt > 0L) npString(R.string.np_aeff967b37f0) else "Pause",
                                    if (pausedAt > 0L) "play" else "pause", false, true, onTogglePause)
                            }
                            FrostedBarAction(npString(R.string.np_ce9e650ed816), "stop", true, true) { confirmFinish = true }
                        }
                    }
                }
                }
            }
        }
    }
    if (renameWorkout && !isActive) AlertDialog(
        onDismissRequest = { renameWorkout = false }, containerColor = Panel, shape = NpRadius.Large,
            properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        title = { NpDialogTitle(npString(R.string.np_5bd731e7619c)) },
        text = {
            OutlinedTextField(renameText, { renameText = it.take(48) }, singleLine = true,
                label = { Text(npString(R.string.np_709a23220f2c)) })
        },
        confirmButton = { NpDialogButton(onClick = {
            val clean = renameText.trim()
            if (clean.isNotBlank()) { onRenameWorkout(clean); renameWorkout = false }
        }, kind = NpButtonKind.Primary, label = npString(R.string.np_70b73bbc118d)) },
        dismissButton = { NpDialogButton(onClick = { renameWorkout = false }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca)) })
    if (confirmFinish && isActive) AlertDialog(onDismissRequest = { confirmFinish = false }, containerColor = Panel, shape = NpRadius.Large,
            properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        title = { NpDialogTitle(npString(R.string.np_d39c29062eba)) },
        confirmButton = { NpDialogButton(onClick = { confirmFinish = false; onFinishWorkout() }, kind = NpButtonKind.Destructive, label = npString(R.string.np_c843c5c939d0)) },
        dismissButton = { NpDialogButton(onClick = { confirmFinish = false }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca)) })
    if (confirmDelete && !isActive) AlertDialog(onDismissRequest = { confirmDelete = false }, containerColor = Panel, shape = NpRadius.Large,
            properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        title = { NpDialogTitle(npString(R.string.np_12922384ee76)) },
        text = { Text(npString(R.string.np_f6fd5dfdcbd9), color = Muted) },
        confirmButton = { NpDialogButton(onClick = { confirmDelete = false; onDeleteWorkout() }, kind = NpButtonKind.Destructive, label = npString(R.string.np_ffa5a8a7e21d)) },
        dismissButton = { NpDialogButton(onClick = { confirmDelete = false }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca)) })
}

internal fun savePersonalWorkoutTemplate(context: Context, workout: Workout, exercises: List<Exercise>, templateKey: String? = null) {
    val chosen = workout.exerciseIds.mapNotNull { id -> exercises.find { it.id == id }?.let { ex ->
        ex.copy(targetReps = workout.amrapTargets[id] ?: ex.targetReps,
            targetWeightKg = workout.targetWeights[id] ?: ex.targetWeightKg)
    } }
    val obj = JSONObject().put("name", workout.name).put("note", workout.note)
        .put("kind", workout.kind.name).put("duration", workout.durationSeconds)
        .put("sourceIds", JSONArray(chosen.map { it.id }))
        .put("catalog", JSONObject(exportNpefJson(chosen)))
    NPlannerStore.get(context).edit()
        .putString(templateKey ?: ("workout_template:" + UUID.randomUUID().toString()), obj.toString()).apply()
}

internal data class WorkoutPreset(
    val title: String,
    val kind: WorkoutKind,
    val minutes: Int,
    val exerciseNames: List<String>,
    val description: String
)

internal fun presetExercise(name: String): Exercise? {
    val options = listOf(
        Exercise("ex-pullups", "Klimmzüge", "Rücken", primaryMuscleId = "lats", kind = ExerciseKind.BODYWEIGHT, targetReps = 5),
        Exercise("ex-squats", "Kniebeugen", "Beine", primaryMuscleId = "quads", kind = ExerciseKind.BODYWEIGHT, targetReps = 15),
        Exercise("ex-pushups", "Liegestütze", "Brust", primaryMuscleId = "chest", kind = ExerciseKind.BODYWEIGHT, targetReps = 10),
        Exercise("ex-bench-press", "Bankdrücken", "Brust", primaryMuscleId = "chest", kind = ExerciseKind.WEIGHT, targetWeightKg = 60f, targetReps = 8),
        Exercise("ex-rowing", "Rudern", "Rücken", primaryMuscleId = "back", kind = ExerciseKind.WEIGHT, targetWeightKg = 35f, targetReps = 10),
        Exercise("ex-shoulder-press", "Schulterdrücken", "Schultern", primaryMuscleId = "front_delts", kind = ExerciseKind.WEIGHT, targetWeightKg = 20f, targetReps = 10),
        Exercise("ex-deadlift", "Kreuzheben", "Rücken", primaryMuscleId = "lower_back", kind = ExerciseKind.WEIGHT, targetWeightKg = 50f, targetReps = 8),
        Exercise("ex-lunges", "Ausfallschritte", "Beine", primaryMuscleId = "quads", kind = ExerciseKind.BODYWEIGHT, targetReps = 12),
        Exercise("ex-calf-raises", "Wadenheben", "Waden", primaryMuscleId = "calves", kind = ExerciseKind.BODYWEIGHT, targetReps = 20),
        Exercise("ex-running", "Laufen", "Beine", primaryMuscleId = "legs", kind = ExerciseKind.CARDIO, targetSeconds = 1200),
        Exercise("ex-row-erg", "Ruderergometer", "Rücken", primaryMuscleId = "back", kind = ExerciseKind.CARDIO, targetSeconds = 1200),
        Exercise("ex-cycling", "Radfahren", "Beine", primaryMuscleId = "legs", kind = ExerciseKind.CARDIO, targetSeconds = 1800)
    )
    return options.firstOrNull { it.name.equals(name, ignoreCase = true) }
}

internal val workoutPresets = listOf(
    WorkoutPreset("Dev-AMRAP", WorkoutKind.AMRAP, 2,
        listOf("Liegestütze", "Kniebeugen", "Klimmzüge"),
        "2-Minuten-Test: 3 Liegestütze, 5 Kniebeugen, 2 Klimmzüge pro Runde."),
    WorkoutPreset("Cindy", WorkoutKind.AMRAP, 20,
        listOf("Klimmzüge", "Liegestütze", "Kniebeugen"),
        "20 Min. AMRAP: je Runde 5 Klimmzüge, 10 Liegestütze, 15 Kniebeugen."),
    WorkoutPreset("Oberkörper", WorkoutKind.CLASSIC, 0,
        listOf("Bankdrücken", "Rudern", "Schulterdrücken", "Klimmzüge"),
        "Oberkörper: Drücken und Ziehen im Wechsel."),
    WorkoutPreset("Unterkörper", WorkoutKind.CLASSIC, 0,
        listOf("Kniebeugen", "Ausfallschritte", "Kreuzheben", "Wadenheben"),
        "Unterkörper mit Kraft- und Stabilitätsübungen."),
    WorkoutPreset("Cardio-Mix", WorkoutKind.CLASSIC, 0,
        listOf("Laufen", "Ruderergometer", "Radfahren"),
        "Ausdauertraining mit drei Cardio-Stationen.")
)

internal fun seedEditableWorkoutTemplates(context: Context) {
    val prefs = NPlannerStore.get(context)
    if (prefs.getBoolean("editable_template_catalog_v43", false)) return
    workoutPresets.forEachIndexed { index, preset ->
        if (preset.title == "Dev-AMRAP") return@forEachIndexed // developer test workout
        val existing = prefs.withPrefix("workout_template:").values.any { raw ->
            runCatching { JSONObject(raw as String).optString("name").equals(preset.title, true) }.getOrDefault(false)
        }
        if (!existing) {
            val reps = when (preset.title) {
                "Cindy" -> mapOf("Klimmzüge" to 5, "Liegestütze" to 10, "Kniebeugen" to 15)
                "Dev-AMRAP" -> mapOf("Liegestütze" to 3, "Kniebeugen" to 5, "Klimmzüge" to 2)
                else -> emptyMap()
            }
            val selected = preset.exerciseNames.mapNotNull { name -> presetExercise(name)?.let { ex ->
                ex.copy(targetReps = reps[name] ?: ex.targetReps)
            } }
            val workout = Workout("template-seed-${index}", preset.title, selected.map { it.id },
                preset.description, preset.kind, preset.minutes * 60,
                selected.associate { it.id to it.targetReps }, selected.associate { it.id to it.targetWeightKg })
            savePersonalWorkoutTemplate(context, workout, selected, "workout_template:seed-v43-${index}")
        }
    }
    prefs.edit().putBoolean("editable_template_catalog_v43", true).apply()
}

internal fun workoutKindLabel(kind: WorkoutKind): String = when (kind) {
    WorkoutKind.CLASSIC -> npString(R.string.np_2cc58a112d0a)
    WorkoutKind.AMRAP -> npString(R.string.np_3c22ccd4029f)
    WorkoutKind.FOR_TIME -> npString(R.string.np_a8ed8ebb903d)
    WorkoutKind.EMOM -> npString(R.string.np_05def8f48ffa)
}

@Composable
internal fun ExerciseSelectionMark(selected: Boolean) {
    Canvas(Modifier.size(24.dp)) {
        val stroke = 1.8.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(if (selected) White else Muted, size.width * .37f, center, style = Stroke(stroke))
        if (selected) {
            drawLine(White, Offset(size.width*.29f,size.height*.50f), Offset(size.width*.44f,size.height*.64f), stroke, StrokeCap.Round)
            drawLine(White, Offset(size.width*.44f,size.height*.64f), Offset(size.width*.73f,size.height*.35f), stroke, StrokeCap.Round)
        }
    }
}

internal enum class QuickWorkoutType { WEIGHTS, CALISTHENICS, CARDIO }

internal fun majorMuscleGroup(ex: Exercise): String {
    muscleCatalogue.firstOrNull { it.id == ex.primaryMuscleId }?.category?.let { return it }
    val broad = muscleCatalogue.firstOrNull {
        it.rawCategory.equals(ex.muscle, true) || it.label.equals(ex.muscle, true)
    }?.category
    if (broad != null) return broad
    val key = (ex.name + " " + ex.muscle).lowercase(Locale.GERMAN)
    return when {
        listOf("trizeps", "bizeps", "curl", "extension", "unterarm", "brachialis").any(key::contains) -> npString(R.string.np_d7db063433ba)
        listOf("brust", "bench", "fly", "chest").any(key::contains) -> npString(R.string.np_0afe28becc37)
        listOf("rücken", "ruecken", "lat", "row", "rudern", "kreuzheben", "deadlift").any(key::contains) -> npString(R.string.np_3a26a54dc5cb)
        listOf("schulter", "shoulder", "deltoid", "delts").any(key::contains) -> npString(R.string.np_64f3a806cb11)
        listOf("bein", "quad", "hamstring", "addukt", "abdukt", "leg ").any(key::contains) -> npString(R.string.np_b92618692b10)
        listOf("gesäß", "gesaess", "glute", "hip thrust").any(key::contains) -> npString(R.string.np_1f89f7c7384a)
        listOf("wade", "calf", "soleus").any(key::contains) -> npString(R.string.np_6c98dc0541eb)
        listOf("bauch", "core", "abs", "oblique").any(key::contains) -> npString(R.string.np_c2cce2114451)
        else -> npString(R.string.np_aafe07526e35)
    }
}

/** Characters the Ndot font cannot draw. */
// Ndot 47 has Ö/Ü/ö/ü but no Ä/ä/ß (checked in the font cmap): only those force the classic font.
internal fun String.npNeedsClassicFont(): Boolean = any { it in "ÄäẞßÆæ" }

@Composable
internal fun QuickDialogTitle(text: String, ndot: FontFamily, modifier: Modifier = Modifier) {
    val dot = LocalDotHeadings.current && !text.npNeedsClassicFont()
    Text(text.uppercase(npLocale()), modifier = modifier, color = White,
        fontFamily = if (dot) ndot else LocalClassicHeadings.current,
        fontWeight = if (dot) FontWeight.Normal else FontWeight.Light,
        fontSize = NpType.Title, lineHeight = 22.sp, letterSpacing = if (dot) .7.sp else (-.5).sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun WorkoutTypeGlyph(type: QuickWorkoutType, ink: Color = White) {
    val kind = when (type) {
        QuickWorkoutType.WEIGHTS -> ExerciseKind.WEIGHT
        QuickWorkoutType.CALISTHENICS -> ExerciseKind.BODYWEIGHT
        QuickWorkoutType.CARDIO -> ExerciseKind.CARDIO
    }
    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { ExerciseKindIcon(kind) }
}

@Composable
internal fun ExerciseCatalogFilter(exercises: List<Exercise>, selected: Set<String>, fillSpace: Boolean = false,
    onToggle: (Exercise) -> Unit) {
    val german = npLocale().language == "de"
    var query by remember { mutableStateOf("") }
    var category by remember { mutableIntStateOf(-1) }
    var muscle by remember { mutableStateOf<String?>(null) }
    var muscleMenu by remember { mutableStateOf(false) }
    val options = listOf(ExerciseKind.WEIGHT, ExerciseKind.BODYWEIGHT, ExerciseKind.CARDIO, ExerciseKind.TIMED)
    val labels = listOf(npString(R.string.np_b80121b7ef4f), npString(R.string.np_439bad12630a), npString(R.string.np_eb013efc32e2), npString(R.string.np_d34f8dd0e537))
    val muscles = remember(exercises) { exercises.filter { it.kind == ExerciseKind.WEIGHT }
        .map { it.primaryMuscleId }.filter { it.isNotBlank() }.distinct().sortedBy { muscleName(it) } }
    val matches = remember(exercises, query, category, muscle) {
        exercises.filter { ex ->
            val group = when (ex.kind) {
                ExerciseKind.WEIGHT -> 0
                ExerciseKind.BODYWEIGHT -> 1
                ExerciseKind.CARDIO -> 2
                else -> 3
            }
            (category == -1 || category == group) && (category != 0 || muscle == null || ex.primaryMuscleId == muscle) &&
                ex.name.contains(query.trim(), ignoreCase = true)
        }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }
    Column(Modifier.fillMaxWidth()) {
    OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true,
        placeholder = { Text(npString(R.string.np_d0cf4a1ac3f0)) }, modifier = Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { index, kind ->
            val active = category == index
            Surface(modifier = Modifier.semantics { this.selected = active }.clickable(onClick = npHapticClick {
                category = if (active) -1 else index
                muscle = null
            }), color = if (active) Panel2 else Color.Transparent, shape = NpRadius.Small) {
                Column(Modifier.heightIn(min = 45.dp).padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    ExerciseKindIcon(kind)
                    Text(labels[index], color = if (active) White else Muted, fontSize = NpType.Caption)
                }
            }
        }
    }
    if (category == 0 && muscles.isNotEmpty()) Box {
        TextButton(onClick = { muscleMenu = true }) {
            Text((muscle?.let(::muscleName) ?: npString(R.string.np_1f4bd209b7ae)) + " ▾",
                color = if (muscle == null) Muted else White, fontSize = NpType.Body)
        }
        DropdownMenu(expanded = muscleMenu, onDismissRequest = { muscleMenu = false }) {
            DropdownMenuItem(text = { Text(npString(R.string.np_1f4bd209b7ae)) },
                onClick = { muscle = null; muscleMenu = false })
            muscles.forEach { id -> DropdownMenuItem(text = { Text(muscleName(id)) },
                onClick = { muscle = id; muscleMenu = false }) }
        }
    }
    if (matches.isEmpty()) EmptyState(npString(R.string.np_d629407f28b0))
    else LazyColumn(if (fillSpace) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth().heightIn(max = 224.dp)) {
        items(matches.size, key = { matches[it].id }) { index ->
            val ex = matches[index]
            val included = ex.id in selected
            Row(Modifier.fillMaxWidth().heightIn(min = 46.dp).semantics { this.selected = included }
                .clickable(onClick = npHapticClick { onToggle(ex) }).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExerciseKindIcon(ex.kind)
                Text(ex.name, modifier = Modifier.weight(1f), color = White, fontSize = NpType.Body)
                ExerciseSelectionMark(included)
            }
        }
    }
    }
}

/** Full-screen workout editor in the style of the workout sheet: big name, type, numbered exercises, glass buttons. */
@Composable
internal fun WorkoutBuilder(
    isNew: Boolean,
    initial: Workout?,
    existingWorkouts: List<Workout>,
    allExercises: List<Exercise>,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (String, String, List<String>, WorkoutKind, Int, Map<String, Int>, Map<String, Float>) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var kind by remember { mutableStateOf(initial?.kind ?: WorkoutKind.CLASSIC) }
    var minutes by remember { mutableIntStateOf(((initial?.durationSeconds ?: 0) / 60).takeIf { it > 0 } ?: 20) }
    var order by remember { mutableStateOf(initial?.exerciseIds.orEmpty().filter { id -> allExercises.any { it.id == id } }) }
    var picking by remember { mutableStateOf(isNew) }
    var confirmDelete by remember { mutableStateOf(false) }
    val chosen = order.mapNotNull { id -> allExercises.firstOrNull { it.id == id } }
    val suggestion = suggestWorkoutName(existingWorkouts, chosen)
    val font = workoutNumberFont()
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
                        NpEyebrow(if (isNew) npString(R.string.np_6d4ea26db3e6) else npString(R.string.np_b15d10e09c4f), Modifier.weight(1f))
                        if (onDelete != null) IconButton(onClick = npHapticClick { confirmDelete = true }, modifier = Modifier.size(48.dp)
                            .semantics { contentDescription = npString(R.string.np_081c6a21268a) }) { WorkoutActionIcon(WorkoutAction.DELETE, Red) }
                        SessionControlButton("close", npString(R.string.np_4ab2a0890502), onDismiss)
                    }
                    // Name typed in the heading font; the suggestion shows until something is typed.
                    val nameStyle = TextStyle(color = White, fontFamily = font, fontSize = NpType.Headline, lineHeight = NpType.Headline * 1.15f)
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        if (name.isEmpty()) Text(suggestion, style = nameStyle.copy(color = Muted.copy(alpha = .55f)))
                        androidx.compose.foundation.text.BasicTextField(name, { name = it.take(48) }, maxLines = 2,
                            textStyle = nameStyle, cursorBrush = androidx.compose.ui.graphics.SolidColor(White),
                            modifier = Modifier.fillMaxWidth())
                    }
                    Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(1.dp).background(Muted.copy(alpha = .35f)))
                    Text(npString(R.string.np_709a23220f2c), color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 6.dp))

                    NpEyebrow(npString(R.string.np_4fbe9a060f6f), Modifier.padding(top = 26.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(WorkoutKind.CLASSIC to R.string.np_2cc58a112d0a, WorkoutKind.AMRAP to R.string.np_3c22ccd4029f,
                            WorkoutKind.FOR_TIME to R.string.np_a8ed8ebb903d, WorkoutKind.EMOM to R.string.np_05def8f48ffa).forEach { (k, label) ->
                            ChoiceChip(npString(label), kind == k, Modifier.weight(1f)) { kind = k }
                        }
                    }
                    if (kind != WorkoutKind.CLASSIC) {
                        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                            Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                NpIconButton(NpIcon.Minus, "−", enabled = minutes > 1) { minutes = (minutes - 1).coerceAtLeast(1) }
                                Text(npString(R.string.np_5c8f84a11650, minutes), color = White, fontFamily = font, fontSize = NpType.Title,
                                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                NpIconButton(NpIcon.Plus, "+", enabled = minutes < 480) { minutes = (minutes + 1).coerceAtMost(480) }
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        NpEyebrow(npString(R.string.np_bd0ffd87acdf) + " · ${chosen.size}", Modifier.weight(1f), dotColor = White)
                    }
                    if (chosen.isEmpty()) EmptyState(npString(R.string.np_d15ae22217cd))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chosen.forEachIndexed { index, ex ->
                            key(ex.id) {
                                Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                                    Row(Modifier.heightIn(min = 64.dp).padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(28.dp).border(1.dp, Muted.copy(alpha = .45f), CircleShape), contentAlignment = Alignment.Center) {
                                            Text("${index + 1}", color = Muted, fontFamily = font, fontSize = NpType.Caption)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(ex.name, color = White, fontSize = NpType.Body, fontWeight = FontWeight.Medium, maxLines = 2,
                                                overflow = TextOverflow.Ellipsis)
                                            Text(exerciseKindLabel(ex.kind), color = Muted, fontSize = NpType.Caption)
                                        }
                                        SessionControlButton("close", npString(R.string.np_ec0e83297e1f, ex.name)) { order = order - ex.id }
                                    }
                                }
                            }
                        }
                    }
                    Surface(color = Color.Transparent, shape = NpRadius.Medium,
                        modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(52.dp).clip(NpRadius.Medium)
                            .border(1.dp, Muted.copy(alpha = .35f), NpRadius.Medium)
                            .clickable(role = Role.Button, onClick = npHapticClick { picking = true })) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            NpIconGlyph(NpIcon.Plus, White, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(npString(R.string.np_d3686c8c179e), color = White, fontSize = NpType.Body, fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(Modifier.height(120.dp))
                }
                FrostedActionBar(if (blurFooter) backdrop else null, { backdropPosition },
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).padding(bottom = 28.dp)) {
                    FrostedBarAction(npString(R.string.np_07af7cb30fca), "close", false, true, onDismiss)
                    FrostedBarAction(if (isNew) npString(R.string.np_846460c3195a) else npString(R.string.np_70b73bbc118d), "check", true, order.isNotEmpty()) {
                        val duration = if (kind == WorkoutKind.CLASSIC) 0 else minutes * 60
                        onSave(name.trim().ifBlank { suggestion }, initial?.note.orEmpty(), order, kind, duration,
                            initial?.amrapTargets.orEmpty().filterKeys { it in order }, initial?.targetWeights.orEmpty().filterKeys { it in order })
                    }
                }
            }
        }
    }
    if (picking) {
        val height = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * .85f
        Dialog(onDismissRequest = { picking = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxWidth().padding(16.dp).height(height), color = Panel, shape = NpRadius.Large) {
                Column(Modifier.padding(18.dp)) {
                    NpDialogTitle(npString(R.string.np_b42782f723f8), eyebrow = npString(R.string.np_bd0ffd87acdf))
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        ExerciseCatalogFilter(allExercises, order.toSet(), fillSpace = true) { ex ->
                            order = if (ex.id in order) order - ex.id else order + ex.id
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                        NpDialogButton(onClick = { picking = false }, kind = NpButtonKind.Primary,
                            label = npString(R.string.np_594308426372) + " · ${order.size}")
                    }
                }
            }
        }
    }
    if (confirmDelete && onDelete != null) AlertDialog(onDismissRequest = { confirmDelete = false }, containerColor = Panel, shape = NpRadius.Large,
        properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        title = { NpDialogTitle(npString(R.string.np_12922384ee76)) },
        text = { Text(npString(R.string.np_f6fd5dfdcbd9), color = Muted) },
        confirmButton = { NpDialogButton(onClick = { confirmDelete = false; onDelete() }, kind = NpButtonKind.Destructive, label = npString(R.string.np_ffa5a8a7e21d)) },
        dismissButton = { NpDialogButton(onClick = { confirmDelete = false }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca)) })
}

@Composable
internal fun ExerciseDetailDialog(
    ndot: FontFamily,
    today: LocalDate,
    exercise: Exercise,
    editableExercise: Exercise,
    logs: List<ExerciseLog>,
    onDismiss: () -> Unit,
    onLogSet: (ExerciseLog) -> Unit,
    canLog: Boolean,
    onRemoveFromWorkout: (() -> Unit)?,
    onDeleteExercise: () -> Unit,
    onSaveExercise: (Exercise) -> Unit,
    onShareExercise: () -> Unit,
    onExportExercise: () -> Unit,
    onHapticTick: () -> Unit
) {
    var confirmExerciseDelete by remember { mutableStateOf(false) }
    var showExerciseActions by remember { mutableStateOf(false) }
    // Editing swaps this page's content in place: one window, back returns to the overview.
    var editing by remember(exercise.id) { mutableStateOf(false) }
    val lastLog = logs.lastOrNull()
    val weighted = exercise.kind == ExerciseKind.WEIGHT
    val wheels = if (canLog && (weighted || exercise.kind == ExerciseKind.BODYWEIGHT)) key(exercise.id) {
        rememberSetWheelState(lastLog?.weightKg ?: exercise.targetWeightKg,
            lastLog?.reps?.takeIf { it > 0 } ?: exercise.targetReps)
    } else null
    var repsText by remember(exercise.id) {
        mutableStateOf((lastLog?.reps?.takeIf { it > 0 } ?: exercise.targetReps).toString())
    }
    var distanceText by remember(exercise.id) { mutableStateOf((lastLog?.distanceKm ?: 0f).takeIf { it > 0f }?.toString() ?: "") }
    var secondsText by remember(exercise.id) {
        mutableStateOf((lastLog?.seconds?.takeIf { it > 0 } ?: exercise.targetSeconds).toString())
    }

    val best = bestRecordText(exercise, logs)
    val trend = recordTrend(exercise, logs)
    val gain = recordGainText(exercise, trend)
    val days = logs.groupBy { it.date }.entries.sortedByDescending { it.key }.take(8)
    val logSet: () -> Unit = {
        val w = wheels?.weightKg ?: 0f
        val r = wheels?.reps ?: repsText.toIntOrNull()?.coerceIn(1, 500) ?: 1
        val s = secondsText.toIntOrNull()?.coerceIn(1, 3600) ?: 30
        if (canLog) onLogSet(
            ExerciseLog(
                id = UUID.randomUUID().toString(),
                exerciseId = exercise.id,
                date = today.toString(),
                weightKg = if (exercise.kind == ExerciseKind.WEIGHT) w else 0f,
                reps = r,
                seconds = if (exercise.kind in listOf(ExerciseKind.TIMED, ExerciseKind.CARDIO, ExerciseKind.AMRAP)) s else 0,
                distanceKm = if (exercise.kind == ExerciseKind.CARDIO) distanceText.replace(',', '.').toFloatOrNull()?.coerceIn(0f, 1000f) ?: 0f else 0f
            )
        )
    }
    Dialog(onDismissRequest = { if (editing) editing = false else onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        NpDialogSystemBars()
        AnimatedContent(editing, transitionSpec = {
            (fadeIn(tween(180)) togetherWith fadeOut(tween(120)))
        }, label = "exerciseEdit") { isEditing ->
        if (isEditing) {
            ExerciseEditorPage(null, editableExercise, onDismiss = { editing = false }, onAiCreate = null) { updated ->
                onSaveExercise(updated)
                editing = false
            }
        } else Surface(Modifier.fillMaxSize(), color = Bg) {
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
                // Top bar: back on the left, delete and the overflow menu on the right. Nothing else.
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TopBarCircle(npString(R.string.np_4080624342b2), onDismiss) { NpIconGlyph(NpIcon.Back, White) }
                    Spacer(Modifier.weight(1f))
                    TopBarCircle(npString(R.string.np_ffa5a8a7e21d), { confirmExerciseDelete = true }) {
                        WorkoutActionIcon(WorkoutAction.DELETE, White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Box {
                        TopBarCircle(npString(R.string.np_dfc8541c9304), { showExerciseActions = true }) { MoreGlyph(White) }
                        DropdownMenu(expanded = showExerciseActions, onDismissRequest = { showExerciseActions = false },
                            containerColor = Panel2, shape = NpRadius.Medium) {
                            DropdownMenuItem(text = { Text(npString(R.string.np_3e30e6838966), color = White) }, onClick = { showExerciseActions = false; onShareExercise() })
                            DropdownMenuItem(text = { Text(npString(R.string.np_f3434075835f), color = White) }, onClick = { showExerciseActions = false; onExportExercise() })
                            if (onRemoveFromWorkout != null) DropdownMenuItem(text = { Text(npString(R.string.np_4dfb6705cdd7), color = White) },
                                onClick = { showExerciseActions = false; onRemoveFromWorkout() })
                        }
                    }
                }
                NpEyebrow(exerciseKindLabel(exercise.kind).uppercase(npLocale()), Modifier.padding(top = 18.dp))
                DisplayTitle(exercise.name.uppercase(npLocale()), ndot, Modifier.padding(top = 8.dp), NpType.Headline)
                Text(npMuscleLabel(exercise.muscle), color = Muted, fontSize = NpType.Body, modifier = Modifier.padding(top = 4.dp))

                // Record as the hero: value big with unit apart, date and gain. No graphic.
                Surface(color = Panel, shape = NpRadius.Large, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NpEyebrow(npString(R.string.np_c7b87240d12c), Modifier.weight(1f))
                            best?.second?.let { Text(recordDateLabel(it, true), color = Muted, fontSize = NpType.Caption) }
                        }
                        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
                            Box(Modifier.weight(1f)) { RecordValue(best?.first ?: "–", NpType.Display) }
                            gain?.let { GainPill(it, Modifier.padding(start = 10.dp, bottom = 8.dp)) }
                        }
                        Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(1.dp).background(Muted.copy(alpha = .18f)))
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(npString(R.string.np_fa3966c58253), color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp)
                                Text(lastLog?.let { logSummary(exercise, it) } ?: "–", color = White, fontSize = NpType.Body,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(npString(R.string.np_2275b1bbdb2c), color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp)
                                Text("${logs.size}", color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Title,
                                    style = TextStyle(fontFeatureSettings = "tnum"), modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                }

                NpProgressChart(exercise, logs)

                if (exercise.mediaPath.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    ExerciseMediaViewer(mediaPath = exercise.mediaPath, isVideo = exercise.mediaIsVideo)
                }
                if (exercise.description.isNotBlank()) {
                    Text(exercise.description, color = Muted, fontSize = NpType.Body, lineHeight = 20.sp, modifier = Modifier.padding(top = 16.dp))
                }
                if (exercise.steps.isNotEmpty()) {
                    SectionLabel(npString(R.string.np_9e8be764359c), topPadding = 22.dp, bottomPadding = 10.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        exercise.steps.forEachIndexed { i, step ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(Modifier.size(24.dp).border(1.dp, Muted.copy(alpha = .45f), CircleShape), contentAlignment = Alignment.Center) {
                                    Text("${i + 1}", color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Caption)
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(step, color = White, fontSize = NpType.Body, lineHeight = 20.sp, modifier = Modifier.weight(1f).padding(top = 2.dp))
                            }
                        }
                    }
                }

                if (canLog) {
                SectionLabel(npString(R.string.np_6e1b76036d3e), topPadding = 22.dp, bottomPadding = 10.dp)
                when (exercise.kind) {
                    ExerciseKind.CARDIO, ExerciseKind.AMRAP -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(secondsText, { secondsText = it.filter(Char::isDigit).take(5) },
                                label = { Text(npString(R.string.np_5b0e65c12ab8)) }, modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            if (exercise.kind == ExerciseKind.CARDIO) {
                                OutlinedTextField(distanceText, { distanceText = it.take(8) },
                                    label = { Text(npString(R.string.np_8f9f75816344)) }, modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                            }
                            if (exercise.kind == ExerciseKind.AMRAP) {
                                OutlinedTextField(repsText, { repsText = it.filter(Char::isDigit).take(4) },
                                    label = { Text(npString(R.string.np_c042750d784a)) }, modifier = Modifier.weight(1f),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            }
                        }
                    }

                    ExerciseKind.WEIGHT, ExerciseKind.BODYWEIGHT -> {
                        if (wheels != null) StrengthSetWheels(wheels, weighted)
                    }
                    ExerciseKind.TIMED -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = repsText,
                                onValueChange = { repsText = it.filter(Char::isDigit).take(4) },
                                label = { Text(npString(R.string.np_733e0e2f101e)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = secondsText,
                                onValueChange = { secondsText = it.filter(Char::isDigit).take(5) },
                                label = { Text(npString(R.string.np_b7a874a0db72)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                }

                if (days.isNotEmpty()) {
                    SectionLabel(npString(R.string.np_8cac2fd9ab83), topPadding = 24.dp, bottomPadding = 10.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        days.forEach { (date, sets) ->
                            Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEE, d. MMM yyyy", npLocale())) }
                                        .getOrDefault(date), color = Muted, fontSize = NpType.Caption)
                                    Text(sets.joinToString("  ·  ") { logSummary(exercise, it) }, color = White, fontSize = NpType.Body,
                                        lineHeight = 20.sp, modifier = Modifier.padding(top = 3.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(120.dp))
            }
            // Edit and log as floating glass/white pills, like the workout editor.
            FrostedActionBar(if (blurFooter) backdrop else null, { backdropPosition },
                Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).padding(bottom = 28.dp)) {
                FrostedBarAction(npString(R.string.np_104f3bfdc340), "edit", false, true) { editing = true }
                if (canLog) FrostedBarAction(npString(R.string.np_b6e6068ab1d9), "plus", true, wheels?.isMoving(weighted) != true) { logSet() }
            }
            }
        }
        }
    }
    if (confirmExerciseDelete) AlertDialog(
        onDismissRequest = { confirmExerciseDelete = false }, containerColor = Panel, shape = NpRadius.Large,
            properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        title = { NpDialogTitle(npString(R.string.np_542e47525458), eyebrow = npString(R.string.np_dd40d45b4367)) },
        text = { Text(npString(R.string.np_f6de9f58f3d0), color = Muted) },
        confirmButton = { NpDialogButton(onClick = { confirmExerciseDelete = false; onDeleteExercise() }, kind = NpButtonKind.Destructive, label = npString(R.string.np_ffa5a8a7e21d)) },
        dismissButton = { NpDialogButton(onClick = { confirmExerciseDelete = false }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca)) }
    )

}

internal fun validatedMediaUrl(raw: String): Uri? = runCatching {
    val uri = Uri.parse(raw.trim())
    if (uri.scheme?.lowercase(Locale.ROOT) != "https" || uri.host.isNullOrBlank()) null else uri
}.getOrNull()

internal fun youtubeVideoId(uri: Uri): String? {
    val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.") ?: return null
    val candidate = when (host) {
        "youtu.be" -> uri.pathSegments.firstOrNull()
        "youtube.com", "m.youtube.com", "music.youtube.com" -> when {
            uri.path == "/watch" -> uri.getQueryParameter("v")
            uri.pathSegments.firstOrNull() in listOf("shorts", "embed", "live") -> uri.pathSegments.getOrNull(1)
            else -> null
        }
        else -> null
    }
    return candidate?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }
}

@Composable
internal fun ExternalMediaCard(uri: Uri, isVideo: Boolean) {
    val context = LocalContext.current
    val youtubeId = remember(uri) { youtubeVideoId(uri) }
    val image = remember(uri) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(uri, isVideo) {
        image.value = null
        if (!isVideo && uri.toString().length <= 2048 &&
            uri.path.orEmpty().lowercase(Locale.ROOT).endsWithAny(listOf(".jpg", ".jpeg", ".png", ".webp"))) {
            image.value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val conn = (java.net.URL(uri.toString()).openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        instanceFollowRedirects = false
                    }
                    try {
                        if (conn.responseCode !in 200..299 ||
                            !conn.contentType.orEmpty().startsWith("image/") ||
                            conn.contentLengthLong > 4_000_000L) null
                        else {
                            val bytes = conn.inputStream.use { input ->
                                val output = java.io.ByteArrayOutputStream()
                                val buffer = ByteArray(8192)
                                var count = 0
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    count += read
                                    if (count > 4_000_000) break
                                    output.write(buffer, 0, read)
                                }
                                if (count > 4_000_000) null else output.toByteArray()
                            }
                            bytes?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                        }
                    } finally { conn.disconnect() }
                }.getOrNull()
            }
        }
    }
    Column(Modifier.fillMaxWidth().clip(NpRadius.Medium).background(Panel2).padding(12.dp)) {
        val bitmap = image.value
        if (bitmap != null) {
            androidx.compose.foundation.Image(bitmap, npString(R.string.np_a5f223348642), Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Fit)
        } else {
            Text(if (youtubeId != null) npString(R.string.np_6b75f65ab453) else if (isVideo) npString(R.string.np_d2c05164a3b3) else npString(R.string.np_4bd2f3421aa0),
                color = White, fontSize = NpType.Body)
        }
        Spacer(Modifier.height(8.dp))
        Text(uri.host.orEmpty(), color = Muted, fontSize = NpType.Caption)
        TextButton(onClick = {
            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri)) }
        }) { Text(if (youtubeId != null) npString(R.string.np_5253512f28de) else npString(R.string.np_111250542e0b)) }
    }
}

internal fun String.endsWithAny(suffixes: List<String>): Boolean = suffixes.any { endsWith(it) }

@Composable
internal fun ExerciseMediaViewer(mediaPath: String, isVideo: Boolean) {
    val external = remember(mediaPath) { validatedMediaUrl(mediaPath) }
    if (isVideo) {
        val context = LocalContext.current
        val target = external
        Surface(color = Panel2, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(npString(R.string.np_5af65216e8d2), color = White, fontSize = NpType.Body)
                Text(if (external == null) npString(R.string.np_992b25cdc80c) else npString(R.string.np_6b3a650f4661), color = Muted, fontSize = NpType.Caption)
                TextButton(enabled = target != null, onClick = {
                    target?.let { uri ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                            })
                        }.onFailure { Toast.makeText(context, npString(R.string.np_6a2fce0e54c0), Toast.LENGTH_SHORT).show() }
                    }
                }) { Text(npString(R.string.np_b13ccfe84c88), color = White) }
            }
        }
        return
    }
    if (external != null) {
        ExternalMediaCard(external, false)
        return
    }
    val file = remember(mediaPath) { File(mediaPath) }
    if (!file.exists()) return

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(NpRadius.Medium)
            .background(Bg)
    ) {
        run {
            val bitmap = remember(mediaPath) {
                runCatching { android.graphics.BitmapFactory.decodeFile(mediaPath)?.asImageBitmap() }.getOrNull()
            }
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = npString(R.string.np_6ecaaff87dea),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
internal fun MusclePickerDialog(
    primary: String,
    secondary: Set<String>,
    onDismiss: () -> Unit,
    onApply: (String, List<String>) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedPrimary by remember { mutableStateOf(primary) }
    val selectedSecondary = remember { mutableStateListOf<String>().apply { addAll(secondary) } }
    var selectingSecondary by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            color = Panel,
            shape = NpRadius.Large
        ) {
            Column(Modifier.padding(18.dp)) {
                NpDialogTitle(npString(R.string.np_51c52096e45b))
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it.take(50) },
                    label = { Text(npString(R.string.np_c0ddbd78adad)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(npString(R.string.np_75993db09725), !selectingSecondary, Modifier.weight(1f)) { selectingSecondary = false }
                    ChoiceChip(npString(R.string.np_9d1181d822cc), selectingSecondary, Modifier.weight(1f)) { selectingSecondary = true }
                }
                Spacer(Modifier.height(8.dp))
                Column(Modifier.heightIn(max = 370.dp).verticalScroll(rememberScrollState())) {
                    val filtered = muscleCatalogue.filter {
                        it.label.contains(search, ignoreCase = true) || it.category.contains(search, ignoreCase = true)
                    }
                    filtered.groupBy { it.category }.forEach { (category, entries) ->
                        Text(category.uppercase(npLocale()), color = Muted, fontSize = NpType.Caption,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                        entries.forEach { option ->
                            val selected = if (selectingSecondary) option.id in selectedSecondary else option.id == selectedPrimary
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    if (selectingSecondary) {
                                        if (option.id != selectedPrimary) {
                                            if (selected) selectedSecondary.remove(option.id) else selectedSecondary.add(option.id)
                                        }
                                    } else {
                                        selectedPrimary = option.id
                                        selectedSecondary.remove(option.id)
                                    }
                                }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (selected) "●" else "○", color = if (selected) Red else Muted, fontSize = NpType.Title)
                                Spacer(Modifier.width(12.dp))
                                Text(option.label, color = White, fontSize = NpType.Body)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NpDialogButton(onClick = onDismiss, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca))
                    NpDialogButton(onClick = { onApply(selectedPrimary, selectedSecondary.toList()) }, kind = NpButtonKind.Primary, label = npString(R.string.np_594308426372))
                }
            }
        }
    }
}

/** App text field: caption on a panel, plain text below. Replaces Material outlined fields in full-screen editors. */
@Composable
internal fun NpTextField(label: String, value: String, onValue: (String) -> Unit, minLines: Int = 1,
    placeholder: String = "", keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None) {
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(label, color = Muted, fontSize = NpType.Caption)
            Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, color = Muted.copy(alpha = .55f), fontSize = NpType.Body)
                androidx.compose.foundation.text.BasicTextField(value, onValue, singleLine = minLines == 1, minLines = minLines,
                    textStyle = TextStyle(color = White, fontSize = NpType.Body, lineHeight = 20.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(White),
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Number field with − and + buttons: type an exact value or step it. */
@Composable
internal fun NpNumberStepper(label: String, text: String, onText: (String) -> Unit, step: Float, min: Float, max: Float,
    decimals: Boolean = false) {
    fun shift(by: Float) {
        val current = text.replace(',', '.').toFloatOrNull() ?: min
        val next = (current + by).coerceIn(min, max)
        onText(if (decimals) (if (next % 1f == 0f) next.toInt().toString() else next.toString()) else next.roundToInt().toString())
    }
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = Muted, fontSize = NpType.Caption)
                androidx.compose.foundation.text.BasicTextField(text,
                    { value -> onText(if (decimals) value.filter { it.isDigit() || it == ',' || it == '.' }.take(6) else value.filter(Char::isDigit).take(4)) },
                    singleLine = true,
                    textStyle = TextStyle(color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Headline),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(White),
                    keyboardOptions = KeyboardOptions(keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
            }
            NpIconButton(NpIcon.Minus, "−") { shift(-step) }
            NpIconButton(NpIcon.Plus, "+") { shift(step) }
        }
    }
}

@Composable
internal fun NewExerciseDialog(
    ndot: FontFamily,
    targetWorkoutName: String?,
    initialExercise: Exercise? = null,
    onDismiss: () -> Unit,
    onAiCreate: (() -> Unit)? = null,
    onCreate: (Exercise) -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        NpDialogSystemBars()
        ExerciseEditorPage(targetWorkoutName, initialExercise, onDismiss, onAiCreate, onCreate)
    }
}

/** Exercise form as a full page; used for creating (own window) and editing (inside the exercise page, no second window). */
@Composable
internal fun ExerciseEditorPage(
    targetWorkoutName: String?,
    initialExercise: Exercise?,
    onDismiss: () -> Unit,
    onAiCreate: (() -> Unit)?,
    onCreate: (Exercise) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var name by remember { mutableStateOf(initialExercise?.name ?: "") }
    var primaryMuscleId by remember { mutableStateOf(initialExercise?.primaryMuscleId?.takeIf { it.isNotBlank() }
        ?: muscleCatalogue.firstOrNull { it.rawCategory.equals(initialExercise?.muscle, true) }?.id ?: "chest") }
    var muscleSelectionChanged by remember { mutableStateOf(false) }
    val secondaryMuscles = remember { mutableStateListOf<String>().apply { addAll(initialExercise?.secondaryMuscleIds.orEmpty()) } }
    var musclePickerOpen by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf(initialExercise?.kind ?: ExerciseKind.WEIGHT) }
    var description by remember { mutableStateOf(initialExercise?.description ?: "") }
    var stepsText by remember { mutableStateOf(initialExercise?.steps?.joinToString("\n") ?: "") }
    var targetWeight by remember { mutableStateOf((initialExercise?.targetWeightKg ?: 40f).toString()) }
    var targetReps by remember { mutableStateOf((initialExercise?.targetReps ?: 10).toString()) }
    var targetSeconds by remember { mutableStateOf((initialExercise?.targetSeconds ?: 45).toString()) }
    var copiedMediaPath by remember { mutableStateOf(initialExercise?.mediaPath?.takeUnless { validatedMediaUrl(it) != null } ?: "") }
    var mediaUrl by remember { mutableStateOf(initialExercise?.mediaPath?.takeIf { validatedMediaUrl(it) != null } ?: "") }
    var mediaUrlIsVideo by remember { mutableStateOf(initialExercise?.mediaIsVideo ?: true) }
    var showExerciseDetails by remember { mutableStateOf(false) }
    var showExerciseMedia by remember { mutableStateOf(false) }
    var copiedMediaIsVideo by remember { mutableStateOf(initialExercise?.mediaIsVideo ?: false) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val isVid = mime.startsWith("video/")
                val ext = if (isVid) "mp4" else "jpg"
                val dir = File(context.filesDir, "exercise_media").apply { mkdirs() }
                val dest = File(dir, "media_${UUID.randomUUID()}.${ext}")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                copiedMediaPath = dest.absolutePath
                mediaUrl = ""
                copiedMediaIsVideo = isVid
                triggerHaptic(context, haptic, HapticStyle.TASK_DONE)
            }
        }
    }

    val isNew = initialExercise == null
    val canSave = name.isNotBlank() && (mediaUrl.isBlank() || validatedMediaUrl(mediaUrl) != null)
    val font = workoutNumberFont()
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
                    // Only the label up top; cancel and save sit together in the bottom bar.
                    NpEyebrow(if (isNew) npString(R.string.np_12b67bb6f916) else npString(R.string.np_e3417b4e7753), Modifier.padding(top = 18.dp))
                    // Name typed in the heading font, like the workout editor.
                    val nameStyle = TextStyle(color = White, fontFamily = font, fontSize = NpType.Headline, lineHeight = NpType.Headline * 1.15f)
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        if (name.isEmpty()) Text(npString(R.string.np_78b296080ae2), style = nameStyle.copy(color = Muted.copy(alpha = .55f)))
                        androidx.compose.foundation.text.BasicTextField(name, { name = it.take(60) }, maxLines = 2,
                            textStyle = nameStyle, cursorBrush = androidx.compose.ui.graphics.SolidColor(White),
                            modifier = Modifier.fillMaxWidth())
                    }
                    Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(1.dp).background(Muted.copy(alpha = .35f)))
                    if (!targetWorkoutName.isNullOrBlank()) Text(npString(R.string.np_5b4eeaeb72a7, targetWorkoutName), color = Muted,
                        fontSize = NpType.Caption, modifier = Modifier.padding(top = 6.dp))

                    // Shortcut to the existing AI prompt + JSON import, only when creating.
                    if (onAiCreate != null) {
                        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.padding(top = 18.dp).fillMaxWidth().clip(NpRadius.Medium)
                            .clickable(role = Role.Button, onClick = npHapticClick(onAiCreate))) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(6.dp).background(Red, CircleShape))
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    Text(npString(R.string.np_8d255d3f1bd7), color = White, fontSize = NpType.Body, letterSpacing = 1.sp)
                                    Text(npString(R.string.np_ef62bebe082e), color = Muted, fontSize = NpType.Caption)
                                }
                                NpIconGlyph(NpIcon.Forward, Muted, Modifier.size(16.dp))
                            }
                        }
                    }

                    NpEyebrow(npString(R.string.np_4fbe9a060f6f), Modifier.padding(top = 26.dp))
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ExerciseKind.WEIGHT to R.string.np_b80121b7ef4f, ExerciseKind.BODYWEIGHT to R.string.np_f75cff63870c,
                            ExerciseKind.TIMED to R.string.np_d34f8dd0e537, ExerciseKind.CARDIO to R.string.np_eb013efc32e2).forEach { (k, label) ->
                            ChoiceChip(npString(label), kind == k, Modifier.weight(1f)) { kind = k }
                        }
                    }
                    if (kind == ExerciseKind.CARDIO) {
                        listOf(npString(R.string.np_228d2ab8ff7e), npString(R.string.np_8f60a5524b26), npString(R.string.np_147fca586077),
                            npString(R.string.np_de210adba382), npString(R.string.np_bcff9160c016), "Crosstrainer", "Seilspringen").chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { suggestion -> ChoiceChip(suggestion, name == suggestion, Modifier.weight(1f)) { name = suggestion } }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }

                    NpEyebrow(npString(R.string.np_cd672d0e26c4), Modifier.padding(top = 26.dp), dotColor = White)
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (kind) {
                            ExerciseKind.WEIGHT -> {
                                NpNumberStepper(npString(R.string.np_237d426ca60f), targetWeight, { targetWeight = it }, 2.5f, 0f, 500f, decimals = true)
                                NpNumberStepper(npString(R.string.np_153aa01039aa), targetReps, { targetReps = it }, 1f, 1f, 500f)
                            }
                            ExerciseKind.BODYWEIGHT -> NpNumberStepper(npString(R.string.np_153aa01039aa), targetReps, { targetReps = it }, 1f, 1f, 500f)
                            ExerciseKind.TIMED -> {
                                NpNumberStepper(npString(R.string.np_733e0e2f101e), targetReps, { targetReps = it }, 1f, 1f, 500f)
                                NpNumberStepper(npString(R.string.np_5b0e65c12ab8), targetSeconds, { targetSeconds = it }, 5f, 1f, 3600f)
                            }
                            ExerciseKind.CARDIO -> NpNumberStepper(npString(R.string.np_5b0e65c12ab8), targetSeconds, { targetSeconds = it }, 60f, 60f, 3600f)
                            ExerciseKind.AMRAP -> {
                                NpNumberStepper(npString(R.string.np_5b0e65c12ab8), targetSeconds, { targetSeconds = it }, 60f, 60f, 3600f)
                                NpNumberStepper(npString(R.string.np_d70a08bcf3ec), targetReps, { targetReps = it }, 1f, 1f, 500f)
                            }
                        }
                    }

                    NpEyebrow(npString(R.string.np_0f7f84ddb96e), Modifier.padding(top = 26.dp))
                    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(NpRadius.Medium)
                        .clickable(role = Role.Button, onClick = npHapticClick { musclePickerOpen = true })) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(muscleName(primaryMuscleId), color = White, fontSize = NpType.Title, fontWeight = FontWeight.Medium)
                                if (secondaryMuscles.isNotEmpty()) Text(secondaryMuscles.joinToString(" · ") { muscleName(it) },
                                    color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 2.dp))
                            }
                            NpIconGlyph(NpIcon.Forward, Muted, Modifier.size(16.dp))
                        }
                    }

                    // Optional parts stay folded until needed.
                    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.padding(top = 26.dp).fillMaxWidth().clip(NpRadius.Medium)
                        .clickable(role = Role.Button, onClick = npHapticClick { showExerciseDetails = !showExerciseDetails })) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(npString(R.string.np_c5aa0094e224), color = White, fontSize = NpType.Body, modifier = Modifier.weight(1f))
                            NpIconGlyph(NpIcon.Forward, Muted, Modifier.size(16.dp).graphicsLayer { rotationZ = if (showExerciseDetails) 90f else 0f })
                        }
                    }
                    if (showExerciseDetails) {
                        NpTextField(npString(R.string.np_01a5e0ece5e4), description, { description = it.take(400) }, minLines = 2)
                        NpTextField(npString(R.string.np_77400e4f0ec5), stepsText, { stepsText = it.take(4000) }, minLines = 3)
                    }
                    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.padding(top = 8.dp).fillMaxWidth().clip(NpRadius.Medium)
                        .clickable(role = Role.Button, onClick = npHapticClick { showExerciseMedia = !showExerciseMedia })) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(npString(R.string.np_d5e5956e6aa4), color = White, fontSize = NpType.Body, modifier = Modifier.weight(1f))
                            NpIconGlyph(NpIcon.Forward, Muted, Modifier.size(16.dp).graphicsLayer { rotationZ = if (showExerciseMedia) 90f else 0f })
                        }
                    }
                if (showExerciseMedia) {
                    // One attachment at a time: what is set shows on top with a remove button, then the ways to set it.
                    val hasFile = copiedMediaPath.isNotBlank()
                    val link = validatedMediaUrl(mediaUrl)
                    if (hasFile || link != null) {
                        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.padding(top = 8.dp).fillMaxWidth()) {
                            Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    val video = if (hasFile) copiedMediaIsVideo else mediaUrlIsVideo
                                    Text(if (video) npString(R.string.np_bc17c1f0179a) else npString(R.string.np_0f5e4f087245), color = Muted, fontSize = NpType.Caption)
                                    Text(if (hasFile) File(copiedMediaPath).name else link?.host.orEmpty(), color = White, fontSize = NpType.Body,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                SessionControlButton("close", npString(R.string.np_b9c15de97d5d)) { copiedMediaPath = ""; mediaUrl = "" }
                            }
                        }
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip(npString(R.string.np_84542a45643a), hasFile && !copiedMediaIsVideo, Modifier.weight(1f)) { mediaPicker.launch("image/*") }
                        ChoiceChip(npString(R.string.np_8ba251c51067), hasFile && copiedMediaIsVideo, Modifier.weight(1f)) { mediaPicker.launch("video/*") }
                    }
                    NpTextField(npString(R.string.np_f14634598eb6), mediaUrl, { mediaUrl = it.take(2048); if (it.isNotBlank()) copiedMediaPath = "" },
                        placeholder = "https://", keyboardType = KeyboardType.Uri)
                    if (mediaUrl.isNotBlank()) {
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChoiceChip(npString(R.string.np_bc17c1f0179a), mediaUrlIsVideo, Modifier.weight(1f)) { mediaUrlIsVideo = true }
                            ChoiceChip(npString(R.string.np_d42485349869), !mediaUrlIsVideo, Modifier.weight(1f)) { mediaUrlIsVideo = false }
                        }
                        if (link == null) Text(npString(R.string.np_7fb362e8d0bf), color = Red, fontSize = NpType.Caption, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                    Spacer(Modifier.height(120.dp))
                }
                FrostedActionBar(if (blurFooter) backdrop else null, { backdropPosition },
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).padding(bottom = 28.dp)) {
                    FrostedBarAction(npString(R.string.np_07af7cb30fca), "close", false, true, onDismiss)
                    FrostedBarAction(if (isNew) npString(R.string.np_846460c3195a) else npString(R.string.np_70b73bbc118d), "check", true, canSave) {
                            onCreate(
                                Exercise(
                                    id = initialExercise?.id ?: UUID.randomUUID().toString(),
                                    name = name.trim(),
                                    muscle = if (initialExercise != null && !muscleSelectionChanged) initialExercise.muscle else muscleCatalogue.firstOrNull { it.id == primaryMuscleId }?.rawCategory ?: "Ganzkörper",
                                    primaryMuscleId = if (initialExercise != null && !muscleSelectionChanged) initialExercise.primaryMuscleId else primaryMuscleId,
                                    secondaryMuscleIds = secondaryMuscles.toList(),
                                    kind = kind,
                                    description = description.trim(),
                                    steps = stepsText.lines().map { it.trim() }.filter { it.isNotBlank() },
                                    mediaPath = mediaUrl.takeIf { it.isNotBlank() }?.trim() ?: copiedMediaPath,
                                    mediaIsVideo = if (mediaUrl.isNotBlank()) mediaUrlIsVideo else copiedMediaIsVideo,
                                    targetWeightKg = targetWeight.replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(0f, 500f) ?: 20f,
                                    targetReps = targetReps.toIntOrNull()?.coerceIn(1, 500) ?: 10,
                                    targetSeconds = targetSeconds.toIntOrNull()?.coerceIn(1, 3600) ?: 45
                                )
                            )
                    }
                }
            }
        }
    if (musclePickerOpen) {
        MusclePickerDialog(
            primary = primaryMuscleId,
            secondary = secondaryMuscles.toSet(),
            onDismiss = { musclePickerOpen = false },
            onApply = { primary, secondary ->
                primaryMuscleId = primary
                muscleSelectionChanged = true
                secondaryMuscles.clear()
                secondaryMuscles.addAll(secondary.filter { it != primary })
                musclePickerOpen = false
            }
        )
    }

}

@Composable
internal fun AiExerciseImportDialog(
    ndot: FontFamily,
    targetWorkoutName: String?,
    existingExercises: List<Exercise>,
    onDismiss: () -> Unit,
    onSharePrompt: () -> Unit,
    onImport: (List<Exercise>) -> Unit
) {
    val context = LocalContext.current
    var jsonInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val fileImporter = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { content ->
                if (!content.isNullOrBlank()) {
                    jsonInput = content
                    errorMsg = null
                }
            }.onFailure {
                errorMsg = npString(R.string.np_92859f8d2db5)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            color = Panel,
            shape = NpRadius.Large
        ) {
            Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(22.dp)) {
                NpDialogTitle(npString(R.string.np_a4d267c75665), eyebrow = npString(R.string.np_bd0ffd87acdf))
                Spacer(Modifier.height(6.dp))
                Text(
                    buildString {
                        append(npString(R.string.np_ee22333397e5, NPEF_FORMAT_ID))
                        if (!targetWorkoutName.isNullOrBlank()) {
                            append(npString(R.string.np_748297d0d36e, targetWorkoutName))
                        }
                    },
                    color = Muted,
                    fontSize = NpType.Caption,
                    lineHeight = 16.sp
                )

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(npString(R.string.np_6202f94efd35), true, Modifier.weight(1.2f)) {
                        onSharePrompt()
                    }
                    ChoiceChip(npString(R.string.np_b5e5727b7dfd), false, Modifier.weight(0.8f)) {
                        fileImporter.launch(arrayOf("application/json", "text/*"))
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = {
                        jsonInput = it
                        errorMsg = null
                    },
                    label = { Text(npString(R.string.np_d989fa52d71e)) },
                    minLines = 5,
                    maxLines = 9,
                    textStyle = TextStyle(fontFamily = FontFamily.Default, fontSize = NpType.Caption),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(errorMsg!!, color = Red, fontSize = NpType.Caption)
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("NPEF Export", exportNpefJson(existingExercises)))
                        Toast.makeText(context, npString(R.string.np_c918198212cb), Toast.LENGTH_SHORT).show()
                    }) {
                        Text(npString(R.string.np_508fde77ee49), color = Muted, fontSize = NpType.Caption)
                    }

                    Row {
                        NpDialogButton(onClick = onDismiss, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca))
                        NpDialogButton(enabled = jsonInput.isNotBlank(),
                            onClick = {
                                parseNpefExercises(jsonInput)
                                    .onSuccess { parsed -> onImport(parsed) }
                                    .onFailure { err -> errorMsg = err.message ?: npString(R.string.np_74ba7ad179b9) }
                            }, kind = NpButtonKind.Primary, label = npString(R.string.np_7d4a3f2aaafe))
                    }
                }
            }
        }
    }
}

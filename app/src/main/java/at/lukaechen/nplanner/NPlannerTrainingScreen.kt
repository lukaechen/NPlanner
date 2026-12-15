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

// ---------- Workouts, Uebungen & Rekorde (Reiter 3) ----------

internal fun suggestWorkoutName(existing: List<Workout>, selectedExercises: List<Exercise>): String {
    val now = java.time.LocalDateTime.now()
    val day = listOf(npString(R.string.np_8bb0f19f592e), npString(R.string.np_b2ce6b5d7cb1), npString(R.string.np_ea3552526134), npString(R.string.np_7c3df2c5fe25), npString(R.string.np_0ca5853904f5), npString(R.string.np_85ad5644425c), npString(R.string.np_f8e9c756eaa2))[now.dayOfWeek.value - 1]
    val time = when (now.hour) {
        in 5..9 -> "Morgens"
        in 10..11 -> "Vormittags"
        12 -> "Mittags"
        in 13..16 -> "Nachmittags"
        else -> "Abends"
    }
    val base = npString(R.string.np_204a119419ae , day, time)
    val used = existing.map { it.name.trim() }.toSet()
    if (base !in used) return base
    var number = 2
    while ("${base} (${number})" in used) number++
    return "${base} (${number})"
}

internal fun bestRecordText(ex: Exercise, logs: List<ExerciseLog>): Pair<String, String>? {
    if (logs.isEmpty()) return null
    return when (ex.kind) {
        ExerciseKind.WEIGHT -> {
            val best = logs.maxWithOrNull(compareBy<ExerciseLog> { it.weightKg }.thenBy { it.reps }) ?: return null
            "${fmtKg(best.weightKg)} × ${best.reps}" to best.date
        }
        ExerciseKind.BODYWEIGHT -> {
            val best = logs.maxByOrNull { it.reps } ?: return null
            npString(R.string.np_6a8982ba88d0 , best.reps) to best.date
        }
        ExerciseKind.CARDIO -> {
            val best = logs.maxByOrNull { it.seconds } ?: return null
            npString(R.string.np_0e961ac28402 , best.seconds / 60) to best.date
        }
        ExerciseKind.AMRAP -> {
            val best = logs.maxByOrNull { it.reps } ?: return null
            npString(R.string.np_7704a2ed7811 , best.reps) to best.date
        }
        ExerciseKind.TIMED -> {
            val best = if (ex.targetReps > 1) {
                logs.maxWithOrNull(compareBy<ExerciseLog> { it.reps }.thenBy { -it.seconds })
            } else {
                logs.maxByOrNull { it.seconds }
            } ?: return null
            val txt = if (best.reps > 1) npString(R.string.np_dd9d4ca852da , best.reps, best.seconds) else npString(R.string.np_7f854c57c3cb , best.seconds)
            txt to best.date
        }
    }
}

@Composable
internal fun ExerciseKindIcon(kind: ExerciseKind) {
    Canvas(Modifier.size(28.dp)) {
        val stroke = 1.9.dp.toPx()
        val w = size.width; val h = size.height
        fun line(x: Float, y: Float, xx: Float, yy: Float) =
            drawLine(White, Offset(w*x, h*y), Offset(w*xx, h*yy), stroke, StrokeCap.Round)
        fun ring(x: Float, y: Float, r: Float) =
            drawCircle(White, w*r, Offset(w*x,h*y), style = Stroke(stroke))
        when (kind) {
            ExerciseKind.WEIGHT -> {
                // Solid plates with rounded corners and a single connecting bar.
                line(.20f,.50f,.80f,.50f)
                listOf(.20f,.68f).forEach { x ->
                    drawRoundRect(White, Offset(w*x,h*.25f), Size(w*.12f,h*.50f), CornerRadius(2.dp.toPx()))
                }
                listOf(.08f,.82f).forEach { x ->
                    drawRoundRect(White, Offset(w*x,h*.35f), Size(w*.10f,h*.30f), CornerRadius(1.5.dp.toPx()))
                }
            }
            ExerciseKind.BODYWEIGHT -> {
                drawCircle(White,w*.085f,Offset(w*.50f,h*.18f))
                line(.50f,.34f,.50f,.57f)
                line(.25f,.37f,.75f,.37f)
                line(.50f,.57f,.31f,.85f); line(.50f,.57f,.69f,.85f)
            }
            ExerciseKind.TIMED -> {
                // Minimal clock, no crown or decorative tick marks.
                ring(.50f,.50f,.34f)
                line(.50f,.50f,.50f,.27f)
                line(.50f,.50f,.68f,.61f)
                drawCircle(White,w*.035f,Offset(w*.50f,h*.50f))
            }
            ExerciseKind.CARDIO -> {
                // Rounded heart outline with a pulse inside.
                val heart = Path().apply {
                    moveTo(w*.50f,h*.83f)
                    cubicTo(w*.35f,h*.70f,w*.12f,h*.52f,w*.16f,h*.34f)
                    cubicTo(w*.20f,h*.12f,w*.42f,h*.14f,w*.50f,h*.30f)
                    cubicTo(w*.61f,h*.11f,w*.81f,h*.15f,w*.85f,h*.34f)
                    cubicTo(w*.89f,h*.52f,w*.65f,h*.73f,w*.50f,h*.83f)
                }
                drawPath(heart, White, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val pulse = Path().apply {
                    moveTo(w*.24f,h*.49f); lineTo(w*.39f,h*.49f)
                    lineTo(w*.45f,h*.39f); lineTo(w*.53f,h*.62f)
                    lineTo(w*.61f,h*.49f); lineTo(w*.76f,h*.49f)
                }
                drawPath(pulse, White, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            ExerciseKind.AMRAP -> {
                // Legacy exercises retain a recognizable circular timer icon.
                ring(.50f,.53f,.31f)
                line(.50f,.53f,.50f,.34f)
                line(.50f,.53f,.65f,.60f)
                line(.50f,.10f,.50f,.18f)
            }
        }
    }
}

@Composable
internal fun TrainingScreen(
    ndot: FontFamily,
    today: LocalDate,
    workouts: List<Workout>,
    exercises: List<Exercise>,
    logs: List<ExerciseLog>,
    onCreateWorkout: (Workout) -> Unit,
    onUpdateWorkout: (Workout) -> Unit,
    onDeleteWorkout: (String) -> Unit,
    onAddExercise: (Exercise, String?) -> Unit,
    onUpdateExercise: (Exercise) -> Unit,
    onImportExercises: (List<Exercise>, String?) -> Unit,
    onDeleteExercise: (String) -> Unit,
    onLogSet: (ExerciseLog) -> Unit,
    onDeleteLog: (String) -> Unit,
    onDeleteSessionLogs: (Set<String>) -> Unit,
    onEditCompletedLog: (ExerciseLog) -> Unit,
    onReorderWorkouts: (List<String>) -> Unit,
    onHapticTick: () -> Unit,
    startRequest: Pair<String, WorkoutLoggingMode>? = null,
    onStartRequestHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    // 0 = Workouts (Hauptfokus), 1 = Uebungen, 2 = Rekorde
    var subPage by remember { mutableIntStateOf(0) }
    val resultPrefs = remember { NPlannerStore.get(context) }
    var resultRevision by remember { mutableIntStateOf(0) }
    var selectedAmrapResult by remember { mutableStateOf<JSONObject?>(null) }
    var exerciseQuery by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf<ExerciseKind?>(null) }
    var exerciseDescending by remember { mutableStateOf(false) }
    var groupExercises by remember { mutableStateOf(true) }
    val amrapResults = remember(resultRevision, subPage) {
        resultPrefs.withPrefix("amrap_session:").values
            .mapNotNull { runCatching { JSONObject(it as String) }.getOrNull() }
            .sortedByDescending { it.optLong("endedAt") }
    }
    var showAllPast by remember { mutableStateOf(false) }
    val pastWorkouts = remember(resultRevision, logs, workouts) {
        val stored = resultPrefs.withPrefix("workout_session:").values
            .mapNotNull { raw -> runCatching { JSONObject(raw as String) }.getOrNull() }
        val legacy = logs.filter { it.sessionId.isBlank() && it.workoutId.isNotBlank() }
            .groupBy { it.workoutId to it.date }.mapNotNull { (key, sets) ->
                val w = workouts.find { it.id == key.first } ?: return@mapNotNull null
                if (w.kind == WorkoutKind.AMRAP) return@mapNotNull null
                workoutSessionSnapshot(w, exercises, sets, 0L, 0L, "legacy:${key.first}:${key.second}")
                    .put("legacyDate", key.second).put("legacy", true)
            }
        (stored + legacy).sortedByDescending { obj ->
            if (obj.optBoolean("legacy")) obj.optString("legacyDate") + " 00:00"
            else java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(java.util.Date(obj.optLong("endedAt")))
        }
    }
    LaunchedEffect(Unit) {
        if (resultPrefs.getBoolean("templates_merged_v90", false)) return@LaunchedEffect
        val known = exercises.toMutableList()
        val names = workouts.map { it.name.lowercase(Locale.GERMAN) }.toMutableSet()
        val toImport = mutableListOf<Exercise>()
        val created = mutableListOf<Workout>()
        val edit = resultPrefs.edit()
        resultPrefs.withPrefix("workout_template:").forEach { (key, raw) ->
            val obj = runCatching { JSONObject(raw as String) }.getOrNull() ?: return@forEach
            val catalog = parseNpefExercises(obj.optJSONObject("catalog")?.toString().orEmpty()).getOrDefault(emptyList())
            val sourceIds = obj.optJSONArray("sourceIds") ?: JSONArray()
            val resolved = catalog.mapIndexed { i, ex ->
                known.find { it.id == sourceIds.optString(i) } ?: known.find { it.name.equals(ex.name, true) && it.kind == ex.kind }
                    ?: ex.also { known += it; toImport += it }
            }.distinctBy { it.id }
            val name = obj.optString("name").trim()
            val kind = runCatching { WorkoutKind.valueOf(obj.optString("kind")) }.getOrDefault(WorkoutKind.CLASSIC)
            if (resolved.isNotEmpty() && name.isNotBlank() && names.add(name.lowercase(Locale.GERMAN))) {
                created += Workout(UUID.randomUUID().toString(), name, resolved.map { it.id }, obj.optString("note"), kind,
                    obj.optInt("duration"), resolved.associate { it.id to it.targetReps }, resolved.associate { it.id to it.targetWeightKg })
            }
            edit.putString("workout_template_archive:" + key.removePrefix("workout_template:"), raw as String).remove(key)
        }
        val usedIds = created.flatMap { it.exerciseIds }.toSet()
        toImport.filter { it.id in usedIds }.takeIf { it.isNotEmpty() }?.let { onImportExercises(it, null) }
        created.forEach(onCreateWorkout)
        edit.putBoolean("templates_merged_v90", true).apply()
    }
    val exerciseComparator = remember(NPlannerAppearance.language) { java.text.Collator.getInstance(npLocale()) }
    val visibleExercises = exercises.filter {
        (kindFilter == null || it.kind == kindFilter) && it.name.contains(exerciseQuery, ignoreCase = true)
    }.sortedWith(Comparator { a, b ->
        val group = if (groupExercises) a.kind.ordinal.compareTo(b.kind.ordinal) else 0
        if (group != 0) group else exerciseComparator.compare(a.name, b.name) * if (exerciseDescending) -1 else 1
    })

    val sessionPrefs = remember { NPlannerStore.get(context) }
    var activeWorkoutSessionId by remember { mutableStateOf(sessionPrefs.getString("active_workout", null)) }
    var sessionStartedAt by remember { mutableStateOf(sessionPrefs.getLong("started_at", 0L)) }
    var workoutMode by remember {
        mutableStateOf(if (sessionPrefs.getBoolean("workout_live_mode", true)) WorkoutLoggingMode.LIVE else WorkoutLoggingMode.LOG)
    }
    val restHaptic = LocalHapticFeedback.current
    val restView = LocalView.current
    val setFlow = remember(activeWorkoutSessionId, sessionStartedAt) {
        PhoneSetFlow(sessionPrefs, restoreRest = activeWorkoutSessionId != null, onRest = { NPlannerRestTimer.sync(context, it) })
    }
    var restDeadline by setFlow.restDeadlineState
    var frozenRest by setFlow.frozenRestState
    fun startSetRest(exerciseId: String, seconds: Int) {
        if (activeWorkoutSessionId == null || setFlow.restFor != exerciseId || seconds !in 5..600) return
        setFlow.acceptRest(exerciseId, seconds, workoutMonotonicNow())
    }
    fun changeRest(deadline: Long) {
        if (activeWorkoutSessionId == null) return
        val now = workoutMonotonicNow()
        val next = deadline.takeIf { it > now } ?: 0L
        setFlow.updateRest(now, restDeadline, next, frozenRest)
        restDeadline = next
    }
    LaunchedEffect(activeWorkoutSessionId, restDeadline) {
        val expected = restDeadline
        if (activeWorkoutSessionId != null && expected > 0L) {
            while (workoutMonotonicNow() < expected) {
                delay((expected - workoutMonotonicNow()).coerceAtLeast(1L))
            }
            if (restDeadline == expected) {
                // In the background the alarm would be cancelled by changeRest, so announce the end here.
                if (!NPlannerRestTimer.appVisible) NPlannerRestTimer.finished(context)
                changeRest(0L)
                triggerHaptic(context, restHaptic, HapticStyle.CONFIRM, restView)
            }
        }
    }
    var workoutPausedAt by remember { mutableLongStateOf(sessionPrefs.getLong("workout_paused_at", 0L)) }
    fun toggleWorkoutClock() {
        if (activeWorkoutSessionId == null || sessionStartedAt <= 0L) return
        val now = System.currentTimeMillis()
        if (workoutPausedAt == 0L) {
            workoutPausedAt = now
            setFlow.stopActive()
            frozenRest = (restDeadline - workoutMonotonicNow()).coerceAtLeast(0L)
            changeRest(0L)
        } else {
            workoutPausedAt = 0L
            if (setFlow.running != null) setFlow.startActive()
            val left = frozenRest
            frozenRest = 0L
            if (left > 0L) changeRest(workoutMonotonicNow() + left)
        }
        sessionPrefs.edit().putLong("workout_paused_at", workoutPausedAt).apply()
    }
    var classicRunId by remember {
        mutableStateOf(sessionPrefs.getString("classic_run_id", null) ?: UUID.randomUUID().toString().also {
            sessionPrefs.edit().putString("classic_run_id", it).apply()
        })
    }
    var selectedWorkoutResult by remember { mutableStateOf<JSONObject?>(null) }
    var pendingHistoryDelete by remember { mutableStateOf<Pair<Boolean, JSONObject>?>(null) }
    var showAddExistingExercise by remember { mutableStateOf(false) }
    var openWorkoutId by remember { mutableStateOf<String?>(null) }
    var amrapWorkoutId by remember { mutableStateOf<String?>(sessionPrefs.getString("amrap_workout", null)) }
    fun beginWorkout(id: String, mode: WorkoutLoggingMode = WorkoutLoggingMode.LIVE) {
        if (activeWorkoutSessionId == id) { openWorkoutId = id; return }
        if (activeWorkoutSessionId != null) {
            Toast.makeText(context, npString(R.string.np_bbfb23b841a2), Toast.LENGTH_SHORT).show()
            return
        }
        classicRunId = UUID.randomUUID().toString()
        sessionPrefs.edit().putString("classic_run_id", classicRunId).apply()
        val routine = workouts.firstOrNull { it.id == id }
        val cardioOnly = routine != null && isCardioOnly(routine, exercises)
        workoutMode = if (cardioOnly) WorkoutLoggingMode.LOG else mode
        activeWorkoutSessionId = id
        sessionStartedAt = System.currentTimeMillis()
        restDeadline = 0L
        NPlannerRestTimer.sync(context, 0L)
        workoutPausedAt = 0L
        frozenRest = 0L
        sessionPrefs.edit().putString("active_workout", id).putLong("started_at", sessionStartedAt)
            .putBoolean("workout_live_mode", workoutMode == WorkoutLoggingMode.LIVE)
            .putLong("workout_mono_start_v75", workoutMonotonicNow())
            .remove("workout_rest_since_v77").remove("workout_rest_deadline_v77")
            .remove("workout_rest_exercise_v77").remove("workout_rest_frozen_v77")
            .remove("workout_set_ms_v75").remove("workout_rest_ms_v75")
            .remove("workout_paused_at").remove("workout_paused_ms").apply()
        openWorkoutId = id
        if (workouts.firstOrNull { it.id == id }?.kind == WorkoutKind.AMRAP) {
            val prefix = "amrap:${id}:"
            if (sessionPrefs.getBoolean(prefix + "finished", false)) {
                val rounds = sessionPrefs.getInt(prefix + "rounds", 0)
                val completed = sessionPrefs.getInt(prefix + "index", 0)
                val archiveKey = "amrap_result:${System.currentTimeMillis()}:${id}"
                sessionPrefs.edit().putString(archiveKey, "${rounds}:${completed}").apply()
                sessionPrefs.edit().remove(prefix + "finished").remove(prefix + "running")
                    .remove(prefix + "index").remove(prefix + "rounds")
                    .remove(prefix + "remaining").remove(prefix + "endAt").apply()
            }
            amrapWorkoutId = id
            sessionPrefs.edit().putString("amrap_workout", id).apply()
        }
    }
    // A tap on Live or Log in the training widget starts that workout here, like the buttons on its card.
    LaunchedEffect(startRequest) {
        val (id, mode) = startRequest ?: return@LaunchedEffect
        onStartRequestHandled()
        if (workouts.any { it.id == id }) beginWorkout(id, mode)
    }
    fun finishWorkout() {
        val finishedWorkout = workouts.firstOrNull { it.id == activeWorkoutSessionId }
        if (finishedWorkout != null && finishedWorkout.kind != WorkoutKind.AMRAP && sessionStartedAt > 0L) {
            val persistedLogs = runCatching {
                val raw = resultPrefs.getString("exercise_logs_v1", "[]") ?: "[]"
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                    if (obj.optString("workoutId") != finishedWorkout.id || obj.optString("sessionId") != classicRunId) return@mapNotNull null
                    ExerciseLog(id = obj.getString("id"), exerciseId = obj.getString("exerciseId"), date = obj.getString("date"),
                        weightKg = obj.optDouble("weightKg", 0.0).toFloat(), reps = obj.optInt("reps"),
                        seconds = obj.optInt("seconds"), workoutId = finishedWorkout.id,
                        distanceKm = obj.optDouble("distanceKm", 0.0).toFloat(), sessionId = classicRunId)
                }
            }.getOrDefault(emptyList())
            val sets = (persistedLogs + logs.filter { it.workoutId == finishedWorkout.id && it.sessionId == classicRunId }).distinctBy { it.id }
            val endedAt = System.currentTimeMillis()
            val timing = setFlow.times(sessionStartedAt, restDeadline)
            val result = workoutSessionSnapshot(finishedWorkout, exercises, sets, sessionStartedAt, endedAt, classicRunId)
                .put("elapsedMs", timing.total).put("loggingMode", workoutMode.name)
            if (workoutMode == WorkoutLoggingMode.LIVE) {
                result.put("activeMs", timing.active).put("setRestMs", timing.rest)
                    .put("preparationMs", timing.preparation)
            }
            // For Time and EMOM keep their time even without sets; an empty classic workout is nothing to remember.
            if (sets.isNotEmpty() || finishedWorkout.kind != WorkoutKind.CLASSIC) {
                resultPrefs.edit().putString("workout_session:${classicRunId}", result.toString()).apply()
                resultRevision++
                selectedWorkoutResult = result
            }
        }
        amrapWorkoutId = null
        sessionPrefs.edit().remove("amrap_workout").apply()
        activeWorkoutSessionId = null
        sessionStartedAt = 0L
        restDeadline = 0L
        NPlannerRestTimer.sync(context, 0L)
        workoutPausedAt = 0L
        sessionPrefs.edit().remove("active_workout").remove("started_at").remove("classic_run_id").remove("workout_live_mode")
            .remove("workout_paused_at").remove("workout_paused_ms")
            .remove("workout_mono_start_v75").remove("workout_motivation_v75")
            .remove("workout_rest_since_v77").remove("workout_rest_deadline_v77")
            .remove("workout_rest_exercise_v77").remove("workout_rest_frozen_v77")
            .remove("workout_set_ms_v75").remove("workout_rest_ms_v75").commit()
        frozenRest = 0L
        openWorkoutId = null
    }
    var activeExercise by remember { mutableStateOf<Exercise?>(null) }
    var showNewWorkoutDialog by remember { mutableStateOf(false) }
    var requestedPersonalTemplate by remember { mutableStateOf<String?>(null) }
    var detailWorkoutId by remember { mutableStateOf<String?>(null) }
    var editingWorkout by remember { mutableStateOf<Workout?>(null) }
    var showNewExerciseDialog by remember { mutableStateOf(false) }
    var showAiImportDialog by remember { mutableStateOf(false) }
    var pendingExerciseExport by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && pendingExerciseExport.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(pendingExerciseExport) }
            }.onFailure { Toast.makeText(context, npString(R.string.np_a9695d3efead), Toast.LENGTH_SHORT).show() }
        }
    }
    fun shareExercise(ex: Exercise) {
        val payload = exportNpefJson(listOf(ex))
        runCatching {
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, payload)
            }, npString(R.string.np_3e30e6838966)))
        }
    }
    var targetWorkoutForNewEx by remember { mutableStateOf<String?>(null) }

    val todayStr = today.toString()

    fun shareAiPromptToExternalApp() {
        onHapticTick()
        val prompt = buildAiExercisePrompt()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("NPlanner KI-Vorlage", prompt))
        Toast.makeText(context, npString(R.string.np_1166fc3ed310), Toast.LENGTH_SHORT).show()

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NPlanner Übung erstellen (${NPEF_FORMAT_ID})")
            putExtra(Intent.EXTRA_TEXT, prompt)
        }
        val chooser = Intent.createChooser(sendIntent, npString(R.string.np_96fc72d1a322)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    Screen(
        ndot = ndot,
        eyebrow = npString(R.string.np_d30ed0e05d1b),
        title = npString(R.string.np_78db94f73df9),
        subtitle = (pastWorkouts.size + amrapResults.size).let { past ->
            val state = npString(if (activeWorkoutSessionId != null) R.string.np_3f85c2f7419d else R.string.np_57fce7be21d3)
            if (past == 1) npString(R.string.np_past_session_one, state) else npString(R.string.np_40641d40924f, state, past)
        }
    ) {
        // Subtile Unterseiten-Navigation: Workouts | Übungen | Rekorde
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChoiceChip(npString(R.string.np_ccb58b229959), subPage == 0, Modifier.weight(1f)) {
                if (subPage != 0) {
                    subPage = 0
                    onHapticTick()
                }
            }
            ChoiceChip(npString(R.string.np_bd0ffd87acdf), subPage == 1, Modifier.weight(1f)) {
                if (subPage != 1) {
                    subPage = 1
                    onHapticTick()
                }
            }
            ChoiceChip(npString(R.string.np_6a1cae58339e), subPage == 2, Modifier.weight(1f)) {
                if (subPage != 2) {
                    subPage = 2
                    onHapticTick()
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        // Running session first: one tap back into it.
        activeWorkoutSessionId?.let { id ->
            val running = workouts.firstOrNull { it.id == id }
            if (running != null) {
                val runningSets = logs.count { it.workoutId == id && it.sessionId == classicRunId }
                Surface(color = Panel, shape = NpRadius.Large,
                    modifier = Modifier.fillMaxWidth().clip(NpRadius.Large).clickable(onClick = npHapticClick { openWorkoutId = id })) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NpEyebrow(npString(R.string.np_3d6849f8dec5), Modifier.weight(1f))
                            NpIconGlyph(NpIcon.Forward, Muted, Modifier.size(16.dp))
                        }
                        DisplayTitle(running.name.uppercase(npLocale()), ndot, Modifier.padding(top = 8.dp), NpType.Headline)
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.Bottom) {
                            Column(Modifier.weight(1f)) {
                                RunningWorkoutTime(sessionStartedAt, setFlow)
                                Text(npString(R.string.np_2a8a291a83fb).uppercase(npLocale()), color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$runningSets", color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Title)
                                Text(npString(R.string.np_60d312b24709).uppercase(npLocale()), color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        when (subPage) {
            // ================= UNTERSEITE 0: WORKOUTS (HAUPTFOKUS) =================
            0 -> {
                // This week at a glance: trained days as dots, sessions and sets as numbers.
                val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
                val weekLogs = logs.filter { runCatching { LocalDate.parse(it.date) }.getOrNull()?.let { d -> !d.isBefore(weekStart) && !d.isAfter(today) } == true }
                val trainedDays = weekLogs.map { it.date }.toSet()
                val weekSessions = weekLogs.map { it.sessionId.ifBlank { it.workoutId + it.date } }.distinct().size
                Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                        NpEyebrow(npString(R.string.np_03f5495222d0), dotColor = White)
                        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                                (0..6).forEach { i ->
                                    val day = weekStart.plusDays(i.toLong())
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(Modifier.size(14.dp).clip(CircleShape)
                                            .background(when {
                                                day.toString() in trainedDays -> White
                                                day.isAfter(today) -> npNeutral(0xFF141414)
                                                else -> npNeutral(0xFF2B2B2B)
                                            })
                                            .then(if (day == today) Modifier.border(1.5.dp, Red, CircleShape) else Modifier))
                                        Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, npLocale()),
                                            color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 6.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.width(18.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("$weekSessions", color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Headline)
                                Text(npString(R.string.np_fa8cfe70e1e3).uppercase(npLocale()), color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp)
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${weekLogs.size}", color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Headline)
                                Text(npString(R.string.np_60d312b24709).uppercase(npLocale()), color = Muted, fontSize = NpType.Caption, letterSpacing = 1.sp)
                            }
                        }
                    }
                }

                // Workouts are kept plans: one tap on the round button starts live training.
                SectionLabel(npString(R.string.np_774ee3f1d3c3), topPadding = 24.dp, bottomPadding = 10.dp)
                // AMRAP workouts (e.g. Cindy) are plans too; they start with the timer only.
                val plans = workouts
                val lastDone = remember(pastWorkouts, amrapResults) {
                    (pastWorkouts + amrapResults).groupBy { it.optString("workoutId") }.mapValues { (_, runs) ->
                        runs.maxOf { r -> if (r.optBoolean("legacy")) runCatching {
                            LocalDate.parse(r.optString("legacyDate")).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        }.getOrDefault(0L) else r.optLong("endedAt") }
                    }
                }
                if (plans.isEmpty()) EmptyState(npString(R.string.np_f9649d0a675a))
                // Hold and drag moves a card; hold without moving opens the editor.
                val planIds = plans.map { it.id }
                var dragOrder by remember(planIds) { mutableStateOf(planIds) }
                var draggedId by remember { mutableStateOf<String?>(null) }
                var dragOffset by remember { mutableFloatStateOf(0f) }
                var dragMoved by remember { mutableStateOf(false) }
                var lastDragEnd by remember { mutableLongStateOf(0L) }
                val cardHeights = remember { mutableStateMapOf<String, Int>() }
                val cardGap = with(LocalDensity.current) { 10.dp.toPx() }
                val dragHaptic = LocalHapticFeedback.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dragOrder.mapNotNull { id -> plans.firstOrNull { it.id == id } }.forEach { workout -> key(workout.id) {
                        val count = workout.exerciseIds.count { id -> exercises.any { it.id == id } }
                        val running = workout.id == activeWorkoutSessionId
                        val last = lastDone[workout.id]?.takeIf { it > 0L }
                        val amrap = workout.kind == WorkoutKind.AMRAP
                        val subtitle = (if (amrap) "AMRAP · ${workout.durationSeconds / 60} min · " else "") +
                            "$count ${npString(R.string.np_bd0ffd87acdf)} · " + when {
                            running -> npString(R.string.np_541a5354f7dd)
                            last != null -> npString(R.string.np_430eac225b64,
                                java.text.SimpleDateFormat("d. MMM", npLocale()).format(java.util.Date(last)))
                            else -> npString(R.string.np_7abd52ad1ccd)
                        }
                        val dragging = draggedId == workout.id
                        WorkoutPlanCard(workout.name, subtitle, running,
                            canStart = count > 0 && (activeWorkoutSessionId == null || running),
                            onOpen = {
                                if (draggedId == null && System.currentTimeMillis() - lastDragEnd > 400L) openWorkoutId = workout.id
                            },
                            onStartLog = if (amrap) null else ({ beginWorkout(workout.id, WorkoutLoggingMode.LOG) }),
                            onStartLive = { beginWorkout(workout.id, WorkoutLoggingMode.LIVE) },
                            modifier = Modifier.onSizeChanged { cardHeights[workout.id] = it.height }
                                .zIndex(if (dragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (dragging) dragOffset else 0f
                                    scaleX = if (dragging) 1.02f else 1f
                                    scaleY = if (dragging) 1.02f else 1f
                                }
                                .pointerInput(workout, planIds) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedId = workout.id
                                            dragOffset = 0f
                                            dragMoved = false
                                            dragHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            if (kotlin.math.abs(dragOffset) > 12f) dragMoved = true
                                            val index = dragOrder.indexOf(workout.id)
                                            if (dragOffset > 0f && index in 0 until dragOrder.lastIndex) {
                                                val step = (cardHeights[dragOrder[index + 1]] ?: 0) + cardGap
                                                if (dragOffset > step / 2f) {
                                                    dragOrder = dragOrder.toMutableList().apply { add(index + 1, removeAt(index)) }
                                                    dragOffset -= step
                                                    dragHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                }
                                            } else if (dragOffset < 0f && index > 0) {
                                                val step = (cardHeights[dragOrder[index - 1]] ?: 0) + cardGap
                                                if (-dragOffset > step / 2f) {
                                                    dragOrder = dragOrder.toMutableList().apply { add(index - 1, removeAt(index)) }
                                                    dragOffset += step
                                                    dragHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            if (!dragMoved) editingWorkout = workout
                                            else if (dragOrder != planIds) onReorderWorkouts(dragOrder)
                                            draggedId = null
                                            dragOffset = 0f
                                            lastDragEnd = System.currentTimeMillis()
                                        },
                                        onDragCancel = {
                                            dragOrder = planIds
                                            draggedId = null
                                            dragOffset = 0f
                                            lastDragEnd = System.currentTimeMillis()
                                        }
                                    )
                                })
                    } }
                }
                Surface(color = Color.Transparent, shape = NpRadius.Medium,
                    modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(56.dp).clip(NpRadius.Medium)
                        .border(1.dp, Muted.copy(alpha = .35f), NpRadius.Medium)
                        .clickable(role = Role.Button, onClick = npHapticClick { requestedPersonalTemplate = null; showNewWorkoutDialog = true })) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        NpIconGlyph(NpIcon.Plus, White, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(npString(R.string.np_30b98d09a272), color = White, fontSize = NpType.Body, fontWeight = FontWeight.Medium)
                    }
                }
                if (plans.isNotEmpty()) Text(npString(R.string.np_c34a4b21258a), color = Muted, fontSize = NpType.Caption,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp), textAlign = TextAlign.Center)
            }

            // ================= UNTERSEITE 1: ALLE ÜBUNGEN =================
            1 -> {
                // Search pill plus one chip row for type, order and grouping: no separate filter dialog.
                Surface(color = Panel, shape = RoundedCornerShape(percent = 50), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                        if (exerciseQuery.isEmpty()) Text(npString(R.string.np_d8650daa10f4), color = Muted, fontSize = NpType.Body)
                        androidx.compose.foundation.text.BasicTextField(exerciseQuery, { exerciseQuery = it }, singleLine = true,
                            textStyle = TextStyle(color = White, fontSize = NpType.Body),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(White), modifier = Modifier.fillMaxWidth())
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    NpFilterChip(npString(R.string.np_4c7a986ffe2b), kindFilter == null) { kindFilter = null }
                    ExerciseKind.values().forEach { kind ->
                        NpFilterChip(exerciseKindLabel(kind), kindFilter == kind) { kindFilter = if (kindFilter == kind) null else kind }
                    }
                    Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(20.dp).background(Muted.copy(alpha = .35f)))
                    NpFilterChip(npString(R.string.np_3d0a383079cf), exerciseDescending) { exerciseDescending = !exerciseDescending }
                    NpFilterChip(npString(R.string.np_c0be5ce00db0), groupExercises) { groupExercises = !groupExercises }
                }
                Text(npString(R.string.np_eb7dcde7e3ba, visibleExercises.size),
                    color = Muted, fontFamily = FontFamily.Default, fontSize = NpType.Caption,
                    modifier = Modifier.padding(top = 10.dp, bottom = 10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clickable {
                                onHapticTick()
                                targetWorkoutForNewEx = null
                                showNewExerciseDialog = true
                            },
                        color = White,
                        shape = NpRadius.Small
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                npString(R.string.np_9efdcfb98021),
                                color = Bg,
                                fontFamily = FontFamily.Default,
                                fontSize = NpType.Caption,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.1.sp
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(44.dp)
                            .clickable {
                                onHapticTick()
                                targetWorkoutForNewEx = null
                                showAiImportDialog = true
                            },
                        color = Panel,
                        shape = NpRadius.Small
                    ) {
                        Row(
                            Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(Modifier.size(6.dp).background(Red, CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                npString(R.string.np_8d255d3f1bd7),
                                color = White,
                                fontFamily = FontFamily.Default,
                                fontSize = NpType.Caption,
                                letterSpacing = 1.sp,
                                maxLines = 1
                            )
                        }
                    }

                }

                SectionLabel(npString(R.string.np_af9f8f9cf25b), topPadding = 14.dp, bottomPadding = 10.dp)

                if (visibleExercises.isEmpty()) {
                    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                        EmptyState(npString(R.string.np_17cbec673e17), Modifier.padding(18.dp))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        visibleExercises.forEachIndexed { index, ex ->
                            if (groupExercises && (index == 0 || visibleExercises[index - 1].kind != ex.kind)) {
                                SectionLabel(exerciseKindLabel(ex.kind).uppercase(npLocale()), topPadding = 10.dp, bottomPadding = 6.dp)
                            }
                            val exLogs = logs.filter { it.exerciseId == ex.id }
                            val lastLog = exLogs.lastOrNull()
                            Surface(
                                color = Panel,
                                shape = NpRadius.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onHapticTick()
                                        detailWorkoutId = null
                                        activeExercise = ex
                                    }
                            ) {
                                Row(
                                    Modifier.heightIn(min = 76.dp).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(NpRadius.Small)
                                            .background(Panel2),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ExerciseKindIcon(ex.kind)
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(ex.name, color = White, fontSize = NpType.Title, fontWeight = FontWeight.Medium,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(3.dp))
                                        Text(exerciseSummary(ex), color = Muted, fontSize = NpType.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (lastLog != null) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                npString(R.string.np_c60937ec6f6d , logSummary(ex, lastLog)),
                                                color = npNeutral(0xFFB4B4B4),
                                                fontFamily = FontFamily.Default,
                                                fontSize = NpType.Caption
                                            )
                                        }
                                    }
                                    NpIconGlyph(NpIcon.Forward, Muted, Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // ================= UNTERSEITE 2: REKORDE im Fokus, Verlauf darunter =================
            else -> {
                val records = remember(exercises, logs) {
                    exercises.filter { it.kind != ExerciseKind.AMRAP }.mapNotNull { ex ->
                        val exLogs = logs.filter { it.exerciseId == ex.id }
                        bestRecordText(ex, exLogs)?.let { pr -> RecordEntry(ex, pr.first, pr.second, recordTrend(ex, exLogs)) }
                    }.sortedByDescending { it.date }
                }
                Surface(color = Panel, shape = NpRadius.Large, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            NpEyebrow(npString(R.string.np_eb3f070bc197))
                            DisplayTitle("${records.size}", ndot, Modifier.padding(top = 6.dp), NpType.Display)
                        }
                    }
                }
                if (records.isEmpty()) EmptyState(npString(R.string.np_17e45c81cc42), Modifier.padding(top = 10.dp))
                // Newest records first; tiles show the value big with its unit apart, date and gain below. No graphic (Luke).
                records.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { entry ->
                            RecordTile(entry, Modifier.weight(1f)) {
                                detailWorkoutId = null
                                activeExercise = entry.exercise
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                val amrapBests = amrapResults.groupBy { it.optString("signature") }
                    .values.mapNotNull { group -> group.maxByOrNull { it.optInt("score") } }
                if (amrapBests.isNotEmpty()) {
                    SectionLabel(npString(R.string.np_3c22ccd4029f), topPadding = 24.dp, bottomPadding = 5.dp)
                    amrapBests.forEach { result -> AmrapResultCard(result, ndot) { selectedAmrapResult = result } }
                }

                SectionLabel(npString(R.string.np_8cac2fd9ab83), topPadding = 28.dp, bottomPadding = 0.dp)
                if (pastWorkouts.isEmpty()) EmptyState(npString(R.string.np_761fc34088c6), Modifier.padding(top = 10.dp))
                pastWorkouts.take(if (showAllPast) pastWorkouts.size else 4).forEach { result ->
                    TrainingListCard(result.optString("name"),
                        if (result.optBoolean("legacy")) result.optString("legacyDate") + npString(R.string.np_82d36c5ed290)
                        else java.text.SimpleDateFormat("EEE, d. MMM · HH:mm", npLocale()).format(java.util.Date(result.optLong("endedAt"))),
                        "${result.optInt("setCount")}", npString(R.string.np_60d312b24709), Modifier.padding(top = 10.dp)) {
                        selectedWorkoutResult = result
                    }
                }
                if (pastWorkouts.size > 4) {
                    Text(if (showAllPast) npString(R.string.np_34a01cec7c0e) else npString(R.string.np_1176c327052b, pastWorkouts.size),
                        color = Muted, fontSize = NpType.Caption, letterSpacing = .6.sp,
                        modifier = Modifier.fillMaxWidth().clip(NpRadius.Small)
                            .clickable(role = Role.Button, onClick = npHapticClick { showAllPast = !showAllPast })
                            .padding(vertical = 12.dp), textAlign = TextAlign.Center)
                }

            }
        }
    }

    // Subtiles Overlay-Dialog-Fenster fuer das geoeffnete Workout (hier erscheinen die Uebungen)
    pendingHistoryDelete?.let { (isAmrap, result) ->
        AlertDialog(
            onDismissRequest = { pendingHistoryDelete = null }, containerColor = Panel, shape = NpRadius.Large,
            properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            title = { NpDialogTitle(npString(R.string.np_b46ebac66820)) },
            text = { Text(if (isAmrap)
                npString(R.string.np_d76c31237576)
                else if (result.optBoolean("legacy"))
                npString(R.string.np_0b0aa86dc285)
                else npString(R.string.np_855368a99503), color = Muted) },
            confirmButton = { NpDialogButton(onClick = {
                val runId = result.optString("runId")
                if (isAmrap) {
                    resultPrefs.edit().remove("amrap_session:${runId}").apply()
                    selectedAmrapResult = null
                } else {
                    val storedIds = result.optJSONArray("logIds")
                    val ids = if (storedIds != null) (0 until storedIds.length()).map { storedIds.optString(it) }.toSet()
                    else logs.filter { log ->
                        if (result.optBoolean("legacy")) log.sessionId.isBlank() &&
                            log.workoutId == result.optString("workoutId") && log.date == result.optString("legacyDate")
                        else log.sessionId == runId && log.workoutId == result.optString("workoutId")
                    }.map { it.id }.toSet()
                    onDeleteSessionLogs(ids)
                    resultPrefs.edit().remove("workout_session:${runId}").apply()
                    selectedWorkoutResult = null
                }
                resultRevision++
                pendingHistoryDelete = null
            }, kind = NpButtonKind.Destructive, label = npString(R.string.np_9df6718de96c)) },
            dismissButton = { NpDialogButton(onClick = { pendingHistoryDelete = null }, kind = NpButtonKind.Quiet, label = npString(R.string.np_07af7cb30fca)) }
        )
    }

    selectedWorkoutResult?.let { result ->
        val runId = result.optString("runId")
        val resultKey = "workout_session:$runId"
        fun persistResult(updated: JSONObject) {
            resultPrefs.edit().putString(resultKey, updated.toString()).apply()
            selectedWorkoutResult = updated
            resultRevision++
        }
        WorkoutSessionSummary(result, ndot, exercises, logs,
            onEdit = { corrected ->
                val updated = JSONObject(result.toString())
                val items = updated.optJSONArray("items") ?: JSONArray()
                for (i in 0 until items.length()) {
                    val sets = items.optJSONObject(i)?.optJSONArray("sets") ?: continue
                    for (j in 0 until sets.length()) {
                        val set = sets.optJSONObject(j) ?: continue
                        if (set.optString("logId") == corrected.id) {
                            set.put("weightKg", corrected.weightKg.toDouble()).put("reps", corrected.reps)
                                .put("seconds", corrected.seconds).put("distanceKm", corrected.distanceKm.toDouble())
                        }
                    }
                }
                onEditCompletedLog(corrected)
                persistResult(updated)
            },
            onSaveTemplate = null,
            onEditTemplate = null,
            onDelete = { pendingHistoryDelete = false to result },
            onRepeat = repeat@{
                workouts.firstOrNull { it.id == result.optString("workoutId") }?.let { kept ->
                    selectedWorkoutResult = null
                    openWorkoutId = kept.id
                    return@repeat
                }
                val items = result.optJSONArray("items") ?: JSONArray()
                val ids = mutableListOf<String>()
                val reps = mutableMapOf<String, Int>()
                val weights = mutableMapOf<String, Float>()
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val id = item.optString("exerciseId")
                    if (exercises.none { it.id == id } || id in ids) continue
                    ids += id
                    val last = item.optJSONArray("sets")?.let { it.optJSONObject(it.length() - 1) }
                    if (last != null && last.optInt("reps") > 0) reps[id] = last.optInt("reps")
                    if (last != null && last.optDouble("weightKg", 0.0) > 0.0) weights[id] = last.optDouble("weightKg").toFloat()
                }
                if (ids.isEmpty()) {
                    Toast.makeText(context, npString(R.string.np_96e38a67352f), Toast.LENGTH_SHORT).show()
                } else {
                    val kind = runCatching { WorkoutKind.valueOf(result.optString("kind")) }.getOrDefault(WorkoutKind.CLASSIC)
                        .takeIf { it != WorkoutKind.AMRAP } ?: WorkoutKind.CLASSIC
                    val created = Workout(UUID.randomUUID().toString(), result.optString("name"), ids, result.optString("note"),
                        kind, result.optInt("durationSeconds"), reps, weights)
                    onCreateWorkout(created)
                    selectedWorkoutResult = null
                    openWorkoutId = created.id
                }
            },
            onClose = { selectedWorkoutResult = null })
    }

    selectedAmrapResult?.let { result ->
        AmrapSummaryDialog(result, ndot,
            onDelete = { pendingHistoryDelete = true to result },
            onClose = { selectedAmrapResult = null })
    }

    openWorkoutId?.let { wId ->
        val workout = workouts.find { it.id == wId }
        if (workout == null) {
            openWorkoutId = null
        } else {
            if (workout.kind == WorkoutKind.AMRAP && activeWorkoutSessionId == workout.id) {
                AmrapLiveDialog(
                    ndot = ndot,
                    workout = workout,
                    exercises = workout.exerciseIds.mapNotNull { id -> exercises.find { it.id == id }?.let { ex ->
                        ex.copy(targetWeightKg = workout.targetWeights[id] ?: ex.targetWeightKg)
                    } },
                    prefs = sessionPrefs,
                    onDismiss = { openWorkoutId = null },
                    onFinish = { resultRevision++; finishWorkout() },
                    onHapticTick = onHapticTick
                )
            } else WorkoutSheetDialog(
                ndot = ndot,
                todayStr = todayStr,
                workout = workout,
                exercises = workout.exerciseIds.mapNotNull { id -> exercises.find { it.id == id } },
                logs = logs,
                onDismiss = { openWorkoutId = null },
                isActive = activeWorkoutSessionId == workout.id,
                startedAt = sessionStartedAt,
                pausedAt = workoutPausedAt,
                onTogglePause = ::toggleWorkoutClock,
                restDeadline = restDeadline,
                setFlow = setFlow,
                onRestDeadline = ::changeRest,
                onStartSetRest = ::startSetRest,
                frozenRest = frozenRest,
                onPlan = { ex, kg, reps ->
                    onUpdateWorkout(workout.copy(
                        targetWeights = if (ex.kind == ExerciseKind.WEIGHT) workout.targetWeights + (ex.id to kg) else workout.targetWeights,
                        amrapTargets = workout.amrapTargets + (ex.id to reps)
                    ))
                },
                sessionId = classicRunId,
                loggingMode = workoutMode,
                onStartWorkout = { mode -> beginWorkout(workout.id, mode) },
                onFinishWorkout = { finishWorkout() },
                onAddExistingExercise = { showAddExistingExercise = true },
                onSelectExercise = { ex ->
                    onHapticTick()
                    detailWorkoutId = workout.id
                    activeExercise = ex
                },
                onReorderExercises = { orderedIds ->
                    if (orderedIds.size == workout.exerciseIds.size && orderedIds.toSet() == workout.exerciseIds.toSet()) {
                        onUpdateWorkout(workout.copy(exerciseIds = orderedIds))
                    }
                },
                onQuickLog = { log -> onLogSet(log.copy(workoutId = workout.id)) },
                onRenameWorkout = { name ->
                    val clean = name.trim()
                    if (clean.isNotBlank()) onUpdateWorkout(workout.copy(name = clean))
                },
                onRemoveExercise = { exerciseId ->
                    if (exerciseId in workout.exerciseIds) {
                        onUpdateWorkout(workout.copy(
                            exerciseIds = workout.exerciseIds - exerciseId,
                            amrapTargets = workout.amrapTargets - exerciseId,
                            targetWeights = workout.targetWeights - exerciseId
                        ))
                    }
                },
                onDeleteWorkout = {
                    if (activeWorkoutSessionId == workout.id) finishWorkout()
                    onDeleteWorkout(workout.id)
                    openWorkoutId = null
                },
                onEditWorkout = { editingWorkout = workout }
            )
        }
    }

    if (showAddExistingExercise) {
        val current = openWorkoutId?.let { id -> workouts.firstOrNull { it.id == id } }
        if (current == null) {
            showAddExistingExercise = false
        } else {
            AlertDialog(
                onDismissRequest = { showAddExistingExercise = false },
                title = { NpDialogTitle(npString(R.string.np_2634047d0dc9), eyebrow = npString(R.string.np_471971647c2b)) },
                text = {
                    Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                        exercises.filterNot { it.id in current.exerciseIds }.forEach { ex ->
                            Text(
                                ex.name,
                                color = White,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onUpdateWorkout(current.copy(exerciseIds = current.exerciseIds + ex.id))
                                    showAddExistingExercise = false
                                }.padding(vertical = 12.dp)
                            )
                        }
                    }
                },
                confirmButton = { NpDialogButton(onClick = { showAddExistingExercise = false }, kind = NpButtonKind.Quiet, label = npString(R.string.np_44424b18700e)) },
                containerColor = Panel, shape = NpRadius.Large,
            properties = DialogProperties(usePlatformDefaultWidth = false), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
        }
    }

    if (showNewWorkoutDialog) {
        WorkoutBuilder(isNew = true, initial = null, existingWorkouts = workouts, allExercises = exercises,
            onDismiss = { showNewWorkoutDialog = false },
            onDelete = null,
            onSave = { finalName, note, selectedIds, kind, durationSeconds, targets, weights ->
                val created = Workout(UUID.randomUUID().toString(), finalName, selectedIds, note, kind, durationSeconds, targets, weights)
                onCreateWorkout(created)
                showNewWorkoutDialog = false
                openWorkoutId = created.id
            })
    }

    editingWorkout?.let { wToEdit ->
        WorkoutBuilder(isNew = false, initial = wToEdit, existingWorkouts = workouts, allExercises = exercises,
            onDismiss = { editingWorkout = null },
            onDelete = {
                if (activeWorkoutSessionId == wToEdit.id) finishWorkout()
                onDeleteWorkout(wToEdit.id)
                if (openWorkoutId == wToEdit.id) openWorkoutId = null
                editingWorkout = null
            },
            onSave = { finalName, note, selectedIds, kind, durationSeconds, targets, weights ->
                onUpdateWorkout(wToEdit.copy(name = finalName, note = note, exerciseIds = selectedIds, kind = kind,
                    durationSeconds = durationSeconds, amrapTargets = targets, targetWeights = weights))
                editingWorkout = null
            })
    }

    activeExercise?.let { currentEx ->
        val freshEx = exercises.find { it.id == currentEx.id }
        if (freshEx == null) {
            activeExercise = null
        } else {
            val activeWorkoutObj = detailWorkoutId?.let { wid -> workouts.find { it.id == wid } }
            ExerciseDetailDialog(
                ndot = ndot,
                today = today,
                exercise = freshEx.copy(
                    targetWeightKg = logs.lastOrNull { it.exerciseId == freshEx.id }?.weightKg ?: freshEx.targetWeightKg,
                    targetReps = logs.lastOrNull { it.exerciseId == freshEx.id && it.reps > 0 }?.reps ?: freshEx.targetReps
                ),
                editableExercise = freshEx,
                logs = logs.filter { it.exerciseId == freshEx.id },
                onDismiss = { activeExercise = null },
                canLog = detailWorkoutId != null && detailWorkoutId == activeWorkoutSessionId &&
                    workouts.any { it.id == detailWorkoutId && it.kind != WorkoutKind.AMRAP },
                onLogSet = { log ->
                    val id = detailWorkoutId
                    if (id != null && id == activeWorkoutSessionId && workouts.any { it.id == id && it.kind != WorkoutKind.AMRAP }) {
                        onLogSet(log.copy(workoutId = id))
                    }
                },
                onRemoveFromWorkout = activeWorkoutObj?.let { w ->
                    {
                        onUpdateWorkout(w.copy(exerciseIds = w.exerciseIds.filterNot { it == freshEx.id }))
                        activeExercise = null
                    }
                },
                onSaveExercise = { updated -> onUpdateExercise(updated); activeExercise = updated },
                onShareExercise = { shareExercise(freshEx) },
                onExportExercise = {
                    pendingExerciseExport = exportNpefJson(listOf(freshEx))
                    exportLauncher.launch("${freshEx.name.replace(Regex("[^A-Za-z0-9_-]"), "_")}.npex.json")
                },
                onDeleteExercise = {
                    onDeleteExercise(freshEx.id)
                    activeExercise = null
                },
                onHapticTick = onHapticTick
            )
        }
    }

    if (showNewExerciseDialog) {
        val targetName = targetWorkoutForNewEx?.let { wid -> workouts.find { it.id == wid }?.name }
        NewExerciseDialog(
            ndot = ndot,
            targetWorkoutName = targetName,
            onDismiss = { showNewExerciseDialog = false },
            // Replaces the editor (no dialog chain): back from the import closes to the list.
            onAiCreate = { showNewExerciseDialog = false; showAiImportDialog = true },
            onCreate = { created ->
                onAddExercise(created, targetWorkoutForNewEx)
                showNewExerciseDialog = false
            }
        )
    }

    if (showAiImportDialog) {
        val targetName = targetWorkoutForNewEx?.let { wid -> workouts.find { it.id == wid }?.name }
        AiExerciseImportDialog(
            ndot = ndot,
            targetWorkoutName = targetName,
            existingExercises = exercises,
            onDismiss = { showAiImportDialog = false },
            onSharePrompt = { shareAiPromptToExternalApp() },
            onImport = { imported ->
                onImportExercises(imported, targetWorkoutForNewEx)
                showAiImportDialog = false
            }
        )
    }
}

internal fun amrapScoreText(r: JSONObject): String =
    npString(R.string.np_10f171af156d , r.optInt("rounds"), r.optInt("extraExercises"))

@Composable
internal fun AmrapResultCard(result: JSONObject, ndot: FontFamily, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(onClick = npHapticClick(onClick)),
        color = Panel, shape = NpRadius.Medium) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(result.optString("name"), color = White, fontSize = NpType.Title, fontWeight = FontWeight.Medium)
            Text(amrapScoreText(result), color = White, fontSize = NpType.Body)
            Text(java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", npLocale()).format(java.util.Date(result.optLong("endedAt"))) +
                if (result.optBoolean("completed")) npString(R.string.np_2453a761b048) else npString(R.string.np_3448fa26997a), color = Muted, fontSize = NpType.Caption)
        }
    }
}

@Composable
internal fun AmrapSummaryDialog(result: JSONObject, ndot: FontFamily, onDelete: (() -> Unit)? = null, onClose: () -> Unit) {
    val items = result.optJSONArray("items") ?: JSONArray()
    val totalReps = (0 until items.length()).sumOf { items.optJSONObject(it)?.optInt("totalReps") ?: 0 }
    val completed = result.optBoolean("completed")
    val elapsedSeconds = result.optLong("elapsedMs") / 1000
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Panel,
            shape = NpRadius.Large) {
            Column(Modifier.padding(18.dp).heightIn(max = 610.dp).imePadding().verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    NpEyebrow(npString(R.string.np_34a7f3d134eb), Modifier.weight(1f))
                    if (onDelete != null) IconButton(onClick = onDelete,
                        modifier = Modifier.semantics { contentDescription = npString(R.string.np_c80854a748cc) }) {
                        WorkoutActionIcon(WorkoutAction.DELETE, Red)
                    }
                }
                DisplayTitle(result.optString("name").uppercase(npLocale()), ndot, fontSize = NpType.Headline)
                Text(if (completed) npString(R.string.np_28439032958e) else npString(R.string.np_60fe1ae1f6a6),
                    color = if (completed) Red else Muted, fontSize = NpType.Caption,
                    fontFamily = FontFamily.Default)
                Spacer(Modifier.height(18.dp))
                Surface(color = Panel2, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        DisplayTitle("${result.optInt("rounds")}", ndot, fontSize = NpType.Display)
                        Text(npString(R.string.np_69830ab7e0a9), color = Muted, fontSize = NpType.Caption,
                            fontFamily = FontFamily.Default)
                        if (result.optInt("extraExercises") > 0) {
                            Text(npString(R.string.np_aa7a64a2aec3 , result.optInt("extraExercises")), color = White,
                                fontSize = NpType.Body, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(Modifier.weight(1f), color = Panel2, shape = NpRadius.Medium) {
                        Column(Modifier.padding(13.dp)) {
                            DisplayTitle("${totalReps}", ndot, fontSize = NpType.Headline)
                            Text(npString(R.string.np_acece0d2784d), color = Muted, fontSize = NpType.Caption)
                        }
                    }
                    Surface(Modifier.weight(1f), color = Panel2, shape = NpRadius.Medium) {
                        Column(Modifier.padding(13.dp)) {
                            DisplayTitle("%02d:%02d".format(npLocale(), elapsedSeconds / 60, elapsedSeconds % 60), ndot, fontSize = NpType.Headline)
                            Text(npString(R.string.np_2b0153ecca3c), color = Muted, fontSize = NpType.Caption)
                        }
                    }
                }
                SectionLabel(npString(R.string.np_a001ef56f69c), topPadding = 18.dp, bottomPadding = 9.dp)
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = Muted, fontSize = NpType.Caption)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.optString("name"), color = White, fontSize = NpType.Body)
                            Text(npString(R.string.np_bd5f97b68e6d , item.optInt("target")), color = Muted, fontSize = NpType.Caption)
                        }
                        Text("${item.optInt("totalReps")}", color = White, fontSize = NpType.Title,
                            fontFamily = FontFamily.Default)
                    }
                    if (i < items.length() - 1) HorizontalDivider(color = npNeutral(0xFF303030))
                }
                Spacer(Modifier.height(14.dp))
                Button(onClick = npHapticClick(onClose), modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg),
                    shape = NpRadius.Small) { Text(npString(R.string.np_5b769ca72f3c)) }
            }
        }
    }
}

@Composable
internal fun StableWorkoutTimer(milliseconds: Long, ndot: FontFamily) {
    val value = milliseconds.coerceAtLeast(0L)
    val timer = "%02d:%02d.%03d".format(Locale.ROOT, value / 60000, value / 1000 % 60, value % 1000)
    val family = if (LocalDotHeadings.current) ndot else LocalClassicHeadings.current
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val cell = minOf(29.dp, maxWidth / timer.length)
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            timer.forEach { glyph ->
                Box(Modifier.width(cell).height(52.dp), contentAlignment = Alignment.Center) {
                    Text(glyph.toString(), color = White, fontFamily = family, fontSize = NpType.Display,
                        textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                        style = TextStyle(fontFeatureSettings = "tnum", platformStyle = PlatformTextStyle(includeFontPadding = false)))
                }
            }
        }
    }
}

internal enum class WorkoutAction { EDIT, DELETE }
@Composable
internal fun WorkoutActionIcon(action: WorkoutAction, tint: Color = White) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width; val h = size.height; val stroke = 1.7.dp.toPx()
        fun line(x: Float, y: Float, xx: Float, yy: Float) =
            drawLine(tint, Offset(w*x,h*y), Offset(w*xx,h*yy), stroke, StrokeCap.Round)
        if (action == WorkoutAction.DELETE) {
            line(.20f,.28f,.80f,.28f); line(.38f,.14f,.62f,.14f)
            line(.38f,.14f,.38f,.26f); line(.62f,.14f,.62f,.26f)
            val bin = Path().apply { moveTo(w*.27f,h*.34f); lineTo(w*.32f,h*.86f)
                lineTo(w*.68f,h*.86f); lineTo(w*.73f,h*.34f) }
            drawPath(bin,tint,style=Stroke(stroke,cap=StrokeCap.Round,join=StrokeJoin.Round))
            line(.44f,.43f,.44f,.72f); line(.56f,.43f,.56f,.72f)
        } else {
            val pencil = Path().apply { moveTo(w*.20f,h*.79f); lineTo(w*.26f,h*.59f)
                lineTo(w*.70f,h*.15f); lineTo(w*.85f,h*.30f); lineTo(w*.41f,h*.74f); close() }
            drawPath(pencil,tint,style=Stroke(stroke,cap=StrokeCap.Round,join=StrokeJoin.Round))
            line(.63f,.22f,.78f,.37f)
        }
    }
}

@Composable
internal fun AmrapLiveDialog(
    ndot: FontFamily,
    workout: Workout,
    exercises: List<Exercise>,
    prefs: android.content.SharedPreferences,
    onDismiss: () -> Unit,
    onFinish: () -> Unit,
    onHapticTick: () -> Unit
) {
    val context = LocalContext.current
    val resultPrefs = remember { NPlannerStore.get(context) }
    val prefix = "amrap:${workout.id}:"
    val durationMs = workout.durationSeconds.coerceAtLeast(1) * 1000L
    var index by remember(workout.id) { mutableIntStateOf(prefs.getInt(prefix + "index", 0)) }
    var rounds by remember(workout.id) { mutableIntStateOf(prefs.getInt(prefix + "rounds", 0)) }
    var finished by remember(workout.id) { mutableStateOf(prefs.getBoolean(prefix + "finished", false)) }
    var running by remember(workout.id) { mutableStateOf(prefs.getBoolean(prefix + "running", false)) }
    var remaining by remember(workout.id) { mutableLongStateOf(prefs.getLong(prefix + "remaining", durationMs).coerceIn(0L, durationMs)) }
    var endAt by remember(workout.id) { mutableLongStateOf(prefs.getLong(prefix + "endAt", 0L)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val runId = remember(workout.id) {
        if (prefs.getBoolean(prefix + "finished", false)) prefs.getString(prefix + "runId", null) ?: UUID.randomUUID().toString()
        else if (prefs.getBoolean(prefix + "running", false) || prefs.getLong(prefix + "remaining", durationMs) < durationMs)
            prefs.getString(prefix + "runId", null) ?: UUID.randomUUID().toString()
        else UUID.randomUUID().toString()
    }
    var result by remember { mutableStateOf<JSONObject?>(resultPrefs.getString("amrap_session:${runId}", null)?.let { runCatching { JSONObject(it) }.getOrNull() }) }
    val left = if (running) (endAt - now).coerceAtLeast(0L) else remaining
    fun save() {
        prefs.edit().putString(prefix + "runId", runId).putInt(prefix + "index", index).putInt(prefix + "rounds", rounds)
            .putBoolean(prefix + "finished", finished).putBoolean(prefix + "running", running)
            .putLong(prefix + "remaining", remaining).putLong(prefix + "endAt", endAt).apply()
    }
    fun finish(completed: Boolean) {
        if (result != null) return
        val rest = if (running) (endAt - System.currentTimeMillis()).coerceIn(0L, durationMs) else remaining
        remaining = if (completed) 0L else rest
        running = false
        finished = true
        val items = JSONArray()
        exercises.forEachIndexed { i, ex ->
            val target = workout.amrapTargets[ex.id] ?: ex.targetReps.coerceAtLeast(1)
            val sets = rounds + if (i < index) 1 else 0
            items.put(JSONObject().put("id", ex.id).put("name", ex.name).put("target", target)
                .put("sets", sets).put("totalReps", sets * target).put("weightKg", ex.targetWeightKg.toDouble()))
        }
        val signature = workout.durationSeconds.toString() + ":" + exercises.joinToString("|") {
            it.id + ":" + it.kind.name + ":" + it.targetWeightKg + ":" + (workout.amrapTargets[it.id] ?: it.targetReps.coerceAtLeast(1))
        }
        val obj = JSONObject().put("name", workout.name).put("workoutId", workout.id).put("runId", runId)
            .put("endedAt", if (completed) endAt else System.currentTimeMillis()).put("durationSeconds", workout.durationSeconds)
            .put("elapsedMs", durationMs - remaining).put("rounds", rounds).put("extraExercises", index)
            .put("score", rounds * exercises.size + index).put("completed", completed)
            .put("signature", signature).put("items", items)
        resultPrefs.edit().putString("amrap_session:${runId}", obj.toString()).apply()
        result = obj
        save()
    }
    LaunchedEffect(workout.id, running, endAt) {
        while (running) {
            now = System.currentTimeMillis()
            if (now >= endAt) { finish(true); break }
            delay(25)
        }
    }
    fun togglePause() {
        if (finished) return
        now = System.currentTimeMillis()
        if (running) {
            if (now >= endAt) { finish(true); return }
            remaining = (endAt - now).coerceAtLeast(0L)
            running = false
        } else {
            endAt = now + remaining
            running = true
        }
        save()
    }
    if (result != null) {
        AmrapSummaryDialog(result!!, ndot) { onFinish() }
        return
    }
    fun completeExercise() {
        if (System.currentTimeMillis() >= endAt) { finish(true); return }
        if (index >= exercises.lastIndex) { rounds++; index = 0 } else index++
        save(); onHapticTick()
    }
    val started = running || remaining < durationMs
    // Full screen like the live workout: header row, big timer, current exercise, frosted action bar.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        NpDialogSystemBars()
        Surface(Modifier.fillMaxSize(), color = Bg) {
            val backdrop = rememberGraphicsLayer()
            val blurFooter = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && LocalView.current.isHardwareAccelerated
            var backdropPosition by remember { mutableStateOf(Offset.Zero) }
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Column(Modifier.fillMaxSize().then(if (blurFooter) Modifier
                    .onGloballyPositioned { backdropPosition = it.positionInRoot() }
                    .drawWithContent {
                        backdrop.record { this@drawWithContent.drawContent() }
                        drawLayer(backdrop)
                    } else Modifier).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        NpEyebrow(npString(R.string.np_90d2782a0b9e), Modifier.weight(1f), dotColor = if (running) Red else Muted)
                        SessionControlButton("close", npString(R.string.np_209bcbdc731e), onDismiss)
                    }
                    DisplayTitle(workout.name.uppercase(npLocale()), ndot, fontSize = NpType.Display)
                    Spacer(Modifier.height(24.dp))
                    StableWorkoutTimer(left, ndot)
                    Text(if (running) npString(R.string.np_f7a984b986e2) else npString(R.string.np_99946c19db88), color = Muted,
                        fontSize = NpType.Caption, letterSpacing = 2.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                    Text(npString(R.string.np_aac71de4cd34, rounds), color = White, fontSize = NpType.BodyLarge,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp))
                    val ex = exercises.getOrNull(index)
                    if (ex != null) {
                        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 22.dp)) {
                            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                                NpEyebrow("${index + 1} / ${exercises.size}")
                                DisplayTitle(ex.name.uppercase(npLocale()), ndot, Modifier.padding(top = 6.dp), NpType.Headline)
                                Text(npString(R.string.np_a31fbb1a8dfd, workout.amrapTargets[ex.id] ?: ex.targetReps.coerceAtLeast(1)),
                                    color = Muted, fontSize = NpType.Body, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(120.dp))
                }
                FrostedActionBar(if (blurFooter) backdrop else null, { backdropPosition },
                    Modifier.align(Alignment.BottomCenter).padding(horizontal = 22.dp).padding(bottom = 28.dp)) {
                    when {
                        running -> {
                            FrostedBarAction("Pause", "pause", false, true) { togglePause() }
                            FrostedBarAction(npString(R.string.np_adf9ae55db53), "check", true, exercises.isNotEmpty()) { completeExercise() }
                        }
                        started -> {
                            FrostedBarAction(npString(R.string.np_ce9e650ed816), "stop", false, true) { finish(false) }
                            FrostedBarAction(npString(R.string.np_aeff967b37f0), "play", true, exercises.isNotEmpty()) { togglePause() }
                        }
                        else -> FrostedBarAction(npString(R.string.np_2beb73505ac3), "play", true, exercises.isNotEmpty()) { togglePause() }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WorkoutInfoIcon() {
    Canvas(Modifier.size(19.dp)) {
        val stroke = 1.6.dp.toPx()
        drawCircle(Muted, size.width*.40f, style = Stroke(stroke))
        drawCircle(Muted, size.width*.045f, Offset(size.width*.50f,size.height*.31f))
        drawLine(Muted, Offset(size.width*.50f,size.height*.47f), Offset(size.width*.50f,size.height*.70f), stroke, StrokeCap.Round)
    }
}

@Composable
internal fun WorkoutTemplateIcon(filled: Boolean) {
    Canvas(Modifier.size(20.dp)) {
        val stroke = 1.7.dp.toPx()
        val w = size.width; val h = size.height
        val bookmark = Path().apply {
            moveTo(w*.25f,h*.14f); lineTo(w*.75f,h*.14f)
            lineTo(w*.75f,h*.88f); lineTo(w*.50f,h*.70f)
            lineTo(w*.25f,h*.88f); close()
        }
        if (filled) drawPath(bookmark, Red)
        else drawPath(bookmark, White, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

internal fun workoutClockLabel(ms: Long): String {
    val seconds = ms.coerceAtLeast(0L) / 1000L
    return if (seconds >= 3600L) "%d:%02d:%02d".format(Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)
    else "%02d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
}

internal fun workoutSessionSnapshot(
    workout: Workout, exercises: List<Exercise>, logs: List<ExerciseLog>,
    startedAt: Long, endedAt: Long, runId: String
): JSONObject {
    val items = JSONArray()
    val ids = (workout.exerciseIds + logs.map { it.exerciseId }).distinct()
    ids.forEach { id ->
        val ex = exercises.find { it.id == id }
        val sets = logs.filter { it.exerciseId == id }
        if (sets.isNotEmpty()) {
            val entries = JSONArray()
            sets.forEach { log -> entries.put(JSONObject().put("logId", log.id).put("weightKg", log.weightKg.toDouble())
                .put("reps", log.reps).put("seconds", log.seconds).put("distanceKm", log.distanceKm.toDouble())) }
            items.put(JSONObject().put("exerciseId", id).put("name", ex?.name ?: "Entfernte Übung")
                .put("kind", ex?.kind?.name ?: "WEIGHT").put("sets", entries))
        }
    }
    return JSONObject().put("runId", runId).put("workoutId", workout.id).put("name", workout.name)
        .put("note", workout.note).put("kind", workout.kind.name).put("durationSeconds", workout.durationSeconds)
        .put("logIds", JSONArray(logs.map { it.id }))
        .put("startedAt", startedAt).put("endedAt", endedAt).put("setCount", logs.size)
        .put("items", items).put("elapsedMs", if (startedAt > 0L && endedAt >= startedAt) endedAt - startedAt else 0L)
}


internal fun workoutSetLabel(set: JSONObject, kind: ExerciseKind): String = when (kind) {
    ExerciseKind.WEIGHT -> npString(R.string.np_e88f262429f9 , java.math.BigDecimal.valueOf(set.optDouble("weightKg")).stripTrailingZeros().toPlainString().replace('.', ','), set.optInt("reps"))
    ExerciseKind.BODYWEIGHT -> npString(R.string.np_6a8982ba88d0 , set.optInt("reps"))
    ExerciseKind.CARDIO -> {
        val duration = set.optInt("seconds"); val km = set.optDouble("distanceKm")
        val base = "%02d:%02d".format(npLocale(), duration / 60, duration % 60) + if (km > 0.0) " · %.2f km".format(npLocale(), km) else ""
        if (km > 0.0 && duration > 0) { val pace = (duration / km).roundToInt(); val speed = km / (duration / 3600.0); base + " · %d:%02d min/km · Ø %.2f km/h".format(npLocale(), pace / 60, pace % 60, speed) } else base
    }
    ExerciseKind.TIMED, ExerciseKind.AMRAP -> "%02d:%02d".format(npLocale(), set.optInt("seconds") / 60, set.optInt("seconds") % 60)
}

@Composable
internal fun WorkoutSessionSummary(
    result: JSONObject, ndot: FontFamily, exercises: List<Exercise>, logs: List<ExerciseLog>,
    onEdit: (ExerciseLog) -> Unit,
    onSaveTemplate: (() -> Unit)?,
    onEditTemplate: (() -> Unit)?,
    onDelete: (() -> Unit)? = null,
    onRepeat: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val items = result.optJSONArray("items") ?: JSONArray()
    val elapsed = result.optLong("elapsedMs")
    var selectedSet by remember(result.optString("runId")) { mutableStateOf<ExerciseLog?>(null) }
    val german = npLocale().language == "de"
    val height = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp * .85f
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(16.dp).height(height), color = Panel, shape = NpRadius.Large) {
            Column(Modifier.padding(18.dp).imePadding()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(npString(R.string.np_47dfd446bfe8), color = Red, fontSize = NpType.Caption, modifier = Modifier.weight(1f))
                    val templateAction = onEditTemplate ?: onSaveTemplate
                    if (templateAction != null) {
                        val saved = onEditTemplate != null
                        val label = if (saved) {
                            npString(R.string.np_7cd6b52d8b1b)
                        } else {
                            npString(R.string.np_7295825fe629)
                        }
                        IconButton(onClick = npHapticClick(templateAction),
                            modifier = Modifier.size(48.dp).semantics { contentDescription = label }) {
                            WorkoutTemplateIcon(filled = saved)
                        }
                    }
                    if (onDelete != null) IconButton(onClick = onDelete,
                        modifier = Modifier.semantics { contentDescription = npString(R.string.np_e0ad4c95450e) }) {
                        WorkoutActionIcon(WorkoutAction.DELETE, Red)
                    }
                }
                DisplayTitle(result.optString("name"), ndot, fontSize = NpType.Headline)
                if (onRepeat != null) {
                    // One tap to do the same workout again with the values reached this time.
                    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(52.dp).clip(NpRadius.Small).background(White)
                        .clickable(role = Role.Button, onClick = npHapticClick(onRepeat)), contentAlignment = Alignment.Center) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SessionControlGlyph("play", Bg)
                            Spacer(Modifier.width(8.dp))
                            Text(npString(R.string.np_6a36d3b72de1), color = Bg, fontSize = NpType.Body, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(Modifier.weight(1f), color = Panel2, shape = NpRadius.Small) {
                        Column(Modifier.padding(12.dp)) {
                            DisplayTitle("${result.optInt("setCount")}", ndot, fontSize = NpType.Headline)
                            Text(npString(R.string.np_dadafe9ea717), color = Muted, fontSize = NpType.Caption)
                        }
                    }
                    Surface(Modifier.weight(1f), color = Panel2, shape = NpRadius.Small) {
                        Column(Modifier.padding(12.dp)) {
                            DisplayTitle("${items.length()}", ndot, fontSize = NpType.Headline)
                            Text(npString(R.string.np_a001ef56f69c), color = Muted, fontSize = NpType.Caption)
                        }
                    }
                }
                if (!result.optBoolean("legacy")) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (result.has("preparationMs")) {
                            WorkoutTimeTile(npString(R.string.np_16a766caf92d), result.optLong("activeMs"), Modifier.weight(1f))
                        }
                        WorkoutTimeTile(npString(R.string.np_2a8a291a83fb), elapsed, Modifier.weight(1f))
                    }
                }
                if (result.has("preparationMs")) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkoutTimeTile(npString(R.string.np_d066842d6959),
                            (elapsed - result.optLong("activeMs")).coerceAtLeast(0L), Modifier.fillMaxWidth())
                    }
                }
                if (result.optBoolean("legacy")) Text(npString(R.string.np_5b96f6c45c8b , result.optString("legacyDate")),
                    color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(12.dp))
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (items.length() == 0) Text(npString(R.string.np_afbb7532e92a), color = Muted, fontSize = NpType.Body)
                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val sets = item.optJSONArray("sets") ?: JSONArray()
                        val kind = runCatching { ExerciseKind.valueOf(item.optString("kind")) }.getOrDefault(ExerciseKind.WEIGHT)
                        val reps = (0 until sets.length()).sumOf { sets.optJSONObject(it)?.optInt("reps") ?: 0 }
                        key(result.optString("runId"), i) {
                            Surface(color = Panel2, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(item.optString("name"), color = White, fontSize = NpType.BodyLarge)
                                    Text("${sets.length()} ${if (sets.length() == 1) npString(R.string.np_2998fd7d2d10) else npString(R.string.np_60d312b24709)}" +
                                        if (kind in listOf(ExerciseKind.WEIGHT, ExerciseKind.BODYWEIGHT)) npString(R.string.np_2ee87a811816 , reps) else "",
                                        color = Muted, fontSize = NpType.Caption)
                                    Spacer(Modifier.height(8.dp))
                                    for (j in 0 until sets.length()) {
                                        val set = sets.optJSONObject(j) ?: continue
                                        val logId = set.optString("logId")
                                        val log = logs.firstOrNull { it.id == logId && it.sessionId == result.optString("runId") &&
                                            it.workoutId == result.optString("workoutId") }
                                        val canEdit = log != null && exercises.any { it.id == log.exerciseId && it.kind == kind } && kind != ExerciseKind.AMRAP
                                        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable(enabled = canEdit) { selectedSet = log },
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text("${j + 1}.", color = Muted, fontSize = NpType.Caption, modifier = Modifier.width(30.dp))
                                            Text(workoutSetLabel(set, kind), color = White, fontSize = NpType.Body, modifier = Modifier.weight(1f))
                                            if (canEdit) Box(Modifier.semantics { contentDescription = npString(R.string.np_e02c09df69bc) }) {
                                                WorkoutActionIcon(WorkoutAction.EDIT, Muted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(onClick = npHapticClick(onClose), modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = NpRadius.Small, colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg)) {
                    Text(npString(R.string.np_5b769ca72f3c))
                }
            }
        }
    }
    selectedSet?.let { log ->
        exercises.firstOrNull { it.id == log.exerciseId }?.let { ex ->
            Dialog(onDismissRequest = { selectedSet = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp), color = Panel, shape = NpRadius.Large) {
                    Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        NpDialogTitle(npString(R.string.np_e02c09df69bc))
                        Text(ex.name, color = Muted, fontSize = NpType.Body)
                        Spacer(Modifier.height(12.dp))
                        QuickWorkoutSet(ex, Workout(log.workoutId, result.optString("name")), log.date, log,
                            onSave = { corrected -> onEdit(corrected); selectedSet = null }, editing = log)
                    }
                }
            }
        }
    }
}
internal fun workoutTemplateFromResult(result: JSONObject, exercises: List<Exercise>): Workout? {
    val items = result.optJSONArray("items") ?: return null
    val ids = mutableListOf<String>()
    val reps = mutableMapOf<String, Int>()
    val weights = mutableMapOf<String, Float>()
    for (i in 0 until items.length()) {
        val item = items.optJSONObject(i) ?: continue
        val id = item.optString("exerciseId")
        val kind = item.optString("kind")
        val exercise = if (id.isNotBlank()) exercises.firstOrNull { it.id == id }
            else exercises.singleOrNull { it.name == item.optString("name") && it.kind.name == kind }
        if (exercise == null) continue
        val sets = item.optJSONArray("sets") ?: continue
        val latest = sets.optJSONObject(sets.length() - 1) ?: continue
        ids.add(exercise.id)
        latest.optInt("reps").takeIf { it > 0 }?.let { reps[exercise.id] = it }
        if (exercise.kind == ExerciseKind.WEIGHT) latest.optDouble("weightKg").toFloat()
            .takeIf { it.isFinite() && it >= 0f }?.let { weights[exercise.id] = it }
    }
    if (ids.isEmpty()) return null
    return Workout("session-template", result.optString("name"), ids.distinct(), result.optString("note"),
        runCatching { WorkoutKind.valueOf(result.optString("kind")) }.getOrDefault(WorkoutKind.CLASSIC),
        result.optInt("durationSeconds"), reps, weights)
}

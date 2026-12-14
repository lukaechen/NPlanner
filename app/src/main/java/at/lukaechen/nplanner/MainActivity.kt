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

internal val Bg get() = NPlannerAppearance.palette.background
internal val Panel get() = NPlannerAppearance.palette.panel
internal val Panel2 get() = NPlannerAppearance.palette.panel2
internal val White get() = NPlannerAppearance.palette.foreground
internal val Muted get() = NPlannerAppearance.palette.muted
internal val Red get() = NPlannerAppearance.palette.accent

internal const val NPLANNER_VERSION = "0.99.18"
internal const val FIRST_HISTORY_YEAR = 2026
internal const val WINTER_SNOW_KEY = "winter_snow_mode"

internal enum class WinterSnowMode {
    AUTO, ON, OFF;

    fun showsSnow(date: LocalDate): Boolean = when (this) {
        AUTO -> date.monthValue == 12 || date.monthValue in 1..2
        ON -> true
        OFF -> false
    }

    companion object {
        fun fromStored(value: String?): WinterSnowMode = values().firstOrNull { it.name == value } ?: AUTO
    }
}

/** FIXED = feste Uhrzeit, INTERVAL = Zeitabstand mit Von/Bis, ALLDAY = ohne Zeit, WEEKLY = Flexibles Wochenziel (1..14x pro Woche). */
enum class RuleKind { FIXED, INTERVAL, ALLDAY, ONE_TIME, WEEKLY }

enum class HapticStyle { TASK_DONE, DAY_COMPLETE, UNDO, TICK, CONFIRM, DELETE }

/** Sport-Uebungstypen: WEIGHT = Gewicht x Wdh., BODYWEIGHT = Eigengewicht x Wdh., TIMED = Zeit / X Wdh. in Y Sek. */
enum class ExerciseKind { WEIGHT, BODYWEIGHT, TIMED, CARDIO, AMRAP }

data class Rule(
    val id: String,
    val name: String,
    val days: Set<Int>,
    val kind: RuleKind = RuleKind.ALLDAY,
    val timeMin: Int = 8 * 60,
    val everyMin: Int = 120,
    val fromMin: Int = 8 * 60,
    val toMin: Int = 20 * 60,
    val weeklyTarget: Int = 1,
    val createdDate: String = "",
    val oneTimeDate: String = "",
    val archived: Boolean = false,
    val optional: Boolean = false
)

internal data class MuscleOption(val id: String, private val rawLabel: String, val rawCategory: String) {
    val label: String get() = npMuscleLabel(rawLabel)
    val category: String get() = npMuscleLabel(rawCategory)
}

internal val muscleCatalogue = listOf(
    MuscleOption("chest", "Brust", "Brust"),
    MuscleOption("back", "Rücken", "Rücken"),
    MuscleOption("shoulders", "Schultern", "Schultern"),
    MuscleOption("arms", "Arme", "Arme"),
    MuscleOption("core", "Bauch & Core", "Bauch & Core"),
    MuscleOption("legs", "Beine", "Beine"),
    MuscleOption("glutes", "Gesäß", "Gesäß"),
    MuscleOption("calves", "Waden", "Waden"),
    MuscleOption("chest_upper", "Obere Brust", "Brust"),
    MuscleOption("chest_middle", "Mittlere Brust", "Brust"),
    MuscleOption("chest_lower", "Untere Brust", "Brust"),
    MuscleOption("lats", "Latissimus", "Rücken"),
    MuscleOption("traps", "Trapezmuskel", "Rücken"),
    MuscleOption("rhomboids", "Rhomboiden", "Rücken"),
    MuscleOption("lower_back", "Unterer Rücken", "Rücken"),
    MuscleOption("front_delts", "Vordere Schulter", "Schultern"),
    MuscleOption("side_delts", "Seitliche Schulter", "Schultern"),
    MuscleOption("rear_delts", "Hintere Schulter", "Schultern"),
    MuscleOption("biceps", "Bizeps", "Arme"),
    MuscleOption("triceps", "Trizeps", "Arme"),
    MuscleOption("brachialis", "Brachialis", "Arme"),
    MuscleOption("forearms", "Unterarme", "Arme"),
    MuscleOption("abs", "Gerader Bauchmuskel", "Bauch & Core"),
    MuscleOption("obliques", "Seitliche Bauchmuskeln", "Bauch & Core"),
    MuscleOption("deep_core", "Tiefe Bauchmuskulatur", "Bauch & Core"),
    MuscleOption("quads", "Quadrizeps", "Beine"),
    MuscleOption("hamstrings", "Beinbeuger", "Beine"),
    MuscleOption("adductors", "Adduktoren", "Beine"),
    MuscleOption("abductors", "Abduktoren", "Beine"),
    MuscleOption("glutes_max", "Großer Gesäßmuskel", "Gesäß"),
    MuscleOption("glutes_med", "Mittlerer Gesäßmuskel", "Gesäß"),
    MuscleOption("glutes_min", "Kleiner Gesäßmuskel", "Gesäß"),
    MuscleOption("gastrocnemius", "Gastrocnemius", "Waden"),
    MuscleOption("soleus", "Soleus", "Waden"),
    MuscleOption("neck", "Nackenmuskulatur", "Nacken"),
    MuscleOption("full_body", "Ganzkörper", "Sonstiges")
)

internal fun muscleName(id: String): String = muscleCatalogue.firstOrNull { it.id == id }?.label ?: id

data class Exercise(
    val id: String,
    val name: String,
    val muscle: String = "Ganzkörper",
    val primaryMuscleId: String = "",
    val secondaryMuscleIds: List<String> = emptyList(),
    val kind: ExerciseKind = ExerciseKind.WEIGHT,
    val description: String = "",
    val steps: List<String> = emptyList(),
    val mediaPath: String = "",
    val mediaIsVideo: Boolean = false,
    val targetWeightKg: Float = 40f,
    val targetReps: Int = 10,
    val targetSeconds: Int = 45
)

data class ExerciseLog(
    val id: String,
    val exerciseId: String,
    val date: String,
    val weightKg: Float = 0f,
    val reps: Int = 0,
    val seconds: Int = 0,
    val workoutId: String = "",
    val distanceKm: Float = 0f,
    val sessionId: String = ""
)

enum class WorkoutKind { CLASSIC, AMRAP, FOR_TIME, EMOM }

data class Workout(
    val id: String,
    val name: String,
    val exerciseIds: List<String> = emptyList(),
    val note: String = "",
    val kind: WorkoutKind = WorkoutKind.CLASSIC,
    val durationSeconds: Int = 0,
    val amrapTargets: Map<String, Int> = emptyMap(),
    val targetWeights: Map<String, Float> = emptyMap()
)

// Material defaults (Text without fontSize, buttons, dialogs) also use the fixed scale.
internal fun systemTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Default, fontSize = NpType.Display),
        displayMedium = base.displayMedium.copy(fontFamily = FontFamily.Default, fontSize = NpType.Display),
        displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Default, fontSize = NpType.Display),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Default, fontSize = NpType.Headline),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Default, fontSize = NpType.Headline),
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Default, fontSize = NpType.Headline),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Default, fontSize = NpType.Headline),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Default, fontSize = NpType.BodyLarge),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Default, fontSize = NpType.Body),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Default, fontSize = NpType.BodyLarge),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.Default, fontSize = NpType.Body),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.Default, fontSize = NpType.Caption),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Default, fontSize = NpType.Body),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Default, fontSize = NpType.Caption),
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.Default, fontSize = NpType.Caption)
    )
}

internal val LocalDotHeadings = compositionLocalOf { false }
internal val LocalClassicHeadings = compositionLocalOf<FontFamily> { FontFamily.Default }
internal val LocalNdot = compositionLocalOf<FontFamily> { FontFamily.Default }
internal val LocalPageScroll = compositionLocalOf<ScrollState?> { null }

// ---------- Zeit- und Regel-Helfer ----------

internal fun fmt(min: Int): String = String.format(npLocale(), "%02d:%02d", min / 60, min % 60)

internal fun fmtKg(kg: Float): String =
    if (kg % 1f == 0f) npString(R.string.np_370a3b22c813 , kg.toInt()) else String.format(npLocale(), npString(R.string.np_907d342d4ac0), kg)

internal fun minuteOfDay(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

internal fun everyLabel(min: Int): String = when {
    min < 60 -> npString(R.string.np_0e961ac28402 , min)
    min % 60 == 0 -> npString(R.string.np_e36d2e63597b , min / 60)
    else -> npString(R.string.np_96c878b2e330 , min / 60, min % 60)
}

internal fun Rule.slots(): List<Int> {
    val step = everyMin.coerceAtLeast(15)
    val list = ArrayList<Int>()
    var t = fromMin
    while (t <= toMin && list.size < 48) { list.add(t); t += step }
    return if (list.isEmpty()) listOf(fromMin) else list
}

internal fun totalOf(r: Rule): Int = when (r.kind) {
    RuleKind.INTERVAL -> r.slots().size
    RuleKind.WEEKLY -> r.weeklyTarget.coerceIn(1, 14)
    else -> 1
}

internal fun nextTime(r: Rule, done: Int): Int? = when (r.kind) {
    RuleKind.FIXED -> if (done < 1) r.timeMin else null
    RuleKind.INTERVAL -> r.slots().getOrNull(done)
    else -> null
}

internal fun sortKey(r: Rule): Int = when (r.kind) {
    RuleKind.FIXED -> r.timeMin
    RuleKind.INTERVAL -> r.fromMin
    else -> 100_000
}

internal fun scheduleLabel(r: Rule): String {
    val base = when (r.kind) {
        RuleKind.FIXED -> "${fmt(r.timeMin)} · ${dayLabel(r.days)}"
        RuleKind.INTERVAL -> npString(R.string.np_446996825c07 , everyLabel(r.everyMin), fmt(r.fromMin), fmt(r.toMin), dayLabel(r.days))
        RuleKind.WEEKLY -> npString(R.string.np_45a8510351ce , r.weeklyTarget.coerceIn(1, 14))
        RuleKind.ONE_TIME -> {
            val due = runCatching { LocalDate.parse(r.oneTimeDate) }.getOrNull()
            if (due != null) {
                val prefix = if (due.isBefore(LocalDate.now())) { npString(R.string.np_f490e44cfdd1) } else ""
                prefix + due.format(DateTimeFormatter.ofPattern("EEE, d. MMM", npLocale()))
            } else npString(R.string.np_7ba1f7ddbcf7)
        }
        RuleKind.ALLDAY -> dayLabel(r.days)
    }
    return if (r.optional) npString(R.string.np_2eb32096eb64 , base) else base
}

internal fun exerciseKindLabel(kind: ExerciseKind): String = when (kind) {
    ExerciseKind.WEIGHT -> npString(R.string.np_b80121b7ef4f)
    ExerciseKind.BODYWEIGHT -> npString(R.string.np_f75cff63870c)
    ExerciseKind.TIMED -> npString(R.string.np_8ab99e35cd2b)
    ExerciseKind.CARDIO -> npString(R.string.np_eb013efc32e2)
    ExerciseKind.AMRAP -> npString(R.string.np_60adbb887847)
}

internal fun exerciseSummary(ex: Exercise): String = when (ex.kind) {
    ExerciseKind.CARDIO -> npString(R.string.np_afb51020f59b , npMuscleLabel(ex.muscle), ex.targetSeconds / 60)
    ExerciseKind.AMRAP -> npString(R.string.np_7a82603f955e , npMuscleLabel(ex.muscle), ex.targetSeconds / 60, ex.targetReps)
    ExerciseKind.WEIGHT -> npString(R.string.np_73e9acc95f81 , npMuscleLabel(ex.muscle), fmtKg(ex.targetWeightKg), ex.targetReps)
    ExerciseKind.BODYWEIGHT -> npString(R.string.np_c4d6f0b64fd9 , npMuscleLabel(ex.muscle), ex.targetReps)
    ExerciseKind.TIMED -> if (ex.targetReps > 1) {
        npString(R.string.np_d1493a657eaf , npMuscleLabel(ex.muscle), ex.targetReps, ex.targetSeconds)
    } else {
        npString(R.string.np_cfe7d95c9056 , npMuscleLabel(ex.muscle), ex.targetSeconds)
    }
}

internal fun logSummary(ex: Exercise, log: ExerciseLog): String = when (ex.kind) {
    ExerciseKind.CARDIO -> npString(R.string.np_25c1be96314d , log.seconds / 60, log.seconds % 60) +
        if (log.distanceKm > 0f) " · ${fmtKg(log.distanceKm).replace(npString(R.string.np_77c51fce099a), npString(R.string.np_f50a8a12533c))}" else ""
    ExerciseKind.AMRAP -> npString(R.string.np_34d251f16f5b , log.reps, log.seconds / 60)
    ExerciseKind.WEIGHT -> npString(R.string.np_7e719873d064 , fmtKg(log.weightKg), log.reps)
    ExerciseKind.BODYWEIGHT -> npString(R.string.np_6a8982ba88d0 , log.reps)
    ExerciseKind.TIMED -> if (log.reps > 1) npString(R.string.np_81648b7f9994 , log.reps, log.seconds) else npString(R.string.np_7f854c57c3cb , log.seconds)
}

internal fun weekStartKey(d: LocalDate): String =
    d.minusDays((d.dayOfWeek.value - 1).toLong()).toString()

internal fun triggerHaptic(
    context: Context,
    haptic: HapticFeedback,
    style: HapticStyle,
    view: android.view.View? = null
) {
    if (view?.isHapticFeedbackEnabled == false ||
        android.provider.Settings.System.getInt(
            context.contentResolver, android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED, 1
        ) == 0
    ) return

    val undo = style == HapticStyle.UNDO
    val lightweight = undo || style == HapticStyle.TICK
    val (rhythm, strengths) = when (style) {
        HapticStyle.TICK -> longArrayOf(0L, 10L) to intArrayOf(0, 60)
        HapticStyle.UNDO -> longArrayOf(0L, 10L) to intArrayOf(0, 36)
        HapticStyle.TASK_DONE -> longArrayOf(0L, 46L) to intArrayOf(0, 255)
        HapticStyle.CONFIRM -> longArrayOf(0L, 18L, 45L, 31L) to intArrayOf(0, 100, 0, 185)
        HapticStyle.DELETE -> longArrayOf(0L, 38L, 55L, 17L) to intArrayOf(0, 205, 0, 95)
        HapticStyle.DAY_COMPLETE ->
            // Double tap, rising swell, syncopated triple, then a firm hit with a soft echo.
            longArrayOf(0L, 16L, 44L, 26L, 110L, 23L, 26L, 32L, 155L,
                16L, 38L, 21L, 70L, 36L, 125L, 52L, 28L, 29L, 24L, 18L, 90L, 16L) to
                intArrayOf(0, 95, 0, 145, 0, 125, 175, 225, 0,
                    115, 0, 155, 0, 215, 0, 255, 170, 105, 65, 40, 0, 80)
    }
    val played = if (context.checkSelfPermission(android.Manifest.permission.VIBRATE) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
    ) runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        }
        if (vibrator == null || !vibrator.hasVibrator() || (style == HapticStyle.TICK && !vibrator.hasAmplitudeControl())) false else {
            // The lengths and rhythm remain distinct even if amplitudes are flattened by the device.
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(rhythm, strengths, -1)
            } else {
                val alternating = mutableListOf(0L)
                var on = false
                rhythm.forEachIndexed { index, duration ->
                    val pulse = strengths[index] != 0
                    if (pulse == on) alternating[alternating.lastIndex] += duration
                    else { alternating.add(duration); on = pulse }
                }
                VibrationEffect.createWaveform(alternating.toLongArray(), -1)
            }
            @Suppress("DEPRECATION")
            val touch = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .build()
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(effect, android.os.VibrationAttributes.createForUsage(android.os.VibrationAttributes.USAGE_TOUCH))
            } else {
                vibrator.vibrate(effect, touch)
            }
            true
        }
    }.getOrDefault(false) else false

    if (played) return
    // Platform effects also work when the app has no VIBRATE permission.
    val soft = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
        android.view.HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
    else android.view.HapticFeedbackConstants.CLOCK_TICK
    val click = android.view.HapticFeedbackConstants.CLOCK_TICK
    val firm = android.view.HapticFeedbackConstants.LONG_PRESS
    if (view != null) {
        when (style) {
            HapticStyle.TICK -> view.performHapticFeedback(soft)
            HapticStyle.UNDO -> view.performHapticFeedback(soft)
            HapticStyle.TASK_DONE -> view.performHapticFeedback(firm)
            else -> {
                val (timing, effects) = when (style) {
                    HapticStyle.CONFIRM -> longArrayOf(0L, 65L) to intArrayOf(soft, firm)
                    HapticStyle.DELETE -> longArrayOf(0L, 92L) to intArrayOf(firm, soft)
                    else -> longArrayOf(0L, 60L, 196L, 432L, 486L, 577L, 738L, 979L) to
                        intArrayOf(soft, click, firm, soft, click, click, firm, soft)
                }
                timing.forEachIndexed { index, at ->
                    if (index == 0) view.performHapticFeedback(effects[index])
                    else view.postDelayed({
                        if (view.isAttachedToWindow && view.hasWindowFocus()) view.performHapticFeedback(effects[index])
                    }, at)
                }
            }
        }
    } else {
        haptic.performHapticFeedback(if (lightweight) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
    }
}

@Composable
internal fun npHapticClick(onClick: () -> Unit): () -> Unit = npActionWithHaptics(HapticStyle.TICK, onClick)

@Composable
internal fun npActionWithHaptics(style: HapticStyle, onClick: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val feedback = LocalHapticFeedback.current
    val view = LocalView.current
    return {
        triggerHaptic(context, feedback, style, view)
        onClick()
    }
}

// ---------- NPlanner Exercise JSON Format (NPEF-1) & KI-Prompt ----------

internal const val NPEF_FORMAT_ID = "nplanner.exercise.v1"

internal fun buildAiExercisePrompt(): String = """
Erstelle für meine Fitness-App NPlanner eine oder mehrere Übungen im unverwechselbaren JSON-Format "$NPEF_FORMAT_ID".
Antworte ausschließlich mit einem gültigen JSON-Codeblock (ohne zusätzlichen Text davor oder danach), damit ich ihn direkt in die App importieren kann.

Regeln für "kind":
- "WEIGHT": Übung mit Zusatzgewicht (z. B. Bankdrücken, Kniebeugen mit Langhantel) -> setze "targetWeightKg" (Zahl) und "targetReps" (Ganzzahl), "targetSeconds": 0.
- "BODYWEIGHT": Übung mit eigenem Körpergewicht (z. B. Liegestütze, Klimmzüge) -> setze "targetReps" (Ganzzahl), "targetWeightKg": 0, "targetSeconds": 0.
- "TIMED": Zeitbasierte Übung oder Challenge (z. B. Plank 60 Sek. oder 30 Liegestütze in 45 Sek.) -> setze "targetSeconds" (Ganzzahl) und optional "targetReps" (1 bei reinem Halten, oder Ziel-Wiederholungen in dieser Zeit), "targetWeightKg": 0.

Schema:
```json
{
  "format": "$NPEF_FORMAT_ID",
  "exercises": [
    {
      "name": "Name der Übung",
      "muscle": "Hauptmuskelgruppe (z. B. Brust, Rücken, Beine, Schultern, Core)",
      "kind": "WEIGHT",
      "description": "Kurze, präzise Zusammenfassung der Übung und Zielsetzung.",
      "steps": [
        "Schritt 1: Ausgangsposition einnehmen.",
        "Schritt 2: Kontrollierte Ausführung.",
        "Schritt 3: Saubere Rückkehr in die Startposition."
      ],
      "targetWeightKg": 60.0,
      "targetReps": 8,
      "targetSeconds": 0
    }
  ]
}
```

Erstelle jetzt bitte den JSON-Block für folgende Übung(en):
[HIER ÜBUNGSNAME(N) EINFÜGEN]
""".trimIndent()

internal fun parseNpefExercises(rawInput: String): Result<List<Exercise>> = runCatching {
    val cleaned = rawInput
        .trim()
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()

    val rootObj = if (cleaned.startsWith("[")) {
        JSONObject().put("format", NPEF_FORMAT_ID).put("exercises", JSONArray(cleaned))
    } else {
        val obj = JSONObject(cleaned)
        if (!obj.has("exercises") && obj.has("name")) {
            JSONObject().put("format", NPEF_FORMAT_ID).put("exercises", JSONArray().put(obj))
        } else {
            obj
        }
    }

    val format = rootObj.optString("format", NPEF_FORMAT_ID)
    require(format == NPEF_FORMAT_ID) {
        "Unbekanntes Dateiformat „${format}“. Erwartet wird „${NPEF_FORMAT_ID}“."
    }

    val arr = rootObj.getJSONArray("exercises")
    require(arr.length() > 0) { "Keine Übungen im JSON gefunden." }

    (0 until arr.length()).map { idx ->
        val o = arr.getJSONObject(idx)
        val name = o.optString("name", "").trim()
        require(name.isNotBlank()) { "Übung #${idx + 1} hat keinen Namen." }
        val kind = runCatching {
            ExerciseKind.valueOf(o.optString("kind", "WEIGHT").uppercase(Locale.ROOT))
        }.getOrDefault(ExerciseKind.WEIGHT)
        val stepsArr = o.optJSONArray("steps")
        val stepsList = if (stepsArr != null) {
            (0 until stepsArr.length()).mapNotNull { i -> stepsArr.optString(i, "").trim().takeIf { it.isNotEmpty() } }
        } else {
            emptyList()
        }
        Exercise(
            id = UUID.randomUUID().toString(),
            name = name.take(60),
            muscle = o.optString("muscle", "Ganzkörper").ifBlank { "Ganzkörper" }.take(32),
            primaryMuscleId = o.optString("primaryMuscleId", ""),
            secondaryMuscleIds = o.optJSONArray("secondaryMuscleIds")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            } ?: emptyList(),
            kind = kind,
            description = o.optString("description", "").trim().take(400),
            steps = stepsList,
            targetWeightKg = o.optDouble("targetWeightKg", 20.0).toFloat().coerceIn(0f, 500f),
            targetReps = o.optInt("targetReps", 10).coerceIn(1, 500),
            targetSeconds = o.optInt("targetSeconds", 45).coerceIn(1, 3600),
            mediaPath = o.optString("mediaUrl", "").takeIf { validatedMediaUrl(it) != null } ?: "",
            mediaIsVideo = o.optBoolean("mediaIsVideo", false)
        )
    }
}

internal fun exportNpefJson(exercises: List<Exercise>): String {
    val arr = JSONArray()
    exercises.forEach { ex ->
        arr.put(
            JSONObject()
                .put("name", ex.name)
                .put("muscle", ex.muscle)
                    .put("primaryMuscleId", ex.primaryMuscleId)
                    .put("secondaryMuscleIds", JSONArray(ex.secondaryMuscleIds))
                .put("kind", ex.kind.name)
                .put("description", ex.description)
                .put("steps", JSONArray(ex.steps))
                .put("targetWeightKg", ex.targetWeightKg.toDouble())
                .put("targetReps", ex.targetReps)
                .put("targetSeconds", ex.targetSeconds)
                .put("mediaUrl", ex.mediaPath.takeIf { validatedMediaUrl(it) != null } ?: "")
                .put("mediaIsVideo", ex.mediaIsVideo)
        )
    }
    return JSONObject()
        .put("format", NPEF_FORMAT_ID)
        .put("exercises", arr)
        .toString(2)
}

class MainActivity : ComponentActivity() {
    private val prefs by lazy { NPlannerStore.get(this) }

    private fun loadRules(): List<Rule> = try {
        val raw = prefs.getString("rules", null)
        val todayStr = LocalDate.now().toString()
        val parsed = if (raw == null) {
            listOf(
                Rule(UUID.randomUUID().toString(), "Morgenroutine", (1..7).toSet(), createdDate = todayStr),
                Rule(UUID.randomUUID().toString(), "30 Minuten lernen", (1..7).toSet(), createdDate = todayStr),
                Rule(UUID.randomUUID().toString(), "Vitamine", (1..7).toSet(), createdDate = todayStr)
            )
        } else JSONArray(raw).let { a ->
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                val d = o.getJSONArray("days")
                Rule(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    days = (0 until d.length()).map { d.getInt(it) }.toSet(),
                    kind = runCatching { RuleKind.valueOf(o.optString("kind", "ALLDAY")) }.getOrDefault(RuleKind.ALLDAY),
                    timeMin = o.optInt("time", 8 * 60),
                    everyMin = o.optInt("every", 120),
                    fromMin = o.optInt("from", 8 * 60),
                    toMin = o.optInt("to", 20 * 60),
                    weeklyTarget = o.optInt("weeklyTarget", 1).coerceIn(1, 14),
                    createdDate = o.optString("createdDate", ""),
                    oneTimeDate = o.optString("oneTimeDate", ""),
                    archived = o.optBoolean("archived", false),
                    optional = o.optBoolean("optional", false)
                )
            }
        }

        if (!prefs.getBoolean("migrated_sport_weekly_v1", false)) {
            val legacyGoalRaw = prefs.getString("weekly_goal", null)
            val legacyName = runCatching {
                legacyGoalRaw?.let { JSONObject(it).optString("name", "Sport").ifBlank { "Sport" } }
            }.getOrNull() ?: "Sport"
            val legacyTarget = runCatching {
                legacyGoalRaw?.let { JSONObject(it).optInt("targetPerWeek", 4).coerceIn(1, 14) }
            }.getOrNull() ?: 4

            val withSport = if (parsed.any { it.kind == RuleKind.WEEKLY && it.name.equals(legacyName, ignoreCase = true) }) {
                parsed
            } else {
                val sportRule = Rule(
                    id = "default-sport-weekly",
                    name = legacyName,
                    days = (1..7).toSet(),
                    kind = RuleKind.WEEKLY,
                    weeklyTarget = legacyTarget,
                    createdDate = todayStr
                )
                val wk = weekStartKey(LocalDate.now())
                val oldCnt = prefs.getInt("goal_cnt:${wk}", 0).coerceIn(0, legacyTarget)
                prefs.edit()
                    .putInt("wk_cnt:${wk}:${sportRule.id}", oldCnt)
                    .putBoolean("wk:${wk}:${sportRule.id}", oldCnt >= legacyTarget)
                    .apply()
                parsed + sportRule
            }
            saveRules(withSport)
            prefs.edit().putBoolean("migrated_sport_weekly_v1", true).apply()
            withSport
        } else {
            if (raw == null) saveRules(parsed)
            val fixedDefaults = if (!prefs.getBoolean("migrated_default_30min_daily_v1", false)) {
                val updated = parsed.map { r ->
                    if (r.name == "30 Minuten lernen" && r.days == setOf(1, 3, 5)) {
                        r.copy(days = (1..7).toSet())
                    } else {
                        r
                    }
                }
                if (updated != parsed) saveRules(updated)
                prefs.edit().putBoolean("migrated_default_30min_daily_v1", true).apply()
                updated
            } else {
                parsed
            }
            fixedDefaults
        }
    } catch (_: Exception) { emptyList() }

    private fun saveRules(rules: List<Rule>) {
        val array = JSONArray()
        rules.forEach { r ->
            array.put(
                JSONObject()
                    .put("id", r.id).put("name", r.name).put("days", JSONArray(r.days.toList()))
                    .put("kind", r.kind.name).put("time", r.timeMin).put("every", r.everyMin)
                    .put("from", r.fromMin).put("to", r.toMin)
                    .put("weeklyTarget", r.weeklyTarget.coerceIn(1, 14))
                    .put("createdDate", r.createdDate)
                    .put("oneTimeDate", r.oneTimeDate)
                    .put("archived", r.archived)
                    .put("optional", r.optional)
            )
        }
        prefs.edit().putString("rules", array.toString()).apply()
    }

    private fun starterExerciseCatalog(): List<Exercise> = listOf(
        Exercise("ex-pullups", "Klimmzüge", "Rücken", primaryMuscleId = "lats", secondaryMuscleIds = listOf("biceps"), kind = ExerciseKind.BODYWEIGHT, targetReps = 5),
        Exercise("ex-squats", "Kniebeugen", "Beine", primaryMuscleId = "quads", secondaryMuscleIds = listOf("glutes_max"), kind = ExerciseKind.BODYWEIGHT, targetReps = 15),
        Exercise("ex-rowing", "Rudern", "Rücken", primaryMuscleId = "back", kind = ExerciseKind.WEIGHT, targetWeightKg = 35f, targetReps = 10),
        Exercise("ex-shoulder-press", "Schulterdrücken", "Schultern", primaryMuscleId = "front_delts", kind = ExerciseKind.WEIGHT, targetWeightKg = 20f, targetReps = 10),
        Exercise("ex-deadlift", "Kreuzheben", "Rücken", primaryMuscleId = "lower_back", secondaryMuscleIds = listOf("hamstrings"), kind = ExerciseKind.WEIGHT, targetWeightKg = 50f, targetReps = 8),
        Exercise("ex-lunges", "Ausfallschritte", "Beine", primaryMuscleId = "quads", kind = ExerciseKind.BODYWEIGHT, targetReps = 12),
        Exercise("ex-dips", "Dips", "Arme", primaryMuscleId = "triceps", kind = ExerciseKind.BODYWEIGHT, targetReps = 10),
        Exercise("ex-plank", "Plank", "Bauch & Core", primaryMuscleId = "core", kind = ExerciseKind.TIMED, targetReps = 1, targetSeconds = 60),
        Exercise("ex-crunches", "Crunches", "Bauch & Core", primaryMuscleId = "abs", kind = ExerciseKind.BODYWEIGHT, targetReps = 20),
        Exercise("ex-calf-raises", "Wadenheben", "Waden", primaryMuscleId = "calves", kind = ExerciseKind.BODYWEIGHT, targetReps = 20),
        Exercise("ex-running", "Laufen", "Beine", primaryMuscleId = "legs", kind = ExerciseKind.CARDIO, targetSeconds = 1200),
        Exercise("ex-cycling", "Radfahren", "Beine", primaryMuscleId = "legs", kind = ExerciseKind.CARDIO, targetSeconds = 1800),
        Exercise("ex-row-erg", "Ruderergometer", "Rücken", primaryMuscleId = "back", kind = ExerciseKind.CARDIO, targetSeconds = 1200),
        Exercise("ex-swimming", "Schwimmen", "Ganzkörper", primaryMuscleId = "full_body", kind = ExerciseKind.CARDIO, targetSeconds = 1200),
        Exercise("ex-jump-rope", "Seilspringen", "Waden", primaryMuscleId = "calves", kind = ExerciseKind.CARDIO, targetSeconds = 600),
        Exercise("ex-burpees", "Burpees", "Ganzkörper", primaryMuscleId = "full_body", kind = ExerciseKind.BODYWEIGHT, targetReps = 12)
    )

    private fun loadExercises(): List<Exercise> {
        val loaded = try {
        val raw = prefs.getString("exercises_v1", null)
        if (raw == null) {
            val defaults = listOf(
                Exercise(
                    id = "ex-bench-press",
                    name = "Bankdrücken",
                    muscle = "Brust",
                    kind = ExerciseKind.WEIGHT,
                    description = "Klassische Grundübung für Brust, vordere Schulter und Trizeps auf der Flachbank.",
                    steps = listOf(
                        "Schulterblätter fest auf der Bank zusammenziehen und Füße stabil aufstellen.",
                        "Langhantel etwas breiter als schulterbreit greifen und kontrolliert bis zur unteren Brust absenken.",
                        "Explosiv nach oben drücken, ohne die Ellenbogen komplett durchzuschlagen."
                    ),
                    targetWeightKg = 60f,
                    targetReps = 8
                ),
                Exercise(
                    id = "ex-pushups",
                    name = "Liegestütze",
                    muscle = "Brust & Core",
                    kind = ExerciseKind.BODYWEIGHT,
                    description = "Saubere Liegestütze mit eigenem Körpergewicht und voller Körperspannung.",
                    steps = listOf(
                        "Hände knapp unterhalb der Schultern aufsetzen, Körper bildet eine gerade Linie.",
                        "Brust kontrolliert Richtung Boden senken, Ellenbogen ca. 45° zum Oberkörper.",
                        "Kraftvoll zurück in die Ausgangsposition drücken."
                    ),
                    targetReps = 20
                ),
                Exercise(
                    id = "ex-speed-pushups",
                    name = "Liegestütze auf Zeit",
                    muscle = "Kraftausdauer",
                    kind = ExerciseKind.TIMED,
                    description = "Möglichst viele saubere Liegestütze innerhalb eines festen Zeitfensters.",
                    steps = listOf(
                        "Timer starten und direkt in die Plank-Position gehen.",
                        "Gleichmäßiges Tempo halten, ohne die Körperspannung zu verlieren."
                    ),
                    targetReps = 25,
                    targetSeconds = 45
                )
            )
            saveExercises(defaults)
            defaults
        } else {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val sArr = o.optJSONArray("steps")
                val steps = if (sArr != null) {
                    (0 until sArr.length()).mapNotNull { idx -> sArr.optString(idx, "").takeIf { it.isNotBlank() } }
                } else emptyList()
                Exercise(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    muscle = o.optString("muscle", "Ganzkörper"),
                    primaryMuscleId = o.optString("primaryMuscleId", ""),
                    secondaryMuscleIds = o.optJSONArray("secondaryMuscleIds")?.let { arr ->
                        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                    } ?: emptyList(),
                    kind = runCatching { ExerciseKind.valueOf(o.optString("kind", "WEIGHT")) }.getOrDefault(ExerciseKind.WEIGHT),
                    description = o.optString("description", ""),
                    steps = steps,
                    mediaPath = o.optString("mediaPath", ""),
                    mediaIsVideo = o.optBoolean("mediaIsVideo", false),
                    targetWeightKg = o.optDouble("targetWeightKg", 40.0).toFloat(),
                    targetReps = o.optInt("targetReps", 10),
                    targetSeconds = o.optInt("targetSeconds", 45)
                )
            }
        }
    } catch (_: Exception) { emptyList() }
        if (prefs.getBoolean("seed_exercises_v31", false)) return loaded
        val knownNames = loaded.map { it.name.trim().lowercase(Locale.GERMAN) }.toSet()
        val additions = starterExerciseCatalog().filter { it.name.lowercase(Locale.GERMAN) !in knownNames }
        val merged = loaded + additions
        if (additions.isNotEmpty()) saveExercises(merged)
        prefs.edit().putBoolean("seed_exercises_v31", true).apply()
        return merged
    }

    private fun saveExercises(list: List<Exercise>) {
        val arr = JSONArray()
        list.forEach { ex ->
            arr.put(
                JSONObject()
                    .put("id", ex.id)
                    .put("name", ex.name)
                    .put("muscle", ex.muscle)
                    .put("primaryMuscleId", ex.primaryMuscleId)
                    .put("secondaryMuscleIds", JSONArray(ex.secondaryMuscleIds))
                    .put("kind", ex.kind.name)
                    .put("description", ex.description)
                    .put("steps", JSONArray(ex.steps))
                    .put("mediaPath", ex.mediaPath)
                    .put("mediaIsVideo", ex.mediaIsVideo)
                    .put("targetWeightKg", ex.targetWeightKg.toDouble())
                    .put("targetReps", ex.targetReps)
                    .put("targetSeconds", ex.targetSeconds)
            )
        }
        prefs.edit().putString("exercises_v1", arr.toString()).apply()
    }

    private fun loadExerciseLogs(): List<ExerciseLog> = try {
        val raw = prefs.getString("exercise_logs_v1", null) ?: return emptyList()
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ExerciseLog(
                id = o.getString("id"),
                exerciseId = o.getString("exerciseId"),
                date = o.getString("date"),
                weightKg = o.optDouble("weightKg", 0.0).toFloat(),
                reps = o.optInt("reps", 0),
                seconds = o.optInt("seconds", 0),
                workoutId = o.optString("workoutId", ""),
                distanceKm = o.optDouble("distanceKm", 0.0).toFloat(),
                sessionId = o.optString("sessionId", "")
            )
        }
    } catch (_: Exception) { emptyList() }

    private fun saveExerciseLogs(logs: List<ExerciseLog>) {
        val arr = JSONArray()
        logs.forEach { log ->
            arr.put(
                JSONObject()
                    .put("id", log.id)
                    .put("exerciseId", log.exerciseId)
                    .put("date", log.date)
                    .put("weightKg", log.weightKg.toDouble())
                    .put("reps", log.reps)
                    .put("seconds", log.seconds)
                    .put("workoutId", log.workoutId)
                    .put("distanceKm", log.distanceKm.toDouble())
                    .put("sessionId", log.sessionId)
            )
        }
        prefs.edit().putString("exercise_logs_v1", arr.toString()).apply()
    }

    private fun loadWorkouts(availableExercises: List<Exercise>): List<Workout> = try {
        val raw = prefs.getString("workouts_v1", null)
        if (raw == null) {
            val defaultIds = availableExercises.map { it.id }
            val defaults = if (defaultIds.isNotEmpty()) {
                listOf(
                    Workout(
                        id = "wk-default-1",
                        name = "Workout #1 · Oberkörper & Core",
                        exerciseIds = defaultIds,
                        note = "Basis-Routine"
                    )
                )
            } else {
                emptyList()
            }
            saveWorkouts(defaults)
            defaults
        } else {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val idsArr = o.optJSONArray("exerciseIds")
                val ids = if (idsArr != null) {
                    (0 until idsArr.length()).mapNotNull { idx -> idsArr.optString(idx, "").takeIf { it.isNotBlank() } }
                } else emptyList()
                Workout(
                    id = o.getString("id"),
                    name = o.optString("name", "Workout").ifBlank { "Workout" },
                    exerciseIds = ids,
                    note = o.optString("note", ""),
                    kind = runCatching { WorkoutKind.valueOf(o.optString("kind", "CLASSIC")) }.getOrDefault(WorkoutKind.CLASSIC),
                    durationSeconds = o.optInt("durationSeconds", 0),
                    amrapTargets = o.optJSONObject("amrapTargets")?.let { targets ->
                        targets.keys().asSequence().associateWith { targets.optInt(it, 1).coerceIn(1, 500) }
                    } ?: emptyMap(),
                    targetWeights = o.optJSONObject("targetWeights")?.let { values ->
                        values.keys().asSequence().associateWith { values.optDouble(it, 0.0).toFloat() }
                    } ?: emptyMap()
                )
            }
        }
    } catch (_: Exception) { emptyList() }

    private fun saveWorkouts(list: List<Workout>) {
        val arr = JSONArray()
        list.forEach { w ->
            arr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("name", w.name)
                    .put("exerciseIds", JSONArray(w.exerciseIds))
                    .put("note", w.note)
                    .put("kind", w.kind.name)
                    .put("durationSeconds", w.durationSeconds)
                    .put("amrapTargets", JSONObject().apply { w.amrapTargets.forEach { (id, reps) -> put(id, reps) } })
                    .put("targetWeights", JSONObject().apply { w.targetWeights.forEach { (id, kg) -> put(id, kg.toDouble()) } })
            )
        }
        prefs.edit().putString("workouts_v1", arr.toString()).apply()
    }

    @Suppress("DEPRECATION")
    private fun applyTransparentNavigationBar() {
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
    }

    override fun onPause() {
        super.onPause()
        // Like SharedPreferences: queued writes reach the database before the app may be killed.
        NPlannerStore.flush()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        NPlannerDriveBackup.applyPendingRestore(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            navigationBarStyle = androidx.activity.SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        applyTransparentNavigationBar()
        NPlannerAppearance.initialize(this)
        seedEditableWorkoutTemplates(this)
        // Room is now the primary and only user-data store.
        setContent {
            val ndot = FontFamily(androidx.compose.ui.text.font.Font(resId = R.font.ndot_47))
            // NType 82 is supplied separately as app/src/main/res/font/ntype_82.ttf.
            // Resolve dynamically so an absent file does not break compilation.
            val ntypeId = resources.getIdentifier("ntype_82", "font", packageName)
            val classicHeadings = if (ntypeId != 0) {
                FontFamily(androidx.compose.ui.text.font.Font(resId = ntypeId))
            } else FontFamily.Default
            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val effectiveDark = when (NPlannerAppearance.mode) {
                "light" -> false
                "dark" -> true
                else -> systemDark
            }
            // Single-activity app: snapshot-backed palette also works inside Canvas callbacks.
            LaunchedEffect(effectiveDark) { NPlannerAppearance.animatePalette(effectiveDark) }
            androidx.compose.runtime.SideEffect {
                @Suppress("DEPRECATION")
                window.statusBarColor = NPlannerAppearance.palette.background.toArgb()
                applyTransparentNavigationBar()
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    val lightBackground = NPlannerAppearance.palette.background.luminance() > .36f
                    isAppearanceLightStatusBars = lightBackground
                    isAppearanceLightNavigationBars = lightBackground
                }
            }
            // Read language here so all visible screens update without recreating the Activity.
            val language = NPlannerAppearance.language
            val localizedConfiguration = remember(language, androidx.compose.ui.platform.LocalConfiguration.current) {
                android.content.res.Configuration(resources.configuration).apply {
                    setLocale(java.util.Locale.forLanguageTag(language))
                }
            }
            CompositionLocalProvider(androidx.compose.ui.platform.LocalConfiguration provides localizedConfiguration) {
            MaterialTheme(
                colorScheme = if (effectiveDark) darkColorScheme(
                    primary = Red, secondary = White, background = Bg, surface = Panel,
                    onPrimary = Color.White, onSecondary = Bg, onBackground = White, onSurface = White,
                    surfaceVariant = Panel2, onSurfaceVariant = Muted, outline = Muted
                ) else lightColorScheme(
                    primary = Red, secondary = White, background = Bg, surface = Panel,
                    onPrimary = Color.White, onSecondary = Bg, onBackground = White, onSurface = White,
                    surfaceVariant = Panel2, onSurfaceVariant = Muted, outline = Muted
                ),
                typography = systemTypography()
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides White,
                    LocalClassicHeadings provides classicHeadings,
                    LocalNdot provides ndot
                ) {
                    NPlanner(ndot)
                }
            }
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun NPlanner(ndot: FontFamily) {
        val context = LocalContext.current
        val haptic = LocalHapticFeedback.current
        val feedbackView = LocalView.current
        var rules by remember { mutableStateOf(loadRules()) }
        var exercises by remember { mutableStateOf(loadExercises()) }
        var workouts by remember { mutableStateOf(loadWorkouts(exercises)) }
        var exerciseLogs by remember { mutableStateOf(loadExerciseLogs()) }
        var date by remember { mutableStateOf(LocalDate.now()) }
        var nowMin by remember { mutableIntStateOf(minuteOfDay()) }
        var tick by remember { mutableIntStateOf(0) }
        var addDialog by remember { mutableStateOf(false) }
        var editingRule by remember { mutableStateOf<Rule?>(null) }
        var dotHeadings by remember { mutableStateOf(prefs.getBoolean("use_ndot_headings", false)) }
        // Non-dot heading font: "ntype" (NType 82) or "literata" (Literata Light, OFL). Old value "grotesk" maps to Literata.
        var classicFont by remember { mutableStateOf(prefs.getString("classic_heading_font", "ntype") ?: "ntype") }
        val literata = remember { FontFamily(androidx.compose.ui.text.font.Font(resId = R.font.literata_light, weight = FontWeight.Light)) }
        var progressStyle by remember { mutableStateOf(prefs.getString("progress_style", "bars") ?: "bars") }
        var animateTodayCount by remember { mutableStateOf(prefs.getBoolean("animate_today_count", true)) }
        var rewardSounds by remember { mutableStateOf(prefs.getBoolean("reward_sounds", true)) }
        var constellationOffset by remember { mutableIntStateOf(prefs.getInt("constellation_offset", 0)) }
        var historyDots by remember { mutableStateOf(prefs.getString("history_style", "dots") == "dots") }
        var testMode by remember { mutableStateOf(prefs.getBoolean("test_mode_multi_weekly", false)) }
        var winterSnowMode by remember {
            mutableStateOf(WinterSnowMode.fromStored(prefs.getString(WINTER_SNOW_KEY, null)))
        }
        val seasons = remember { NpSeasonState(prefs) }

        LaunchedEffect(Unit) { while (true) { date = LocalDate.now(); nowMin = minuteOfDay(); delay(30_000) } }

        fun weekKey(rule: Rule, d: LocalDate = date) = "wk:${weekStartKey(d)}:${rule.id}"
        fun weekCountKey(rule: Rule, d: LocalDate = date) = "wk_cnt:${weekStartKey(d)}:${rule.id}"
        fun weeklyDayKey(rule: Rule, d: LocalDate = date) = "wk_day:${d}:${rule.id}"

        fun doneCount(rule: Rule, d: LocalDate = date): Int = when (rule.kind) {
            RuleKind.INTERVAL -> prefs.getInt("cnt:${d}:${rule.id}", 0).coerceIn(0, totalOf(rule))
            RuleKind.WEEKLY -> {
                val target = totalOf(rule)
                if (prefs.contains(weekCountKey(rule, d))) {
                    prefs.getInt(weekCountKey(rule, d), 0).coerceIn(0, target)
                } else if (prefs.getBoolean(weekKey(rule, d), false)) {
                    1
                } else {
                    0
                }
            }
            else -> if (prefs.getBoolean("done:${d}:${rule.id}", false)) 1 else 0
        }

        fun doneTodayForWeekly(rule: Rule, d: LocalDate = date): Boolean =
            prefs.getBoolean(weeklyDayKey(rule, d), false)

        fun oneTimeDue(rule: Rule): LocalDate? = rule.oneTimeDate.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        LaunchedEffect(date, rules) {
            val updated = rules.map { rule ->
                if (rule.kind != RuleKind.ONE_TIME || rule.archived) rule else {
                    val due = oneTimeDue(rule)
                    val completedOn = prefs.getString("one_time_done_date:${rule.id}", "").orEmpty().takeIf(String::isNotBlank)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    if (due != null && due.isBefore(date) && completedOn != null && completedOn.isBefore(date)) rule.copy(archived = true) else rule
                }
            }
            if (updated != rules) { rules = updated; saveRules(updated); tick++ }
        }
        val dailyRules = remember(rules, date, tick) {
            rules.filter { rule ->
                if (rule.archived || rule.kind == RuleKind.WEEKLY) false
                else if (rule.kind == RuleKind.ONE_TIME) oneTimeDue(rule)?.let { !date.isBefore(it) } == true
                else date.dayOfWeek.value in rule.days
            }.sortedWith(compareBy<Rule> { if (it.kind == RuleKind.ONE_TIME && oneTimeDue(it)?.isBefore(date) == true) 0 else 1 }.thenBy { sortKey(it) })
        }
        val weeklyRules = remember(rules) { rules.filter { it.kind == RuleKind.WEEKLY && !it.archived } }

        fun weeklyProgressThroughDay(rule: Rule, d: LocalDate): Int {
            val weekStart = d.minusDays((d.dayOfWeek.value - 1).toLong())
            return (0L..(d.dayOfWeek.value - 1).toLong())
                .count { offset -> prefs.getBoolean(weeklyDayKey(rule, weekStart.plusDays(offset)), false) }
                .coerceIn(0, totalOf(rule))
        }

        fun daySnapshot(d: LocalDate): DaySnapshot {
            val allDailyForDay = rules.filter { r ->
                r.kind != RuleKind.WEEKLY &&
                    (if (r.kind == RuleKind.ONE_TIME) {
                        val due = oneTimeDue(r)
                        val completedOn = prefs.getString("one_time_done_date:${r.id}", "").orEmpty()
                            .takeIf(String::isNotBlank)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        due != null && !d.isBefore(due) && (completedOn == null || !d.isAfter(completedOn))
                    } else d.dayOfWeek.value in r.days) &&
                    (r.createdDate.isBlank() || r.createdDate <= d.toString())
            }
            val mandatoryDailyForDay = allDailyForDay.filterNot { it.optional }
            val weeklyOnDay = if (d.isAfter(date)) emptyList() else rules.asSequence()
                .filter { it.kind == RuleKind.WEEKLY && (it.createdDate.isBlank() || it.createdDate <= d.toString()) }
                .mapNotNull { rule ->
                    val checked = doneTodayForWeekly(rule, d)
                    val paused = prefs.getBoolean("wk_skip:${d}:${rule.id}", false)
                    if (!checked && !paused && (d != date || rule.archived)) null
                    else CalendarWeeklyEntry(rule.id, rule.name, weeklyProgressThroughDay(rule, d),
                        totalOf(rule), checked, paused)
                }.toList()
            // Flexible weekly goals are shown as x/target in the day details, but they do
            // not decide whether the day itself is complete.
            val doneDaily = mandatoryDailyForDay.count { doneCount(it, d) >= totalOf(it) }
            return DaySnapshot(
                date = d,
                done = doneDaily,
                total = mandatoryDailyForDay.size,
                dailyRules = allDailyForDay,
                weeklyEntries = weeklyOnDay
            )
        }

        fun persistTodaySnapshot(d: LocalDate = date) {
            val snap = daySnapshot(d)
            val items = JSONArray()
            snap.dailyRules.forEach { r ->
                items.put(JSONArray().put(r.name).put(doneCount(r, d)).put(totalOf(r)).put(if (r.optional) 1 else 0))
            }
            snap.weeklyEntries.filter { it.checked || it.paused }.forEach { items.put(it.toSnapshotJson()) }
            val obj = JSONObject().put("done", snap.done).put("total", snap.total).put("items", items)
            prefs.edit().putString("snap:${d}", obj.toString()).apply()
        }

        fun freezeHistoryBeforeRuleChange() {
            val yesterday = date.minusDays(1)
            val dates = rules.mapNotNull { runCatching { LocalDate.parse(it.createdDate) }.getOrNull() }
            val earliest = dates.minOrNull() ?: return
            var d = maxOf(earliest, yesterday.minusYears(10))
            while (!d.isAfter(yesterday)) {
                val old = prefs.getString("snap:${d}", null)
                if (old == null) {
                    persistTodaySnapshot(d)
                } else {
                    // Enrich old aggregate-only snapshots, preserving their original totals.
                    val obj = runCatching { JSONObject(old) }.getOrNull()
                    if (obj != null && !obj.has("items")) {
                        val snap = daySnapshot(d)
                        val items = JSONArray()
                        snap.dailyRules.forEach { r ->
                            items.put(JSONArray().put(r.name).put(doneCount(r, d)).put(totalOf(r)).put(if (r.optional) 1 else 0))
                        }
                        snap.weeklyEntries.filter { it.checked || it.paused }.forEach { items.put(it.toSnapshotJson()) }
                        prefs.edit().putString("snap:${d}", obj.put("items", items).toString()).apply()
                    }
                }
                d = d.plusDays(1)
            }
        }

        fun readDayStatus(d: LocalDate): HistoryDay {
            if (d.isAfter(date)) return HistoryDay(d, DayCompletionState.NONE)
            val dayKey = d.toString()
            val daily by lazy(LazyThreadSafetyMode.NONE) {
                var done = 0
                var total = 0
                for (rule in rules) {
                    if (rule.optional || rule.kind == RuleKind.WEEKLY ||
                        (rule.createdDate.isNotBlank() && rule.createdDate > dayKey)) continue
                    val applies = if (rule.kind == RuleKind.ONE_TIME) {
                        val due = oneTimeDue(rule)
                        val completedOn = prefs.getString("one_time_done_date:${rule.id}", "").orEmpty()
                            .takeIf(String::isNotBlank)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        due != null && !d.isBefore(due) && (completedOn == null || !d.isAfter(completedOn))
                    } else d.dayOfWeek.value in rule.days
                    if (!applies) continue
                    total++
                    if (doneCount(rule, d) >= totalOf(rule)) done++
                }
                done to total
            }
            fun hasWeeklyCheck(excluded: Set<String> = emptySet()) = rules.any { rule ->
                rule.kind == RuleKind.WEEKLY && rule.id !in excluded &&
                    (rule.createdDate.isBlank() || rule.createdDate <= dayKey) && doneTodayForWeekly(rule, d)
            }
            fun state(done: Int, total: Int, weekly: Boolean) = HistoryDay(d, when {
                total > 0 && done >= total -> DayCompletionState.ALL
                done > 0 || weekly -> DayCompletionState.PARTIAL
                else -> DayCompletionState.NONE
            }, if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f)
            if (d.isBefore(date)) {
                val raw = prefs.getString("snap:$dayKey", null)
                if (raw != null) {
                    val status = runCatching {
                        val obj = JSONObject(raw)
                        val rows = obj.optJSONArray("items")
                        val savedWeeklyIds = mutableSetOf<String>()
                        var hasDailyRows = false
                        var weeklyChecked = false
                        var done = 0
                        var total = 0
                        for (i in 0 until (rows?.length() ?: 0)) {
                            val row = rows?.optJSONArray(i) ?: continue
                            val name = row.optString(0)
                            if (name.isBlank()) continue
                            val optional = row.optInt(3) == 1
                            val metadata = row.optJSONObject(4)
                            when {
                                metadata != null && metadata.optString("kind") == "weekly" -> {
                                    savedWeeklyIds.add(metadata.optString("id"))
                                    weeklyChecked = weeklyChecked || metadata.optBoolean("checked")
                                }
                                metadata == null && optional && name.endsWith(" (Wochenziel)") -> weeklyChecked = true
                                else -> {
                                    hasDailyRows = true
                                    if (!optional) {
                                        val target = row.optInt(2, 1)
                                        done += row.optInt(1).coerceAtMost(target)
                                        total += target
                                    }
                                }
                            }
                        }
                        if (!hasDailyRows) {
                            done = runCatching { obj.getInt("done") }.getOrElse { daily.first }
                            total = runCatching { obj.getInt("total") }.getOrElse { daily.second }
                        }
                        state(done, total, weeklyChecked || hasWeeklyCheck(savedWeeklyIds))
                    }.getOrNull()
                    if (status != null) return status
                }
            }
            return state(daily.first, daily.second, hasWeeklyCheck())
        }

        fun readDaySnapshot(d: LocalDate): DaySnapshot {
            val live = daySnapshot(d)
            if (d == date || d.isAfter(date)) return live
            val raw = prefs.getString("snap:${d}", null)
            if (raw != null) {
                val parsed = runCatching {
                    val o = JSONObject(raw)
                    val sDone = o.optInt("done", live.done)
                    val sTotal = o.optInt("total", live.total)
                    val arr = o.optJSONArray("items")
                    val items = mutableListOf<HistoricalTask>()
                    val weekly = mutableListOf<CalendarWeeklyEntry>()
                    val legacySuffix = " (Wochenziel)"
                    for (i in 0 until (arr?.length() ?: 0)) {
                        val item = arr?.optJSONArray(i) ?: continue
                        val name = item.optString(0)
                        if (name.isBlank()) continue
                        val count = item.optInt(1)
                        val target = item.optInt(2, 1)
                        val metadata = item.optJSONObject(4)
                        when {
                            metadata?.optString("kind") == "weekly" -> weekly.add(CalendarWeeklyEntry(
                                metadata.optString("id"), name, count, target,
                                metadata.optBoolean("checked"), metadata.optBoolean("paused")
                            ))
                            metadata == null && item.optInt(3) == 1 && name.endsWith(legacySuffix) -> {
                                val label = name.removeSuffix(legacySuffix)
                                val candidates = live.weeklyEntries.filter { it.name == label && it.checked }
                                weekly.add(CalendarWeeklyEntry(candidates.singleOrNull()?.id, label,
                                    count, target, checked = true, paused = false))
                            }
                            else -> items.add(HistoricalTask(name, count, target, item.optInt(3) == 1))
                        }
                    }
                    val knownIds = weekly.mapNotNull { it.id }.toSet()
                    val legacyNames = weekly.filter { it.id == null }.map { it.name }.toSet()
                    val additions = live.weeklyEntries.filter { it.id !in knownIds && it.name !in legacyNames }
                    val requiredItems = items.filterNot { it.optional }
                    val repairedDone = if (items.isNotEmpty()) requiredItems.sumOf { it.done.coerceAtMost(it.target) } else sDone
                    val repairedTotal = if (items.isNotEmpty()) requiredItems.sumOf { it.target } else sTotal
                    live.copy(done = repairedDone, total = repairedTotal, historicalTasks = items,
                        weeklyEntries = weekly + additions)
                }.getOrNull()
                if (parsed != null) return parsed
            }
            return live
        }

        fun weeklyPauseKey(rule: Rule) = "wk_skip:${date}:${rule.id}"

        fun isWeeklyPaused(rule: Rule): Boolean = prefs.getBoolean(weeklyPauseKey(rule), false)

        fun currentTodayProgress() = calculateTodayProgress(
            dailyRules, weeklyRules, { doneCount(it) }, { doneTodayForWeekly(it) }, ::isWeeklyPaused
        )

        fun fireFeedback(becameDone: Boolean, becameUndone: Boolean, dayFinished: Boolean = false) {
            val style = when {
                dayFinished -> HapticStyle.DAY_COMPLETE
                becameDone -> HapticStyle.TASK_DONE
                becameUndone -> HapticStyle.UNDO
                else -> return
            }
            triggerHaptic(context, haptic, style, feedbackView)
            if (rewardSounds && becameDone) NPlannerChime.play(context, currentTodayProgress().done, dayFinished)
        }

        fun toggleWeeklyPause(rule: Rule) {
            if (rule.kind != RuleKind.WEEKLY || rule.archived || doneTodayForWeekly(rule)) return
            val paused = isWeeklyPaused(rule)
            if (!paused && doneCount(rule) >= totalOf(rule)) return
            val wasComplete = currentTodayProgress().complete
            val editor = prefs.edit()
            if (paused) editor.remove(weeklyPauseKey(rule)) else editor.putBoolean(weeklyPauseKey(rule), true)
            editor.apply()
            persistTodaySnapshot(date)
            tick++
            fireFeedback(!paused, paused, !paused && !wasComplete && currentTodayProgress().complete)
        }

        fun stepWeeklyRule(rule: Rule, delta: Int) {
            if (isWeeklyPaused(rule)) return
            val wasDayComplete = currentTodayProgress().complete
            val target = totalOf(rule)
            val current = doneCount(rule)
            val checkedToday = doneTodayForWeekly(rule)
            val e = prefs.edit()

            if (testMode) {
                val next = (current + delta).coerceIn(0, target)
                if (next == current) return
                e.putInt(weekCountKey(rule), next)
                e.putBoolean(weekKey(rule), next >= target)
                if (delta > 0) {
                    e.putBoolean(weeklyDayKey(rule), true)
                } else if (next == 0) {
                    e.putBoolean(weeklyDayKey(rule), false)
                }
                e.apply()
                persistTodaySnapshot(date)
                tick++
                fireFeedback(
                    becameDone = delta > 0,
                    becameUndone = delta < 0,
                    dayFinished = delta > 0 && !wasDayComplete && currentTodayProgress().complete
                )
            } else {
                if (delta > 0 && !checkedToday && current < target) {
                    val next = (current + 1).coerceIn(0, target)
                    e.putInt(weekCountKey(rule), next)
                    e.putBoolean(weekKey(rule), next >= target)
                    e.putBoolean(weeklyDayKey(rule), true)
                    e.apply()
                    persistTodaySnapshot(date)
                    tick++
                    fireFeedback(
                        becameDone = true,
                        becameUndone = false,
                        dayFinished = !wasDayComplete && currentTodayProgress().complete
                    )
                } else if (delta < 0 && checkedToday && current > 0) {
                    val next = (current - 1).coerceIn(0, target)
                    e.putInt(weekCountKey(rule), next)
                    e.putBoolean(weekKey(rule), next >= target)
                    e.putBoolean(weeklyDayKey(rule), false)
                    e.apply()
                    persistTodaySnapshot(date)
                    tick++
                    fireFeedback(becameDone = false, becameUndone = true)
                }
            }
        }

        fun toggle(rule: Rule) {
            val e = prefs.edit()
            var becameDone = false
            var becameUndone = false
            when (rule.kind) {
                RuleKind.INTERVAL -> {
                    val c = doneCount(rule)
                    val total = totalOf(rule)
                    val next = if (c >= total) c - 1 else c + 1
                    e.putInt("cnt:${date}:${rule.id}", next)
                    becameDone = next > c
                    becameUndone = next < c
                }
                RuleKind.WEEKLY -> {
                    val checkedToday = doneTodayForWeekly(rule)
                    stepWeeklyRule(rule, if (checkedToday) -1 else 1)
                    return
                }
                else -> {
                    val wasDone = doneCount(rule) >= totalOf(rule)
                    e.putBoolean("done:${date}:${rule.id}", !wasDone)
                    if (rule.kind == RuleKind.ONE_TIME) e.putString("one_time_done_date:${rule.id}", if (!wasDone) date.toString() else "")
                    becameDone = !wasDone
                    becameUndone = wasDone
                }
            }
            val wasDayComplete = currentTodayProgress().complete
            e.apply()
            persistTodaySnapshot(date)
            tick++
            val dayFinished = becameDone && !wasDayComplete && currentTodayProgress().complete
            fireFeedback(becameDone, becameUndone, dayFinished)
        }

        fun deleteRule(ruleId: String) {
            triggerHaptic(context, haptic, HapticStyle.DELETE, feedbackView)
            freezeHistoryBeforeRuleChange()
            rules = rules.filterNot { it.id == ruleId }
            saveRules(rules)
            persistTodaySnapshot(date)
            tick++
        }

        val pagerState = rememberPagerState(pageCount = { 4 })
        val pageScrollStates = remember { List(4) { ScrollState(0) } }
        val scope = rememberCoroutineScope()
        var pageOrder by remember { mutableStateOf(listOf(0, 1, 2, 3)) }
        val navCompact by remember { derivedStateOf { val logical=pageOrder.getOrElse(pagerState.currentPage){pagerState.currentPage}.coerceIn(0,3); pageScrollStates[logical].value > 56 } }
        var directTarget by remember { mutableStateOf<Int?>(null) }
        var navigationJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

        fun selectPage(target: Int) {
            if (target !in 0..3) return
            if (navigationJob?.isActive != true && pageOrder[pagerState.currentPage] == target) return
            val previous = navigationJob
            navigationJob = scope.launch {
                previous?.cancel()
                previous?.join()
                val source = pagerState.currentPage
                if (source == target) return@launch
                directTarget = target
                val adjacent = source + if (target > source) 1 else -1
                // Only source and target can become visible, even for Today -> Settings.
                pageOrder = listOf(0, 1, 2, 3).toMutableList().apply {
                    this[adjacent] = target
                    this[target] = adjacent
                }
                try {
                    pagerState.animateScrollToPage(adjacent,
                        animationSpec = tween(220, easing = FastOutSlowInEasing))
                } finally {
                    val logicalPage = pageOrder[pagerState.currentPage]
                    androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
                        pageOrder = listOf(0, 1, 2, 3)
                        pagerState.requestScrollToPage(logicalPage)
                        directTarget = null
                    }
                }
            }
        }

        @Composable
        fun PageContent(p: Int) {
            CompositionLocalProvider(LocalPageScroll provides pageScrollStates[p]) {
                    when (p) {
                        0 -> TodayScreen(
                            ndot = ndot,
                            date = date,
                            rules = dailyRules,
                            weekly = weeklyRules,
                            count = ::doneCount,
                            doneTodayWeekly = { doneTodayForWeekly(it) },
                            pausedTodayWeekly = ::isWeeklyPaused,
                            onToggleWeeklyPause = ::toggleWeeklyPause,
                            testMode = testMode,
                            onStepWeeklyRule = ::stepWeeklyRule,
                            onToggle = ::toggle,
                            nowMin = nowMin,
                            progressStyle = seasons.gauge(date)?.styleKey ?: progressStyle,
                            constellation = constellationFor(date, constellationOffset),
                            flower = flowerFor(date, constellationOffset),
                            animateCount = animateTodayCount,
                            tick = tick
                        )
                        1 -> HistoryScreen(
                            ndot = ndot,
                            today = date,
                            historyDots = historyDots,
                            statusFor = ::readDayStatus,
                            historyRules = rules,
                            snapshotFor = ::readDaySnapshot,
                            doneCountFor = ::doneCount,
                            onHapticTick = { triggerHaptic(context, haptic, HapticStyle.TICK) },
                            tick = tick
                        )
                        2 -> TrainingScreen(
                            ndot = ndot,
                            today = date,
                            workouts = workouts,
                            exercises = exercises,
                            logs = exerciseLogs,
                            onCreateWorkout = { newWorkout ->
                                workouts = workouts + newWorkout
                                saveWorkouts(workouts)
                                triggerHaptic(context, haptic, HapticStyle.TASK_DONE)
                            },
                            onUpdateWorkout = { updated ->
                                workouts = workouts.map { if (it.id == updated.id) updated else it }
                                saveWorkouts(workouts)
                                triggerHaptic(context, haptic, HapticStyle.TICK)
                            },
                            onDeleteWorkout = { workoutId ->
                                workouts = workouts.filterNot { it.id == workoutId }
                                saveWorkouts(workouts)
                                triggerHaptic(context, haptic, HapticStyle.UNDO)
                            },
                            onAddExercise = { newEx, targetWorkoutId ->
                                exercises = exercises + newEx
                                saveExercises(exercises)
                                if (targetWorkoutId != null) {
                                    workouts = workouts.map { w ->
                                        if (w.id == targetWorkoutId && newEx.id !in w.exerciseIds) {
                                            w.copy(exerciseIds = w.exerciseIds + newEx.id)
                                        } else w
                                    }
                                    saveWorkouts(workouts)
                                }
                                triggerHaptic(context, haptic, HapticStyle.TASK_DONE)
                            },
                            onUpdateExercise = { updated ->
                                exercises = exercises.map { existing -> if (existing.id == updated.id) updated else existing }
                                saveExercises(exercises)
                            },
                            onImportExercises = { imported, targetWorkoutId ->
                                exercises = exercises + imported
                                saveExercises(exercises)
                                if (targetWorkoutId != null) {
                                    val newIds = imported.map { it.id }
                                    workouts = workouts.map { w ->
                                        if (w.id == targetWorkoutId) {
                                            w.copy(exerciseIds = (w.exerciseIds + newIds).distinct())
                                        } else w
                                    }
                                    saveWorkouts(workouts)
                                }
                                triggerHaptic(context, haptic, HapticStyle.TASK_DONE)
                            },
                            onDeleteExercise = { exId ->
                                exercises.find { it.id == exId }?.mediaPath?.takeIf { it.isNotBlank() }?.let { path ->
                                    runCatching { File(path).delete() }
                                }
                                exercises = exercises.filterNot { it.id == exId }
                                saveExercises(exercises)
                                workouts = workouts.map { w -> w.copy(exerciseIds = w.exerciseIds.filterNot { it == exId }) }
                                saveWorkouts(workouts)
                                exerciseLogs = exerciseLogs.filterNot { it.exerciseId == exId }
                                saveExerciseLogs(exerciseLogs)
                                triggerHaptic(context, haptic, HapticStyle.UNDO)
                            },
                            onLogSet = { newLog ->
                                val session = NPlannerStore.get(context)
                                val activeId = session.getString("active_workout", null)
                                if (newLog.workoutId.isNotBlank() && newLog.workoutId == activeId) {
                                    val runId = session.getString("classic_run_id", null)
                                        ?: UUID.randomUUID().toString().also {
                                            session.edit().putString("classic_run_id", it).apply()
                                        }
                                    val existing = if (newLog.sessionId.isNotBlank()) {
                                        exerciseLogs.firstOrNull {
                                            it.id == newLog.id && it.sessionId == runId &&
                                                it.workoutId == activeId && it.exerciseId == newLog.exerciseId
                                        }
                                    } else null
                                    if (newLog.sessionId.isBlank() || (newLog.sessionId == runId && existing != null)) {
                                        val saved = existing?.copy(
                                            weightKg = newLog.weightKg, reps = newLog.reps,
                                            seconds = newLog.seconds, distanceKm = newLog.distanceKm
                                        ) ?: newLog.copy(sessionId = runId)
                                        exerciseLogs = if (existing == null) exerciseLogs + saved else
                                            exerciseLogs.map { if (it.id == saved.id) saved else it }
                                        saveExerciseLogs(exerciseLogs)
                                        // A correction to an older set must not replace the latest defaults.
                                        if (exerciseLogs.lastOrNull { it.exerciseId == saved.exerciseId }?.id == saved.id) {
                                            exercises = exercises.map { ex ->
                                                if (ex.id != saved.exerciseId) ex else ex.copy(
                                                    targetWeightKg = if (ex.kind == ExerciseKind.WEIGHT) saved.weightKg else ex.targetWeightKg,
                                                    targetReps = if (saved.reps > 0) saved.reps else ex.targetReps,
                                                    targetSeconds = if (saved.seconds > 0) saved.seconds else ex.targetSeconds
                                                )
                                            }
                                            saveExercises(exercises)
                                        }
                                        triggerHaptic(context, haptic, HapticStyle.TASK_DONE)
                                    }
                                }
                            },
                            onEditCompletedLog = { corrected ->
                                exerciseLogs = exerciseLogs.map { old ->
                                    if (old.id == corrected.id && old.sessionId == corrected.sessionId &&
                                        old.workoutId == corrected.workoutId && old.exerciseId == corrected.exerciseId)
                                        old.copy(weightKg = corrected.weightKg, reps = corrected.reps,
                                            seconds = corrected.seconds, distanceKm = corrected.distanceKm)
                                    else old
                                }
                                saveExerciseLogs(exerciseLogs)
                            },
                            onDeleteSessionLogs = { ids ->
                                val affected = exerciseLogs.filter { it.id in ids }.map { it.exerciseId }.toSet()
                                exerciseLogs = exerciseLogs.filterNot { it.id in ids }
                                saveExerciseLogs(exerciseLogs)
                                exercises = exercises.map { ex ->
                                    val latest = exerciseLogs.lastOrNull { it.exerciseId == ex.id }
                                    if (ex.id !in affected || latest == null) ex else ex.copy(
                                        targetWeightKg = if (ex.kind == ExerciseKind.WEIGHT) latest.weightKg else ex.targetWeightKg,
                                        targetReps = latest.reps.takeIf { it > 0 } ?: ex.targetReps,
                                        targetSeconds = latest.seconds.takeIf { it > 0 } ?: ex.targetSeconds
                                    )
                                }
                                saveExercises(exercises)
                            },
                            onDeleteLog = { logId ->
                                exerciseLogs = exerciseLogs.filterNot { it.id == logId }
                                saveExerciseLogs(exerciseLogs)
                                triggerHaptic(context, haptic, HapticStyle.UNDO)
                            },
                            onReorderWorkouts = { ids ->
                                val byId = workouts.associateBy { it.id }
                                workouts = ids.mapNotNull { byId[it] } + workouts.filterNot { it.id in ids }
                                saveWorkouts(workouts)
                            },
                            onHapticTick = { triggerHaptic(context, haptic, HapticStyle.TICK) }
                        )
                        else -> SetupScreen(
                            ndot = ndot,
                            rules = rules.filterNot { it.archived },
                            headingFont = if (dotHeadings) "ndot" else if (classicFont == "ntype") "ntype" else "literata",
                            onHeadingFontChange = { font ->
                                val changed = (if (dotHeadings) "ndot" else classicFont) != font
                                dotHeadings = font == "ndot"
                                if (font != "ndot") classicFont = font
                                prefs.edit().putBoolean("use_ndot_headings", dotHeadings)
                                    .putString("classic_heading_font", classicFont).apply()
                                if (changed) triggerHaptic(context, haptic, HapticStyle.TICK, feedbackView)
                            },
                            progressStyle = progressStyle,
                            animateCount = animateTodayCount,
                            rewardSounds = rewardSounds,
                            constellation = constellationFor(date, constellationOffset),
                            flower = flowerFor(date, constellationOffset),
                            onConstellationShift = { shuffle ->
                                // Next = +1; shuffle = a jump that changes both today's constellation and today's flower.
                                var delta = 1
                                if (shuffle) do { delta = kotlin.random.Random.nextInt(1, npConstellations.size) } while (delta % npFlowers.size == 0)
                                constellationOffset += delta
                                prefs.edit().putInt("constellation_offset", constellationOffset).apply()
                                triggerHaptic(context, haptic, HapticStyle.TICK, feedbackView)
                            },
                            onRewardSoundsChange = { enabled ->
                                rewardSounds = enabled
                                prefs.edit().putBoolean("reward_sounds", enabled).apply()
                                triggerHaptic(context, haptic, HapticStyle.TICK, feedbackView)
                                if (enabled) NPlannerChime.play(context, 1, false)
                            },
                            onAnimateCountChange = { enabled ->
                                animateTodayCount = enabled
                                prefs.edit().putBoolean("animate_today_count", enabled).apply()
                                triggerHaptic(context, haptic, HapticStyle.TICK, feedbackView)
                            },
                            onProgressStyleChange = { style ->
                                val changed = progressStyle != style
                                progressStyle = style
                                prefs.edit().putString("progress_style", style).apply()
                                if (changed) triggerHaptic(context, haptic, HapticStyle.TICK, feedbackView)
                            },
                            historyDots = historyDots,
                            onHistoryStyleChange = { useDots ->
                                val changed = historyDots != useDots
                                historyDots = useDots
                                prefs.edit().putString("history_style", if (useDots) "dots" else "calendar").apply()
                                if (changed) triggerHaptic(context, haptic, HapticStyle.TICK, feedbackView)
                            },
                            winterSnowMode = winterSnowMode,
                            seasons = seasons,
                            onWinterSnowModeChange = { mode ->
                                if (winterSnowMode != mode) {
                                    winterSnowMode = mode
                                    prefs.edit().putString(WINTER_SNOW_KEY, mode.name).apply()
                                }
                            },
                            testMode = testMode,
                            onTestModeChange = { enabled ->
                                val changed = testMode != enabled
                                testMode = enabled
                                prefs.edit().putBoolean("test_mode_multi_weekly", enabled).apply()
                                if (changed) triggerHaptic(context, haptic, HapticStyle.TICK, feedbackView)
                            },
                            onMove = { from, to ->
                                // Indizes beziehen sich auf die sichtbare Liste ohne archivierte Aufgaben.
                                val visible = rules.filterNot { it.archived }
                                val fromIdx = visible.getOrNull(from)?.let { r -> rules.indexOfFirst { it.id == r.id } } ?: -1
                                val toIdx = visible.getOrNull(to)?.let { r -> rules.indexOfFirst { it.id == r.id } } ?: -1
                                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                                    rules = rules.toMutableList().also {
                                        val item = it.removeAt(fromIdx)
                                        it.add(toIdx, item)
                                    }
                                    saveRules(rules)
                                    triggerHaptic(context, haptic, HapticStyle.TICK)
                                }
                            },
                            onEdit = { rule ->
                                triggerHaptic(context, haptic, HapticStyle.TICK)
                                editingRule = rule
                            },
                            onAdd = {
                                triggerHaptic(context, haptic, HapticStyle.TICK)
                                addDialog = true
                            }
                        )
                    }
            }
        }

        val canBlurNav = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && feedbackView.isHardwareAccelerated
        val navBackdrop = rememberGraphicsLayer()
        var backdropOrigin by remember { mutableStateOf(Offset.Zero) }
        CompositionLocalProvider(
            LocalDotHeadings provides dotHeadings,
            LocalClassicHeadings provides if (classicFont != "ntype") literata else LocalClassicHeadings.current
        ) {
            Box(Modifier.fillMaxSize().background(Bg)) {
                HorizontalPager(
                    state = pagerState,
                    key = { slot -> pageOrder[slot] },
                    beyondViewportPageCount = 1,
                    userScrollEnabled = directTarget == null,
                    modifier = Modifier.fillMaxSize().then(
                        if (canBlurNav) Modifier
                            .onGloballyPositioned { backdropOrigin = it.positionInRoot() }
                            .drawWithContent {
                                navBackdrop.record { this@drawWithContent.drawContent() }
                                drawLayer(navBackdrop)
                            }
                            .background(Bg)
                        else Modifier
                    )
                ) { slot ->
                    PageContent(pageOrder[slot])
                }
                // Several effects can run at once, e.g. snow and New Year's fireworks.
                seasons.overlays(date).forEach { season ->
                    NpSeasonOverlay(season, glyphStyle = dotHeadings, modifier = Modifier.align(Alignment.TopCenter))
                }
                if (winterSnowMode.showsSnow(date)) {
                    WinterSnowOverlay(
                        glyphStyle = dotHeadings,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
                GlyphNav(
                    pagerState = pagerState,
                    directTarget = directTarget,
                    compact = navCompact,
                    backdrop = if (canBlurNav) navBackdrop else null,
                    backdropOrigin = { backdropOrigin },
                    select = ::selectPage,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            NPlannerUpdatePrompt()

            if (addDialog || editingRule != null) NewTaskDialog(
                ndot = ndot,
                initialRule = editingRule,
                onDismiss = {
                    addDialog = false
                    editingRule = null
                },
                onDelete = editingRule?.let { r -> {
                    deleteRule(r.id)
                    addDialog = false
                    editingRule = null
                } },
                onSave = { rule ->
                    freezeHistoryBeforeRuleChange()
                    rules = if (editingRule == null) {
                        rules + rule.copy(createdDate = date.toString())
                    } else {
                        rules.map { existing -> if (existing.id == rule.id) rule else existing }
                    }
                    saveRules(rules)
                    persistTodaySnapshot(date)
                    tick++
                    triggerHaptic(context, haptic, HapticStyle.CONFIRM, feedbackView)
                    addDialog = false
                    editingRule = null
                }
            )
        }
    }
}

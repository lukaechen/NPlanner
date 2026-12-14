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
import androidx.compose.ui.layout.layout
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

private val Bg get() = NPlannerAppearance.palette.background
private val Panel get() = NPlannerAppearance.palette.panel
private val Panel2 get() = NPlannerAppearance.palette.panel2
private val White get() = NPlannerAppearance.palette.foreground
private val Muted get() = NPlannerAppearance.palette.muted
private val Red get() = NPlannerAppearance.palette.accent

private const val NPLANNER_VERSION = "0.99.8"
private const val FIRST_HISTORY_YEAR = 2026
private const val WINTER_SNOW_KEY = "winter_snow_mode"

private enum class WinterSnowMode {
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

private data class MuscleOption(val id: String, private val rawLabel: String, val rawCategory: String) {
    val label: String get() = npMuscleLabel(rawLabel)
    val category: String get() = npMuscleLabel(rawCategory)
}

private val muscleCatalogue = listOf(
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

private fun muscleName(id: String): String = muscleCatalogue.firstOrNull { it.id == id }?.label ?: id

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
private fun systemTypography(): Typography {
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

private val LocalDotHeadings = compositionLocalOf { false }
private val LocalClassicHeadings = compositionLocalOf<FontFamily> { FontFamily.Default }
private val LocalNdot = compositionLocalOf<FontFamily> { FontFamily.Default }
private val LocalPageScroll = compositionLocalOf<ScrollState?> { null }

// ---------- Zeit- und Regel-Helfer ----------

private fun fmt(min: Int): String = String.format(npLocale(), "%02d:%02d", min / 60, min % 60)

private fun fmtKg(kg: Float): String =
    if (kg % 1f == 0f) npString(R.string.np_370a3b22c813 , kg.toInt()) else String.format(npLocale(), npString(R.string.np_907d342d4ac0), kg)

private fun minuteOfDay(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

private fun everyLabel(min: Int): String = when {
    min < 60 -> npString(R.string.np_0e961ac28402 , min)
    min % 60 == 0 -> npString(R.string.np_e36d2e63597b , min / 60)
    else -> npString(R.string.np_96c878b2e330 , min / 60, min % 60)
}

private fun Rule.slots(): List<Int> {
    val step = everyMin.coerceAtLeast(15)
    val list = ArrayList<Int>()
    var t = fromMin
    while (t <= toMin && list.size < 48) { list.add(t); t += step }
    return if (list.isEmpty()) listOf(fromMin) else list
}

private fun totalOf(r: Rule): Int = when (r.kind) {
    RuleKind.INTERVAL -> r.slots().size
    RuleKind.WEEKLY -> r.weeklyTarget.coerceIn(1, 14)
    else -> 1
}

private fun nextTime(r: Rule, done: Int): Int? = when (r.kind) {
    RuleKind.FIXED -> if (done < 1) r.timeMin else null
    RuleKind.INTERVAL -> r.slots().getOrNull(done)
    else -> null
}

private fun sortKey(r: Rule): Int = when (r.kind) {
    RuleKind.FIXED -> r.timeMin
    RuleKind.INTERVAL -> r.fromMin
    else -> 100_000
}

private fun scheduleLabel(r: Rule): String {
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

private fun exerciseKindLabel(kind: ExerciseKind): String = when (kind) {
    ExerciseKind.WEIGHT -> npString(R.string.np_b80121b7ef4f)
    ExerciseKind.BODYWEIGHT -> npString(R.string.np_f75cff63870c)
    ExerciseKind.TIMED -> npString(R.string.np_8ab99e35cd2b)
    ExerciseKind.CARDIO -> npString(R.string.np_eb013efc32e2)
    ExerciseKind.AMRAP -> npString(R.string.np_60adbb887847)
}

private fun exerciseSummary(ex: Exercise): String = when (ex.kind) {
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

private fun logSummary(ex: Exercise, log: ExerciseLog): String = when (ex.kind) {
    ExerciseKind.CARDIO -> npString(R.string.np_25c1be96314d , log.seconds / 60, log.seconds % 60) +
        if (log.distanceKm > 0f) " · ${fmtKg(log.distanceKm).replace(npString(R.string.np_77c51fce099a), npString(R.string.np_f50a8a12533c))}" else ""
    ExerciseKind.AMRAP -> npString(R.string.np_34d251f16f5b , log.reps, log.seconds / 60)
    ExerciseKind.WEIGHT -> npString(R.string.np_7e719873d064 , fmtKg(log.weightKg), log.reps)
    ExerciseKind.BODYWEIGHT -> npString(R.string.np_6a8982ba88d0 , log.reps)
    ExerciseKind.TIMED -> if (log.reps > 1) npString(R.string.np_81648b7f9994 , log.reps, log.seconds) else npString(R.string.np_7f854c57c3cb , log.seconds)
}

private fun weekStartKey(d: LocalDate): String =
    d.minusDays((d.dayOfWeek.value - 1).toLong()).toString()

private fun triggerHaptic(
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
private fun npActionWithHaptics(style: HapticStyle, onClick: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val feedback = LocalHapticFeedback.current
    val view = LocalView.current
    return {
        triggerHaptic(context, feedback, style, view)
        onClick()
    }
}

// ---------- NPlanner Exercise JSON Format (NPEF-1) & KI-Prompt ----------

private const val NPEF_FORMAT_ID = "nplanner.exercise.v1"

private fun buildAiExercisePrompt(): String = """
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

private fun parseNpefExercises(rawInput: String): Result<List<Exercise>> = runCatching {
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

private fun exportNpefJson(exercises: List<Exercise>): String {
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
        var progressStyle by remember { mutableStateOf(prefs.getString("progress_style", "bars") ?: "bars") }
        var animateTodayCount by remember { mutableStateOf(prefs.getBoolean("animate_today_count", true)) }
        var rewardSounds by remember { mutableStateOf(prefs.getBoolean("reward_sounds", true)) }
        var constellationOffset by remember { mutableIntStateOf(prefs.getInt("constellation_offset", 0)) }
        var historyDots by remember { mutableStateOf(prefs.getString("history_style", "dots") == "dots") }
        var testMode by remember { mutableStateOf(prefs.getBoolean("test_mode_multi_weekly", false)) }
        var winterSnowMode by remember {
            mutableStateOf(WinterSnowMode.fromStored(prefs.getString(WINTER_SNOW_KEY, null)))
        }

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
                            progressStyle = progressStyle,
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
                            useDotHeadings = dotHeadings,
                            onHeadingStyleChange = { enabled ->
                                val changed = dotHeadings != enabled
                                dotHeadings = enabled
                                prefs.edit().putBoolean("use_ndot_headings", enabled).apply()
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
        CompositionLocalProvider(LocalDotHeadings provides dotHeadings) {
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

private data class HistoricalTask(val name: String, val done: Int, val target: Int, val optional: Boolean)

private data class CalendarWeeklyEntry(
    val id: String?, val name: String, val count: Int, val target: Int,
    val checked: Boolean, val paused: Boolean
) {
    fun toSnapshotJson(): JSONArray = JSONArray().put(name).put(count).put(target).put(1).put(
        JSONObject().put("kind", "weekly").put("id", id).put("checked", checked).put("paused", paused)
    )
}

private data class DaySnapshot(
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
private data class HistoryDay(val date: LocalDate, val state: DayCompletionState, val ratio: Float = 0f) {
    val level: Int get() = when (state) {
        DayCompletionState.ALL -> 4
        DayCompletionState.NONE -> 0
        DayCompletionState.PARTIAL -> when { ratio >= .67f -> 3; ratio >= .34f -> 2; else -> 1 }
    }
}

/** Five-step monochrome ramp: nothing done (0) up to all required goals (4). Red stays reserved for today. */
private fun historyLevelColor(level: Int): Color = when (level) {
    4 -> White
    // Partial days stay clearly below white, so complete days stand out.
    3 -> npNeutral(0xFF828282)
    2 -> npNeutral(0xFF5E5E5E)
    1 -> npNeutral(0xFF404040)
    else -> npNeutral(0xFF2B2B2B)
}

private enum class DayCompletionState { ALL, PARTIAL, NONE }

@Composable
private fun DisplayTitle(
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
private fun DisplayCount(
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
private fun CountWheelNumber(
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
private fun Screen(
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
private fun FloatingNavScrollClearance() {
    // Scrollable space, never a fixed strip over the page.
    val systemBottom = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    Spacer(Modifier.height(maxOf(24.dp, systemBottom + 8.dp) + 62.dp + 12.dp))
}

private data class TodayProgress(val done: Int, val total: Int) {
    val complete: Boolean get() = total > 0 && done == total
}

// Only the mandatory entries shown in Today's progress count towards its celebration.
// A weekly goal requires today's checkmark, not completion of the whole week.
private fun calculateTodayProgress(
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
private fun TodayScreen(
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
            "stars", "plant" -> {
                if (progressStyle == "stars") ProgressConstellation(doneToday, totalToday, ndot, animateCount, constellation)
                else ProgressPlant(doneToday, totalToday, ndot, animateCount, flower)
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
private fun ProgressBars(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean) {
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
private val NpFollowSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

/** 0 to 1 after each newly finished goal (1 = idle); drives a short glow on the new piece of progress. */
@Composable
private fun rememberStepGlow(done: Int): Animatable<Float, AnimationVector1D> {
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
private fun rememberGoalProgress(done: Int, total: Int): Pair<Animatable<Float, AnimationVector1D>, Animatable<Float, AnimationVector1D>> {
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
private fun GoalProgressHeader(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
        DisplayCount(done, total, ndot, NpType.Hero, animate = animateCount)
        Text(if (total > 0 && done >= total) npString(R.string.np_595b69683dcf) else npString(R.string.np_71f43d0f0475), color = Muted,
            fontFamily = FontFamily.Default, fontSize = NpType.Caption, letterSpacing = 2.sp, modifier = Modifier.padding(bottom = 6.dp))
    }
}

/** Index of today's constellation; [offset] comes from the developer options (next / shuffle). */
private fun constellationFor(date: LocalDate, offset: Int): Int = Math.floorMod(date.toEpochDay() + offset, npConstellations.size.toLong()).toInt()

/** Nothing-style dotted line: small dots every few dp instead of a solid stroke. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.dottedLine(color: Color, from: Offset, to: Offset, radius: Float, gap: Float,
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
private fun ProgressConstellation(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean, constellation: Int) {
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
private fun easeOutBack(t: Float): Float { val x = t - 1f; return 1f + 2.70158f * x * x * x + 1.70158f * x * x }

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

private fun flowerFor(date: LocalDate, offset: Int): Int = Math.floorMod(date.toEpochDay() + offset, npFlowers.size.toLong()).toInt()

/** Flower head at [head]; Ndot draws it from dots, NType with filled shapes. [bloom]/[inner] run 0..1 while opening. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFlowerHead(kind: Int, head: Offset, bloom: Float, inner: Float, sway: Float,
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
private fun ProgressPlant(done: Int, total: Int, ndot: FontFamily, animateCount: Boolean, flower: Int) {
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
private fun EmptyState(text: String, modifier: Modifier = Modifier) {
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
private fun ProgressOrbit(done: Int, total: Int, status: String, ndot: FontFamily, animateCount: Boolean = false) {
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
private fun CheckCircle(checked: Boolean, optional: Boolean = false) {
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
private fun TaskRow(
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
private fun WeeklyCard(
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
private fun WeeklyRow(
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
private fun WeeklyActionButton(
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
private fun WeeklyStepGlyph(ink: Color, plus: Boolean) {
    Canvas(Modifier.size(16.dp)) {
        val stroke = 1.8.dp.toPx()
        drawLine(ink, Offset(size.width * .20f, center.y), Offset(size.width * .80f, center.y), stroke, StrokeCap.Round)
        if (plus) drawLine(ink, Offset(center.x, size.height * .20f), Offset(center.x, size.height * .80f), stroke, StrokeCap.Round)
    }
}

// ---------- Rueckblick (Monat & Jahr: stumpfe 365-Punkte-Matrix im Punkte-Modus) ----------

@Composable
private fun HistoryScreen(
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
    }
}

@Composable
private fun MonthDayCell(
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
private fun YearMonthCard(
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
private fun MiniYearStat(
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
private fun HistoryLegend() {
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
private fun DayDetailCard(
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

// ---------- Workouts, Uebungen & Rekorde (Reiter 3) ----------

private fun suggestWorkoutName(existing: List<Workout>, selectedExercises: List<Exercise>): String {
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

private fun bestRecordText(ex: Exercise, logs: List<ExerciseLog>): Pair<String, String>? {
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
private fun ExerciseKindIcon(kind: ExerciseKind) {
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
private fun TrainingScreen(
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
    onHapticTick: () -> Unit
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
        resultPrefs.all.entries.filter { it.key.startsWith("amrap_session:") }
            .mapNotNull { runCatching { JSONObject(it.value as String) }.getOrNull() }
            .sortedByDescending { it.optLong("endedAt") }
    }
    var showAllPast by remember { mutableStateOf(false) }
    val pastWorkouts = remember(resultRevision, logs, workouts) {
        val stored = resultPrefs.all.filterKeys { it.startsWith("workout_session:") }.values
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
        resultPrefs.all.filterKeys { it.startsWith("workout_template:") }.forEach { (key, raw) ->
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
        PhoneSetFlow(sessionPrefs, restoreRest = activeWorkoutSessionId != null)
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
            resultPrefs.edit().putString("workout_session:${classicRunId}", result.toString()).apply()
            resultRevision++
            selectedWorkoutResult = result
        }
        amrapWorkoutId = null
        sessionPrefs.edit().remove("amrap_workout").apply()
        activeWorkoutSessionId = null
        sessionStartedAt = 0L
        restDeadline = 0L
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
        subtitle = npString(R.string.np_40641d40924f , if (activeWorkoutSessionId != null) npString(R.string.np_3f85c2f7419d) else npString(R.string.np_57fce7be21d3), pastWorkouts.size + amrapResults.size)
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

private fun amrapScoreText(r: JSONObject): String =
    npString(R.string.np_10f171af156d , r.optInt("rounds"), r.optInt("extraExercises"))

@Composable
private fun AmrapResultCard(result: JSONObject, ndot: FontFamily, onClick: () -> Unit) {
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
private fun AmrapSummaryDialog(result: JSONObject, ndot: FontFamily, onDelete: (() -> Unit)? = null, onClose: () -> Unit) {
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
private fun StableWorkoutTimer(milliseconds: Long, ndot: FontFamily) {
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

private enum class WorkoutAction { EDIT, DELETE }
@Composable
private fun WorkoutActionIcon(action: WorkoutAction, tint: Color = White) {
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
private fun AmrapLiveDialog(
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
private fun WorkoutInfoIcon() {
    Canvas(Modifier.size(19.dp)) {
        val stroke = 1.6.dp.toPx()
        drawCircle(Muted, size.width*.40f, style = Stroke(stroke))
        drawCircle(Muted, size.width*.045f, Offset(size.width*.50f,size.height*.31f))
        drawLine(Muted, Offset(size.width*.50f,size.height*.47f), Offset(size.width*.50f,size.height*.70f), stroke, StrokeCap.Round)
    }
}

@Composable
private fun WorkoutTemplateIcon(filled: Boolean) {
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

private fun workoutClockLabel(ms: Long): String {
    val seconds = ms.coerceAtLeast(0L) / 1000L
    return if (seconds >= 3600L) "%d:%02d:%02d".format(Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)
    else "%02d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
}

private fun workoutSessionSnapshot(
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


private fun workoutSetLabel(set: JSONObject, kind: ExerciseKind): String = when (kind) {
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
private fun WorkoutSessionSummary(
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
private fun workoutTemplateFromResult(result: JSONObject, exercises: List<Exercise>): Workout? {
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

private const val MAX_SET_WEIGHT_KG = 500
private const val QUARTERS_PER_KG = 4
private const val MAX_SET_WEIGHT_TICKS = MAX_SET_WEIGHT_KG * QUARTERS_PER_KG
private const val MAX_SET_REPS = 500

private class SetWheelState(
    val weight: LazyListState,
    val repetitions: LazyListState
) {
    val weightKg: Float get() = centeredWheelIndex(weight).toFloat() / QUARTERS_PER_KG
    val reps: Int get() = centeredWheelIndex(repetitions) + 1
    fun isMoving(withWeight: Boolean): Boolean = repetitions.isScrollInProgress ||
        (withWeight && weight.isScrollInProgress)
}

@Composable
private fun rememberSetWheelState(initialWeight: Float, initialReps: Int): SetWheelState {
    val ticks = ((if (initialWeight.isFinite()) initialWeight else 0f)
        .coerceIn(0f, MAX_SET_WEIGHT_KG.toFloat()) * QUARTERS_PER_KG).roundToInt()
    val weight = rememberLazyListState(initialFirstVisibleItemIndex = ticks)
    val reps = rememberLazyListState(initialFirstVisibleItemIndex = initialReps.coerceIn(1, MAX_SET_REPS) - 1)
    return remember(weight, reps) { SetWheelState(weight, reps) }
}

private fun centeredWheelIndex(list: LazyListState): Int {
    val info = list.layoutInfo
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    return info.visibleItemsInfo.minByOrNull { kotlin.math.abs(it.offset + it.size / 2f - center) }?.index
        ?: list.firstVisibleItemIndex
}

// A gesture started on a wheel stays there, even when it hits its bounds.
private object SetWheelScrollBoundary : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        Offset(0f, available.y)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(0f, available.y)
}

private fun playSetWheelTick(view: android.view.View, vibrator: Vibrator?) {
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
private fun SetNumberWheel(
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
private fun StrengthSetWheels(wheels: SetWheelState, withWeight: Boolean) {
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
private fun QuickWorkoutSet(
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

private fun workoutMonotonicNow(): Long = android.os.SystemClock.elapsedRealtime()
private data class WorkoutTiming(val active: Long, val rest: Long, val preparation: Long, val total: Long)
private fun workoutTimeBreakdown(total: Long, active: Long, rest: Long): WorkoutTiming {
    val safeTotal = total.coerceAtLeast(0L)
    val safeActive = active.coerceIn(0L, safeTotal)
    val safeRest = rest.coerceIn(0L, safeTotal - safeActive)
    return WorkoutTiming(safeActive, safeRest, safeTotal - safeActive - safeRest, safeTotal)
}

private enum class WorkoutLoggingMode { LOG, LIVE }

private fun isCardioOnly(workout: Workout, exercises: List<Exercise>): Boolean =
    workout.kind != WorkoutKind.AMRAP && workout.exerciseIds.isNotEmpty() &&
        workout.exerciseIds.all { id -> exercises.any { it.id == id && it.kind == ExerciseKind.CARDIO } }

private fun measuredSetRest(start: Long, deadline: Long, now: Long): Long =
    if (start > 0L && deadline > start) (minOf(deadline, now) - start).coerceAtLeast(0L) else 0L

private class PhoneSetFlow(private val prefs: android.content.SharedPreferences, restoreRest: Boolean) {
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
private fun PhoneSetAction(label: String, enabled: Boolean, action: () -> Unit) {
    Button(onClick = npHapticClick(action), enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp),
        shape = NpRadius.Small,
        colors = ButtonDefaults.buttonColors(containerColor = White, contentColor = Bg)) { Text(label) }
}

@Composable
private fun WorkoutExerciseStack(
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

private class RecordEntry(val exercise: Exercise, val value: String, val date: String, val trend: List<Float>)

/** Best value per training day, oldest first, in the unit the record is measured in. */
private fun recordTrend(ex: Exercise, logs: List<ExerciseLog>): List<Float> =
    logs.groupBy { it.date }.toSortedMap().values.map { day ->
        day.maxOf { log -> when (ex.kind) {
            ExerciseKind.WEIGHT -> log.weightKg
            ExerciseKind.CARDIO -> log.seconds.toFloat()
            ExerciseKind.TIMED -> if (ex.targetReps > 1) log.reps.toFloat() else log.seconds.toFloat()
            else -> log.reps.toFloat()
        } }
    }

/** Gain from the first training day to the best day, e.g. "+10 kg"; null when there is nothing to compare yet. */
private fun recordGainText(ex: Exercise, trend: List<Float>): String? {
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
private fun ExerciseStat(label: String, value: String, modifier: Modifier, note: String? = null) {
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
private fun RecordTile(entry: RecordEntry, modifier: Modifier, onClick: () -> Unit) {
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
private fun RecordValue(value: String, size: TextUnit) {
    val number = value.substringBefore(' ')
    val unit = value.substringAfter(' ', "").uppercase(npLocale())
    Row(verticalAlignment = Alignment.Bottom) {
        DisplayTitle(number.uppercase(npLocale()), LocalNdot.current, Modifier.weight(1f, fill = false), size)
        if (unit.isNotEmpty()) Text(unit, color = Muted, fontSize = NpType.Body, letterSpacing = .6.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, bottom = (size.value * .14f).dp))
    }
}

/** Short date of a record day, e.g. "12. Dez" or with year. */
private fun recordDateLabel(date: String, withYear: Boolean = false): String =
    runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern(if (withYear) "d. MMM yyyy" else "d. MMM", npLocale())) }
        .getOrDefault(date)

/** Small pill with this exercise's gain since its first training day. */
@Composable
private fun GainPill(text: String, modifier: Modifier = Modifier) {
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
private fun TopBarCircle(description: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape)
        .clickable(role = Role.Button, onClick = npHapticClick(onClick))
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Panel2), contentAlignment = Alignment.Center) { icon() }
    }
}

/** Three dots, drawn instead of the "⋮" text glyph. */
@Composable
private fun MoreGlyph(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        listOf(.22f, .5f, .78f).forEach { x -> drawCircle(tint, 1.6.dp.toPx(), Offset(size.width * x, size.height / 2f)) }
    }
}

/** Workout card: name in the heading font, one status line, round start button for one-tap live training. */
@Composable
private fun WorkoutPlanCard(name: String, subtitle: String, running: Boolean, canStart: Boolean,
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
private fun TrainingListCard(title: String, subtitle: String, value: String, unit: String,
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
private fun ExerciseCardAction(label: String, ink: Color, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 40.dp).clip(NpRadius.Small).background(Bg)
            .alpha(if (enabled) 1f else .38f)
            .clickable(enabled = enabled, role = Role.Button, onClick = npHapticClick(onClick))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = ink, fontSize = NpType.Caption, letterSpacing = .6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
private fun LiveExerciseSets(workout: Workout, current: Exercise, ownSets: List<ExerciseLog>,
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
private fun SessionControlGlyph(symbol: String, ink: Color = White) {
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
private fun SessionControlButton(symbol: String, label: String, onClick: () -> Unit) {
    IconButton(onClick = npHapticClick(onClick), modifier = Modifier.size(48.dp).semantics { contentDescription = label }) {
        SessionControlGlyph(symbol)
    }
}

@Composable
private fun WorkoutTimeTile(label: String, ms: Long, modifier: Modifier = Modifier) {
    Surface(modifier, color = Panel, shape = NpRadius.Small) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(label, color = Muted, fontSize = NpType.Caption)
            Text(workoutClockLabel(ms), color = White, fontFamily = workoutNumberFont(), fontSize = NpType.Title, maxLines = 1,
                style = TextStyle(fontFeatureSettings = "tnum"))
        }
    }
}

@Composable
private fun workoutNumberFont(): FontFamily {
    return if (LocalDotHeadings.current) LocalNdot.current else LocalClassicHeadings.current
}

/** Total time of the running workout for the Training banner, ticking once per second. */
@Composable
private fun RunningWorkoutTime(start: Long, flow: PhoneSetFlow) {
    var now by remember(start) { mutableLongStateOf(workoutMonotonicNow()) }
    LaunchedEffect(start) { while (true) { now = workoutMonotonicNow(); delay(1000L) } }
    Text(workoutClockLabel(flow.times(start, 0L, now).total), color = White, fontFamily = workoutNumberFont(),
        fontSize = NpType.Title, maxLines = 1, style = TextStyle(fontFeatureSettings = "tnum"))
}

@Composable
private fun WorkoutElapsedClock(start: Long, flow: PhoneSetFlow) {
    var now by remember(start) { mutableLongStateOf(workoutMonotonicNow()) }
    LaunchedEffect(start) { while (true) { now = workoutMonotonicNow(); delay(1000L) } }
    WorkoutTimeTile(npString(R.string.np_2a8a291a83fb),
        flow.times(start, 0L, now).total, Modifier.fillMaxWidth())
}

/** Row of separate floating buttons; each one is its own frosted pill like the navigation bar. */
private val LocalFrostedBackdrop = compositionLocalOf<Pair<GraphicsLayer?, () -> Offset>> { null to { Offset.Zero } }

@Composable
private fun FrostedActionBar(backdrop: GraphicsLayer?, backdropOrigin: () -> Offset, modifier: Modifier,
    content: @Composable RowScope.() -> Unit) {
    CompositionLocalProvider(LocalFrostedBackdrop provides (backdrop to backdropOrigin)) {
        Box(modifier.widthIn(max = 380.dp).fillMaxWidth().height(56.dp)) {
            // Frosted zone behind the whole bar: content that pokes out around the pills (e.g. a chip that is
            // wider than a pill or has smaller corners) is blurred too instead of staying sharp next to them.
            if (backdrop != null) {
                var origin by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.matchParentSize()
                    .layout { measurable, constraints ->
                        val side = 64.dp.roundToPx(); val top = 28.dp.roundToPx(); val bottom = 32.dp.roundToPx()
                        val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(
                            constraints.maxWidth + side * 2, constraints.maxHeight + top + bottom))
                        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-side, -top) }
                    }
                    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // Soft top edge: fade the frosted zone in over the 28 dp above the pills.
                        val fade = 28.dp.toPx() / size.height
                        drawRect(Brush.verticalGradient(0f to Color.Transparent, fade to Color.Black),
                            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
                    }) {
                    Canvas(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }.blur(16.dp)) {
                        val offset = origin - backdropOrigin()
                        translate(left = -offset.x, top = -offset.y) { drawLayer(backdrop) }
                    }
                    Box(Modifier.fillMaxSize().background(Bg.copy(alpha = .35f)))
                }
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

/** One floating button: primary = solid white pill with symbol (like the active nav tab), otherwise plain frosted text pill like the nav bar. */
@Composable
private fun RowScope.FrostedBarAction(label: String, symbol: String, primary: Boolean, enabled: Boolean, onClick: () -> Unit) {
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
private fun LiveWorkoutClock(start: Long, restDeadline: Long, flow: PhoneSetFlow) {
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
private fun RestSecondsDialog(initial: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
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
private fun RestTimerStrip(deadline: Long, onChange: (Long) -> Unit) {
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

@Composable
private fun WorkoutSheetDialog(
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

private fun savePersonalWorkoutTemplate(context: Context, workout: Workout, exercises: List<Exercise>, templateKey: String? = null) {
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

private data class WorkoutPreset(
    val title: String,
    val kind: WorkoutKind,
    val minutes: Int,
    val exerciseNames: List<String>,
    val description: String
)

private fun presetExercise(name: String): Exercise? {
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

private val workoutPresets = listOf(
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

private fun seedEditableWorkoutTemplates(context: Context) {
    val prefs = NPlannerStore.get(context)
    if (prefs.getBoolean("editable_template_catalog_v43", false)) return
    workoutPresets.forEachIndexed { index, preset ->
        val existing = prefs.all.filterKeys { it.startsWith("workout_template:") }.values.any { raw ->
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

private fun workoutKindLabel(kind: WorkoutKind): String = when (kind) {
    WorkoutKind.CLASSIC -> npString(R.string.np_2cc58a112d0a)
    WorkoutKind.AMRAP -> npString(R.string.np_3c22ccd4029f)
    WorkoutKind.FOR_TIME -> npString(R.string.np_a8ed8ebb903d)
    WorkoutKind.EMOM -> npString(R.string.np_05def8f48ffa)
}

@Composable
private fun ExerciseSelectionMark(selected: Boolean) {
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

private enum class QuickWorkoutType { WEIGHTS, CALISTHENICS, CARDIO }

private fun majorMuscleGroup(ex: Exercise): String {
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
private fun String.npNeedsClassicFont(): Boolean = any { it in "ÄäẞßÆæ" }

@Composable
private fun QuickDialogTitle(text: String, ndot: FontFamily, modifier: Modifier = Modifier) {
    val dot = LocalDotHeadings.current && !text.npNeedsClassicFont()
    Text(text.uppercase(npLocale()), modifier = modifier, color = White,
        fontFamily = if (dot) ndot else LocalClassicHeadings.current,
        fontWeight = if (dot) FontWeight.Normal else FontWeight.Light,
        fontSize = NpType.Title, lineHeight = 22.sp, letterSpacing = if (dot) .7.sp else (-.5).sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun WorkoutTypeGlyph(type: QuickWorkoutType, ink: Color = White) {
    val kind = when (type) {
        QuickWorkoutType.WEIGHTS -> ExerciseKind.WEIGHT
        QuickWorkoutType.CALISTHENICS -> ExerciseKind.BODYWEIGHT
        QuickWorkoutType.CARDIO -> ExerciseKind.CARDIO
    }
    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { ExerciseKindIcon(kind) }
}

@Composable
private fun ExerciseCatalogFilter(exercises: List<Exercise>, selected: Set<String>, fillSpace: Boolean = false,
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
private fun WorkoutBuilder(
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
private fun ExerciseDetailDialog(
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

private fun validatedMediaUrl(raw: String): Uri? = runCatching {
    val uri = Uri.parse(raw.trim())
    if (uri.scheme?.lowercase(Locale.ROOT) != "https" || uri.host.isNullOrBlank()) null else uri
}.getOrNull()

private fun youtubeVideoId(uri: Uri): String? {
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
private fun ExternalMediaCard(uri: Uri, isVideo: Boolean) {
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

private fun String.endsWithAny(suffixes: List<String>): Boolean = suffixes.any { endsWith(it) }

@Composable
private fun ExerciseMediaViewer(mediaPath: String, isVideo: Boolean) {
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
private fun MusclePickerDialog(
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
private fun NpTextField(label: String, value: String, onValue: (String) -> Unit, minLines: Int = 1,
    placeholder: String = "", keyboardType: KeyboardType = KeyboardType.Text) {
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(label, color = Muted, fontSize = NpType.Caption)
            Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, color = Muted.copy(alpha = .55f), fontSize = NpType.Body)
                androidx.compose.foundation.text.BasicTextField(value, onValue, singleLine = minLines == 1, minLines = minLines,
                    textStyle = TextStyle(color = White, fontSize = NpType.Body, lineHeight = 20.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(White),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Number field with − and + buttons: type an exact value or step it. */
@Composable
private fun NpNumberStepper(label: String, text: String, onText: (String) -> Unit, step: Float, min: Float, max: Float,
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
private fun NewExerciseDialog(
    ndot: FontFamily,
    targetWorkoutName: String?,
    initialExercise: Exercise? = null,
    onDismiss: () -> Unit,
    onAiCreate: (() -> Unit)? = null,
    onCreate: (Exercise) -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ExerciseEditorPage(targetWorkoutName, initialExercise, onDismiss, onAiCreate, onCreate)
    }
}

/** Exercise form as a full page; used for creating (own window) and editing (inside the exercise page, no second window). */
@Composable
private fun ExerciseEditorPage(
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
private fun AiExerciseImportDialog(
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

// ---------- Animierte Navigationsleiste ----------

private enum class NavGlyph { TODAY, HISTORY, TRAINING, SETUP }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlyphNav(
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
private fun NavIcon(glyph: NavGlyph, color: Color) {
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
private fun MiniBars(filled: Color, track: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(3) { i -> Box(Modifier.width(22.dp).height(6.dp).background(if (i == 0) filled else track, CircleShape)) }
    }
}

@Composable
private fun MiniRing(filled: Color, track: Color) {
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
private fun MiniConstellation(filled: Color, track: Color) {
    Canvas(Modifier.width(48.dp).height(24.dp)) {
        // Cassiopeia's W, drawn small.
        val pts = listOf(.05f to .30f, .28f to .85f, .50f to .50f, .72f to .90f, .95f to .20f).map { Offset(it.first * size.width, it.second * size.height) }
        for (i in 0 until 4) dottedLine(if (i < 2) filled else track, pts[i], pts[i + 1], .6.dp.toPx(), 3.dp.toPx())
        pts.forEachIndexed { i, p -> drawCircle(if (i < 3) filled else track, (if (i < 3) 2.2f else 1.6f).dp.toPx(), p) }
    }
}

@Composable
private fun MiniPlant(filled: Color, track: Color) {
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
private fun MiniHistoryDots(filled: Color, track: Color) {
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
private fun MiniHistoryCalendar(filled: Color, track: Color) {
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
private fun ProgressStyleTile(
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
private fun WinterSnowSettings(mode: WinterSnowMode, onModeChange: (WinterSnowMode) -> Unit) {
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
private fun WinterSnowOverlay(glyphStyle: Boolean, modifier: Modifier = Modifier) {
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
        for (index in 0 until 13) {
            val duration = when (index % 4) { 0 -> 12f; 1 -> 15f; 2 -> 20f; else -> 24f }
            val fall = (elapsed / duration + (index * .381966f) % 1f) % 1f
            val fade = minOf(fall / .15f, (1f - fall) / .30f, 1f)
            val tint = ink.copy(alpha = fade * (if (darkBackground) .28f else .20f))
            val radius = (2.7f + (index % 4) * .55f).dp.toPx()
            val wave = elapsed / 120f * (2f * Math.PI.toFloat())
            val x = margin + usableWidth * ((index * .618034f + .13f) % 1f) +
                sin(wave * (13 + index % 4) + index) * 7.dp.toPx()
            val y = fall * (size.height + radius * 2f) - radius
            val middle = Offset(x, y)
            val turn = if (glyphStyle) index * .23f else wave * (2 + index % 3) + index * .31f
            val strokeWidth = .65.dp.toPx()
            val dotRadius = (radius * .13f).coerceAtLeast(.48.dp.toPx())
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
private fun SetupScreen(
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
    onWinterSnowModeChange: (WinterSnowMode) -> Unit,
    testMode: Boolean,
    onTestModeChange: (Boolean) -> Unit,
    onMove: (Int, Int) -> Unit,
    onEdit: (Rule) -> Unit,
    onAdd: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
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
                    val styleTiles: List<Triple<String, String, @Composable (Color, Color) -> Unit>> = listOf(
                        Triple("bars", npString(R.string.np_e51bd6be1fe7)) { fg, track -> MiniBars(fg, track) },
                        Triple("orbit", npString(R.string.np_78ba515b2614)) { fg, track -> MiniRing(fg, track) },
                        Triple("stars", npString(R.string.np_dc7da3b779f6)) { fg, track -> MiniConstellation(fg, track) },
                        Triple("plant", npString(R.string.np_481023b600b2)) { fg, track -> MiniPlant(fg, track) })
                    // Unknown stored values fall back to bars, so exactly one tile is always selected.
                    val selectedStyle = progressStyle.takeIf { s -> styleTiles.any { it.first == s } } ?: "bars"
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        styleTiles.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { (key, label, preview) ->
                                    ProgressStyleTile(label, selectedStyle == key, Modifier.weight(1f), { onProgressStyleChange(key) }, preview)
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
private fun NpFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.height(36.dp).clip(RoundedCornerShape(percent = 50)).background(if (selected) White else Panel)
        .semantics { this.selected = selected }
        .clickable(role = Role.Button, onClick = npHapticClick(onClick)).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center) {
        Text(label, color = if (selected) Bg else White, fontSize = NpType.Caption,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal, maxLines = 1)
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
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
private fun TimeBox(label: String, minutes: Int, ndot: FontFamily, modifier: Modifier, onClick: () -> Unit) {
    Surface(modifier = modifier.clickable(onClick = npHapticClick(onClick)), color = Panel2, shape = NpRadius.Medium) {
        Column(Modifier.padding(horizontal = 19.dp, vertical = 14.dp)) {
            Text(label, color = Muted, fontSize = NpType.Caption)
            DisplayTitle(fmt(minutes), ndot, Modifier.padding(top = 4.dp), NpType.Headline)
        }
    }
}

internal enum class NpIcon { Minus, Plus, Back, Forward, Filter }

/** Line icons drawn in the app's stroke style, instead of text glyphs. */
@Composable
private fun NpIconGlyph(icon: NpIcon, tint: Color, modifier: Modifier = Modifier.size(18.dp)) {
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
private fun NpIconButton(icon: NpIcon, description: String, enabled: Boolean = true, onClick: () -> Unit) {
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
private fun PickerGrid(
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
private fun NpTimePickerDialog(title: String, initial: Int, ndot: FontFamily, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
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
private fun NpDatePickerDialog(initial: LocalDate, min: LocalDate, ndot: FontFamily, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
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
private fun NewTaskDialog(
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
    fun pick(title: String, initial: Int, set: (Int) -> Unit) { timePick = Triple(title, initial, set) }
    timePick?.let { (title, initial, set) ->
        NpTimePickerDialog(title, initial, ndot, onDismiss = { timePick = null }) { set(it); timePick = null }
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
    fun tick() = triggerHaptic(context, haptic, HapticStyle.TICK)

    // Full screen like the exercise editor: heading-font name, only the fields of the chosen kind, frosted bar.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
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
                        }
                        RuleKind.WEEKLY -> {
                            SectionLabel(npString(R.string.np_5c4529318bde))
                            NpNumberStepper(npString(R.string.np_5c4529318bde), weeklyText, { weeklyText = it }, 1f, 1f, 14f)
                        }
                    }

                    if (kind != RuleKind.WEEKLY && kind != RuleKind.ONE_TIME) {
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
                                days = if (kind == RuleKind.WEEKLY) (1..7).toSet() else if (kind == RuleKind.ONE_TIME) emptySet() else days,
                                kind = kind,
                                timeMin = timeMin,
                                everyMin = every,
                                fromMin = startMin,
                                toMin = endMin,
                                weeklyTarget = if (kind == RuleKind.WEEKLY) weeklyTarget else 1,
                                oneTimeDate = if (kind == RuleKind.ONE_TIME) oneTimeDate else "",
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
private fun SectionLabel(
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

private fun dayLabel(days: Set<Int>): String =
    if (days.size == 7) npString(R.string.np_3e286c337675) else days.sorted().joinToString(" · ") { listOf(npString(R.string.np_91e885d8e5af), npString(R.string.np_fe564f789dc6), npString(R.string.np_6b7439b40105), npString(R.string.np_22bdf47be3fd), npString(R.string.np_aa77f314fab0), npString(R.string.np_50cf95cee822), npString(R.string.np_26c0ca793e8f))[it - 1] }

package at.lukaechen.nplanner

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*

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
    val optional: Boolean = false,
    /** One-time goals only: due at [timeMin] on [oneTimeDate] instead of all day. */
    val timed: Boolean = false,
    /** "" = every week on [days]; "WEEK" every [repeatEvery] weeks on [days]; "MONTH"/"YEAR" on the day of [repeatFrom]. */
    val repeatUnit: String = "",
    val repeatEvery: Int = 1,
    val repeatFrom: String = ""
)

/** Whether a recurring (non one-time) goal falls on [date]. Months and years use the day of [Rule.repeatFrom], clamped to short months. */
internal fun Rule.occursOn(date: java.time.LocalDate): Boolean {
    val from = runCatching { java.time.LocalDate.parse(repeatFrom) }.getOrNull()
    if (repeatUnit.isBlank() || from == null) return date.dayOfWeek.value in days
    if (date.isBefore(from)) return false
    val n = repeatEvery.coerceAtLeast(1)
    fun monday(d: java.time.LocalDate) = d.minusDays((d.dayOfWeek.value - 1).toLong())
    val sameDay = date.dayOfMonth == minOf(from.dayOfMonth, date.lengthOfMonth())
    return when (repeatUnit) {
        "WEEK" -> date.dayOfWeek.value in days && java.time.temporal.ChronoUnit.WEEKS.between(monday(from), monday(date)) % n == 0L
        "MONTH" -> sameDay && java.time.temporal.ChronoUnit.MONTHS.between(from.withDayOfMonth(1), date.withDayOfMonth(1)) % n == 0L
        "YEAR" -> sameDay && date.monthValue == from.monthValue && (date.year - from.year) % n == 0
        else -> date.dayOfWeek.value in days
    }
}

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

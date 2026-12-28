package at.lukaechen.nplanner

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.content.Intent
import android.os.Build
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.toArgb
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.ScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.Year
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

internal val Bg get() = NPlannerAppearance.palette.background
internal val Panel get() = NPlannerAppearance.palette.panel
internal val Panel2 get() = NPlannerAppearance.palette.panel2
internal val White get() = NPlannerAppearance.palette.foreground
internal val Muted get() = NPlannerAppearance.palette.muted
internal val Red get() = NPlannerAppearance.palette.accent

/** New in every process, the same across activity recreation. */
private val PROCESS_TOKEN = java.util.UUID.randomUUID().toString()

internal const val NPLANNER_VERSION = "0.99.41"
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
    RuleKind.ONE_TIME -> if (r.timed) r.timeMin else 100_000
    else -> 100_000
}

/** Text for goals that repeat less often than weekly; null for the normal weekly pattern. */
internal fun repeatLabel(r: Rule): String? {
    val from = runCatching { LocalDate.parse(r.repeatFrom) }.getOrNull() ?: return null
    return when {
        r.repeatUnit == "WEEK" && r.repeatEvery > 1 -> npString(R.string.np_repeat_every_weeks, r.repeatEvery, dayLabel(r.days))
        r.repeatUnit == "MONTH" -> npString(R.string.np_repeat_monthly, from.format(DateTimeFormatter.ofPattern("d.", npLocale())))
        r.repeatUnit == "YEAR" -> npString(R.string.np_repeat_yearly, from.format(DateTimeFormatter.ofPattern("d. MMM", npLocale())))
        else -> null
    }
}

internal fun scheduleLabel(r: Rule): String {
    val base = when (r.kind) {
        RuleKind.FIXED -> "${fmt(r.timeMin)} · ${repeatLabel(r) ?: dayLabel(r.days)}"
        RuleKind.INTERVAL -> npString(R.string.np_446996825c07 , everyLabel(r.everyMin), fmt(r.fromMin), fmt(r.toMin), dayLabel(r.days))
        RuleKind.WEEKLY -> npString(R.string.np_45a8510351ce , r.weeklyTarget.coerceIn(1, 14))
        RuleKind.ONE_TIME -> {
            val due = runCatching { LocalDate.parse(r.oneTimeDate) }.getOrNull()
            if (due != null) {
                val prefix = if (due.isBefore(LocalDate.now())) { npString(R.string.np_f490e44cfdd1) } else ""
                prefix + due.format(DateTimeFormatter.ofPattern("EEE, d. MMM", npLocale())) + if (r.timed) " · ${fmt(r.timeMin)}" else ""
            } else npString(R.string.np_7ba1f7ddbcf7)
        }
        RuleKind.ALLDAY -> repeatLabel(r) ?: dayLabel(r.days)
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
        } else npParseRules(raw)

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
                    .put("timed", r.timed)
                    .put("repeatUnit", r.repeatUnit).put("repeatEvery", r.repeatEvery).put("repeatFrom", r.repeatFrom)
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
        NPlannerRestTimer.appVisible = false
        // Like SharedPreferences: queued writes reach the database before the app may be killed.
        NPlannerStore.flush()
        NPlannerReminders.schedule(this)
        // Home screen widgets show the new state as soon as the user is back on the home screen.
        NpWidgets.refreshAsync(this)
        lockJournal()
    }

    /** Counts resumes, so the screens re-read goals that a widget ticked off meanwhile. */
    private var resumeCount by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        NPlannerRestTimer.appVisible = true
        resumeCount++
    }

    private var journalUnlocked by mutableStateOf(false)
    /** Counts exits, so typed digits and a half-done PIN reset are dropped with the page. */
    private var journalVisit by mutableIntStateOf(0)

    /** Called from onPause: onStop can come seconds late, and not at all on a quick return. */
    private fun lockJournal() {
        journalUnlocked = false
        journalVisit++
    }

    /** Held by the activity: the permission dialog locks the journal and drops the screen that asked. */
    private val journalNotifications = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            JournalStore(NPlannerStore.get(this)).remind = false
            NPlannerJournalReminder.schedule(this)
        }
    }

    /** Page and workout start asked for by a widget tap; null once handled. */
    private var widgetRequest by mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra(NpWidgets.EXTRA_PAGE)) widgetRequest = intent
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val appContext = applicationContext
        NPlannerPreferences.onWriteError = {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(appContext, appContext.getString(R.string.np_save_failed), android.widget.Toast.LENGTH_LONG).show()
            }
        }
        NPlannerDriveBackup.applyPendingRestore(this)
        super.onCreate(savedInstanceState)
        // A recreated activity (rotation) or a start from recents must not repeat a widget's request.
        if (savedInstanceState == null && intent?.hasExtra(NpWidgets.EXTRA_PAGE) == true &&
            intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) widgetRequest = intent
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
                    // From the target theme: the animated palette is not observed here and would leave old icon colours.
                    val lightBackground = !effectiveDark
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

        // Goal state and ticking off live in NpDay, shared with the home screen widgets.
        fun day() = NpDay(prefs, rules, date)
        fun doneCount(rule: Rule, d: LocalDate = date): Int = day().doneCount(rule, d)
        fun doneTodayForWeekly(rule: Rule, d: LocalDate = date): Boolean = day().doneTodayForWeekly(rule, d)
        fun oneTimeDue(rule: Rule): LocalDate? = day().oneTimeDue(rule)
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
        val dailyRules = remember(rules, date, tick) { day().dailyRules }
        val weeklyRules = remember(rules) { rules.filter { it.kind == RuleKind.WEEKLY && !it.archived } }

        // Walks back day by day, so off the UI thread. The old value stays visible while it recounts.
        var streak by remember { mutableIntStateOf(0) }
        LaunchedEffect(rules, date, tick) { val goals = day(); streak = withContext(Dispatchers.Default) { goals.streak() } }

        fun daySnapshot(d: LocalDate): DaySnapshot = day().daySnapshot(d)

        fun persistTodaySnapshot(d: LocalDate = date) = day().persistTodaySnapshot(d)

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
                        prefs.edit().putString("snap:${d}", obj.put("items", day().snapshotItems(daySnapshot(d), d)).toString()).apply()
                    }
                }
                d = d.plusDays(1)
            }
        }

        fun readDayStatus(d: LocalDate): HistoryDay = day().readDayStatus(d)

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

        fun isWeeklyPaused(rule: Rule): Boolean = day().isWeeklyPaused(rule)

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

        fun applyToggle(result: NpToggleResult?) {
            if (result == null) return
            tick++
            fireFeedback(result.becameDone, result.becameUndone, result.dayFinished)
        }

        fun toggleWeeklyPause(rule: Rule) = applyToggle(day().toggleWeeklyPause(rule))

        fun stepWeeklyRule(rule: Rule, delta: Int) = applyToggle(day().stepWeeklyRule(rule, delta, testMode))

        fun toggle(rule: Rule) = applyToggle(day().toggle(rule, testMode))

        LaunchedEffect(resumeCount) { date = LocalDate.now(); nowMin = minuteOfDay(); tick++ }

        fun deleteRule(ruleId: String) {
            triggerHaptic(context, haptic, HapticStyle.DELETE, feedbackView)
            freezeHistoryBeforeRuleChange()
            rules = rules.filterNot { it.id == ruleId }
            saveRules(rules)
            persistTodaySnapshot(date)
            tick++
        }

        // Page state saved by another process (or release) is ignored: a fresh start opens on Today.
        val pagerState = key(PROCESS_TOKEN) { rememberPagerState(initialPage = 1, pageCount = { 5 }) }
        val pageScrollStates = remember { List(5) { ScrollState(0) } }
        val scope = rememberCoroutineScope()
        // Logical page per pager slot: the hidden journal sits left of Today, page numbers 0-3 stay as widgets know them.
        val baseOrder = listOf(JOURNAL_PAGE, 0, 1, 2, 3)
        var pageOrder by remember { mutableStateOf(baseOrder) }
        val navCompact by remember { derivedStateOf { val logical=pageOrder.getOrElse(pagerState.currentPage){pagerState.currentPage}.coerceIn(0,4); pageScrollStates[logical].value > 56 } }
        var directTarget by remember { mutableStateOf<Int?>(null) }
        var navigationJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

        fun selectPage(target: Int) {
            if (target !in 0..4) return
            if (navigationJob?.isActive != true && pageOrder[pagerState.currentPage] == target) return
            val previous = navigationJob
            navigationJob = scope.launch {
                previous?.cancel()
                previous?.join()
                val source = pagerState.currentPage
                val targetSlot = baseOrder.indexOf(target)
                if (source == targetSlot) return@launch
                directTarget = target
                val adjacent = source + if (targetSlot > source) 1 else -1
                // Only source and target can become visible, even for Today -> Settings.
                pageOrder = baseOrder.toMutableList().apply {
                    this[targetSlot] = this[adjacent]
                    this[adjacent] = target
                }
                try {
                    pagerState.animateScrollToPage(adjacent,
                        animationSpec = tween(220, easing = FastOutSlowInEasing))
                } finally {
                    val logicalPage = pageOrder[pagerState.currentPage]
                    androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
                        pageOrder = baseOrder
                        pagerState.requestScrollToPage(baseOrder.indexOf(logicalPage))
                        directTarget = null
                    }
                }
            }
        }

        // 1 = journal fills the screen, 0 = not visible at all. Follows the slot order, which changes during selectPage.
        fun journalShare(): Float = (1f - kotlin.math.abs(
            pagerState.currentPage + pagerState.currentPageOffsetFraction - pageOrder.indexOf(JOURNAL_PAGE))).coerceAtLeast(0f)
        val journalVisible by remember { derivedStateOf { journalShare() > 0f } }
        val navHidden by remember { derivedStateOf { journalShare() >= 1f } }
        val keyboard = LocalSoftwareKeyboardController.current
        DisposableEffect(journalVisible) {
            val secure = android.view.WindowManager.LayoutParams.FLAG_SECURE
            if (journalVisible) window.addFlags(secure) else {
                window.clearFlags(secure)
                // The PIN keyboard must not stay open over Today. Not clearFocus(): with a hardware keyboard the
                // focus then jumps to a neighbour page and the pager scrolls there.
                keyboard?.hide()
            }
            onDispose { }
        }
        val onJournal by remember { derivedStateOf { pageOrder[pagerState.currentPage] == JOURNAL_PAGE } }
        BackHandler(enabled = onJournal) { selectPage(0) }
        // At rest on the journal, not merely half swiped towards it.
        val journalSettled by remember { derivedStateOf { pageOrder[pagerState.settledPage] == JOURNAL_PAGE } }

        // Workout start asked for by the training widget; handed to the training screen once it is shown.
        var workoutStartRequest by remember { mutableStateOf<Pair<String, WorkoutLoggingMode>?>(null) }
        LaunchedEffect(widgetRequest) {
            val request = widgetRequest ?: return@LaunchedEffect
            widgetRequest = null
            val workoutId = request.getStringExtra(NpWidgets.EXTRA_WORKOUT)
            val mode = request.getStringExtra(NpWidgets.EXTRA_MODE)?.let { m -> WorkoutLoggingMode.values().firstOrNull { it.name == m } }
            if (workoutId != null && mode != null) workoutStartRequest = workoutId to mode
            selectPage(request.getIntExtra(NpWidgets.EXTRA_PAGE, 0))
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
                            streak = streak,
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
                            onHapticTick = { triggerHaptic(context, haptic, HapticStyle.TICK) },
                            startRequest = workoutStartRequest,
                            onStartRequestHandled = { workoutStartRequest = null }
                        )
                        JOURNAL_PAGE -> key(journalVisit) {
                            JournalScreen(journalUnlocked, onJournal, journalSettled, askNotifications = { journalNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS) }, onUnlocked = {
                                // A PIN check can finish after the app was left; that must not unlock it.
                                if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) journalUnlocked = true
                            })
                        }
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
                // Not composed when hidden: invisible tabs would still take taps.
                if (!navHidden) GlyphNav(
                    pagerState = pagerState,
                    directTarget = directTarget?.takeIf { it != JOURNAL_PAGE },
                    compact = navCompact,
                    backdrop = if (canBlurNav) navBackdrop else null,
                    backdropOrigin = { backdropOrigin },
                    select = ::selectPage,
                    modifier = Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = 1f - journalShare() }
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

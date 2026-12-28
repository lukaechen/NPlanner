package at.lukaechen.nplanner

import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/** SCALE is 1..5; YESNO is 1 = Nein, 2 = Teilweise, 3 = Ja. */
internal enum class JType { SCALE, YESNO, SINGLE, MULTI, TEXT }
internal enum class JRhythm { DAILY, ROTATING, WEEKLY, DEEP }

internal data class JQuestion(
    val id: String, val text: String, val type: JType, val rhythm: JRhythm,
    val options: List<String> = emptyList(), val active: Boolean = true, val low: String = "", val high: String = "",
)

internal sealed interface JAnswer {
    data class Num(val v: Int) : JAnswer
    data class Picks(val v: List<String>) : JAnswer
    data class Words(val v: String) : JAnswer
}

internal data class JEntry(
    val day: LocalDate, val answers: Map<String, JAnswer> = emptyMap(),
    val intention: String = "", val intentionResult: Int? = null, val late: Boolean = false,
) {
    val isEmpty: Boolean
        get() = intention.isBlank() && intentionResult == null && answers.values.all {
            when (it) {
                is JAnswer.Num -> false
                is JAnswer.Picks -> it.v.isEmpty()
                is JAnswer.Words -> it.v.isBlank()
            }
        }
}

internal fun journalDay(now: LocalDateTime): LocalDate = now.minusHours(4).toLocalDate()

internal fun tonight(questions: List<JQuestion>, day: LocalDate): List<JQuestion> {
    val active = questions.filter { it.active && it.askable }
    val daily = active.filter { it.rhythm == JRhythm.DAILY }
    val pool = active.filter { it.rhythm == JRhythm.ROTATING }
    return if (pool.isEmpty()) daily else daily + pool[day.toEpochDay().mod(pool.size)]
}

/** The Monday of the week under review: on its Sunday, and late on the Monday after. */
internal fun reviewWeek(day: LocalDate): LocalDate? = when (day.dayOfWeek) {
    DayOfWeek.SUNDAY -> day.minusDays(6)
    DayOfWeek.MONDAY -> day.minusDays(7)
    else -> null
}

internal fun deepQuestion(q: List<JQuestion>, monday: LocalDate): JQuestion? {
    val pool = q.filter { it.active && it.askable && it.rhythm == JRhythm.DEEP }
    return if (pool.isEmpty()) null else pool[(monday.toEpochDay() / 7).mod(pool.size)]
}

/** The deep question already answered in [week], else the week's pick. */
internal fun weekDeepQuestion(q: List<JQuestion>, week: JEntry, monday: LocalDate): JQuestion? =
    q.firstOrNull { it.rhythm == JRhythm.DEEP && it.id in week.answers } ?: deepQuestion(q, monday)

/** The entry that may still be added later: yesterday, only if the journal was in use before it. A damaged one is not open. */
internal fun lateDay(store: JournalStore, today: LocalDate): LocalDate? {
    val yesterday = today.minusDays(1)
    val open = !store.entryDamaged(yesterday) && store.entry(yesterday)?.copy(intentionResult = null)?.isEmpty != false
    return yesterday.takeIf { open && store.entries().any { it.day < yesterday } }
}

/** What "did it work?" asks about on [day]: only the day before counts, older intentions lapse. */
internal fun pendingIntention(entries: List<JEntry>, day: LocalDate): String? =
    entries.firstOrNull { it.day == day.minusDays(1) }?.intention?.takeIf { it.isNotBlank() }

// Prefix, not the current string: options keep the language the questions were created in.
private val nothingPick = Regex("^(nichts|nothing)\\b", RegexOption.IGNORE_CASE)
private fun isNothingPick(s: String) = nothingPick.containsMatchIn(s)

internal fun togglePick(picks: List<String>, option: String, multi: Boolean): List<String> = when {
    option in picks -> picks - option
    !multi || isNothingPick(option) -> listOf(option)
    else -> picks.filterNot(::isNothingPick) + option
}

/** A question without text, or a choice without options, is still being written and is not asked. */
internal val JQuestion.askable get() = text.isNotBlank() && (type != JType.SINGLE && type != JType.MULTI || options.isNotEmpty())

private fun JSONArray.strings() = List(length()) { getString(it) }

internal fun questionsToJson(q: List<JQuestion>): String = JSONArray().apply {
    q.forEach {
        put(
            JSONObject().put("id", it.id).put("text", it.text).put("type", it.type.name).put("rhythm", it.rhythm.name)
                .put("options", JSONArray(it.options)).put("active", it.active).put("low", it.low).put("high", it.high)
        )
    }
}.toString()

// Strict on purpose: skipping a broken question would delete it for good on the next save.
internal fun questionsFromJson(s: String): List<JQuestion>? = runCatching {
    val a = JSONArray(s)
    List(a.length()) { i ->
        val o = a.getJSONObject(i)
        JQuestion(
            o.getString("id"), o.getString("text"), JType.valueOf(o.getString("type")), JRhythm.valueOf(o.getString("rhythm")),
            o.getJSONArray("options").strings(), o.getBoolean("active"), o.getString("low"), o.getString("high"),
        )
    }
}.getOrNull()

internal fun entryToJson(e: JEntry): String {
    val answers = JSONObject()
    e.answers.forEach { (id, a) ->
        answers.put(
            id,
            when (a) {
                is JAnswer.Num -> a.v
                is JAnswer.Picks -> JSONArray(a.v)
                is JAnswer.Words -> a.v
            },
        )
    }
    // put() with null leaves the key out, so an unanswered intentionResult stays null.
    return JSONObject().put("day", e.day.toString()).put("answers", answers).put("intention", e.intention)
        .put("intentionResult", e.intentionResult).put("late", e.late).toString()
}

internal fun entryFromJson(s: String): JEntry? = runCatching {
    val o = JSONObject(s)
    val a = o.getJSONObject("answers")
    val answers = a.keys().asSequence().associateWith { id ->
        when (val v = a.get(id)) {
            is Number -> JAnswer.Num(v.toInt())
            is JSONArray -> JAnswer.Picks(v.strings())
            is String -> JAnswer.Words(v)
            else -> error("answer $id")
        }
    }
    JEntry(
        LocalDate.parse(o.getString("day")), answers, o.getString("intention"),
        if (o.has("intentionResult")) o.getInt("intentionResult") else null, o.getBoolean("late"),
    )
}.getOrNull()

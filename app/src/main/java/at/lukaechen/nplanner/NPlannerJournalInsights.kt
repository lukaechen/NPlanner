package at.lukaechen.nplanner

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

private const val GROUP = 14

internal data class JInsight(val question: String, val condition: String, val with: Double, val without: Double, val missing: Int)

/** [holds] is null where the entry says nothing about the condition. */
internal class JCondition(val name: String, val holds: (JEntry) -> Boolean?)

/** Null when both groups are full and their averages differ by less than half a point. */
internal fun insight(question: String, condition: String, rows: List<Pair<Boolean, Int>>): JInsight? {
    val (yes, no) = rows.partition { it.first }
    val missing = (GROUP - yes.size).coerceAtLeast(0) + (GROUP - no.size).coerceAtLeast(0)
    val with = yes.map { it.second }.average()
    val without = no.map { it.second }.average()
    if (missing == 0 && abs(with - without) < 0.5 - 1e-9) return null
    return JInsight(question, condition, with, without, missing)
}

/** The results to show, and, while there is none, the fewest entries still needed. */
internal fun insights(questions: List<JQuestion>, entries: List<JEntry>, conditions: List<JCondition>): Pair<List<JInsight>, Int?> {
    val all = questions.filter { it.active && it.type == JType.SCALE }.flatMap { q ->
        conditions.map { c ->
            insight(q.text.ifBlank { npString(R.string.np_j_ed_untitled) }, c.name, entries.mapNotNull { e ->
                val value = (e.answers[q.id] as? JAnswer.Num)?.v ?: return@mapNotNull null
                c.holds(e)?.let { it to value }
            })
        }
    }
    val found = all.filterNotNull().filter { it.missing == 0 }
    val missing = if (found.isEmpty()) all.filterNotNull().minOfOrNull { it.missing } else null
    return found to missing
}

/** Training and tasks go by calendar date, unlike the journal day; on [today] "not yet" counts as unknown. */
internal fun conditions(prefs: android.content.SharedPreferences, questions: List<JQuestion>, today: LocalDate,
    label: (Int) -> String = { npString(it) }): List<JCondition> {
    val trained = (prefs.withPrefix("workout_session:").values + prefs.withPrefix("amrap_session:").values).mapNotNull { raw ->
        val ended = runCatching { JSONObject(raw as String).optLong("endedAt") }.getOrDefault(0L)
        if (ended > 0L) Instant.ofEpochMilli(ended).atZone(ZoneId.systemDefault()).toLocalDate() else null
    }.toSet()
    val day = NpDay(prefs, runCatching { npParseRules(prefs.getString("rules", "[]") ?: "[]") }.getOrDefault(emptyList()), today)
    // Past days come from their frozen history, as in History; null where the day had no goals.
    val allDone = HashMap<LocalDate, Boolean?>()
    fun open(d: LocalDate, holds: Boolean?) = holds.takeUnless { d == today && it == false }
    return listOf(
        JCondition(label(R.string.np_j_cond_trained)) { open(it.day, it.day in trained) },
        JCondition(label(R.string.np_j_cond_tasks)) { e ->
            open(e.day, allDone.getOrPut(e.day) {
                day.readDayStatus(e.day).let { if (it.hasGoals) it.state == DayCompletionState.ALL else null }
            })
        },
    ) + questions.filter { it.active && it.type == JType.MULTI }.flatMap { q ->
        // The question is part of the name: several share options.
        q.options.map { option ->
            JCondition(npString(R.string.np_j_cond_option, option, q.text)) { e ->
                (e.answers[q.id] as? JAnswer.Picks)?.takeIf { it.v.isNotEmpty() }?.let { option in it.v }
            }
        }
    }
}

@Composable
internal fun JournalInsights(questions: List<JQuestion>, evenings: List<JEntry>) {
    val context = LocalContext.current
    val (found, missing) = remember(questions) {
        insights(questions, evenings, conditions(NPlannerStore.get(context), questions, LocalDate.now()))
    }
    if (found.isEmpty() && missing == null) return
    SectionLabel(npString(R.string.np_j_insights))
    if (missing != null) Text(npString(R.string.np_j_insight_missing, missing), color = Muted, fontSize = NpType.Body)
    found.forEach {
        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(it.question, color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(bottom = 4.dp))
                Text(npString(R.string.np_j_insight, it.condition, String.format(npLocale(), "%.1f", it.with),
                    String.format(npLocale(), "%.1f", it.without)), color = White, fontSize = NpType.Body)
            }
        }
    }
}

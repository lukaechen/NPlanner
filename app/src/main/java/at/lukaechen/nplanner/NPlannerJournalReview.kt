package at.lukaechen.nplanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** The numeric answers to one question, oldest first. */
internal fun series(entries: List<JEntry>, id: String): List<Pair<LocalDate, Int>> =
    entries.mapNotNull { e -> (e.answers[id] as? JAnswer.Num)?.let { e.day to it.v } }.sortedBy { it.first }

/** Evenings with something written among the 30 up to and including [today]. */
internal fun eveningsOf30(entries: List<JEntry>, today: LocalDate): Int =
    entries.count { !it.isEmpty && it.day in today.minusDays(29)..today }

/** [shown] is the id of the opened question, null for the list. */
@Composable
internal fun JournalReview(store: JournalStore, questions: List<JQuestion>, damaged: Boolean, today: LocalDate,
    shown: String?, onShow: (String) -> Unit, onBack: () -> Unit) {
    val entries = remember { store.entries() }
    Screen(LocalNdot.current, npString(R.string.np_j_title), npString(R.string.np_j_review),
        npString(R.string.np_j_evenings, eveningsOf30(entries, today))) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            JournalButton(npString(R.string.np_j_back), NpButtonKind.Quiet, onBack)
        }
        val q = questions.firstOrNull { it.id == shown }
        if (damaged) JournalWarning(npString(R.string.np_j_damaged_questions))
        else if (q != null) QuestionReview(q, entries, today)
        else {
            // Removed questions stay listed: their answers are kept.
            val answered = questions.filter { question -> entries.any { answerText(question, it.answers[question.id]) != null } }
            if (answered.isEmpty()) EmptyState(npString(R.string.np_j_no_answers))
            answered.forEach {
                Surface(color = Panel, shape = NpRadius.Medium,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clickable(onClick = npHapticClick { onShow(it.id) })) {
                    Text(it.text.ifBlank { npString(R.string.np_j_ed_untitled) }, color = White, fontSize = NpType.Body,
                        modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

private fun answerText(q: JQuestion, answer: JAnswer?): String? = when (answer) {
    null -> null
    is JAnswer.Words -> answer.v.ifBlank { null }
    is JAnswer.Picks -> answer.v.joinToString(", ").ifEmpty { null }
    is JAnswer.Num -> if (q.type != JType.YESNO) answer.v.toString()
        else npString(if (answer.v == 3) R.string.np_j_yes else if (answer.v == 2) R.string.np_j_partly else R.string.np_j_no)
}

@Composable
private fun QuestionReview(q: JQuestion, entries: List<JEntry>, today: LocalDate) {
    Text(q.text.ifBlank { npString(R.string.np_j_ed_untitled) }, color = White, fontSize = NpType.Title,
        modifier = Modifier.padding(top = 12.dp))
    if (q.type == JType.SCALE || q.type == JType.YESNO) Curve(q, series(entries, q.id), today)
    val format = DateTimeFormatter.ofPattern("EEE, d. MMMM yyyy", npLocale())
    // shortcut: composes every answer at once, go lazy when years of entries make this page slow.
    entries.asReversed().forEach { e ->
        val text = answerText(q, e.answers[q.id]) ?: return@forEach
        val date = e.day.format(format)
        Text(if (e.late) npString(R.string.np_j_late_mark, date) else date, color = Muted, fontSize = NpType.Caption,
            modifier = Modifier.padding(top = 18.dp, bottom = 4.dp))
        Text(text, color = White, fontSize = NpType.Body)
    }
}

/** The last 30 days, one slot per day; only neighbouring days are joined, so gaps stay gaps. */
@Composable
private fun Curve(q: JQuestion, all: List<Pair<LocalDate, Int>>, today: LocalDate) {
    val start = today.minusDays(29)
    val points = all.filter { it.first in start..today }
    if (points.isEmpty()) return
    val max = if (q.type == JType.SCALE) 5 else 3
    val average = points.map { it.second }.average()
    val averageText = String.format(npLocale(), "%.1f", average)
    val description = npString(R.string.np_j_chart_desc, points.size, averageText)
    val line = White
    val averageColor = Muted
    val day = DateTimeFormatter.ofPattern("d. MMM", npLocale())
    Surface(color = Panel, shape = NpRadius.Large, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Column(Modifier.padding(20.dp)) {
            NpEyebrow(npString(R.string.np_j_average, averageText, max))
            Canvas(Modifier.fillMaxWidth().height(96.dp).padding(top = 14.dp).semantics { contentDescription = description }) {
                val r = 3.dp.toPx()
                fun y(v: Double) = size.height - r - (size.height - 2 * r) * ((v - 1) / (max - 1)).toFloat()
                fun dot(p: Pair<LocalDate, Int>) =
                    Offset(r + (size.width - 2 * r) * ChronoUnit.DAYS.between(start, p.first) / 29f, y(p.second.toDouble()))
                drawLine(averageColor, Offset(0f, y(average)), Offset(size.width, y(average)), 1.dp.toPx())
                points.zipWithNext().forEach { (a, b) ->
                    if (a.first.plusDays(1) == b.first) drawLine(line, dot(a), dot(b), 1.5.dp.toPx(), StrokeCap.Round)
                }
                points.forEach { drawCircle(line, r, dot(it)) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(start.format(day), color = Muted, fontSize = NpType.Caption)
                Text(today.format(day), color = Muted, fontSize = NpType.Caption)
            }
        }
    }
}

package at.lukaechen.nplanner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Logical pager page of the journal; it has no tab and sits left of Today. */
internal const val JOURNAL_PAGE = 4

/** While locked nothing of the journal is loaded or composed: the pager also builds this page next to Today. */
@Composable
internal fun JournalScreen(unlocked: Boolean, current: Boolean, settled: Boolean, askNotifications: () -> Unit, onUnlocked: () -> Unit) {
    if (!unlocked) {
        JournalLock(settled, onUnlocked)
        return
    }
    JournalPages(current, askNotifications)
}

private enum class JView { TODAY, LATE, QUESTIONS, PIN, REVIEW }

@Composable
private fun JournalPages(current: Boolean, askNotifications: () -> Unit) {
    val context = LocalContext.current
    val store = remember { JournalStore(NPlannerStore.get(context)) }
    // Fixed while the page lives, so passing 4 a.m. does not switch entries under the typing.
    val today = remember { journalDay(LocalDateTime.now()) }
    val damaged = remember { store.questionsDamaged() }
    var questions by remember { mutableStateOf(store.questions(::starterQuestions)) }
    var view by remember { mutableStateOf(JView.TODAY) }
    // The question opened in the editor or in the review.
    var opened by remember { mutableStateOf<String?>(null) }
    val scroll = LocalPageScroll.current
    LaunchedEffect(view, opened) { scroll?.scrollTo(0) }
    val back = {
        if (opened != null) opened = null else view = if (view == JView.PIN) JView.QUESTIONS else JView.TODAY
    }
    // The pager keeps this page composed next to Today, where Back must stay untouched.
    BackHandler(enabled = current && view != JView.TODAY, onBack = back)

    when (view) {
        JView.PIN -> PinSetup(store, resetting = true, onDone = back, onCancel = back)
        JView.QUESTIONS -> JournalQuestions(store, questions, damaged, opened,
            onQuestions = { questions = it; store.saveQuestions(it) },
            onEdit = { opened = it }, onChangePin = { view = JView.PIN }, onBack = back, askNotifications = askNotifications)
        JView.REVIEW -> JournalReview(store, questions, damaged, today, opened, onShow = { opened = it }, onBack = back)
        JView.LATE -> Evening(store, questions, damaged, today.minusDays(1), late = true) {
            JournalButton(npString(R.string.np_j_done), onClick = back)
        }
        JView.TODAY -> {
            var dismissed by remember { mutableStateOf(store.dismissed) }
            val yesterday = today.minusDays(1)
            val open = remember { lateDay(store, today) != null }
            val added = remember { store.entry(yesterday)?.let { it.late && !it.isEmpty } == true }
            Evening(store, questions, damaged, today, late = false, week = { evening ->
                // Damaged questions are already reported by the evening above.
                if (!damaged) reviewWeek(today)?.let { JournalWeek(store, questions, it, evening) }
            }, header = {
                if (added) LateRow(npString(R.string.np_j_late_added)) {
                    JournalButton(npString(R.string.np_j_late_edit), NpButtonKind.Quiet) { view = JView.LATE }
                } else if (open && dismissed != yesterday.toString()) LateRow(npString(R.string.np_j_late_open)) {
                    JournalButton(npString(R.string.np_j_late_dismiss), NpButtonKind.Quiet) {
                        store.dismissed = yesterday.toString()
                        dismissed = yesterday.toString()
                    }
                    JournalButton(npString(R.string.np_j_late_fill)) { view = JView.LATE }
                }
            }) {
                JournalButton(npString(R.string.np_j_review), NpButtonKind.Quiet) { view = JView.REVIEW }
                JournalButton(npString(R.string.np_j_manage), NpButtonKind.Quiet) { view = JView.QUESTIONS }
            }
        }
    }
}

@Composable
private fun Evening(store: JournalStore, questions: List<JQuestion>, questionsDamaged: Boolean, day: LocalDate, late: Boolean,
    header: @Composable () -> Unit = {}, week: @Composable (JEntry) -> Unit = {}, footer: @Composable RowScope.() -> Unit) {
    val context = LocalContext.current
    val damaged = remember(day) { store.entryDamaged(day) }
    var entry by remember(day) { mutableStateOf(store.entry(day) ?: JEntry(day)) }
    val date = day.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", npLocale()))
    Screen(LocalNdot.current, npString(R.string.np_j_title),
            npString(if (late) R.string.np_j_late_title else R.string.np_j_today_title),
            if (late) npString(R.string.np_j_late_mark, date) else date) {
            header()
            // Said instead of showing inputs: the store would silently drop whatever is typed.
            if (questionsDamaged) JournalWarning(npString(R.string.np_j_damaged_questions))
            else if (damaged) JournalWarning(npString(R.string.np_j_damaged_entry))
            else {
                fun update(changed: JEntry) {
                    entry = changed.copy(late = late || changed.late)
                    store.save(entry)
                    NPlannerJournalReminder.onSaved(context, entry)
                }
                val pending = remember(day) { pendingIntention(listOfNotNull(store.entry(day.minusDays(1))), day) }
                if (pending != null) {
                    QuestionTitle(npString(R.string.np_j_intention_result))
                    Text(pending, color = Muted, fontSize = NpType.Body, modifier = Modifier.padding(bottom = 12.dp))
                    YesNo(entry.intentionResult) { update(entry.copy(intentionResult = it)) }
                }
                // A question answered tonight stays, even if editing the pool changed tonight's pick.
                val asked = (tonight(questions, day) + questions.filter {
                    it.id in entry.answers && (it.rhythm == JRhythm.DAILY || it.rhythm == JRhythm.ROTATING)
                }).distinctBy { it.id }.filter { it.askable }
                asked.forEach { q ->
                    key(q.id) {
                        AnswerInput(q, entry.answers[q.id]) { answer ->
                            update(entry.copy(answers = if (answer == null) entry.answers - q.id else entry.answers + (q.id to answer)))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                NpTextField(npString(if (late) R.string.np_j_intention_late else R.string.np_j_intention), entry.intention, { update(entry.copy(intention = it)) })
            }
            week(entry)
            Row(Modifier.fillMaxWidth().padding(top = 26.dp), horizontalArrangement = Arrangement.End, content = footer)
    }
}

@Composable
internal fun AnswerInput(q: JQuestion, answer: JAnswer?, onAnswer: (JAnswer?) -> Unit) {
    if (q.type == JType.TEXT) {
        QuestionTitle(q.text)
        NpTextField(npString(R.string.np_j_answer), (answer as? JAnswer.Words)?.v.orEmpty(), {
            onAnswer(if (it.isEmpty()) null else JAnswer.Words(it))
        }, minLines = 3)
        return
    }
    QuestionTitle(q.text)
    val num = (answer as? JAnswer.Num)?.v
    fun pickNum(v: Int) = onAnswer(if (num == v) null else JAnswer.Num(v))
    when (q.type) {
        JType.SCALE -> {
            ChipGrid((1..5).map { it.toString() }, 5, { num == it + 1 }) { pickNum(it + 1) }
            if (q.low.isNotBlank() || q.high.isNotBlank()) Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(q.low, color = Muted, fontSize = NpType.Caption)
                Text(q.high, color = Muted, fontSize = NpType.Caption)
            }
        }
        JType.YESNO -> YesNo(num) { onAnswer(it?.let(JAnswer::Num)) }
        else -> {
            val picks = (answer as? JAnswer.Picks)?.v.orEmpty()
            // Picks of a since removed option stay visible, so they can be taken back.
            val options = (q.options + picks).distinct()
            ChipGrid(options, 2, { options[it] in picks }) {
                val next = togglePick(picks, options[it], q.type == JType.MULTI)
                onAnswer(if (next.isEmpty()) null else JAnswer.Picks(next))
            }
        }
    }
}

/** Shown as Ja, Teilweise, Nein; stored as 3, 2, 1. Tapping the chosen one clears it. */
@Composable
private fun YesNo(value: Int?, onPick: (Int?) -> Unit) =
    ChipGrid(listOf(npString(R.string.np_j_yes), npString(R.string.np_j_partly), npString(R.string.np_j_no)), 3, { value == 3 - it }) {
        onPick(if (value == 3 - it) null else 3 - it)
    }

// Not SectionLabel: that is one line, and a question must be readable in full.
@Composable
private fun QuestionTitle(text: String) =
    Text(text, color = White, fontSize = NpType.Title, modifier = Modifier.padding(top = 26.dp, bottom = 12.dp))

@Composable
internal fun ChipGrid(labels: List<String>, columns: Int, selected: (Int) -> Boolean, onClick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        labels.indices.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { i ->
                    val on = selected(i)
                    ChoiceChip(labels[i], on, Modifier.weight(1f).semantics { this.selected = on }, maxLines = Int.MAX_VALUE) { onClick(i) }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LateRow(text: String, buttons: @Composable RowScope.() -> Unit) {
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(text, color = White, fontSize = NpType.Body)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End, content = buttons)
        }
    }
}

@Composable
internal fun JournalButton(label: String, kind: NpButtonKind = NpButtonKind.Primary, onClick: () -> Unit) =
    NpDialogButton(onClick, kind, label)

@Composable
internal fun JournalWarning(text: String) =
    Text(text, color = Red, fontSize = NpType.Body,
        modifier = Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite })

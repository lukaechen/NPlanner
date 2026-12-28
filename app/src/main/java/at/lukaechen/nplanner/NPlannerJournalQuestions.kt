package at.lukaechen.nplanner

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.util.UUID

private fun rhythmLabel(r: JRhythm) = npString(when (r) {
    JRhythm.DAILY -> R.string.np_j_daily
    JRhythm.ROTATING -> R.string.np_j_rotating
    JRhythm.WEEKLY -> R.string.np_j_weekly
    JRhythm.DEEP -> R.string.np_j_deep
})

private fun typeLabel(t: JType) = npString(when (t) {
    JType.SCALE -> R.string.np_j_type_scale
    JType.YESNO -> R.string.np_j_type_yesno
    JType.SINGLE -> R.string.np_j_type_single
    JType.MULTI -> R.string.np_j_type_multi
    JType.TEXT -> R.string.np_j_type_text
})

/** Question list, or the editor of [editing]. Every change is saved at once, so locking loses nothing. */
@Composable
internal fun JournalQuestions(
    store: JournalStore, questions: List<JQuestion>, damaged: Boolean, editing: String?,
    onQuestions: (List<JQuestion>) -> Unit, onEdit: (String) -> Unit, onChangePin: () -> Unit, onBack: () -> Unit, askNotifications: () -> Unit,
) {
    val question = questions.firstOrNull { it.id == editing }
    if (question != null) {
        key(question.id) {
            QuestionEditor(store, question, onBack) { changed -> onQuestions(questions.map { if (it.id == changed.id) changed else it }) }
        }
        return
    }
    Screen(LocalNdot.current, npString(R.string.np_j_title), npString(R.string.np_j_questions), npString(R.string.np_j_saved_as_typed)) {
        if (damaged) JournalWarning(npString(R.string.np_j_damaged_questions))
        else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                JournalButton(npString(R.string.np_j_back), NpButtonKind.Quiet, onBack)
                JournalButton(npString(R.string.np_j_add)) {
                    val added = JQuestion(UUID.randomUUID().toString(), "", JType.SCALE, JRhythm.DAILY)
                    onQuestions(questions + added)
                    onEdit(added.id)
                }
            }
            JRhythm.entries.forEach { rhythm ->
                val group = questions.filter { it.rhythm == rhythm }
                if (group.isNotEmpty()) SectionLabel(rhythmLabel(rhythm))
                group.forEach { q ->
                    Surface(color = Panel, shape = NpRadius.Medium,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable(onClick = npHapticClick { onEdit(q.id) })) {
                        Column(Modifier.padding(16.dp)) {
                            Text(q.text.ifBlank { npString(R.string.np_j_ed_untitled) }, color = if (q.active) White else Muted, fontSize = NpType.Body)
                            Text(typeLabel(q.type) + if (q.active) "" else " · " + npString(R.string.np_j_ed_inactive),
                                color = Muted, fontSize = NpType.Caption)
                        }
                    }
                }
            }
        }
        JournalReminderSettings(store, askNotifications)
        LockSettings(store, onChangePin)
        if (damaged) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.End) {
            JournalButton(npString(R.string.np_j_back), NpButtonKind.Quiet, onBack)
        }
    }
}

@Composable
private fun LockSettings(store: JournalStore, onChangePin: () -> Unit) {
    SectionLabel(npString(R.string.np_j_lock_section))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        var fingerprint by remember { mutableStateOf(store.fingerprint) }
        val label = npString(R.string.np_j_fp_switch)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(label, color = White, fontSize = NpType.Body)
                Text(npString(R.string.np_j_fp_hint), color = Muted, fontSize = NpType.Caption)
            }
            Switch(checked = fingerprint, modifier = Modifier.semantics { contentDescription = label },
                onCheckedChange = { fingerprint = it; store.fingerprint = it })
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.End) {
        JournalButton(npString(R.string.np_j_pin_change), NpButtonKind.Quiet, onChangePin)
    }
}

@Composable
private fun QuestionEditor(store: JournalStore, q: JQuestion, onBack: () -> Unit, onChange: (JQuestion) -> Unit) {
    // Type and number of steps stay once an entry holds an answer, otherwise old answers change meaning.
    val answered = remember { (store.entries() + store.weeks()).any { q.id in it.answers } }
    // The raw text stays here, so a new empty line is not swallowed while typing.
    var options by remember { mutableStateOf(q.options.joinToString("\n")) }
    Screen(LocalNdot.current, npString(R.string.np_j_title), npString(R.string.np_j_ed_title), npString(R.string.np_j_saved_as_typed)) {
        NpTextField(npString(R.string.np_j_ed_text), q.text, { onChange(q.copy(text = it)) }, minLines = 2)

        SectionLabel(npString(R.string.np_j_ed_type))
        if (answered) {
            Text(typeLabel(q.type), color = White, fontSize = NpType.Body)
            Text(npString(R.string.np_j_ed_locked), color = Muted, fontSize = NpType.Caption, modifier = Modifier.padding(top = 8.dp))
        } else ChipGrid(JType.entries.map(::typeLabel), 1, { q.type == JType.entries[it] }) {
            onChange(q.copy(type = JType.entries[it]))
        }

        if (q.type == JType.SCALE) {
            Spacer(Modifier.height(10.dp))
            NpTextField(npString(R.string.np_j_ed_low), q.low, { onChange(q.copy(low = it)) })
            NpTextField(npString(R.string.np_j_ed_high), q.high, { onChange(q.copy(high = it)) })
        }

        if (q.type == JType.SINGLE || q.type == JType.MULTI) {
            Spacer(Modifier.height(10.dp))
            NpTextField(npString(R.string.np_j_ed_options), options, { typed ->
                options = typed
                onChange(q.copy(options = typed.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()))
            }, minLines = 4)
        }

        SectionLabel(npString(R.string.np_j_ed_rhythm))
        ChipGrid(JRhythm.entries.map(::rhythmLabel), 2, { q.rhythm == JRhythm.entries[it] }) {
            onChange(q.copy(rhythm = JRhythm.entries[it]))
        }
        if (!q.askable) JournalWarning(npString(R.string.np_j_ed_incomplete))

        Row(Modifier.fillMaxWidth().padding(top = 26.dp), horizontalArrangement = Arrangement.End) {
            JournalButton(npString(if (q.active) R.string.np_j_ed_stop else R.string.np_j_ed_resume), NpButtonKind.Quiet) {
                onChange(q.copy(active = !q.active))
            }
            JournalButton(npString(R.string.np_j_done), onClick = onBack)
        }
    }
}

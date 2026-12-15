package at.lukaechen.nplanner

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Times at which [rule] wants attention on [date]. Untimed kinds have none. */
internal fun reminderTimes(rule: Rule, date: LocalDate): List<LocalDateTime> {
    if (rule.archived || date.dayOfWeek.value !in rule.days) return emptyList()
    val minutes = when (rule.kind) {
        RuleKind.FIXED -> listOf(rule.timeMin)
        RuleKind.INTERVAL -> rule.slots()
        else -> emptyList()
    }
    return minutes.map { date.atStartOfDay().plusMinutes(it.toLong()) }
}

/** The first reminder time after [after] within the next week. */
internal fun nextReminder(rules: List<Rule>, after: LocalDateTime): LocalDateTime? =
    (0L..7L).asSequence().mapNotNull { offset ->
        val date = after.toLocalDate().plusDays(offset)
        rules.flatMap { reminderTimes(it, date) }.filter { it.isAfter(after) }.minOrNull()
    }.firstOrNull()

/** Goals due exactly at [at] and still open: an interval slot is open until that many slots are ticked. */
internal fun dueAt(rules: List<Rule>, at: LocalDateTime, done: (Rule) -> Int): List<Rule> =
    rules.filter { rule -> reminderTimes(rule, at.toLocalDate()).indexOf(at).let { it >= 0 && done(rule) <= it } }

internal object NPlannerReminders {
    const val KEY = "reminders"
    const val EXTRA_AT = "at"
    private const val CHANNEL = "tasks"

    private fun rules(context: Context): List<Rule> =
        runCatching { npParseRules(NPlannerStore.get(context).getString("rules", "[]") ?: "[]") }.getOrDefault(emptyList())

    /** Sets the one alarm for the next timed goal, or cancels it when reminders are off. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val next = if (NPlannerStore.get(context).getBoolean(KEY, false))
            nextReminder(rules(context), LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)) else null
        val intent = Intent(context, NPlannerReminderReceiver::class.java).putExtra(EXTRA_AT, next?.toString())
        val pending = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (next == null) {
            alarms.cancel(pending)
            return
        }
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Android 12+ lets the user withdraw exact alarms; an inexact one is better than none.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    fun notifyDue(context: Context, at: LocalDateTime) {
        NPlannerAppearance.initialize(context)
        val prefs = NPlannerStore.get(context)
        if (!prefs.getBoolean(KEY, false)) return
        val all = rules(context)
        val day = NpDay(prefs, all, at.toLocalDate())
        val due = dueAt(all, at) { day.doneCount(it) }
        if (due.isEmpty()) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, npString(R.string.np_reminder_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        due.forEach { rule ->
            @Suppress("DEPRECATION")
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
            manager.notify(rule.id.hashCode(), builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(rule.name).setContentText(npString(R.string.np_reminder_text))
                .setContentIntent(open).setAutoCancel(true).build())
        }
    }
}

class NPlannerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra(NPlannerReminders.EXTRA_AT)?.let { NPlannerReminders.notifyDue(context, LocalDateTime.parse(it)) }
        NPlannerReminders.schedule(context)
    }
}

class NPlannerReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = NPlannerReminders.schedule(context)
}

@Composable
internal fun NPlannerReminderSettings() {
    val context = LocalContext.current
    val prefs = NPlannerStore.get(context)
    var on by remember { mutableStateOf(prefs.getBoolean(NPlannerReminders.KEY, false)) }
    fun set(value: Boolean) {
        on = value
        prefs.edit().putBoolean(NPlannerReminders.KEY, value).apply()
        NPlannerReminders.schedule(context)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { set(it) }
    SectionLabel(npString(R.string.np_reminder_section), topPadding = 24.dp, bottomPadding = 10.dp)
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            val label = npString(R.string.np_reminder_title)
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(label, color = White, fontSize = NpType.Body)
                Text(npString(R.string.np_reminder_desc), color = Muted, fontSize = NpType.Caption, lineHeight = 16.sp)
            }
            Switch(checked = on, modifier = Modifier.semantics { contentDescription = label }, onCheckedChange = { wanted ->
                if (wanted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else set(wanted)
            })
        }
    }
}

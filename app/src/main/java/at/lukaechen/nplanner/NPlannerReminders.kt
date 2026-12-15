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
    if (rule.archived) return emptyList()
    if (rule.kind == RuleKind.ONE_TIME)
        return if (rule.timed && rule.oneTimeDate == date.toString()) listOf(date.atStartOfDay().plusMinutes(rule.timeMin.toLong())) else emptyList()
    if (!rule.occursOn(date)) return emptyList()
    val minutes = when (rule.kind) {
        RuleKind.FIXED -> listOf(rule.timeMin)
        RuleKind.INTERVAL -> rule.slots()
        else -> emptyList()
    }
    return minutes.map { date.atStartOfDay().plusMinutes(it.toLong()) }
}

/** Sunday 18:00: a look back at the week. */
internal const val REVIEW_MINUTE = 18 * 60

internal fun nextWeeklyReview(after: LocalDateTime): LocalDateTime =
    (0L..7L).asSequence().map { after.toLocalDate().plusDays(it).atStartOfDay().plusMinutes(REVIEW_MINUTE.toLong()) }
        .first { it.dayOfWeek == java.time.DayOfWeek.SUNDAY && it.isAfter(after) }

/** "23 of 28 goals done (82 %) · streak 5 days": done and total of the week ending on [sunday]. */
internal fun weekSummary(done: Int, total: Int, streak: Int, sessions: Int): String? {
    if (total == 0 && sessions == 0) return null
    val parts = mutableListOf<String>()
    if (total > 0) parts += npString(R.string.np_review_text, done, total, "${(done * 100 + total / 2) / total} %")
    if (streak >= 2) parts += npString(R.string.np_streak, streak)
    if (sessions > 0) parts += npString(R.string.np_review_training, sessions)
    return parts.joinToString(" · ")
}

/** Heads-up before a task with a fixed time: one hour and a quarter of an hour ahead. */
internal val LEAD_MINUTES = listOf(60, 15)
private const val EARLIEST_HEADS_UP = 7 * 60

/** Heads-up times for [rule] on [date] with their lead; never before 07:00, so early tasks do not wake you. */
internal fun leadTimes(rule: Rule, date: LocalDate): List<Pair<LocalDateTime, Int>> {
    if (rule.kind != RuleKind.FIXED && rule.kind != RuleKind.ONE_TIME) return emptyList()
    return reminderTimes(rule, date).flatMap { event ->
        LEAD_MINUTES.map { event.minusMinutes(it.toLong()) to it }
    }.filter { (at, _) -> at.hour * 60 + at.minute >= EARLIEST_HEADS_UP && at.toLocalDate() == date }
}

/** Open goals that get a heads-up of [lead] minutes exactly at [at]. */
internal fun leadDueAt(rules: List<Rule>, at: LocalDateTime, done: (Rule) -> Int): List<Pair<Rule, Int>> =
    rules.flatMap { rule -> if (done(rule) > 0) emptyList() else leadTimes(rule, at.toLocalDate()).filter { it.first == at }.map { rule to it.second } }

/** Times of day for the gentle "something is still open" nudge: three a day, no more. */
internal val NUDGE_MINUTES = listOf(9 * 60, 13 * 60, 17 * 60)

internal fun nextNudge(after: LocalDateTime): LocalDateTime =
    (0L..1L).asSequence().flatMap { offset -> NUDGE_MINUTES.map { after.toLocalDate().plusDays(offset).atStartOfDay().plusMinutes(it.toLong()) } }
        .first { it.isAfter(after) }

/** The first reminder time after [after] within the next week. */
internal fun nextReminder(rules: List<Rule>, after: LocalDateTime): LocalDateTime? =
    (0L..7L).asSequence().mapNotNull { offset ->
        val date = after.toLocalDate().plusDays(offset)
        rules.flatMap { r -> reminderTimes(r, date) + leadTimes(r, date).map { it.first } }.filter { it.isAfter(after) }.minOrNull()
    }.firstOrNull()

/** Goals due exactly at [at] and still open: an interval slot is open until that many slots are ticked. */
internal fun dueAt(rules: List<Rule>, at: LocalDateTime, done: (Rule) -> Int): List<Rule> =
    rules.filter { rule -> reminderTimes(rule, at.toLocalDate()).indexOf(at).let { it >= 0 && done(rule) <= it } }

internal object NPlannerReminders {
    const val KEY = "reminders"
    const val NUDGE_KEY = "nudges"
    const val REVIEW_KEY = "weekly_review"
    private const val REVIEW_ID = 2
    const val EXTRA_RULE = "rule"
    const val EXTRA_ACTION = "action"
    const val EXTRA_SNOOZE = "snooze"
    const val ACTION_DONE = "done"
    const val ACTION_LATER = "later"
    private const val SNOOZE_MINUTES = 30
    const val EXTRA_AT = "at"
    private const val CHANNEL = "tasks"
    private const val NUDGE_ID = 1

    private fun rules(context: Context): List<Rule> =
        runCatching { npParseRules(NPlannerStore.get(context).getString("rules", "[]") ?: "[]") }.getOrDefault(emptyList())

    /** Sets the one alarm for the next timed goal, or cancels it when reminders are off. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val prefs = NPlannerStore.get(context)
        val now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
        val next = if (prefs.getBoolean(KEY, false))
            listOfNotNull(nextReminder(rules(context), now), if (prefs.getBoolean(NUDGE_KEY, true)) nextNudge(now) else null,
                if (prefs.getBoolean(REVIEW_KEY, true)) nextWeeklyReview(now) else null).minOrNull() else null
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

    private fun actionIntent(context: Context, rule: Rule, action: String): PendingIntent =
        PendingIntent.getBroadcast(context, rule.id.hashCode() xor action.hashCode(),
            Intent(context, NPlannerReminderActionReceiver::class.java).putExtra(EXTRA_RULE, rule.id).putExtra(EXTRA_ACTION, action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** A goal notification with "Done" and "Later" buttons, so it can be handled without opening the app. */
    private fun postRule(context: Context, manager: NotificationManager, open: PendingIntent, rule: Rule, text: String) {
        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
        @Suppress("DEPRECATION")
        fun action(label: Int, key: String) = Notification.Action.Builder(null, npString(label), actionIntent(context, rule, key)).build()
        manager.notify(rule.id.hashCode(), builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(rule.name).setContentText(text).setContentIntent(open).setAutoCancel(true)
            .addAction(action(R.string.np_action_done, ACTION_DONE)).addAction(action(R.string.np_action_later, ACTION_LATER)).build())
    }

    /** Remind again in [SNOOZE_MINUTES] about one goal. Separate alarm from the main schedule. */
    fun snooze(context: Context, rule: Rule) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = PendingIntent.getBroadcast(context, rule.id.hashCode(),
            Intent(context, NPlannerReminderReceiver::class.java).putExtra(EXTRA_SNOOZE, rule.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val at = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    /** The snoozed goal is shown again, unless it was ticked off in the meantime. */
    fun notifySnoozed(context: Context, ruleId: String) {
        NPlannerAppearance.initialize(context)
        val rule = rules(context).firstOrNull { it.id == ruleId && !it.archived } ?: return
        if (NpDay(NPlannerStore.get(context), listOf(rule), LocalDate.now()).doneCount(rule) >= totalOf(rule)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, npString(R.string.np_reminder_channel), NotificationManager.IMPORTANCE_DEFAULT))
        postRule(context, manager, PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
            rule, npString(R.string.np_snooze_text))
    }

    /** Handles a tap on "Done" or "Later" in a notification. */
    fun handleAction(context: Context, ruleId: String, action: String) {
        NPlannerAppearance.initialize(context)
        context.getSystemService(NotificationManager::class.java).cancel(ruleId.hashCode())
        val data = NpWidgetData(context)
        val rule = data.rules.firstOrNull { it.id == ruleId } ?: return
        when (action) {
            ACTION_DONE -> if (data.day.doneCount(rule) < totalOf(rule)) {
                data.day.toggle(rule, data.testMode)
                NPlannerStore.flush()
                NpWidgets.refreshAsync(context)
            }
            ACTION_LATER -> snooze(context, rule)
        }
    }

    fun notifyDue(context: Context, at: LocalDateTime) {
        NPlannerAppearance.initialize(context)
        val prefs = NPlannerStore.get(context)
        if (!prefs.getBoolean(KEY, false)) return
        val all = rules(context)
        val day = NpDay(prefs, all, at.toLocalDate())
        val due = dueAt(all, at) { day.doneCount(it) }
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, npString(R.string.np_reminder_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        if (at.dayOfWeek == java.time.DayOfWeek.SUNDAY && at.hour * 60 + at.minute == REVIEW_MINUTE && prefs.getBoolean(REVIEW_KEY, true)) {
            val monday = at.toLocalDate().minusDays(6)
            val week = (0L..6L).map { day.daySnapshot(monday.plusDays(it)) }
            val sessions = (prefs.withPrefix("workout_session:").values + prefs.withPrefix("amrap_session:").values).count { raw ->
                val ended = runCatching { org.json.JSONObject(raw as String).optLong("endedAt") }.getOrDefault(0L)
                val date = java.time.Instant.ofEpochMilli(ended).atZone(ZoneId.systemDefault()).toLocalDate()
                ended > 0L && !date.isBefore(monday) && !date.isAfter(at.toLocalDate())
            }
            weekSummary(week.sumOf { it.done }, week.sumOf { it.total }, day.streak(), sessions)?.let { text ->
                @Suppress("DEPRECATION")
                val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
                manager.notify(REVIEW_ID, builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle(npString(R.string.np_review_title)).setContentText(text)
                    .setStyle(Notification.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).build())
            }
        }
        val slot = NUDGE_MINUTES.indexOf(at.hour * 60 + at.minute)
        val ahead = leadDueAt(all, at) { day.doneCount(it) }
        ahead.forEach { (rule, lead) -> postRule(context, manager, open, rule, npString(if (lead >= 60) R.string.np_lead_hour else R.string.np_lead_quarter)) }
        if (due.isEmpty() && ahead.isEmpty() && slot >= 0 && prefs.getBoolean(NUDGE_KEY, true)) {
            val left = day.dailyRules.count { !it.optional && day.doneCount(it) < totalOf(it) }
            if (left > 0) {
                val words = listOf(R.string.np_nudge_m1, R.string.np_nudge_m2, R.string.np_nudge_m3, R.string.np_nudge_m4)
                @Suppress("DEPRECATION")
                val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL) else Notification.Builder(context)
                manager.notify(NUDGE_ID, builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle(if (left == 1) npString(R.string.np_nudge_one) else npString(R.string.np_nudge_title, left))
                    .setContentText(npString(words[(at.dayOfYear + slot) % words.size]))
                    .setContentIntent(open).setAutoCancel(true).build())
            }
        }
        due.forEach { rule -> postRule(context, manager, open, rule, npString(R.string.np_reminder_text)) }
    }
}

class NPlannerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra(NPlannerReminders.EXTRA_AT)?.let { NPlannerReminders.notifyDue(context, LocalDateTime.parse(it)) }
        intent.getStringExtra(NPlannerReminders.EXTRA_SNOOZE)?.let { NPlannerReminders.notifySnoozed(context, it) }
        NPlannerReminders.schedule(context)
    }
}

class NPlannerReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val rule = intent.getStringExtra(NPlannerReminders.EXTRA_RULE) ?: return
        val action = intent.getStringExtra(NPlannerReminders.EXTRA_ACTION) ?: return
        val pending = goAsync()
        Thread { try { NPlannerReminders.handleAction(context, rule, action) } finally { pending.finish() } }.start()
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
    if (on) {
        var nudges by remember { mutableStateOf(prefs.getBoolean(NPlannerReminders.NUDGE_KEY, true)) }
        Spacer(Modifier.height(8.dp))
        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                val label = npString(R.string.np_nudge_setting)
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(label, color = White, fontSize = NpType.Body)
                    Text(npString(R.string.np_nudge_desc), color = Muted, fontSize = NpType.Caption, lineHeight = 16.sp)
                }
                Switch(checked = nudges, modifier = Modifier.semantics { contentDescription = label }, onCheckedChange = {
                    nudges = it
                    prefs.edit().putBoolean(NPlannerReminders.NUDGE_KEY, it).apply()
                    NPlannerReminders.schedule(context)
                })
            }
        }
        var review by remember { mutableStateOf(prefs.getBoolean(NPlannerReminders.REVIEW_KEY, true)) }
        Spacer(Modifier.height(8.dp))
        Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                val label = npString(R.string.np_review_title)
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(label, color = White, fontSize = NpType.Body)
                    Text(npString(R.string.np_review_desc), color = Muted, fontSize = NpType.Caption, lineHeight = 16.sp)
                }
                Switch(checked = review, modifier = Modifier.semantics { contentDescription = label }, onCheckedChange = {
                    review = it
                    prefs.edit().putBoolean(NPlannerReminders.REVIEW_KEY, it).apply()
                    NPlannerReminders.schedule(context)
                })
            }
        }
    }
}

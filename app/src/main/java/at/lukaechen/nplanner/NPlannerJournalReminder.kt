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
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The first [minute] of a day strictly after [after]. */
internal fun nextJournalReminder(after: LocalDateTime, minute: Int): LocalDateTime {
    val today = after.toLocalDate().atStartOfDay().plusMinutes(minute.toLong())
    return if (today.isAfter(after)) today else today.plusDays(1)
}

/** Independent of the general reminders. Nothing in the notification says what it is for. */
internal object NPlannerJournalReminder {
    /** Request code of both PendingIntents and the notification id. */
    private const val ID = 40
    private const val CHANNEL = "journal"

    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val store = JournalStore(NPlannerStore.get(context))
        val pending = PendingIntent.getBroadcast(context, ID, Intent(context, NPlannerJournalReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (!store.remind) {
            alarms.cancel(pending)
            return
        }
        val at = nextJournalReminder(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES), store.remindMinute)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    /** A posted reminder has nothing left to say once tonight's entry holds something. */
    fun onSaved(context: Context, entry: JEntry) {
        if (!entry.isEmpty && entry.day == journalDay(LocalDateTime.now()))
            context.getSystemService(NotificationManager::class.java).cancel(ID)
    }

    fun notifyIfOpen(context: Context) {
        NPlannerAppearance.initialize(context)
        val store = JournalStore(NPlannerStore.get(context))
        val day = journalDay(LocalDateTime.now())
        if (!store.remind || store.entryDamaged(day) || store.entry(day)?.isEmpty == false) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val text = npString(R.string.np_j_remind_text)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, text, NotificationManager.IMPORTANCE_DEFAULT))
        // The own request code keeps the page extra apart from the other intents to MainActivity.
        val open = PendingIntent.getActivity(context, ID, Intent(context, MainActivity::class.java)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(NpWidgets.EXTRA_PAGE, JOURNAL_PAGE), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.notify(ID, Notification.Builder(context, CHANNEL).setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(text).setContentIntent(open).setAutoCancel(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).build())
    }
}

class NPlannerJournalReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NPlannerJournalReminder.notifyIfOpen(context)
        NPlannerJournalReminder.schedule(context)
    }
}

@Composable
internal fun JournalReminderSettings(store: JournalStore, askNotifications: () -> Unit) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(store.remind) }
    var minute by remember { mutableIntStateOf(store.remindMinute) }
    var picking by remember { mutableStateOf(false) }
    fun allowed() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val checked = on && allowed()

    SectionLabel(npString(R.string.np_reminder_section))
    val label = npString(R.string.np_j_remind_switch)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, color = White, fontSize = NpType.Body)
            Text(npString(R.string.np_j_remind_hint), color = Muted, fontSize = NpType.Caption)
        }
        Switch(checked = checked, modifier = Modifier.semantics { contentDescription = label }, onCheckedChange = { wanted ->
            on = wanted
            store.remind = wanted
            NPlannerJournalReminder.schedule(context)
            if (wanted && !allowed()) askNotifications()
        })
    }
    if (checked) Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.End) {
        JournalButton("%02d:%02d".format(minute / 60, minute % 60), NpButtonKind.Quiet) { picking = true }
    }
    if (picking) NpTimePickerDialog(label, minute, LocalNdot.current, onDismiss = { picking = false }) {
        minute = it
        store.remindMinute = it
        NPlannerJournalReminder.schedule(context)
        picking = false
    }
}

package at.lukaechen.nplanner

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * The rest between sets as a notification: a countdown while it runs (readable on the lock screen),
 * and a vibrating one when it ends, also if the app is in the background.
 */
internal object NPlannerRestTimer {
    private const val RUNNING_ID = 7001
    private const val DONE_ID = 7002
    private const val RUNNING_CHANNEL = "rest"
    private const val DONE_CHANNEL = "rest_done"

    /** Set by MainActivity: while the app is on screen the in-app timer and haptics handle the end of a rest. */
    @Volatile var appVisible = false

    private fun pending(context: Context) = PendingIntent.getBroadcast(context, 7001,
        Intent(context, NPlannerRestEndReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun open(context: Context) = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

    /** [remainingMs] > 0 starts or restarts the countdown, 0 clears it. */
    fun sync(context: Context, remainingMs: Long) {
        val app = context.applicationContext
        val alarms = app.getSystemService(AlarmManager::class.java)
        val manager = app.getSystemService(NotificationManager::class.java)
        if (remainingMs <= 0L) {
            alarms.cancel(pending(app))
            manager.cancel(RUNNING_ID)
            return
        }
        NPlannerAppearance.initialize(app)
        val end = System.currentTimeMillis() + remainingMs
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            manager.createNotificationChannel(NotificationChannel(RUNNING_CHANNEL, npString(R.string.np_rest_channel), NotificationManager.IMPORTANCE_LOW))
        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(app, RUNNING_CHANNEL) else Notification.Builder(app)
        manager.notify(RUNNING_ID, builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(npString(R.string.np_rest_title)).setContentText(npString(R.string.np_rest_running))
            .setWhen(end).setUsesChronometer(true).setChronometerCountDown(true)
            .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open(app)).build())
        // A moment after the deadline: with the app open, the in-app timer ends first and cancels this alarm.
        val at = end + 400L
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms())
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(app))
        else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(app))
    }

    fun finished(context: Context) {
        NPlannerAppearance.initialize(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.cancel(RUNNING_ID)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            manager.createNotificationChannel(NotificationChannel(DONE_CHANNEL, npString(R.string.np_rest_done_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true); vibrationPattern = longArrayOf(0, 300, 150, 300)
            })
        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, DONE_CHANNEL) else Notification.Builder(context)
        manager.notify(DONE_ID, builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(npString(R.string.np_rest_over)).setContentText(npString(R.string.np_rest_next))
            .setContentIntent(open(context)).setAutoCancel(true).setTimeoutAfter(120_000L)
            .setVibrate(longArrayOf(0, 300, 150, 300)).build())
    }
}

class NPlannerRestEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Only while the workout is still running and a rest was pending.
        if (NPlannerStore.get(context).getLong("workout_rest_deadline_v77", 0L) > 0L) NPlannerRestTimer.finished(context)
    }
}

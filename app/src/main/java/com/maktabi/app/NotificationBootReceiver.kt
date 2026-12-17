package com.maktabi.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import org.json.JSONArray

class NotificationBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val savedAlarms = context.getSharedPreferences("maktabi_notification_schedule", Context.MODE_PRIVATE)
            .getString("alarms", "")
            .orEmpty()
        if (savedAlarms.isBlank()) return

        val alarms = JSONArray(savedAlarms)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        for (index in 0 until alarms.length()) {
            val alarm = alarms.getJSONObject(index)
            val identity = alarm.getString("identity")
            val repeatMillis = if (identity.startsWith("activity-reminder:")) {
                0L
            } else {
                alarm.optLong("repeatMillis").coerceAtLeast(0L)
            }
            var triggerTime = alarm.getLong("triggerTime")
            if (triggerTime <= now && repeatMillis > 0L) {
                val missedIntervals = (now - triggerTime) / repeatMillis + 1L
                if (missedIntervals > (Long.MAX_VALUE - triggerTime) / repeatMillis) continue
                triggerTime += missedIntervals * repeatMillis
            }
            if (triggerTime <= now) continue

            val requestCode = identity.hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                Intent(context, ReminderReceiver::class.java).apply {
                    action = "com.maktabi.app.NOTIFICATION"
                    data = Uri.parse("maktabi://notification/${Uri.encode(identity)}")
                    putExtra("notificationIdentity", identity)
                    putExtra("notificationTitle", alarm.optString("title"))
                    putExtra("notificationText", alarm.optString("text"))
                    putExtra("notificationId", identity.hashCode() and 0x7fffffff)
                    putExtra("repeatMillis", repeatMillis)
                    putExtra("repeatRequestCode", requestCode)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                } catch (_: SecurityException) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                }
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        }
    }
}

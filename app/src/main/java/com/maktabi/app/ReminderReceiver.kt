package com.maktabi.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val recoursDeadline = intent.getLongExtra("recoursDeadline", 0L)
        if (recoursDeadline > 0L) {
            val now = System.currentTimeMillis()
            if (now > recoursDeadline) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                val pending = PendingIntent.getBroadcast(context, 991, Intent(context, ReminderReceiver::class.java).setAction("maktabi.recours"), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                alarmManager.cancel(pending)
                return
            }
            if (now < recoursDeadline - 24L * 60 * 60 * 1000) return
        }
        val channelId = "hearing_reminders"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Rappels d'audience", NotificationManager.IMPORTANCE_HIGH))
        }
        val openApp = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val number = intent.getStringExtra("caseNumber").orEmpty()
        val client = intent.getStringExtra("client").orEmpty()
        val notification = android.app.Notification.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Audience / جلسة")
            .setContentText("$number · $client")
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .setPriority(android.app.Notification.PRIORITY_HIGH)
            .build()
        val reminderText = intent.getStringExtra("reminderText")
        if (!reminderText.isNullOrBlank()) {
            val reminderNotification = android.app.Notification.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Rappel / تذكير")
                .setContentText(reminderText)
                .setAutoCancel(true)
                .setContentIntent(openApp)
                .setPriority(android.app.Notification.PRIORITY_HIGH)
                .build()
            manager.notify(intent.getIntExtra("reminderId", reminderText.hashCode()), reminderNotification)
        } else {
            manager.notify(number.hashCode(), notification)
        }
    }
}
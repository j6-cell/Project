package com.deve.os

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/** Fires when a timer or reminder set by voice is due, even if DEVE has been closed. */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val msg = i.getStringExtra("text") ?: "Time's up."
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel("deve_timer", "DEVE timers and reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(c, "deve_timer") else Notification.Builder(c)
        val n = b.setContentTitle("DEVE").setContentText(msg)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setAutoCancel(true)
            .setDefaults(Notification.DEFAULT_ALL).build()
        nm.notify(msg.hashCode(), n)
    }
}

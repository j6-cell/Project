package com.deve.os

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject

/** Keeps the latest notifications in memory only. Nothing is stored on disk or sent anywhere. */
class DeveNotifService : NotificationListenerService() {
    companion object {
        private val items = ArrayList<JSONObject>()
        @Synchronized fun snapshot(): String { val a = JSONArray(); items.forEach { a.put(it) }; return a.toString() }
        @Synchronized fun put(key: String, o: JSONObject) {
            items.removeAll { it.optString("key") == key }
            items.add(0, o)
            while (items.size > 30) items.removeAt(items.size - 1)
        }
        @Synchronized fun drop(key: String) { items.removeAll { it.optString("key") == key } }
    }

    private fun toJson(s: StatusBarNotification): JSONObject? {
        if (s.packageName == packageName) return null
        val e = s.notification.extras
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(s.packageName, 0)).toString()
        } catch (x: Exception) { s.packageName }
        return JSONObject().put("key", s.key).put("app", label)
            .put("title", e.getCharSequence("android.title")?.toString() ?: "")
            .put("text", e.getCharSequence("android.text")?.toString() ?: "")
    }

    override fun onListenerConnected() { activeNotifications?.forEach { s -> toJson(s)?.let { put(s.key, it) } } }
    override fun onNotificationPosted(s: StatusBarNotification) { toJson(s)?.let { put(s.key, it) } }
    override fun onNotificationRemoved(s: StatusBarNotification) { drop(s.key) }
}

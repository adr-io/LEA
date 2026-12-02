package com.ioslauncher.launcher.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

/**
 * Keeps the number of active notifications per package and exposes it to the launcher.
 * Updated by [LauncherNotificationListener]; works without any polling.
 */
object NotificationBadgeStore {

    private val _counts = MutableLiveData<Map<String, Int>>(emptyMap())
    val counts: LiveData<Map<String, Int>> = _counts

    fun countFor(packageName: String): Int = _counts.value?.get(packageName) ?: 0

    fun publish(notifications: Array<StatusBarNotification>?) {
        val result = HashMap<String, Int>()
        notifications?.forEach { notification ->
            if (notification.isOngoing) return@forEach
            val category = notification.notification?.category
            if (category == Notification.CATEGORY_PROGRESS) return@forEach
            result[notification.packageName] = (result[notification.packageName] ?: 0) + 1
        }
        _counts.postValue(result)
    }
}

class LauncherNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationBadgeStore.publish(activeNotifications)
    }

    override fun onListenerDisconnected() {
        NotificationBadgeStore.publish(emptyArray())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        NotificationBadgeStore.publish(activeNotifications)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        NotificationBadgeStore.publish(activeNotifications)
    }
}

fun isNotificationAccessGranted(context: Context): Boolean {
    val flat = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    val expected = ComponentName(context, LauncherNotificationListener::class.java)
    return flat.split(':').any { entry ->
        ComponentName.unflattenFromString(entry) == expected
    }
}

package com.gaur.lockify

import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * User-enabled notification listener used only to signal media-session changes.
 * Lockify reads active media metadata and transport controls, never notification message text.
 */
class MusicNotificationListener : NotificationListenerService() {
    companion object {
        const val ACTION_MEDIA_CHANGED = "com.gaur.lockify.MEDIA_CHANGED"
    }

    override fun onListenerConnected() = notifyMediaChanged()
    override fun onNotificationPosted(sbn: StatusBarNotification?) = notifyMediaChanged()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = notifyMediaChanged()

    private fun notifyMediaChanged() {
        sendBroadcast(Intent(ACTION_MEDIA_CHANGED).setPackage(packageName))
    }
}

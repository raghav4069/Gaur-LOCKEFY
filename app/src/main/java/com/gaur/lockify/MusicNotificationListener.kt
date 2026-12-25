package com.gaur.lockify

import android.service.notification.NotificationListenerService

/**
 * User-enabled notification listener used only to grant MediaSessionManager access.
 * Lockify reads active media metadata and transport controls, never notification message text.
 */
class MusicNotificationListener : NotificationListenerService()

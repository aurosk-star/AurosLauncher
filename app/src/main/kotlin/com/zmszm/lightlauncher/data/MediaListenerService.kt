package com.zmszm.lightlauncher.data

import android.service.notification.NotificationListenerService

/**
 * Empty notification listener component. Its only purpose is to grant LightLauncher
 * access to MediaSessionManager.getActiveSessions(), which is required by Android to
 * read and control the currently playing media session.
 */
class MediaListenerService : NotificationListenerService()

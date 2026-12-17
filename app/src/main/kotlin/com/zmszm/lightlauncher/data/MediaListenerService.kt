package com.zmszm.lightlauncher.data

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Single notification listener component shared by the music card (media-session access)
 * and the home screen notification capsules.
 */
class MediaListenerService : NotificationListenerService() {
  override fun onListenerConnected() {
    super.onListenerConnected()
    NotificationRepository.onListenerConnected(this)
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    NotificationRepository.onListenerDisconnected()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    if (sbn != null) NotificationRepository.onNotificationPosted(this, sbn)
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    super.onNotificationRemoved(sbn)
    if (sbn != null) NotificationRepository.onNotificationRemoved(this, sbn)
  }

  override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
    super.onNotificationRankingUpdate(rankingMap)
    NotificationRepository.onNotificationRankingUpdate(this, rankingMap)
  }
}

package com.ujizin.leafy.alarm.notificator

import android.app.Notification
import android.app.PendingIntent
import androidx.core.app.NotificationCompat

/**
 * Create alarm notification for Android system.
 * */
interface AlarmNotificator {
    fun createChannel()

    /**
     * Build an alarm notification.
     *
     * @param isOngoing true for a ringing alarm the user cannot dismiss. False for a silent
     * notification the user can dismiss.
     * */
    fun getNotification(
        title: String,
        description: String,
        fullScreenIntent: PendingIntent? = null,
        contentIntent: PendingIntent? = null,
        notificationActions: List<NotificationCompat.Action>,
        isOngoing: Boolean = true,
    ): Notification

    /**
     * Post a notification. If the app may not post notifications, nothing is shown.
     * */
    fun showNotification(tag: String, notificationId: Int, notification: Notification)

    fun cancelNotification(notificationId: Int)

    fun cancelNotification(tag: String, notificationId: Int)
}

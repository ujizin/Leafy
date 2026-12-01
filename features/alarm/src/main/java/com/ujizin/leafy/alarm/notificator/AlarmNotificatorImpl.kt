package com.ujizin.leafy.alarm.notificator

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ujizin.leafy.core.components.R

internal class AlarmNotificatorImpl(private val context: Context) : AlarmNotificator {

    private val vibrateValues = longArrayOf(800, 500, 600, 300)

    private val notificationManagerCompat = NotificationManagerCompat.from(context)

    override fun getNotification(
        title: String,
        description: String,
        fullScreenIntent: PendingIntent?,
        contentIntent: PendingIntent?,
        notificationActions: List<NotificationCompat.Action>,
        isOngoing: Boolean,
    ): Notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_monochrome)
        .setContentTitle(title)
        .setContentText(description)
        .setVibrate(vibrateValues)
        .setOngoing(isOngoing)
        .setAutoCancel(!isOngoing)
        .setSilent(!isOngoing)
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setFullScreenIntent(fullScreenIntent, true)
        .setContentIntent(contentIntent)
        .apply { notificationActions.forEach(::addAction) }
        .build()

    override fun showNotification(tag: String, notificationId: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        notificationManagerCompat.notify(tag, notificationId, notification)
    }

    override fun cancelNotification(notificationId: Int) {
        notificationManagerCompat.cancel(notificationId)
    }

    override fun cancelNotification(tag: String, notificationId: Int) {
        notificationManagerCompat.cancel(tag, notificationId)
    }

    override fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val notificationChannel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        )

        notificationManagerCompat.createNotificationChannel(notificationChannel)
    }

    private companion object {
        const val CHANNEL_NAME = "leafy_alarm_channel"
        const val CHANNEL_ID = "alarm_channel"
    }
}

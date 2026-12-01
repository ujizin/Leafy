package com.ujizin.leafy.alarm.scheduler

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.app.AlarmManagerCompat
import androidx.core.net.toUri
import com.ujizin.leafy.alarm.AlarmService
import com.ujizin.leafy.alarm.extensions.alarmManager
import com.ujizin.leafy.alarm.extensions.hasAlarmPermission

internal class AlarmSchedulerImpl(private val context: Context) : AlarmScheduler {

    override fun scheduleAlarm(
        type: Int,
        triggerAtMillis: Long,
        ringtoneUri: String,
        requestCode: Int,
        bundle: Bundle,
    ) {
        val pendingIntent = createPendingIntent(ringtoneUri.toUri(), requestCode, bundle) ?: return
        val alarmManager = context.alarmManager

        // Without exact alarm access, setExact throws. An inexact alarm still rings, a little late.
        if (alarmManager.hasAlarmPermission) {
            AlarmManagerCompat.setExactAndAllowWhileIdle(
                alarmManager,
                type,
                triggerAtMillis,
                pendingIntent,
            )
        } else {
            AlarmManagerCompat.setAndAllowWhileIdle(
                alarmManager,
                type,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    override fun cancelAlarm(requestCode: Int) {
        val pendingIntent = createPendingIntent(
            requestCode = requestCode,
            flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
        ) ?: return
        context.alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /**
     * Create pending intent for alarm
     *
     * @param ringtoneUri the alarm's ringtone
     * */
    private fun createPendingIntent(
        ringtoneUri: Uri = Uri.EMPTY,
        requestCode: Int = 0,
        bundle: Bundle = Bundle.EMPTY,
        flags: Int = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    ): PendingIntent? {
        val intent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.SCHEDULE_ALARM_ACTION
            putExtra(AlarmService.RINGTONE_URI_STRINGIFY_EXTRA, ringtoneUri.toString())
            putExtras(bundle)
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(context, requestCode, intent, flags)
        } else {
            PendingIntent.getService(context, requestCode, intent, flags)
        }
    }
}

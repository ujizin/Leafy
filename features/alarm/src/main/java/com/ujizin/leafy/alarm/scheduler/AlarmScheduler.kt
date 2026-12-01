package com.ujizin.leafy.alarm.scheduler

import android.app.AlarmManager
import android.os.Bundle
import androidx.core.os.bundleOf
import com.ujizin.leafy.alarm.AlarmService
import com.ujizin.leafy.domain.model.Alarm

/**
 * Create alarm scheduler for Android Alarm Manager system.
 * */
interface AlarmScheduler {

    /**
     * Schedule alarm on Android System.
     *
     * @param type alarm manager's type, default is rtc wakeup
     * @param triggerAtMillis the time the alarm rings, in milliseconds
     * @param ringtoneUri the alarm's ringtone uri
     * @param requestCode alarm's request code
     * @param bundle bundle for pending intent
     * */
    fun scheduleAlarm(
        type: Int = AlarmManager.RTC_WAKEUP,
        triggerAtMillis: Long,
        ringtoneUri: String,
        requestCode: Int = 0,
        bundle: Bundle = Bundle.EMPTY,
    )

    /**
     * Cancel alarm scheduled on Android System.
     *
     * @param requestCode alarm's request code
     * */
    fun cancelAlarm(requestCode: Int = 0)

    /**
     * Schedule the next occurrence of the alarm on Android System.
     *
     * If the alarm has no week days, nothing is scheduled.
     *
     * @param alarm alarm to be scheduled.
     * */
    fun scheduleAlarm(alarm: Alarm) {
        val triggerAtMillis = alarm.weekDays
            .nextTriggerAtMillis(alarm.hours, alarm.minutes)
            ?: return
        scheduleAlarm(
            triggerAtMillis = triggerAtMillis,
            ringtoneUri = alarm.ringtoneUriContent,
            requestCode = alarm.id.toInt(),
            bundle = bundleOf(AlarmService.ALARM_ID_EXTRA to alarm.id),
        )
    }
}

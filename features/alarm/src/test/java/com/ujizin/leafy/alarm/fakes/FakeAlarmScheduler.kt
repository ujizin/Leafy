package com.ujizin.leafy.alarm.fakes

import android.os.Bundle
import com.ujizin.leafy.alarm.scheduler.AlarmScheduler
import com.ujizin.leafy.domain.model.Alarm

class FakeAlarmScheduler : AlarmScheduler {

    data class FakeAlarm(
        val id: Int,
        val type: Int,
        val triggerAtMillis: Long,
        val ringtoneUri: String,
        val bundle: Bundle,
    )

    private val _alarms = mutableListOf<FakeAlarm>()
    val alarms get() = _alarms.toList()

    private val _scheduledAlarms = mutableListOf<Alarm>()
    val scheduledAlarms get() = _scheduledAlarms.toList()

    override fun scheduleAlarm(alarm: Alarm) {
        _scheduledAlarms += alarm
    }

    override fun scheduleAlarm(
        type: Int,
        triggerAtMillis: Long,
        ringtoneUri: String,
        requestCode: Int,
        bundle: Bundle,
    ) {
        _alarms += FakeAlarm(
            id = requestCode,
            type = type,
            triggerAtMillis = triggerAtMillis,
            ringtoneUri = ringtoneUri,
            bundle = bundle,
        )
    }

    private val _cancelledRequestCodes = mutableListOf<Int>()
    val cancelledRequestCodes get() = _cancelledRequestCodes.toList()

    override fun cancelAlarm(requestCode: Int) {
        _cancelledRequestCodes += requestCode
        _alarms.removeAll { it.id == requestCode }
    }
}

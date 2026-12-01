package com.ujizin.leafy.alarm.scheduler

import com.ujizin.leafy.domain.model.Alarm
import com.ujizin.leafy.domain.scheduler.PlantAlarmScheduler

internal class PlantAlarmSchedulerImpl(
    private val alarmScheduler: AlarmScheduler,
) : PlantAlarmScheduler {

    override fun schedule(alarm: Alarm) = alarmScheduler.scheduleAlarm(alarm)

    override fun cancel(alarm: Alarm) = alarmScheduler.cancelAlarm(alarm.id.toInt())
}

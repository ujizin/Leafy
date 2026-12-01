package com.ujizin.leafy.domain.scheduler

import com.ujizin.leafy.domain.model.Alarm

/**
 * Schedule and cancel plant alarms on the system.
 * */
interface PlantAlarmScheduler {

    /**
     * Schedule the next occurrence of the alarm.
     *
     * @param alarm alarm to be scheduled
     * */
    fun schedule(alarm: Alarm)

    /**
     * Cancel the scheduled occurrence of the alarm.
     *
     * @param alarm alarm to be cancelled
     * */
    fun cancel(alarm: Alarm)
}

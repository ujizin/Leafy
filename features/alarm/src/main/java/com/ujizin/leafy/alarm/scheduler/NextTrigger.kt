package com.ujizin.leafy.alarm.scheduler

import com.ujizin.leafy.domain.model.WeekDay
import java.util.Calendar

/**
 * Days to check for the next trigger: today, the six days after, and the same day next week.
 * */
private const val DAYS_TO_CHECK = 8

/**
 * Get the next time, after [now], that falls on one of these week days at [hours]:[minutes].
 *
 * @return the trigger time in milliseconds, or null if the list is empty.
 * */
internal fun List<WeekDay>.nextTriggerAtMillis(
    hours: Int,
    minutes: Int,
    now: Calendar = Calendar.getInstance(),
): Long? {
    val candidate = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, hours)
        set(Calendar.MINUTE, minutes)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    repeat(DAYS_TO_CHECK) {
        val weekDay = WeekDay.entries[candidate.get(Calendar.DAY_OF_WEEK) - 1]
        if (candidate.after(now) && weekDay in this) return candidate.timeInMillis
        candidate.add(Calendar.DATE, 1)
    }

    return null
}

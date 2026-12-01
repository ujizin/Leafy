package com.ujizin.leafy.alarm.usecase

import com.ujizin.leafy.alarm.scheduler.AlarmScheduler
import com.ujizin.leafy.domain.model.Alarm
import com.ujizin.leafy.domain.result.mapResult
import com.ujizin.leafy.domain.usecase.alarm.load.LoadAlarmsUseCase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

class RescheduleAllAlarmsUseCase @Inject constructor(
    private val loadAlarmsUseCase: LoadAlarmsUseCase,
    private val alarmScheduler: AlarmScheduler,
    private val dispatcher: CoroutineDispatcher,
) {

    operator fun invoke() = loadAlarmsUseCase()
        .mapResult()
        .onEach { alarms -> alarms.forEach(::reschedule) }
        .flowOn(dispatcher)

    /**
     * Schedule an enabled alarm. Cancel a disabled one, in case an older version left it scheduled.
     * */
    private fun reschedule(alarm: Alarm) = when {
        alarm.enabled -> alarmScheduler.scheduleAlarm(alarm)
        else -> alarmScheduler.cancelAlarm(alarm.id.toInt())
    }
}

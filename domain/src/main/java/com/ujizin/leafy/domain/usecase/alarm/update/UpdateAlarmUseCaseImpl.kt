package com.ujizin.leafy.domain.usecase.alarm.update

import com.ujizin.leafy.domain.model.Alarm
import com.ujizin.leafy.domain.repository.AlarmRepository
import com.ujizin.leafy.domain.scheduler.PlantAlarmScheduler
import kotlinx.coroutines.flow.onEach

class UpdateAlarmUseCaseImpl(
    private val repository: AlarmRepository,
    private val scheduler: PlantAlarmScheduler,
) : UpdateAlarmUseCase {

    override fun invoke(alarm: Alarm) = repository.updateAlarm(alarm).onEach {
        if (alarm.enabled) scheduler.schedule(alarm) else scheduler.cancel(alarm)
    }
}

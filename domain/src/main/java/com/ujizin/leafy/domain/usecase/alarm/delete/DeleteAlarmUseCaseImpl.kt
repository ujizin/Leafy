package com.ujizin.leafy.domain.usecase.alarm.delete

import com.ujizin.leafy.domain.repository.AlarmRepository
import com.ujizin.leafy.domain.scheduler.PlantAlarmScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.onEach

class DeleteAlarmUseCaseImpl(
    private val repository: AlarmRepository,
    private val scheduler: PlantAlarmScheduler,
) : DeleteAlarmUseCase {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(plantId: Long): Flow<Unit> = repository.getAlarms(plantId)
        .flatMapConcat { alarms ->
            repository.deleteAlarmByPlantId(plantId).onEach {
                alarms.forEach(scheduler::cancel)
            }
        }
}

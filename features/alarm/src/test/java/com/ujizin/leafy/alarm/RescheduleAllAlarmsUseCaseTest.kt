package com.ujizin.leafy.alarm

import com.ujizin.leafy.alarm.AlarmTestHelper.createAlarm
import com.ujizin.leafy.alarm.fakes.FakeAlarmScheduler
import com.ujizin.leafy.alarm.usecase.RescheduleAllAlarmsUseCase
import com.ujizin.leafy.core.test.TestDispatcherRule
import com.ujizin.leafy.domain.model.Alarm
import com.ujizin.leafy.domain.result.Result
import com.ujizin.leafy.domain.usecase.alarm.load.LoadAlarmsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class RescheduleAllAlarmsUseCaseTest {

    @get:Rule
    val mainDispatcherRule = TestDispatcherRule()

    private val enabledAlarm = createAlarm(id = 1, enabled = true)
    private val disabledAlarm = createAlarm(id = 2, enabled = false)

    private val loadAlarms = object : LoadAlarmsUseCase {
        override fun invoke(plantId: Long): Flow<Result<List<Alarm>>> =
            flowOf(Result.Success(listOf(enabledAlarm, disabledAlarm)))
    }

    private val alarmScheduler = FakeAlarmScheduler()

    private val rescheduleAllAlarms = RescheduleAllAlarmsUseCase(
        loadAlarmsUseCase = loadAlarms,
        alarmScheduler = alarmScheduler,
        dispatcher = mainDispatcherRule.testDispatcher,
    )

    @Test
    fun `when rescheduling, then schedule enabled alarms and cancel disabled alarms`() = runTest {
        rescheduleAllAlarms().collect()

        assertEquals(listOf(enabledAlarm), alarmScheduler.scheduledAlarms)
        assertEquals(listOf(disabledAlarm.id.toInt()), alarmScheduler.cancelledRequestCodes)
    }
}

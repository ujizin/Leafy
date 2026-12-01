package com.ujizin.leafy

import android.app.Application
import android.util.Log
import com.ujizin.leafy.alarm.notificator.AlarmNotificator
import com.ujizin.leafy.alarm.usecase.RescheduleAllAlarmsUseCase
import com.ujizin.leafy.domain.dispatcher.IoDispatcher
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import javax.inject.Inject

@HiltAndroidApp
class LeafyApplication : Application() {

    @Inject
    lateinit var alarmNotificator: AlarmNotificator

    @Inject
    lateinit var rescheduleAllAlarmsUseCase: RescheduleAllAlarmsUseCase

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onCreate() {
        super.onCreate()
        alarmNotificator.createChannel()
        rescheduleAllAlarms()
    }

    /**
     * A force stop clears all alarms, and only a reboot or this call sets them again.
     * */
    private fun rescheduleAllAlarms() {
        rescheduleAllAlarmsUseCase()
            .catch { Log.e(TAG, "Alarms could not be rescheduled", it) }
            .launchIn(CoroutineScope(SupervisorJob() + ioDispatcher))
    }

    private companion object {
        const val TAG = "LeafyApplication"
    }
}

package com.ujizin.leafy.alarm.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.ujizin.leafy.alarm.AlarmService
import com.ujizin.leafy.alarm.usecase.RescheduleAllAlarmsUseCase
import com.ujizin.leafy.domain.dispatcher.IoDispatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onCompletion
import javax.inject.Inject

/**
 * Schedule all alarms again after an event that clears them or makes their time wrong.
 * */
@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    lateinit var rescheduleAllAlarmsUseCase: RescheduleAllAlarmsUseCase

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RESCHEDULE_ACTIONS) return

        // Keep the process alive until the alarms are scheduled.
        val pendingResult = goAsync()
        rescheduleAllAlarmsUseCase()
            .catch { Log.e(TAG, "Alarms could not be rescheduled", it) }
            .onCompletion { pendingResult.finish() }
            .launchIn(CoroutineScope(SupervisorJob() + ioDispatcher))
    }

    private companion object {
        const val TAG = "AlarmReceiver"

        val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            // Versions before the alarm service sent alarms to this receiver with this action.
            AlarmService.SCHEDULE_ALARM_ACTION,
        )
    }
}

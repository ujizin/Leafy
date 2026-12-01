package com.ujizin.leafy.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.TaskStackBuilder
import com.ujizin.leafy.alarm.extensions.alarmId
import com.ujizin.leafy.alarm.extensions.getAlarmIntent
import com.ujizin.leafy.alarm.extensions.ringtoneUri
import com.ujizin.leafy.alarm.notificator.AlarmNotificator
import com.ujizin.leafy.alarm.player.AlarmPlayer
import com.ujizin.leafy.alarm.receiver.StopPlantServiceActivity
import com.ujizin.leafy.alarm.usecase.SchedulePlantAlarmUseCase
import com.ujizin.leafy.core.navigation.Destination
import com.ujizin.leafy.core.ui.props.RequestCode
import com.ujizin.leafy.domain.dispatcher.IoDispatcher
import com.ujizin.leafy.domain.model.Alarm
import com.ujizin.leafy.domain.model.Plant
import com.ujizin.leafy.domain.result.filterNotLoading
import com.ujizin.leafy.domain.result.getOrNull
import com.ujizin.leafy.domain.usecase.plant.load.LoadPlantByAlarmIdUseCase
import com.ujizin.leafy.features.alarm.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import com.ujizin.leafy.core.components.R as CR

@AndroidEntryPoint
class AlarmService : Service() {

    @Inject
    lateinit var alarmPlayer: AlarmPlayer

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    lateinit var alarmNotificator: AlarmNotificator

    @Inject
    lateinit var loadPlantUseCaseByAlarmId: LoadPlantByAlarmIdUseCase

    @Inject
    lateinit var schedulePlantAlarmUseCase: SchedulePlantAlarmUseCase

    private val ioScope by lazy { CoroutineScope(SupervisorJob() + ioDispatcher) }

    private var wakeLock: PowerManager.WakeLock? = null

    private var isRinging = false

    private val stopAlarmPendingIntent: PendingIntent
        get() = PendingIntent.getService(
            this,
            RequestCode.ALARM,
            applicationContext.getAlarmIntent(STOP_ACTION),
            PendingIntent.FLAG_IMMUTABLE,
        )

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when {
            intent == null -> stopSelf(startId)
            intent.action == STOP_ACTION -> stopService()
            else -> startAlarm(intent, startId)
        }

        // An alarm that was cut off must not ring again later, so do not restart.
        return START_NOT_STICKY
    }

    /**
     * Start in the foreground before any other work. A service started with
     * startForegroundService must do this within seconds, or Android stops the app.
     * */
    private fun startAlarm(intent: Intent, startId: Int) {
        acquireWakeLock()

        val isForeground = runCatching {
            startForeground(NOTIFICATION_ID, getAlarmNotification(plantId = null))
        }.onFailure { Log.e(TAG, "Alarm service could not start in the foreground", it) }.isSuccess

        if (!isForeground) {
            stopSelf(startId)
            return
        }

        ioScope.launch {
            val alarm = schedulePlantAlarmUseCase(alarmId = intent.alarmId).firstOrNull()
            val plant = alarm?.let {
                loadPlantUseCaseByAlarmId(alarm.id).filterNotLoading().firstOrNull()?.getOrNull()
            }

            withContext(Dispatchers.Main) {
                when {
                    alarm != null -> startAlarmNotification(intent.ringtoneUri, alarm, plant)
                    !isRinging -> stopService()
                }
            }
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return

        wakeLock = getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
            ?.apply {
                setReferenceCounted(false)
                acquire(WAKE_LOCK_TIME_OUT_IN_MILLISECONDS)
            }
    }

    private fun stopService() {
        stopForeground()
        stopSelf()
    }

    @Suppress("DEPRECATION")
    private fun stopForeground() = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N -> stopForeground(STOP_FOREGROUND_REMOVE)
        else -> stopForeground(true)
    }

    private fun startAlarmNotification(ringtoneUri: Uri, alarm: Alarm, plant: Plant?) {
        val notificationId = alarm.id.toInt()
        alarmNotificator.cancelNotification(MISSED_ALARM_TAG, notificationId)
        startForeground(
            NOTIFICATION_ID,
            getAlarmNotification(plant?.title, plant?.description, alarm.plantId),
        )
        alarmPlayer.play(uri = ringtoneUri, onTimeOut = { onAlarmTimeOut(alarm, plant) })
        isRinging = true
    }

    /**
     * Nobody stopped the alarm. Leave a silent notification the user can open or dismiss later.
     * */
    private fun onAlarmTimeOut(alarm: Alarm, plant: Plant?) {
        alarmNotificator.showNotification(
            tag = MISSED_ALARM_TAG,
            notificationId = alarm.id.toInt(),
            notification = alarmNotificator.getNotification(
                title = plant?.title ?: getString(CR.string.app_name),
                description = plant?.description ?: getString(CR.string.alarm),
                contentIntent = getPlantPendingIntent(alarm.plantId, stopAlarm = false),
                notificationActions = emptyList(),
                isOngoing = false,
            ),
        )
        stopService()
    }

    /**
     * Build the ringing notification. Without a plant id, tapping it does nothing.
     * */
    private fun getAlarmNotification(
        title: String? = null,
        description: String? = null,
        plantId: Long?,
    ): Notification = alarmNotificator.getNotification(
        title = title ?: getString(CR.string.app_name),
        description = description ?: getString(CR.string.alarm),
        contentIntent = plantId?.let { getPlantPendingIntent(it, stopAlarm = true) },
        notificationActions = listOf(
            NotificationCompat.Action(0, getString(R.string.stop), stopAlarmPendingIntent),
        ),
    )

    /**
     * Open the plant details. If [stopAlarm] is true, also stop the ringing alarm.
     * */
    private fun getPlantPendingIntent(
        plantId: Long,
        stopAlarm: Boolean,
    ) = TaskStackBuilder.create(this).run {
        val deeplinkIntent = Intent(
            Intent.ACTION_VIEW,
            Destination.PlantDetails.createDeeplink(plantId),
        ).apply {
            putExtra(ALARM_SERVICE_EXTRA, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        addNextIntentWithParentStack(deeplinkIntent)
        if (stopAlarm) addNextIntent(StopPlantServiceActivity.getIntent(this@AlarmService))
        getPendingIntent(
            plantId.toInt(),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    override fun onDestroy() {
        ioScope.cancel()
        wakeLock?.takeIf { it.isHeld }?.release()
        alarmNotificator.cancelNotification(NOTIFICATION_ID)
        alarmPlayer.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val SCHEDULE_ALARM_ACTION = "com.ujizin.leafy.alarm.SCHEDULE_ALARM"
        private const val NOTIFICATION_ID = 1
        private const val MISSED_ALARM_TAG = "missed_alarm"
        private const val TAG = "AlarmService"
        private const val WAKE_LOCK_TAG = "Leafy:AlarmService"

        // Covers the data load and the player's 2-minute time-out.
        private const val WAKE_LOCK_TIME_OUT_IN_MILLISECONDS = 3 * 60 * 1000L
        const val STOP_ACTION = "alarm_service_stop"
        internal const val RINGTONE_URI_STRINGIFY_EXTRA = "alarm_ringtone_uri_stringify"
        internal const val ALARM_ID_EXTRA = "alarm_id"
        private const val ALARM_SERVICE_EXTRA = "alarm_service"
    }
}

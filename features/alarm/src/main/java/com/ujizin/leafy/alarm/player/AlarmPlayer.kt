package com.ujizin.leafy.alarm.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Play the alarm ringtone in a loop until [release] or the time-out.
 *
 * Each call to [play] uses a new [MediaPlayer], so a second alarm can start while one rings.
 * */
class AlarmPlayer(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())

    private var mediaPlayer: MediaPlayer? = null

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /**
     * Play the ringtone. If it cannot be played, play the default alarm sound.
     *
     * @param uri the ringtone to play
     * @param timeOutInMillis time after which the sound stops and [onTimeOut] is called
     * @param onTimeOut called on the main thread when the time-out ends
     * */
    fun play(
        uri: Uri,
        timeOutInMillis: Long = TIME_OUT_IN_MILLISECONDS,
        onTimeOut: () -> Unit = {},
    ) {
        release()
        mediaPlayer = createPlayer(uri) ?: createPlayer(defaultUri)
        handler.postDelayed({
            release()
            onTimeOut()
        }, timeOutInMillis)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        mediaPlayer?.release()
        mediaPlayer = null
    }

    private val defaultUri: Uri
        get() = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

    private fun createPlayer(uri: Uri): MediaPlayer? {
        val player = MediaPlayer()
        return try {
            player.apply {
                setAudioAttributes(audioAttributes)
                setDataSource(context, uri)
                isLooping = true
                setOnPreparedListener { it.start() }
                setOnErrorListener { failedPlayer, what, extra ->
                    Log.e(TAG, "Alarm sound failed: what=$what extra=$extra uri=$uri")
                    onPlaybackError(failedPlayer, uri)
                    true
                }
                prepareAsync()
            }
        } catch (exception: Exception) {
            Log.e(TAG, "Alarm sound could not start: uri=$uri", exception)
            player.release()
            null
        }
    }

    private fun onPlaybackError(failedPlayer: MediaPlayer, uri: Uri) {
        if (failedPlayer !== mediaPlayer) return
        failedPlayer.release()
        mediaPlayer = if (uri != defaultUri) createPlayer(defaultUri) else null
    }

    companion object {
        private const val TAG = "AlarmPlayer"
        private const val TIME_OUT_IN_MILLISECONDS = 120000L
    }
}

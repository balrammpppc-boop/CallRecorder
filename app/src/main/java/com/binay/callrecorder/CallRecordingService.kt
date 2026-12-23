package com.binay.callrecorder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A single always-on service with two jobs:
 *
 *  1. MONITOR  - runs continuously in the background (started at boot, or by
 *     the toggle in MainActivity) and checks AudioManager.mode once a second.
 *     - MODE_IN_CALL            -> a normal SIM/telephony call is active.
 *     - MODE_IN_COMMUNICATION   -> a VoIP call is active (WhatsApp, Messenger,
 *       Telegram, Meet, etc. all switch audio into this mode for their calls).
 *     - MODE_NORMAL             -> nothing is happening.
 *
 *  2. RECORD   - the moment either call-mode is seen, the speakerphone is
 *     switched on automatically and a recording segment starts (mic captures
 *     both the user's voice and whatever comes out of the speaker). If the
 *     user manually turns the speaker off mid-call, the segment is saved and
 *     recording pauses; turning it back on starts a fresh segment. When the
 *     call-mode disappears, the segment is saved, the speaker is restored to
 *     its original state, and the service goes back to just monitoring.
 *
 * CallReceiver (telephony broadcast) also pings ACTION_START_MONITOR so a SIM
 * call is caught immediately rather than waiting for the next poll tick.
 */
class CallRecordingService : Service() {

    companion object {
        const val ACTION_START_MONITOR = "com.binay.callrecorder.START_MONITOR"
        const val ACTION_STOP_MONITOR = "com.binay.callrecorder.STOP_MONITOR"
        // Kept for compatibility with CallReceiver's immediate ping.
        const val ACTION_CALL_STARTED = "com.binay.callrecorder.CALL_STARTED"
        const val ACTION_CALL_ENDED = "com.binay.callrecorder.CALL_ENDED"

        private const val NOTIF_CHANNEL_ID = "call_recording_channel"
        private const val NOTIF_ID = 42
        private const val POLL_INTERVAL_MS = 1000L
    }

    private lateinit var audioManager: AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var pollRunnable: Runnable? = null

    private var isMonitoring = false
    private var isCallActive = false
    private var isRecording = false
    private var speakerWasOnBeforeCall = false

    private var mediaRecorder: MediaRecorder? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_MONITOR, ACTION_CALL_STARTED -> startMonitoring()
            ACTION_STOP_MONITOR -> stopMonitoring()
            ACTION_CALL_ENDED -> { /* polling loop handles the stop by itself */ }
        }
        return START_STICKY
    }

    private fun startMonitoring() {
        if (isMonitoring) return
        isMonitoring = true
        MonitorPrefs.setMonitoringEnabled(this, true)
        startForeground(NOTIF_ID, buildNotification(getString(R.string.notif_monitoring)))
        startPolling()
    }

    private fun stopMonitoring() {
        isMonitoring = false
        MonitorPrefs.setMonitoringEnabled(this, false)
        stopPolling()
        if (isCallActive) endCall()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startPolling() {
        pollRunnable = object : Runnable {
            override fun run() {
                checkCallState()
                handler.postDelayed(this, POLL_INTERVAL_MS)
            }
        }
        handler.post(pollRunnable!!)
    }

    private fun stopPolling() {
        pollRunnable?.let { handler.removeCallbacks(it) }
        pollRunnable = null
    }

    /** The core decision: is a call (telephony or VoIP) active right now? */
    private fun checkCallState() {
        val mode = audioManager.mode
        val callNow = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION

        if (callNow && !isCallActive) {
            startCall()
        } else if (!callNow && isCallActive) {
            endCall()
        } else if (isCallActive) {
            // Call is still active - respect manual speaker toggles mid-call.
            val speakerOn = audioManager.isSpeakerphoneOn
            if (speakerOn && !isRecording) startRecordingSegment()
            if (!speakerOn && isRecording) stopRecordingSegment()
        }
    }

    private fun startCall() {
        isCallActive = true
        speakerWasOnBeforeCall = audioManager.isSpeakerphoneOn
        audioManager.isSpeakerphoneOn = true
        startRecordingSegment()
    }

    private fun endCall() {
        isCallActive = false
        stopRecordingSegment()
        audioManager.isSpeakerphoneOn = speakerWasOnBeforeCall
        updateNotification(getString(R.string.notif_monitoring))
    }

    private fun startRecordingSegment() {
        if (isRecording) return
        val file = newOutputFile()
        try {
            mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            isRecording = true
            updateNotification(getString(R.string.notif_recording))
        } catch (e: Exception) {
            mediaRecorder?.release()
            mediaRecorder = null
            isRecording = false
        }
    }

    private fun stopRecordingSegment() {
        if (!isRecording) return
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            mediaRecorder?.release()
        } finally {
            mediaRecorder = null
            isRecording = false
            if (isCallActive) updateNotification(getString(R.string.notif_paused))
        }
    }

    private fun newOutputFile(): File {
        val dir = recordingsDir(this)
        if (!dir.exists()) dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(dir, "Call_$stamp.m4a")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIF_CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, NOTIF_CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIF_ID, buildNotification(text))
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

/** Shared by the service and the recordings list so both agree on the folder. */
fun recordingsDir(context: Context): File {
    val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
    return File(base, "CallRecordings")
}

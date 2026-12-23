package com.binay.callrecorder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.TelephonyManager

/**
 * Telephony (SIM) calls broadcast their state, so this receiver just wakes
 * the monitor service immediately on RINGING/OFFHOOK rather than waiting for
 * its next poll tick. All of the actual start/stop/record decisions happen
 * inside CallRecordingService's AudioManager-mode poller, which also catches
 * VoIP calls (WhatsApp, Messenger, Telegram) that never send this broadcast.
 */
class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (!MonitorPrefs.isMonitoringEnabled(context)) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        if (state == TelephonyManager.EXTRA_STATE_OFFHOOK) {
            val serviceIntent = Intent(context, CallRecordingService::class.java)
            serviceIntent.action = CallRecordingService.ACTION_START_MONITOR
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }
    }
}

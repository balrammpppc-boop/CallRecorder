package com.binay.callrecorder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Restarts the always-on call monitor after the phone reboots, but only if
 * the user had monitoring switched on before the reboot (see MainActivity).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!MonitorPrefs.isMonitoringEnabled(context)) return

        val serviceIntent = Intent(context, CallRecordingService::class.java)
        serviceIntent.action = CallRecordingService.ACTION_START_MONITOR
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}

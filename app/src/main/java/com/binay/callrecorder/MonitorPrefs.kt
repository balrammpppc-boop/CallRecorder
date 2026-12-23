package com.binay.callrecorder

import android.content.Context

object MonitorPrefs {
    private const val PREFS_NAME = "monitor_prefs"
    private const val KEY_ENABLED = "monitoring_enabled"

    fun isMonitoringEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)

    fun setMonitoringEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENABLED, enabled).apply()
    }
}

package com.binay.callrecorder

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var monitoringSwitch: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        recyclerView = findViewById(R.id.recordingsRecyclerView)
        emptyView = findViewById(R.id.emptyView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        monitoringSwitch = findViewById(R.id.monitoringSwitch)
        monitoringSwitch.isChecked = MonitorPrefs.isMonitoringEnabled(this)
        monitoringSwitch.setOnCheckedChangeListener { _, isChecked ->
            val serviceIntent = Intent(this, CallRecordingService::class.java)
            if (isChecked) {
                serviceIntent.action = CallRecordingService.ACTION_START_MONITOR
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
            } else {
                serviceIntent.action = CallRecordingService.ACTION_STOP_MONITOR
                startService(serviceIntent)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadRecordings()
    }

    private fun loadRecordings() {
        val dir = recordingsDir(this)
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()

        if (files.isEmpty()) {
            recyclerView.visibility = android.view.View.GONE
            emptyView.visibility = android.view.View.VISIBLE
        } else {
            recyclerView.visibility = android.view.View.VISIBLE
            emptyView.visibility = android.view.View.GONE
            recyclerView.adapter = RecordingsAdapter(files) { file ->
                val intent = Intent(this, PlaybackActivity::class.java)
                intent.putExtra(PlaybackActivity.EXTRA_FILE_PATH, file.absolutePath)
                startActivity(intent)
            }
        }
    }
}

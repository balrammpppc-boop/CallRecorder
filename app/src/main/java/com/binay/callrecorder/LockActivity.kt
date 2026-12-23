package com.binay.callrecorder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class LockActivity : AppCompatActivity() {

    private lateinit var titleView: TextView
    private lateinit var pinInput: EditText
    private lateinit var confirmInput: EditText
    private lateinit var actionButton: Button

    private var settingUpPin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lock)

        titleView = findViewById(R.id.lockTitle)
        pinInput = findViewById(R.id.pinInput)
        confirmInput = findViewById(R.id.confirmPinInput)
        actionButton = findViewById(R.id.lockActionButton)

        settingUpPin = !PrefsHelper.hasPin(this)

        if (settingUpPin) {
            titleView.text = getString(R.string.set_pin_title)
            confirmInput.visibility = android.view.View.VISIBLE
            actionButton.text = getString(R.string.set_pin_button)
        } else {
            titleView.text = getString(R.string.enter_pin_title)
            confirmInput.visibility = android.view.View.GONE
            actionButton.text = getString(R.string.unlock_button)
        }

        actionButton.setOnClickListener {
            if (settingUpPin) handleSetPin() else handleUnlock()
        }
    }

    private fun handleSetPin() {
        val pin = pinInput.text.toString()
        val confirm = confirmInput.text.toString()
        if (pin.length < 4) {
            Toast.makeText(this, getString(R.string.pin_too_short), Toast.LENGTH_SHORT).show()
            return
        }
        if (pin != confirm) {
            Toast.makeText(this, getString(R.string.pin_mismatch), Toast.LENGTH_SHORT).show()
            return
        }
        PrefsHelper.setPin(this, pin)
        Toast.makeText(this, getString(R.string.pin_set_success), Toast.LENGTH_SHORT).show()
        proceedToApp()
    }

    private fun handleUnlock() {
        val pin = pinInput.text.toString()
        if (PrefsHelper.checkPin(this, pin)) {
            proceedToApp()
        } else {
            Toast.makeText(this, getString(R.string.wrong_pin), Toast.LENGTH_SHORT).show()
            pinInput.text.clear()
        }
    }

    private fun proceedToApp() {
        requestRuntimePermissionsIfNeeded()
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun requestRuntimePermissionsIfNeeded() {
        val needed = mutableListOf<String>()
        val perms = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        for (p in perms) {
            if (ActivityCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                needed.add(p)
            }
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 100)
        }
    }
}

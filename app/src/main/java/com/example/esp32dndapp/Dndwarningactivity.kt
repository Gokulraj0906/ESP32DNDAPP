package com.example.esp32dndapp

import android.app.Activity
import android.app.NotificationManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

/**
 * Transparent popup Activity that warns the user they cannot disable DND
 * while the ESP32 device is connected.
 *
 * Launch this from a BroadcastReceiver that catches
 * NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED when ESP32 is connected.
 */
class DndWarningActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Make it look like a dialog
        setContentView(R.layout.activity_dnd_warning)

        val message = findViewById<TextView>(R.id.dndWarningMessage)
        val btnOk = findViewById<Button>(R.id.btnDndWarningOk)

        message.text = "⚠️ DND is managed by your ESP32 device.\n\nDo Not Disturb cannot be turned off while the device is connected."

        btnOk.setOnClickListener {
            // Re-enable DND (user tried to turn it off — put it back)
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (nm.isNotificationPolicyAccessGranted) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            }
            finish()
        }
    }
}

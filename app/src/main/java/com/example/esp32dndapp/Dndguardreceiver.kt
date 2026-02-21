package com.example.esp32dndapp

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * Listens for NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED.
 * If the ESP32 is connected and someone turns off DND, we:
 *   1. Show the DndWarningActivity popup
 *   2. Re-enable DND after a short delay
 */
class DndGuardReceiver : BroadcastReceiver() {

    private val TAG = "DndGuardReceiver"

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED) return

        val prefs = context.getSharedPreferences("esp32_prefs", Context.MODE_PRIVATE)
        val isEsp32Connected = prefs.getBoolean("esp32_connected", false)

        if (!isEsp32Connected) {
            Log.d(TAG, "ESP32 not connected — DND change allowed")
            return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val currentFilter = nm.currentInterruptionFilter

        // If DND was turned OFF (filter = INTERRUPTION_FILTER_ALL or ALARMS or PRIORITY)
        // while ESP32 is connected → restore it and show warning
        if (currentFilter != NotificationManager.INTERRUPTION_FILTER_NONE) {
            Log.d(TAG, "⚠️ DND turned off while ESP32 connected — restoring")

            // Show warning popup
            try {
                val warningIntent = Intent(context, DndWarningActivity::class.java)
                warningIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                warningIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                warningIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                context.startActivity(warningIntent)
            } catch (e: Exception) {
                Log.e(TAG, "Error showing warning: ${e.message}")
            }

            // Re-enable DND after a short delay (so the state-change storm settles)
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    if (nm.isNotificationPolicyAccessGranted) {
                        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
                        Log.d(TAG, "DND re-enabled by DndGuardReceiver")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error re-enabling DND: ${e.message}")
                }
            }, 500)
        }
    }
}
package com.example.esp32dndapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.esp32dndapp.services.BluetoothService

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Boot completed — starting BluetoothService")

            val serviceIntent = Intent(context, BluetoothService::class.java)

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    // Start as foreground service on Android 8+ (API 26+)
                    context.startForegroundService(serviceIntent)
                } else {
                    // Normal background service for older Android (7 and below)
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Log.e("BootReceiver", "Failed to start service: ${e.message}")
            }
        }
    }
}

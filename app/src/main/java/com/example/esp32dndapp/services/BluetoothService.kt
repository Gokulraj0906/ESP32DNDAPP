package com.example.esp32dndapp.services

import android.Manifest
import android.app.*
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import com.example.esp32dndapp.R

class BluetoothService : Service() {

    private val TAG = "BluetoothService"
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private val notificationId = 1
    // main mac address for esp32
//    private val targetDeviceMac = "24:0A:C4:B4:A4:6E"

    // this is for headphone
    private val targetDeviceMac = "C1:E6:62:C3:55:97"

//    private val targetDeviceMac = "B5:A4:0B:41:3F:98"

    private var notificationManager: NotificationManager? = null
    private var isEsp32Connected = false
    private var dndGuardReceiver: BroadcastReceiver? = null
    private var hasDisconnectedOthers = false

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Bug 1 fix: clear any stale state from a previous crash so DND is
        // never enabled without a real live connection.
        clearConnectionState()
        disableDnd()

        startForegroundCompat()
        monitorBluetoothConnection()
        monitorBluetoothState()   // Bug 2 fix: watch for BT adapter on/off
    }

    // ── State helpers ─────────────────────────────────────────────────────────

    private fun clearConnectionState() {
        isEsp32Connected = false
        hasDisconnectedOthers = false
        getSharedPreferences("esp32_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("esp32_connected", false).apply()
    }

    private fun setEsp32Connected(connected: Boolean) {
        isEsp32Connected = connected
        getSharedPreferences("esp32_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("esp32_connected", connected).apply()
        if (connected) registerDndGuard() else {
            unregisterDndGuard()
            hasDisconnectedOthers = false
        }
    }

    // ── DND guard ─────────────────────────────────────────────────────────────

    private fun registerDndGuard() {
        if (dndGuardReceiver != null) return
        dndGuardReceiver = com.example.esp32dndapp.DndGuardReceiver()
        registerReceiver(
            dndGuardReceiver,
            IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        )
        Log.d(TAG, "DndGuardReceiver registered")
    }

    private fun unregisterDndGuard() {
        dndGuardReceiver?.let {
            try { unregisterReceiver(it) } catch (_: Exception) {}
            dndGuardReceiver = null
        }
    }

    // ── Foreground notification ───────────────────────────────────────────────

    private fun startForegroundCompat() {
        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            createNotificationChannel() else ""

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, channelId)
        else
            Notification.Builder(this)

        startForeground(
            notificationId,
            builder
                .setContentTitle("ESP32 DND Service")
                .setContentText("Waiting for ESP32 connection…")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                .build()
        )
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotificationChannel(): String {
        val channelId = "esp32_dnd_service_channel"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channelId, "ESP32 DND Service", NotificationManager.IMPORTANCE_LOW)
        )
        return channelId
    }

    // ── BT device connect / disconnect ────────────────────────────────────────

    private fun monitorBluetoothConnection() {
        if (bluetoothAdapter == null) { stopSelf(); return }
        registerReceiver(connectionReceiver, IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        })
    }

    private val connectionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                intent?.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            else
                @Suppress("DEPRECATION")
                intent?.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)

            val action = intent?.action ?: return
            if (device == null) return

            if (ActivityCompat.checkSelfPermission(
                    this@BluetoothService, Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
            ) return

            val isTarget = device.address.equals(targetDeviceMac, ignoreCase = true)

            when (action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    if (isTarget) {
                        Log.d(TAG, "✅ ESP32 CONNECTED")
                        setEsp32Connected(true)
                        enableDnd()
                        startService(Intent(this@BluetoothService, AppMonitorService::class.java))
                        Handler(Looper.getMainLooper()).postDelayed({ disconnectOtherDevices() }, 2000)
                    }
                    // Ignore non-ESP32 device reconnects (e.g. camera audio routing)
                }

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    if (isTarget) {
                        Log.d(TAG, "❌ ESP32 DISCONNECTED via ACL")
                        handleEsp32Disconnected()
                    }
                }
            }
        }
    }

    // ── Bug 2 fix: BT adapter turned off entirely ─────────────────────────────

    private fun monitorBluetoothState() {
        registerReceiver(bluetoothStateReceiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
    }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val state = intent?.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                ?: return
            if (state == BluetoothAdapter.STATE_TURNING_OFF || state == BluetoothAdapter.STATE_OFF) {
                if (isEsp32Connected) {
                    Log.d(TAG, "🔵 Bluetooth turned OFF — treating as ESP32 disconnect")
                    handleEsp32Disconnected()
                }
            }
        }
    }

    private fun handleEsp32Disconnected() {
        setEsp32Connected(false)
        disableDnd()
        stopService(Intent(this, AppMonitorService::class.java))
        stopService(Intent(this, CameraLockService::class.java))
        // Retry after 1 s to guarantee DND is off
        Handler(Looper.getMainLooper()).postDelayed({ disableDnd() }, 1000)
    }

    // ── Disconnect all non-ESP32 paired devices (once per session) ────────────

    private fun disconnectOtherDevices() {
        if (hasDisconnectedOthers) return

        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        try {
            val pairedDevices = bluetoothAdapter?.bondedDevices ?: return
            var disconnectedAny = false

            for (device in pairedDevices) {
                if (device.address.equals(targetDeviceMac, ignoreCase = true)) continue
                val addr = device.address
                disconnectedAny = true

                // A2DP (music / audio)
                try {
                    bluetoothAdapter?.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
                        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                            try {
                                proxy.javaClass.getMethod("disconnect", BluetoothDevice::class.java)
                                    .invoke(proxy, device)
                                Log.d(TAG, "A2DP disconnected: $addr")
                            } catch (ex: SecurityException) {
                                Log.w(TAG, "A2DP disconnect denied: ${ex.message}")
                            } catch (ex: Exception) {
                                Log.w(TAG, "A2DP disconnect failed for $addr: ${ex.message}")
                            } finally {
                                bluetoothAdapter.closeProfileProxy(profile, proxy)
                            }
                        }
                        override fun onServiceDisconnected(profile: Int) {}
                    }, BluetoothProfile.A2DP)
                } catch (se: SecurityException) {
                    Log.w(TAG, "A2DP proxy denied: ${se.message}")
                } catch (e: Exception) {
                    Log.w(TAG, "A2DP proxy error for $addr: ${e.message}")
                }

                // HEADSET (hands-free)
                try {
                    bluetoothAdapter?.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
                        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                            try {
                                proxy.javaClass.getMethod("disconnect", BluetoothDevice::class.java)
                                    .invoke(proxy, device)
                                Log.d(TAG, "HEADSET disconnected: $addr")
                            } catch (ex: SecurityException) {
                                Log.w(TAG, "HEADSET disconnect denied: ${ex.message}")
                            } catch (ex: Exception) {
                                Log.w(TAG, "HEADSET disconnect failed for $addr: ${ex.message}")
                            } finally {
                                bluetoothAdapter.closeProfileProxy(profile, proxy)
                            }
                        }
                        override fun onServiceDisconnected(profile: Int) {}
                    }, BluetoothProfile.HEADSET)
                } catch (se: SecurityException) {
                    Log.w(TAG, "HEADSET proxy denied: ${se.message}")
                } catch (e: Exception) {
                    Log.w(TAG, "HEADSET proxy error for $addr: ${e.message}")
                }
            }

            if (disconnectedAny) {
                hasDisconnectedOthers = true
                Log.d(TAG, "✅ Other devices disconnected")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in disconnectOtherDevices: ${e.message}")
        }
    }

    // ── DND helpers ───────────────────────────────────────────────────────────

    private fun enableDnd() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            Log.d(TAG, "🔕 DND ENABLED")
        } else {
            Log.w(TAG, "DND policy access not granted")
        }
    }

    private fun disableDnd() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.isNotificationPolicyAccessGranted) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                Log.d(TAG, "🔔 DND DISABLED")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error disabling DND: ${e.message}", e)
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(connectionReceiver) } catch (_: Exception) {}
        try { unregisterReceiver(bluetoothStateReceiver) } catch (_: Exception) {}
        if (isEsp32Connected) disableDnd()
        clearConnectionState()
        unregisterDndGuard()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
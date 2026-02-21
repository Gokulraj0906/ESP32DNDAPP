//package com.example.esp32dndapp
//
//import android.Manifest
//import android.app.NotificationManager
//import android.content.Context
//import android.content.Intent
//import android.content.pm.PackageManager
//import android.net.Uri
//import android.os.Build
//import android.os.Bundle
//import android.provider.Settings
//import android.widget.Button
//import android.widget.Toast
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.appcompat.app.AppCompatActivity
//import androidx.core.app.ActivityCompat
//import com.example.esp32dndapp.services.BluetoothService
//
//class MainActivity : AppCompatActivity() {
//
//    private val PREFS = "esp32_prefs"
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_main)
//
//        // Buttons (optional UI)
//        findViewById<Button>(R.id.startServiceBtn).setOnClickListener {
//            startBluetoothService()
//        }
//        findViewById<Button>(R.id.stopServiceBtn).setOnClickListener {
//            stopService(Intent(this, BluetoothService::class.java))
//            Toast.makeText(this, "Service stopped", Toast.LENGTH_SHORT).show()
//        }
//
//        checkAndRequestPermissions()
//        checkDndPermission()
//        checkOverlayPermission()
//        checkUsageAccess()
//
//        // Optionally start automatically
//        startBluetoothService()
//    }
//
//    private fun startBluetoothService() {
//        val permissionOk = checkBluetoothPermissions()
//        if (!permissionOk) {
//            Toast.makeText(this, "Grant Bluetooth permissions first", Toast.LENGTH_LONG).show()
//            return
//        }
//        val serviceIntent = Intent(this, BluetoothService::class.java)
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            startForegroundService(serviceIntent)
//        } else {
//            startService(serviceIntent)
//        }
//        Toast.makeText(this, "ESP32 DND Service started", Toast.LENGTH_SHORT).show()
//    }
//
//    private fun checkBluetoothPermissions(): Boolean {
//        val perms = mutableListOf(
//            Manifest.permission.BLUETOOTH_CONNECT,
//            Manifest.permission.BLUETOOTH_SCAN,
//            Manifest.permission.ACCESS_FINE_LOCATION
//        )
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//            perms.add(Manifest.permission.POST_NOTIFICATIONS)
//        }
//        return perms.all { ActivityCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
//    }
//
//    private fun checkAndRequestPermissions() {
//        val perms = mutableListOf(
//            Manifest.permission.BLUETOOTH_CONNECT,
//            Manifest.permission.BLUETOOTH_SCAN,
//            Manifest.permission.ACCESS_FINE_LOCATION
//        )
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//            perms.add(Manifest.permission.POST_NOTIFICATIONS)
//        }
//        val toRequest = perms.filter {
//            ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
//        }
//        if (toRequest.isNotEmpty()) {
//            ActivityCompat.requestPermissions(this, toRequest.toTypedArray(), 100)
//        }
//    }
//
//    private fun checkDndPermission() {
//        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//        if (!nm.isNotificationPolicyAccessGranted) {
//            Toast.makeText(this, "Please grant Do Not Disturb access", Toast.LENGTH_LONG).show()
//            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
//            dndLauncher.launch(intent)
//        }
//    }
//
//    private val dndLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
//
//    private fun checkOverlayPermission() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
//            Toast.makeText(this, "Please allow Display over other apps", Toast.LENGTH_LONG).show()
//            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
//            startActivity(intent)
//        }
//    }
//
//    private fun checkUsageAccess() {
//        // Usage access must be manually granted in Settings
//        // We check if enabled and if not, open settings screen to ask
//        val usageAllowed = isUsageAccessGranted()
//        if (!usageAllowed) {
//            Toast.makeText(this, "Please grant Usage Access (Apps with usage access)", Toast.LENGTH_LONG).show()
//            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
//        }
//    }
//
//    private fun isUsageAccessGranted(): Boolean {
//        val appOps = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
//        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
//            appOps.unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
//        } else {
//            appOps.checkOpNoThrow("GET_USAGE_STATS", android.os.Process.myUid(), packageName)
//        }
//        return mode == android.app.AppOpsManager.MODE_ALLOWED
//    }
//}


//===================== improved version ===========================
//package com.example.esp32dndapp
//
//import android.Manifest
//import android.app.NotificationManager
//import android.content.Context
//import android.content.Intent
//import android.content.pm.PackageManager
//import android.os.Build
//import android.os.Bundle
//import android.provider.Settings
//import android.widget.Toast
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.appcompat.app.AppCompatActivity
//import androidx.core.app.ActivityCompat
//import com.example.esp32dndapp.services.BluetoothService
//
//class MainActivity : AppCompatActivity() {
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_main)
//
//        checkAndRequestPermissions()
//        checkDndPermission()
//        startBluetoothService()
//        requestOverlayPermission()
//        requestUsageStatsPermission()
//    }
//
//    private fun startBluetoothService() {
//        val intent = Intent(this, BluetoothService::class.java)
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//            startForegroundService(intent)
//        else
//            startService(intent)
//
//        Toast.makeText(this, "ESP32 DND Service Running", Toast.LENGTH_SHORT).show()
//    }
//
//    private fun checkAndRequestPermissions() {
//        val permissions = mutableListOf(
//            Manifest.permission.BLUETOOTH_CONNECT,
//            Manifest.permission.BLUETOOTH_SCAN,
//            Manifest.permission.ACCESS_FINE_LOCATION
//        )
//
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
//            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
//
//        val notGranted = permissions.filter {
//            ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
//        }
//
//        if (notGranted.isNotEmpty())
//            ActivityCompat.requestPermissions(this, notGranted.toTypedArray(), 100)
//    }
//
//    private fun checkDndPermission() {
//        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//        if (!nm.isNotificationPolicyAccessGranted) {
//            Toast.makeText(this, "Please allow Do Not Disturb access", Toast.LENGTH_LONG).show()
//            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
//            dndPermissionLauncher.launch(intent)
//        }
//    }
//
//    private fun requestOverlayPermission() {
//        if (!Settings.canDrawOverlays(this)) {
//            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
//            startActivity(intent)
//        }
//    }
//
//    private fun requestUsageStatsPermission() {
//        try {
//            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
//            startActivity(intent)
//        } catch (_: Exception) {
//        }
//    }
//
//    private val dndPermissionLauncher =
//        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}
//}

//============================ final version ==========  this ok but not on 1+ devices  =================================================================
//package com.example.esp32dndapp
//
//import android.Manifest
//import android.app.NotificationManager
//import android.content.Context
//import android.content.Intent
//import android.content.pm.PackageManager
//import android.os.Build
//import android.os.Bundle
//import android.provider.Settings
//import android.util.Log
//import android.widget.Button
//import android.widget.TextView
//import android.widget.Toast
//import androidx.activity.result.contract.ActivityResultContracts
//import androidx.appcompat.app.AppCompatActivity
//import androidx.core.app.ActivityCompat
//import androidx.core.content.ContextCompat
//import com.example.esp32dndapp.services.BluetoothService
//
//class MainActivity : AppCompatActivity() {
//
//    private val TAG = "MainActivity"
//
//    // UI Elements
//    private lateinit var startServiceBtn: Button
//    private lateinit var stopServiceBtn: Button
//    private lateinit var bluetoothStatus: TextView
//    private lateinit var cameraLockStatus: TextView
//    private lateinit var deviceStatus: TextView
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_main)
//
//        Log.d(TAG, "MainActivity created")
//
//        // Initialize UI elements
//        initializeUI()
//
//        // Request permissions in sequence
//        checkAndRequestPermissions()
//        checkDndPermission()
//        requestOverlayPermission()
//        requestUsageStatsPermission()
//
//        // Start Bluetooth service after a short delay to ensure permissions are processed
//        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
//            startBluetoothService()
//        }, 1000)
//    }
//
//    private fun initializeUI() {
//        startServiceBtn = findViewById(R.id.startServiceBtn)
//        stopServiceBtn = findViewById(R.id.stopServiceBtn)
//        bluetoothStatus = findViewById(R.id.bluetoothStatus)
//        cameraLockStatus = findViewById(R.id.cameraLockStatus)
//        deviceStatus = findViewById(R.id.deviceStatus)
//
//        // Set button listeners
//        startServiceBtn.setOnClickListener {
//            startBluetoothService()
//        }
//
//        stopServiceBtn.setOnClickListener {
//            stopBluetoothService()
//        }
//
//        // Update initial status
//        updateStatusUI()
//    }
//
//    private fun startBluetoothService() {
//        try {
//            val intent = Intent(this, BluetoothService::class.java)
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                startForegroundService(intent)
//            } else {
//                startService(intent)
//            }
//            Log.d(TAG, "Bluetooth service started")
//            bluetoothStatus.apply {
//                text = "Active"
//                setTextColor(getColor(android.R.color.holo_green_dark))
//            }
//            Toast.makeText(this, "ESP32 DND Service Running", Toast.LENGTH_SHORT).show()
//            updateStatusUI()
//        } catch (e: Exception) {
//            Log.e(TAG, "Error starting Bluetooth service: ${e.message}")
//            Toast.makeText(this, "Error starting service: ${e.message}", Toast.LENGTH_LONG).show()
//        }
//    }
//
//    private fun stopBluetoothService() {
//        try {
//            val intent = Intent(this, BluetoothService::class.java)
//            stopService(intent)
//            Log.d(TAG, "Bluetooth service stopped")
//            bluetoothStatus.apply {
//                text = "Inactive"
//                setTextColor(getColor(android.R.color.holo_red_dark))
//            }
//            cameraLockStatus.apply {
//                text = "Disabled"
//                setTextColor(getColor(android.R.color.holo_red_dark))
//            }
//            deviceStatus.apply {
//                text = "None"
//                setTextColor(getColor(android.R.color.holo_red_dark))
//            }
//            Toast.makeText(this, "ESP32 DND Service Stopped", Toast.LENGTH_SHORT).show()
//        } catch (e: Exception) {
//            Log.e(TAG, "Error stopping Bluetooth service: ${e.message}")
//            Toast.makeText(this, "Error stopping service: ${e.message}", Toast.LENGTH_LONG).show()
//        }
//    }
//
//    private fun updateStatusUI() {
//        // Check if service is running
//        val isServiceRunning = isBluetoothServiceRunning()
//        if (isServiceRunning) {
//            bluetoothStatus.apply {
//                text = "Active"
//                setTextColor(getColor(android.R.color.holo_green_dark))
//            }
//        } else {
//            bluetoothStatus.apply {
//                text = "Inactive"
//                setTextColor(getColor(android.R.color.holo_red_dark))
//            }
//        }
//    }
//
//    private fun isBluetoothServiceRunning(): Boolean {
//        val manager = getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
//        @Suppress("DEPRECATION")
//        return manager.getRunningServices(Integer.MAX_VALUE).any {
//            it.service.className == "com.example.esp32dndapp.services.BluetoothService"
//        }
//    }
//
//    private fun checkAndRequestPermissions() {
//        val permissions = mutableListOf(
//            Manifest.permission.BLUETOOTH,
//            Manifest.permission.BLUETOOTH_ADMIN,
//            Manifest.permission.BLUETOOTH_CONNECT,
//            Manifest.permission.BLUETOOTH_SCAN,
//            Manifest.permission.ACCESS_FINE_LOCATION,
//            Manifest.permission.ACCESS_COARSE_LOCATION
//        )
//
//        // Add notification permission for Android 13+
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
//        }
//
//        // Check which permissions are not granted
//        val notGranted = permissions.filter {
//            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
//        }
//
//        if (notGranted.isNotEmpty()) {
//            Log.d(TAG, "Requesting permissions: $notGranted")
//            ActivityCompat.requestPermissions(this, notGranted.toTypedArray(), 100)
//        } else {
//            Log.d(TAG, "All required permissions already granted")
//        }
//    }
//
//    private fun checkDndPermission() {
//        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//        if (!nm.isNotificationPolicyAccessGranted) {
//            Log.d(TAG, "DND permission not granted, requesting...")
//            Toast.makeText(this, "Please allow Do Not Disturb access", Toast.LENGTH_LONG).show()
//            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
//            dndPermissionLauncher.launch(intent)
//        } else {
//            Log.d(TAG, "DND permission already granted")
//        }
//    }
//
//    private fun requestOverlayPermission() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//            if (!Settings.canDrawOverlays(this)) {
//                Log.d(TAG, "Overlay permission not granted, requesting...")
//                Toast.makeText(this, "Please allow Overlay permission", Toast.LENGTH_LONG).show()
//                val intent = Intent(
//                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
//                    android.net.Uri.parse("package:$packageName")
//                )
//                overlayPermissionLauncher.launch(intent)
//            } else {
//                Log.d(TAG, "Overlay permission already granted")
//            }
//        }
//    }
//
//    private fun requestUsageStatsPermission() {
//        try {
//            // Check if usage stats permission is already granted
//            val appOpsManager = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
//            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
//                appOpsManager.unsafeCheckOpNoThrow(
//                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
//                    android.os.Process.myUid(),
//                    packageName
//                )
//            } else {
//                @Suppress("DEPRECATION")
//                appOpsManager.checkOpNoThrow(
//                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
//                    android.os.Process.myUid(),
//                    packageName
//                )
//            }
//
//            if (mode != android.app.AppOpsManager.MODE_ALLOWED) {
//                Log.d(TAG, "Usage stats permission not granted, requesting...")
//                Toast.makeText(this, "Please allow Usage Access", Toast.LENGTH_LONG).show()
//                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
//                usageStatsPermissionLauncher.launch(intent)
//            } else {
//                Log.d(TAG, "Usage stats permission already granted")
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error checking usage stats permission: ${e.message}")
//        }
//    }
//
//    override fun onRequestPermissionsResult(
//        requestCode: Int,
//        permissions: Array<String>,
//        grantResults: IntArray
//    ) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
//
//        if (requestCode == 100) {
//            val deniedPermissions = permissions.filterIndexed { index, _ ->
//                grantResults[index] != PackageManager.PERMISSION_GRANTED
//            }
//
//            if (deniedPermissions.isEmpty()) {
//                Log.d(TAG, "All permissions granted")
//                Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show()
//            } else {
//                Log.w(TAG, "Permissions denied: $deniedPermissions")
//                Toast.makeText(this, "Some permissions were denied: $deniedPermissions", Toast.LENGTH_LONG).show()
//            }
//        }
//    }
//
//    override fun onResume() {
//        super.onResume()
//        updateStatusUI()
//    }
//
//    // Permission launchers
//    private val dndPermissionLauncher =
//        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//            if (nm.isNotificationPolicyAccessGranted) {
//                Log.d(TAG, "DND permission granted by user")
//                Toast.makeText(this, "DND permission granted", Toast.LENGTH_SHORT).show()
//            } else {
//                Log.w(TAG, "DND permission denied by user")
//                Toast.makeText(this, "DND permission denied", Toast.LENGTH_SHORT).show()
//            }
//        }
//
//    private val overlayPermissionLauncher =
//        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//            if (Settings.canDrawOverlays(this)) {
//                Log.d(TAG, "Overlay permission granted by user")
//                Toast.makeText(this, "Overlay permission granted", Toast.LENGTH_SHORT).show()
//            } else {
//                Log.w(TAG, "Overlay permission denied by user")
//                Toast.makeText(this, "Overlay permission denied", Toast.LENGTH_SHORT).show()
//            }
//        }
//
//    private val usageStatsPermissionLauncher =
//        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
//            Log.d(TAG, "Usage stats permission screen returned")
//            Toast.makeText(this, "Please enable Usage Access for this app", Toast.LENGTH_SHORT).show()
//        }
//}

package com.example.esp32dndapp

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.esp32dndapp.services.BluetoothService

class MainActivity : AppCompatActivity() {

    private val TAG = "MainActivity"

    private lateinit var startServiceBtn: Button
    private lateinit var stopServiceBtn: Button
    private lateinit var bluetoothStatus: TextView
    private lateinit var cameraLockStatus: TextView
    private lateinit var deviceStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initializeUI()

        // Step 1: runtime permissions (Bluetooth, notifications)
        checkAndRequestPermissions()

        // Step 2: DND policy access
        checkDndPermission()

        // Step 3: overlay (draw over other apps)
        requestOverlayPermission()

        // Step 4: usage stats (foreground app detection)
        requestUsageStatsPermission()

        // Step 5: battery optimization whitelist
        // OnePlus/OxygenOS REQUIRES this — without it the service is killed
        // within minutes regardless of START_STICKY or foreground notification.
        requestBatteryOptimizationExemption()

        // Start service after short delay so permissions settle
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            startBluetoothService()
        }, 1000)
    }

    // ── UI ────────────────────────────────────────────────────────────────────

    private fun initializeUI() {
        startServiceBtn   = findViewById(R.id.startServiceBtn)
        stopServiceBtn    = findViewById(R.id.stopServiceBtn)
        bluetoothStatus   = findViewById(R.id.bluetoothStatus)
        cameraLockStatus  = findViewById(R.id.cameraLockStatus)
        deviceStatus      = findViewById(R.id.deviceStatus)

        startServiceBtn.setOnClickListener { startBluetoothService() }
        stopServiceBtn.setOnClickListener  { stopBluetoothService()  }

        updateStatusUI()
    }

    private fun startBluetoothService() {
        try {
            val intent = Intent(this, BluetoothService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                startForegroundService(intent)
            else
                startService(intent)

            Log.d(TAG, "BluetoothService started")
            bluetoothStatus.text = "Active"
            bluetoothStatus.setTextColor(getColor(android.R.color.holo_green_dark))
            Toast.makeText(this, "ESP32 DND Service Running", Toast.LENGTH_SHORT).show()
            updateStatusUI()
        } catch (e: Exception) {
            Log.e(TAG, "Error starting service: ${e.message}")
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopBluetoothService() {
        try {
            stopService(Intent(this, BluetoothService::class.java))
            Log.d(TAG, "BluetoothService stopped")
            bluetoothStatus.text = "Inactive"
            bluetoothStatus.setTextColor(getColor(android.R.color.holo_red_dark))
            cameraLockStatus.text = "Disabled"
            cameraLockStatus.setTextColor(getColor(android.R.color.holo_red_dark))
            deviceStatus.text = "None"
            deviceStatus.setTextColor(getColor(android.R.color.holo_red_dark))
            Toast.makeText(this, "ESP32 DND Service Stopped", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping service: ${e.message}")
        }
    }

    private fun updateStatusUI() {
        if (isBluetoothServiceRunning()) {
            bluetoothStatus.text = "Active"
            bluetoothStatus.setTextColor(getColor(android.R.color.holo_green_dark))
        } else {
            bluetoothStatus.text = "Inactive"
            bluetoothStatus.setTextColor(getColor(android.R.color.holo_red_dark))
        }
    }

    private fun isBluetoothServiceRunning(): Boolean {
        val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        @Suppress("DEPRECATION")
        return manager.getRunningServices(Integer.MAX_VALUE).any {
            it.service.className == "com.example.esp32dndapp.services.BluetoothService"
        }
    }

    // ── Permission: Bluetooth + Notifications ─────────────────────────────────

    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)

        val notGranted = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (notGranted.isNotEmpty())
            ActivityCompat.requestPermissions(this, notGranted.toTypedArray(), 100)
    }

    // ── Permission: DND ───────────────────────────────────────────────────────

    private fun checkDndPermission() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            Toast.makeText(this, "Please allow Do Not Disturb access", Toast.LENGTH_LONG).show()
            dndPermissionLauncher.launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }

    // ── Permission: Overlay ───────────────────────────────────────────────────

    private fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Please allow Overlay permission", Toast.LENGTH_LONG).show()
            overlayPermissionLauncher.launch(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"))
            )
        }
    }

    // ── Permission: Usage Stats ───────────────────────────────────────────────

    private fun requestUsageStatsPermission() {
        try {
            val appOps = getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                appOps.unsafeCheckOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), packageName)
            else
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), packageName)

            if (mode != android.app.AppOpsManager.MODE_ALLOWED) {
                Toast.makeText(this, "Please enable Usage Access for this app", Toast.LENGTH_LONG).show()
                usageStatsPermissionLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking usage stats: ${e.message}")
        }
    }

    // ── Permission: Battery Optimization (critical for OnePlus) ──────────────
    //
    // OxygenOS aggressively kills background services even with START_STICKY
    // and a foreground notification. The only reliable fix is to request that
    // the user exempts this app from battery optimization entirely.
    // This opens a system dialog — the user taps "Allow" once and it persists.

    private fun requestBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                    Log.d(TAG, "Requesting battery optimization exemption")
                    // ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS opens a direct
                    // "Allow / Deny" dialog — no need to navigate settings manually.
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    intent.data = Uri.parse("package:$packageName")
                    batteryOptimizationLauncher.launch(intent)
                } else {
                    Log.d(TAG, "Battery optimization already exempted")
                }
            } catch (e: Exception) {
                // Some OEM ROMs block this intent — fall back to manual settings page
                Log.w(TAG, "Direct battery exemption unavailable, opening settings: ${e.message}")
                try {
                    batteryOptimizationLauncher.launch(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    )
                } catch (ex: Exception) {
                    Log.e(TAG, "Cannot open battery settings: ${ex.message}")
                }
            }
        }
    }

    // ── onResume ──────────────────────────────────────────────────────────────

    override fun onResume() {
        super.onResume()
        updateStatusUI()
    }

    // ── Permission result ─────────────────────────────────────────────────────

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) {
            val denied = permissions.filterIndexed { i, _ ->
                grantResults[i] != PackageManager.PERMISSION_GRANTED
            }
            if (denied.isEmpty())
                Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show()
            else
                Toast.makeText(this, "Denied: $denied", Toast.LENGTH_LONG).show()
        }
    }

    // ── Launchers ─────────────────────────────────────────────────────────────

    private val dndPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.isNotificationPolicyAccessGranted)
                Toast.makeText(this, "DND permission granted", Toast.LENGTH_SHORT).show()
            else
                Toast.makeText(this, "DND permission denied", Toast.LENGTH_SHORT).show()
        }

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (Settings.canDrawOverlays(this))
                Toast.makeText(this, "Overlay permission granted", Toast.LENGTH_SHORT).show()
            else
                Toast.makeText(this, "Overlay permission denied", Toast.LENGTH_SHORT).show()
        }

    private val usageStatsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            Toast.makeText(this, "Please ensure Usage Access is enabled", Toast.LENGTH_SHORT).show()
        }

    private val batteryOptimizationLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (pm.isIgnoringBatteryOptimizations(packageName)) {
                    Log.d(TAG, "Battery optimization exempted ✅")
                    Toast.makeText(this, "Battery optimization disabled ✅", Toast.LENGTH_SHORT).show()
                } else {
                    Log.w(TAG, "Battery optimization NOT exempted")
                    Toast.makeText(
                        this,
                        "⚠️ Please disable battery optimization for reliable service on this device",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
}
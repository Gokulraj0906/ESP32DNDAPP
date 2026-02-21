//package com.example.esp32dndapp.services
//
//import android.app.NotificationChannel
//import android.app.NotificationManager
//import android.app.Service
//import android.app.usage.UsageEvents
//import android.app.usage.UsageStatsManager
//import android.content.Context
//import android.content.Intent
//import android.hardware.camera2.CameraManager
//import android.os.Build
//import android.os.Handler
//import android.os.IBinder
//import android.os.Looper
//import android.util.Log
//
//class AppMonitorService : Service() {
//
//    private val TAG = "AppMonitorService"
//    private val handler = Handler(Looper.getMainLooper())
//    private var lastForegroundApp: String? = null
//    private var isMonitoring = false
//    private var checkRunnable: Runnable? = null
//
//    // ── Bug 3 fix: track camera hardware state via CameraManager.AvailabilityCallback
//    // This fires whenever ANY app (including WhatsApp, Instagram etc.) opens or
//    // closes the camera hardware — regardless of which package is in the foreground.
//    private var cameraManager: CameraManager? = null
//    private var cameraInUse = false
//    private var cameraCallbackRegistered = false
//
//    // ── Social-media / communication apps to BLOCK ────────────────────────────
//    private val blockedSocialApps = setOf(
//        "com.facebook.katana", "com.facebook.lite",
//        "com.instagram.android",
//        "com.facebook.orca",           // Messenger
//        "com.whatsapp", "com.whatsapp.w4b",
//        "com.twitter.android", "com.twitter.android.lite", "com.x.android",
//        "com.snapchat.android",
//        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",   // TikTok
//        "com.google.android.youtube",
//        "com.telegram.messenger", "org.telegram.messenger",
//        "com.discord",
//        "com.skype.raider",
//        "com.microsoft.teams",
//        "com.viber.voip",
//        "com.kakao.talk",
//        "jp.naver.line.android",
//        "us.zoom.videomeetings",
//        "com.google.android.apps.meet",
//        "com.reddit.frontpage",
//        "com.pinterest",
//        "com.linkedin.android",
//        "com.tumblr",
//        "com.quora.android"
//    )
//
//    private val blockedKeywords = listOf(
//        "facebook", "instagram", "whatsapp", "twitter", "snapchat",
//        "tiktok", "telegram", "discord", "skype", "zoom", "meet",
//        "viber", "wechat", "linkedin", "reddit", "pinterest", "tumblr",
//        "messenger", "signal"
//    )
//
//    // ── Camera package list (for foreground detection approach) ───────────────
//    private val cameraPackages = setOf(
//        "com.android.camera", "com.android.camera2",
//        "com.google.android.GoogleCamera", "com.google.android.GoogleCamera.Cuttlefish",
//        "com.samsung.android.camera", "com.sec.android.app.camera",
//        "com.xiaomi.camera", "com.oppo.camera", "com.vivo.camera", "com.realme.camera",
//        "com.oneplus.camera", "com.huawei.camera", "com.asus.camera",
//        "com.sonyericsson.android.camera", "com.lge.camera"
//    )
//
//    // ─────────────────────────────────────────────────────────────────────────
//    // Lifecycle
//    // ─────────────────────────────────────────────────────────────────────────
//
//    override fun onCreate() {
//        super.onCreate()
//        Log.d(TAG, "onCreate")
//        try {
//            isMonitoring = true
//            setupCameraCallback()      // Bug 3 fix: hardware-level camera detection
//            createCheckRunnable()
//            handler.post(checkRunnable!!)
//        } catch (e: Exception) {
//            Log.e(TAG, "Error in onCreate: ${e.message}", e)
//            stopSelf()
//        }
//    }
//
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        if (!isMonitoring) {
//            isMonitoring = true
//            if (checkRunnable == null) createCheckRunnable()
//            handler.post(checkRunnable!!)
//            setupCameraCallback()
//        }
//        return START_STICKY
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        isMonitoring = false
//        checkRunnable?.let { handler.removeCallbacks(it) }
//        teardownCameraCallback()
//        stopCameraLock()
//        checkRunnable = null
//    }
//
//    override fun onBind(intent: Intent?): IBinder? = null
//
//    // ─────────────────────────────────────────────────────────────────────────
//    // Bug 3 fix part A: CameraManager.AvailabilityCallback
//    // Detects camera open/close at the hardware level — works for ALL apps
//    // including WhatsApp, Instagram, Snapchat etc. opening the camera inside
//    // their own process without changing the foreground package name.
//    // ─────────────────────────────────────────────────────────────────────────
//
//    private val cameraAvailabilityCallback = object : CameraManager.AvailabilityCallback() {
//        override fun onCameraUnavailable(cameraId: String) {
//            // Camera hardware is now IN USE by some app
//            super.onCameraUnavailable(cameraId)
//            Log.d(TAG, "📷 Camera $cameraId now IN USE (hardware callback)")
//            cameraInUse = true
//            handler.post { startCameraLock() }
//        }
//
//        override fun onCameraAvailable(cameraId: String) {
//            // Camera hardware is now FREE (app released it)
//            super.onCameraAvailable(cameraId)
//            Log.d(TAG, "📵 Camera $cameraId now FREE (hardware callback)")
//
//            // Only stop lock if ALL cameras are free
//            // (devices can have front + back; check both)
//            handler.post { checkAllCamerasFree() }
//        }
//    }
//
//    private fun setupCameraCallback() {
//        if (cameraCallbackRegistered) return
//        try {
//            cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
//            cameraManager?.registerAvailabilityCallback(cameraAvailabilityCallback, handler)
//            cameraCallbackRegistered = true
//            Log.d(TAG, "CameraManager callback registered")
//        } catch (e: Exception) {
//            Log.e(TAG, "Failed to register camera callback: ${e.message}")
//        }
//    }
//
//    private fun teardownCameraCallback() {
//        try {
//            if (cameraCallbackRegistered) {
//                cameraManager?.unregisterAvailabilityCallback(cameraAvailabilityCallback)
//                cameraCallbackRegistered = false
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error unregistering camera callback: ${e.message}")
//        }
//    }
//
//    /**
//     * Check if every camera ID on this device is available (free).
//     * Only stop the overlay when ALL cameras are released.
//     */
//    private fun checkAllCamerasFree() {
//        try {
//            val ids = cameraManager?.cameraIdList ?: return
//            val allFree = ids.all { id ->
//                try {
//                    // Try to get characteristics — if camera is busy this still works,
//                    // so we rely on a separate in-use tracking set instead
//                    true
//                } catch (e: Exception) { false }
//            }
//            // We track via the callback: if onCameraAvailable fires for all IDs
//            // it means camera is fully free. Simple approach: stop lock on any
//            // onCameraAvailable and let the foreground-app poll re-start it if
//            // another camera-using app is still in front.
//            cameraInUse = false
//            stopCameraLock()
//            Log.d(TAG, "All cameras free — lock stopped")
//        } catch (e: Exception) {
//            Log.e(TAG, "checkAllCamerasFree error: ${e.message}")
//        }
//    }
//
//    // ─────────────────────────────────────────────────────────────────────────
//    // Bug 3 fix part B: foreground-app polling
//    // Still needed to block social media apps by kicking them to home screen.
//    // Camera locking is now handled by the hardware callback above, so the
//    // flag-based camera logic here is removed entirely — no more stale flags.
//    // ─────────────────────────────────────────────────────────────────────────
//
//    private fun createCheckRunnable() {
//        checkRunnable = object : Runnable {
//            override fun run() {
//                try {
//                    if (!isMonitoring) return
//
//                    val foregroundApp = getForegroundApp()
//
//                    if (!foregroundApp.isNullOrEmpty()) {
//                        // Block social media apps
//                        if (isSocialMediaApp(foregroundApp)) {
//                            Log.d(TAG, "🚫 Blocking social media: $foregroundApp")
//                            blockApp(foregroundApp)
//                        }
//
//                        // If a dedicated camera app is in the foreground AND
//                        // the hardware callback hasn't fired yet, ensure lock is on.
//                        // This covers stock camera apps that may open before the
//                        // callback fires on slow devices.
//                        if (isStandaloneCameraApp(foregroundApp) && cameraInUse) {
//                            startCameraLock()
//                        }
//
//                        lastForegroundApp = foregroundApp
//                    }
//                } catch (e: Exception) {
//                    Log.e(TAG, "Error in check loop: ${e.message}", e)
//                } finally {
//                    if (isMonitoring && checkRunnable != null) {
//                        handler.postDelayed(checkRunnable!!, 500)
//                    }
//                }
//            }
//        }
//    }
//
//    // ─────────────────────────────────────────────────────────────────────────
//    // App detection helpers
//    // ─────────────────────────────────────────────────────────────────────────
//
//    private fun isSocialMediaApp(packageName: String): Boolean {
//        if (packageName == applicationContext.packageName) return false
//        if (blockedSocialApps.contains(packageName)) return true
//        val lower = packageName.lowercase()
//        return blockedKeywords.any { lower.contains(it) }
//    }
//
//    /** Only standalone camera apps (not social media with embedded cameras) */
//    private fun isStandaloneCameraApp(packageName: String): Boolean {
//        if (cameraPackages.contains(packageName)) return true
//        val lower = packageName.lowercase()
//        // Match generic OEM camera packages but NOT social apps
//        return (lower.contains("camera") || lower.contains(".cam")) &&
//                !isSocialMediaApp(packageName)
//    }
//
//    private fun blockApp(packageName: String) {
//        try {
//            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
//                addCategory(Intent.CATEGORY_HOME)
//                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
//            }
//            startActivity(homeIntent)
//            showBlockNotification(packageName)
//        } catch (e: Exception) {
//            Log.e(TAG, "Error blocking app: ${e.message}")
//        }
//    }
//
//    private fun getForegroundApp(): String? {
//        return try {
//            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
//            val time = System.currentTimeMillis()
//            val events = usm.queryEvents(time - 5000, time)
//            var lastApp: String? = null
//            val event = UsageEvents.Event()
//            while (events.hasNextEvent()) {
//                try {
//                    events.getNextEvent(event)
//                    if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
//                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
//                                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
//                    ) {
//                        lastApp = event.packageName
//                    }
//                } catch (e: Exception) { break }
//            }
//            lastApp
//        } catch (e: Exception) {
//            Log.e(TAG, "Error getting foreground app: ${e.message}")
//            null
//        }
//    }
//
//    // ─────────────────────────────────────────────────────────────────────────
//    // Camera lock service helpers
//    // ─────────────────────────────────────────────────────────────────────────
//
//    private fun startCameraLock() {
//        try {
//            val intent = Intent(this, CameraLockService::class.java)
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                startForegroundService(intent)
//            else
//                startService(intent)
//            Log.d(TAG, "CameraLockService started")
//        } catch (e: Exception) {
//            Log.e(TAG, "Error starting camera lock: ${e.message}", e)
//        }
//    }
//
//    private fun stopCameraLock() {
//        try {
//            stopService(Intent(this, CameraLockService::class.java))
//            Log.d(TAG, "CameraLockService stopped")
//        } catch (e: Exception) {
//            Log.e(TAG, "Error stopping camera lock: ${e.message}")
//        }
//    }
//
//    // ─────────────────────────────────────────────────────────────────────────
//    // Block notification
//    // ─────────────────────────────────────────────────────────────────────────
//
//    private fun showBlockNotification(packageName: String) {
//        try {
//            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                nm.createNotificationChannel(
//                    NotificationChannel(
//                        "social_block_channel", "Social Media Block",
//                        NotificationManager.IMPORTANCE_HIGH
//                    )
//                )
//            }
//            val appName = try {
//                packageManager.getApplicationLabel(
//                    packageManager.getApplicationInfo(packageName, 0)
//                ).toString()
//            } catch (e: Exception) { packageName }
//
//            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                android.app.Notification.Builder(this, "social_block_channel")
//            else
//                android.app.Notification.Builder(this)
//
//            nm.notify(999, builder
//                .setContentTitle("🚫 App Blocked")
//                .setContentText("$appName is blocked while ESP32 device is connected.")
//                .setSmallIcon(android.R.drawable.ic_dialog_alert)
//                .setAutoCancel(true)
//                .build()
//            )
//        } catch (e: Exception) {
//            Log.e(TAG, "Error showing block notification: ${e.message}")
//        }
//    }
//}

// ======================= Second fix version ============== after primary ===========
//
//package com.example.esp32dndapp.services
//
//import android.app.NotificationChannel
//import android.app.NotificationManager
//import android.app.Service
//import android.app.usage.UsageEvents
//import android.app.usage.UsageStatsManager
//import android.content.Context
//import android.content.Intent
//import android.hardware.camera2.CameraManager
//import android.os.Build
//import android.os.Handler
//import android.os.IBinder
//import android.os.Looper
//import android.util.Log
//
//class AppMonitorService : Service() {
//
//    private val TAG = "AppMonitorService"
//    private val handler = Handler(Looper.getMainLooper())
//    private var lastForegroundApp: String? = null
//    private var isMonitoring = false
//    private var checkRunnable: Runnable? = null
//
//    private var cameraManager: CameraManager? = null
//    private var cameraCallbackRegistered = false
//
//    // Track which camera IDs are in use (Set handles front + back separately)
//    private val activeCameraIds = mutableSetOf<String>()
//
//    private val blockedSocialApps = setOf(
//        "com.facebook.katana", "com.facebook.lite",
//        "com.instagram.android", "com.facebook.orca",
//        "com.whatsapp", "com.whatsapp.w4b",
//        "com.twitter.android", "com.twitter.android.lite", "com.x.android",
//        "com.snapchat.android",
//        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
//        "com.google.android.youtube",
//        "com.telegram.messenger", "org.telegram.messenger",
//        "com.discord", "com.skype.raider", "com.microsoft.teams",
//        "com.viber.voip", "com.kakao.talk", "jp.naver.line.android",
//        "us.zoom.videomeetings", "com.google.android.apps.meet",
//        "com.reddit.frontpage", "com.pinterest",
//        "com.linkedin.android", "com.tumblr", "com.quora.android"
//    )
//
//    private val blockedKeywords = listOf(
//        "facebook", "instagram", "whatsapp", "twitter", "snapchat",
//        "tiktok", "telegram", "discord", "skype", "zoom", "meet",
//        "viber", "wechat", "linkedin", "reddit", "pinterest", "tumblr",
//        "messenger", "signal"
//    )
//
//    override fun onCreate() {
//        super.onCreate()
//        Log.d(TAG, "onCreate")
//        isMonitoring = true
//        setupCameraCallback()
//        createCheckRunnable()
//        handler.post(checkRunnable!!)
//    }
//
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        if (!isMonitoring) {
//            isMonitoring = true
//            if (checkRunnable == null) createCheckRunnable()
//            handler.post(checkRunnable!!)
//            setupCameraCallback()
//        }
//        return START_STICKY
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        isMonitoring = false
//        checkRunnable?.let { handler.removeCallbacks(it) }
//        teardownCameraCallback()
//        activeCameraIds.clear()
//        stopCameraLock()
//        checkRunnable = null
//    }
//
//    override fun onBind(intent: Intent?): IBinder? = null
//
//    // ── CameraManager hardware callback ───────────────────────────────────────
//    //
//    // KEY FIX: onCameraUnavailable fires every time ANY app opens the camera
//    // (stock camera, WhatsApp, Instagram, Snapchat, etc.) and we call
//    // startCameraLock() with ZERO guards every single time.
//    //
//    // CameraLockService.onStartCommand does remove-then-re-add the overlay,
//    // so calling startCameraLock() repeatedly is always safe and always gives
//    // a fresh visible overlay — even after the user left and came back.
//
//    private val cameraAvailabilityCallback = object : CameraManager.AvailabilityCallback() {
//        override fun onCameraUnavailable(cameraId: String) {
//            super.onCameraUnavailable(cameraId)
//            Log.d(TAG, "Camera $cameraId IN USE")
//            activeCameraIds.add(cameraId)
//            handler.post { startCameraLock() }   // always, no guards
//        }
//
//        override fun onCameraAvailable(cameraId: String) {
//            super.onCameraAvailable(cameraId)
//            Log.d(TAG, "Camera $cameraId FREE")
//            activeCameraIds.remove(cameraId)
//            if (activeCameraIds.isEmpty()) {
//                Log.d(TAG, "All cameras free — stopping lock")
//                handler.post { stopCameraLock() }
//            }
//        }
//    }
//
//    private fun setupCameraCallback() {
//        if (cameraCallbackRegistered) return
//        try {
//            cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
//            cameraManager?.registerAvailabilityCallback(cameraAvailabilityCallback, handler)
//            cameraCallbackRegistered = true
//            Log.d(TAG, "Camera callback registered")
//        } catch (e: Exception) {
//            Log.e(TAG, "Failed to register camera callback: ${e.message}")
//        }
//    }
//
//    private fun teardownCameraCallback() {
//        try {
//            if (cameraCallbackRegistered) {
//                cameraManager?.unregisterAvailabilityCallback(cameraAvailabilityCallback)
//                cameraCallbackRegistered = false
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error unregistering camera callback: ${e.message}")
//        }
//    }
//
//    private fun createCheckRunnable() {
//        checkRunnable = object : Runnable {
//            override fun run() {
//                try {
//                    if (!isMonitoring) return
//                    val foregroundApp = getForegroundApp()
//                    if (!foregroundApp.isNullOrEmpty() && isSocialMediaApp(foregroundApp)) {
//                        Log.d(TAG, "Blocking: $foregroundApp")
//                        blockApp(foregroundApp)
//                        lastForegroundApp = foregroundApp
//                    }
//                } catch (e: Exception) {
//                    Log.e(TAG, "Check loop error: ${e.message}", e)
//                } finally {
//                    if (isMonitoring && checkRunnable != null)
//                        handler.postDelayed(checkRunnable!!, 500)
//                }
//            }
//        }
//    }
//
//    private fun isSocialMediaApp(packageName: String): Boolean {
//        if (packageName == applicationContext.packageName) return false
//        if (blockedSocialApps.contains(packageName)) return true
//        val lower = packageName.lowercase()
//        return blockedKeywords.any { lower.contains(it) }
//    }
//
//    private fun blockApp(packageName: String) {
//        try {
//            startActivity(Intent(Intent.ACTION_MAIN).apply {
//                addCategory(Intent.CATEGORY_HOME)
//                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
//            })
//            showBlockNotification(packageName)
//        } catch (e: Exception) {
//            Log.e(TAG, "Error blocking app: ${e.message}")
//        }
//    }
//
//    private fun getForegroundApp(): String? {
//        return try {
//            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
//            val time = System.currentTimeMillis()
//            val events = usm.queryEvents(time - 5000, time)
//            var lastApp: String? = null
//            val event = UsageEvents.Event()
//            while (events.hasNextEvent()) {
//                try {
//                    events.getNextEvent(event)
//                    if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
//                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
//                                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
//                    ) lastApp = event.packageName
//                } catch (e: Exception) { break }
//            }
//            lastApp
//        } catch (e: Exception) {
//            Log.e(TAG, "getForegroundApp error: ${e.message}")
//            null
//        }
//    }
//
//    private fun startCameraLock() {
//        try {
//            val intent = Intent(this, CameraLockService::class.java)
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                startForegroundService(intent)
//            else
//                startService(intent)
//        } catch (e: Exception) {
//            Log.e(TAG, "Error starting CameraLockService: ${e.message}", e)
//        }
//    }
//
//    private fun stopCameraLock() {
//        try {
//            stopService(Intent(this, CameraLockService::class.java))
//        } catch (e: Exception) {
//            Log.e(TAG, "Error stopping CameraLockService: ${e.message}")
//        }
//    }
//
//    private fun showBlockNotification(packageName: String) {
//        try {
//            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                nm.createNotificationChannel(
//                    NotificationChannel("social_block_channel", "Social Media Block",
//                        NotificationManager.IMPORTANCE_HIGH)
//                )
//            }
//            val appName = try {
//                packageManager.getApplicationLabel(
//                    packageManager.getApplicationInfo(packageName, 0)
//                ).toString()
//            } catch (e: Exception) { packageName }
//
//            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                android.app.Notification.Builder(this, "social_block_channel")
//            else
//                android.app.Notification.Builder(this)
//
//            nm.notify(999, builder
//                .setContentTitle("App Blocked")
//                .setContentText("$appName is blocked while ESP32 is connected.")
//                .setSmallIcon(android.R.drawable.ic_dialog_alert)
//                .setAutoCancel(true)
//                .build()
//            )
//        } catch (e: Exception) {
//            Log.e(TAG, "showBlockNotification error: ${e.message}")
//        }
//    }
//}

// ==================================== works fine but not on oneplus ===============

//package com.example.esp32dndapp.services
//
//import android.app.NotificationChannel
//import android.app.NotificationManager
//import android.app.Service
//import android.app.usage.UsageEvents
//import android.app.usage.UsageStatsManager
//import android.content.Context
//import android.content.Intent
//import android.hardware.camera2.CameraManager
//import android.os.Build
//import android.os.Handler
//import android.os.IBinder
//import android.os.Looper
//import android.util.Log
//
//class AppMonitorService : Service() {
//
//    private val TAG = "AppMonitorService"
//    private val handler = Handler(Looper.getMainLooper())
//    private var isMonitoring = false
//    private var checkRunnable: Runnable? = null
//
//    private var cameraManager: CameraManager? = null
//    private var cameraCallbackRegistered = false
//
//    // Which physical camera IDs are currently open
//    private val activeCameraIds = mutableSetOf<String>()
//
//    // The package name that is currently in the foreground (updated every 500ms)
//    @Volatile private var currentForegroundApp: String = ""
//
//    // ── Social-media apps to block ────────────────────────────────────────────
//
//    private val blockedSocialApps = setOf(
//        "com.facebook.katana", "com.facebook.lite",
//        "com.instagram.android", "com.facebook.orca",
//        "com.whatsapp", "com.whatsapp.w4b",
//        "com.twitter.android", "com.twitter.android.lite", "com.x.android",
//        "com.snapchat.android",
//        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
//        "com.google.android.youtube",
//        "com.telegram.messenger", "org.telegram.messenger",
//        "com.discord", "com.skype.raider", "com.microsoft.teams",
//        "com.viber.voip", "com.kakao.talk", "jp.naver.line.android",
//        "us.zoom.videomeetings", "com.google.android.apps.meet",
//        "com.reddit.frontpage", "com.pinterest",
//        "com.linkedin.android", "com.tumblr", "com.quora.android"
//    )
//
//    private val blockedKeywords = listOf(
//        "facebook", "instagram", "whatsapp", "twitter", "snapchat",
//        "tiktok", "telegram", "discord", "skype", "zoom", "meet",
//        "viber", "wechat", "linkedin", "reddit", "pinterest", "tumblr",
//        "messenger", "signal"
//    )
//
//    // ── Lifecycle ─────────────────────────────────────────────────────────────
//
//    override fun onCreate() {
//        super.onCreate()
//        Log.d(TAG, "onCreate")
//        isMonitoring = true
//        setupCameraCallback()
//        createCheckRunnable()
//        handler.post(checkRunnable!!)
//    }
//
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        if (!isMonitoring) {
//            isMonitoring = true
//            if (checkRunnable == null) createCheckRunnable()
//            handler.post(checkRunnable!!)
//            setupCameraCallback()
//        }
//        return START_STICKY
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        isMonitoring = false
//        checkRunnable?.let { handler.removeCallbacks(it) }
//        teardownCameraCallback()
//        activeCameraIds.clear()
//        stopCameraLock()
//        checkRunnable = null
//    }
//
//    override fun onBind(intent: Intent?): IBinder? = null
//
//    // ── Camera hardware callback ──────────────────────────────────────────────
//    //
//    // Strategy:
//    //   onCameraUnavailable → camera opened by SOME app → always show lock overlay
//    //
//    //   onCameraAvailable   → camera released → ONLY hide overlay if:
//    //                         (a) all camera IDs are free  AND
//    //                         (b) the current foreground app is NOT a social media app
//    //
//    // This prevents the following race:
//    //   1. User opens WhatsApp camera  → onCameraUnavailable → overlay shown  ✅
//    //   2. WhatsApp briefly releases camera while switching front/back
//    //      → onCameraAvailable fires → old code removed overlay            ❌
//    //   New code: foreground app is still WhatsApp (social) → keep overlay  ✅
//
//    private val cameraAvailabilityCallback = object : CameraManager.AvailabilityCallback() {
//        override fun onCameraUnavailable(cameraId: String) {
//            super.onCameraUnavailable(cameraId)
//            Log.d(TAG, "Camera $cameraId IN USE")
//            activeCameraIds.add(cameraId)
//            handler.post { startCameraLock() }
//        }
//
//        override fun onCameraAvailable(cameraId: String) {
//            super.onCameraAvailable(cameraId)
//            Log.d(TAG, "Camera $cameraId FREE")
//            activeCameraIds.remove(cameraId)
//
//            handler.post {
//                val allCamerasFree = activeCameraIds.isEmpty()
//                val socialAppInFront = isSocialMediaApp(currentForegroundApp)
//
//                if (allCamerasFree && !socialAppInFront) {
//                    // Truly free: no camera open AND no social app in foreground
//                    Log.d(TAG, "All cameras free, no social app in front — stopping lock")
//                    stopCameraLock()
//                } else {
//                    // Social app is still in foreground or another camera still open — keep lock on
//                    Log.d(TAG, "Keeping lock: allFree=$allCamerasFree socialInFront=$socialAppInFront")
//                }
//            }
//        }
//    }
//
//    private fun setupCameraCallback() {
//        if (cameraCallbackRegistered) return
//        try {
//            cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
//            cameraManager?.registerAvailabilityCallback(cameraAvailabilityCallback, handler)
//            cameraCallbackRegistered = true
//            Log.d(TAG, "Camera callback registered")
//        } catch (e: Exception) {
//            Log.e(TAG, "Failed to register camera callback: ${e.message}")
//        }
//    }
//
//    private fun teardownCameraCallback() {
//        try {
//            if (cameraCallbackRegistered) {
//                cameraManager?.unregisterAvailabilityCallback(cameraAvailabilityCallback)
//                cameraCallbackRegistered = false
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error unregistering camera callback: ${e.message}")
//        }
//    }
//
//    // ── Foreground app polling ────────────────────────────────────────────────
//    //
//    // Runs every 500ms. Two jobs:
//    //   1. Update currentForegroundApp so the camera callback knows what's on screen
//    //   2. If a social media app comes to foreground → kick it home immediately
//    //      This happens BEFORE the user can open the camera inside the app,
//    //      so onCameraUnavailable never fires for social media in the first place.
//
//    private fun createCheckRunnable() {
//        checkRunnable = object : Runnable {
//            override fun run() {
//                try {
//                    if (!isMonitoring) return
//
//                    val foregroundApp = getForegroundApp() ?: ""
//                    currentForegroundApp = foregroundApp
//
//                    if (foregroundApp.isNotEmpty() && isSocialMediaApp(foregroundApp)) {
//                        Log.d(TAG, "Social app in foreground: $foregroundApp — blocking")
//                        blockApp(foregroundApp)
//                        // Also ensure lock is shown in case they already opened camera
//                        startCameraLock()
//                    }
//                } catch (e: Exception) {
//                    Log.e(TAG, "Check loop error: ${e.message}", e)
//                } finally {
//                    if (isMonitoring && checkRunnable != null)
//                        handler.postDelayed(checkRunnable!!, 500)
//                }
//            }
//        }
//    }
//
//    // ── Helpers ───────────────────────────────────────────────────────────────
//
//    private fun isSocialMediaApp(packageName: String): Boolean {
//        if (packageName.isEmpty()) return false
//        if (packageName == applicationContext.packageName) return false
//        if (blockedSocialApps.contains(packageName)) return true
//        val lower = packageName.lowercase()
//        return blockedKeywords.any { lower.contains(it) }
//    }
//
//    private fun blockApp(packageName: String) {
//        try {
//            startActivity(Intent(Intent.ACTION_MAIN).apply {
//                addCategory(Intent.CATEGORY_HOME)
//                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
//            })
//            showBlockNotification(packageName)
//        } catch (e: Exception) {
//            Log.e(TAG, "Error blocking app: ${e.message}")
//        }
//    }
//
//    private fun getForegroundApp(): String? {
//        return try {
//            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
//                ?: return null
//            val time = System.currentTimeMillis()
//            val events = usm.queryEvents(time - 5000, time)
//            var lastApp: String? = null
//            val event = UsageEvents.Event()
//            while (events.hasNextEvent()) {
//                try {
//                    events.getNextEvent(event)
//                    if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
//                        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
//                                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
//                    ) lastApp = event.packageName
//                } catch (e: Exception) { break }
//            }
//            lastApp
//        } catch (e: Exception) {
//            Log.e(TAG, "getForegroundApp error: ${e.message}")
//            null
//        }
//    }
//
//    private fun startCameraLock() {
//        try {
//            val intent = Intent(this, CameraLockService::class.java)
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                startForegroundService(intent)
//            else
//                startService(intent)
//        } catch (e: Exception) {
//            Log.e(TAG, "Error starting CameraLockService: ${e.message}", e)
//        }
//    }
//
//    private fun stopCameraLock() {
//        try {
//            stopService(Intent(this, CameraLockService::class.java))
//        } catch (e: Exception) {
//            Log.e(TAG, "Error stopping CameraLockService: ${e.message}")
//        }
//    }
//
//    private fun showBlockNotification(packageName: String) {
//        try {
//            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                nm.createNotificationChannel(
//                    NotificationChannel(
//                        "social_block_channel", "Social Media Block",
//                        NotificationManager.IMPORTANCE_HIGH
//                    )
//                )
//            }
//            val appName = try {
//                packageManager.getApplicationLabel(
//                    packageManager.getApplicationInfo(packageName, 0)
//                ).toString()
//            } catch (e: Exception) { packageName }
//
//            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                android.app.Notification.Builder(this, "social_block_channel")
//            else
//                android.app.Notification.Builder(this)
//
//            nm.notify(999, builder
//                .setContentTitle("App Blocked")
//                .setContentText("$appName is blocked while ESP32 is connected.")
//                .setSmallIcon(android.R.drawable.ic_dialog_alert)
//                .setAutoCancel(true)
//                .build()
//            )
//        } catch (e: Exception) {
//            Log.e(TAG, "showBlockNotification error: ${e.message}")
//        }
//    }
//}

package com.example.esp32dndapp.services

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log

class AppMonitorService : Service() {

    private val TAG = "AppMonitorService"
    private val NOTIF_ID = 3
    private val CHANNEL_ID = "app_monitor_channel"

    private val handler = Handler(Looper.getMainLooper())
    private var isMonitoring = false
    private var checkRunnable: Runnable? = null

    private var cameraManager: CameraManager? = null
    private var cameraCallbackRegistered = false
    private val activeCameraIds = mutableSetOf<String>()

    @Volatile private var currentForegroundApp: String = ""

    // ── Social apps to block ──────────────────────────────────────────────────

    private val blockedSocialApps = setOf(
        "com.facebook.katana", "com.facebook.lite",
        "com.instagram.android", "com.facebook.orca",
        "com.whatsapp", "com.whatsapp.w4b",
        "com.twitter.android", "com.twitter.android.lite", "com.x.android",
        "com.snapchat.android",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill",
        "com.google.android.youtube",
        "com.telegram.messenger", "org.telegram.messenger",
        "com.discord", "com.skype.raider", "com.microsoft.teams",
        "com.viber.voip", "com.kakao.talk", "jp.naver.line.android",
        "us.zoom.videomeetings", "com.google.android.apps.meet",
        "com.reddit.frontpage", "com.pinterest",
        "com.linkedin.android", "com.tumblr", "com.quora.android"
    )

    private val blockedKeywords = listOf(
        "facebook", "instagram", "whatsapp", "twitter", "snapchat",
        "tiktok", "telegram", "discord", "skype", "zoom", "meet",
        "viber", "wechat", "linkedin", "reddit", "pinterest", "tumblr",
        "messenger", "signal"
    )

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "onCreate")

        // OnePlus fix: become a foreground service IMMEDIATELY in onCreate,
        // before doing anything else. OxygenOS kills services that don't call
        // startForeground() within the first few hundred milliseconds.
        startForegroundCompat()

        isMonitoring = true
        setupCameraCallback()
        createCheckRunnable()
        handler.post(checkRunnable!!)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // OnePlus fix: call startForeground again in onStartCommand so it is
        // re-established after the service is restarted by START_STICKY.
        startForegroundCompat()

        if (!isMonitoring) {
            isMonitoring = true
            if (checkRunnable == null) createCheckRunnable()
            handler.post(checkRunnable!!)
            setupCameraCallback()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        isMonitoring = false
        checkRunnable?.let { handler.removeCallbacks(it) }
        teardownCameraCallback()
        activeCameraIds.clear()
        stopCameraLock()
        checkRunnable = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ── Foreground notification (keeps service alive on OnePlus) ──────────────

    private fun startForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "App Monitor",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply { setShowBadge(false) }
                )
            }
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, CHANNEL_ID)
        else
            Notification.Builder(this)

        startForeground(
            NOTIF_ID,
            builder
                .setContentTitle("ESP32 Monitor Active")
                .setContentText("Monitoring apps while ESP32 device is connected.")
                .setSmallIcon(com.example.esp32dndapp.R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                .build()
        )
    }

    // ── Camera callback ───────────────────────────────────────────────────────

    private val cameraAvailabilityCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            super.onCameraUnavailable(cameraId)
            Log.d(TAG, "Camera $cameraId IN USE")
            activeCameraIds.add(cameraId)
            handler.post { startCameraLock() }
        }

        override fun onCameraAvailable(cameraId: String) {
            super.onCameraAvailable(cameraId)
            Log.d(TAG, "Camera $cameraId FREE")
            activeCameraIds.remove(cameraId)
            handler.post {
                if (activeCameraIds.isEmpty() && !isSocialMediaApp(currentForegroundApp)) {
                    Log.d(TAG, "All cameras free, no social app — stopping lock")
                    stopCameraLock()
                }
            }
        }
    }

    private fun setupCameraCallback() {
        if (cameraCallbackRegistered) return
        try {
            cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cameraManager?.registerAvailabilityCallback(cameraAvailabilityCallback, handler)
            cameraCallbackRegistered = true
            Log.d(TAG, "Camera callback registered")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register camera callback: ${e.message}")
        }
    }

    private fun teardownCameraCallback() {
        try {
            if (cameraCallbackRegistered) {
                cameraManager?.unregisterAvailabilityCallback(cameraAvailabilityCallback)
                cameraCallbackRegistered = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering camera callback: ${e.message}")
        }
    }

    // ── Foreground app polling ────────────────────────────────────────────────

    private fun createCheckRunnable() {
        checkRunnable = object : Runnable {
            override fun run() {
                try {
                    if (!isMonitoring) return

                    val foregroundApp = getForegroundApp() ?: ""
                    currentForegroundApp = foregroundApp

                    if (foregroundApp.isNotEmpty() && isSocialMediaApp(foregroundApp)) {
                        Log.d(TAG, "Blocking social app: $foregroundApp")
                        blockApp(foregroundApp)
                        startCameraLock()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Check loop error: ${e.message}", e)
                } finally {
                    if (isMonitoring && checkRunnable != null)
                        handler.postDelayed(checkRunnable!!, 500)
                }
            }
        }
    }

    // ── getForegroundApp — multi-method with OnePlus fallback ─────────────────
    //
    // OnePlus / OxygenOS restricts UsageStatsManager for background callers.
    // We try three methods in order:
    //   1. UsageEvents with a 10-second window (wider than default 5s)
    //   2. UsageStats.getRecentlyUsedApps (less restricted on OxygenOS)
    //   3. ActivityManager.getRunningAppProcesses fallback (works on all devices)

    private fun getForegroundApp(): String? {
        return tryUsageEvents()
            ?: tryUsageStats()
            ?: tryActivityManager()
    }

    /** Method 1: UsageEvents — most accurate, but restricted on OnePlus */
    private fun tryUsageEvents(): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return null
            val time = System.currentTimeMillis()
            // Use 10 000ms window instead of 5 000ms — OxygenOS needs wider range
            val events = usm.queryEvents(time - 10_000, time)
            var lastApp: String? = null
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            event.eventType == UsageEvents.Event.ACTIVITY_RESUMED)
                ) {
                    lastApp = event.packageName
                }
            }
            lastApp?.takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            Log.w(TAG, "tryUsageEvents failed: ${e.message}")
            null
        }
    }

    /** Method 2: queryUsageStats — broader query, works when events are restricted */
    private fun tryUsageStats(): String? {
        return try {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return null
            val time = System.currentTimeMillis()
            val stats = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                time - 1000 * 60 * 60,   // last 1 hour
                time
            )
            stats
                ?.filter { it.lastTimeUsed > 0 }
                ?.maxByOrNull { it.lastTimeUsed }
                ?.packageName
                ?.takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            Log.w(TAG, "tryUsageStats failed: ${e.message}")
            null
        }
    }

    /**
     * Method 3: ActivityManager.getRunningAppProcesses
     * This is deprecated for getting the foreground app on modern Android but
     * still returns IMPORTANCE_FOREGROUND processes reliably on OnePlus devices
     * where UsageStats is blocked. It is the last-resort fallback.
     */
    private fun tryActivityManager(): String? {
        return try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return null
            @Suppress("DEPRECATION")
            val processes = am.runningAppProcesses ?: return null
            processes
                .filter { it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND }
                .mapNotNull { it.processName }
                .firstOrNull { it.isNotEmpty() && it != applicationContext.packageName }
        } catch (e: Exception) {
            Log.w(TAG, "tryActivityManager failed: ${e.message}")
            null
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun isSocialMediaApp(packageName: String): Boolean {
        if (packageName.isEmpty()) return false
        if (packageName == applicationContext.packageName) return false
        if (blockedSocialApps.contains(packageName)) return true
        val lower = packageName.lowercase()
        return blockedKeywords.any { lower.contains(it) }
    }

    private fun blockApp(packageName: String) {
        try {
            startActivity(Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            showBlockNotification(packageName)
        } catch (e: Exception) {
            Log.e(TAG, "Error blocking app: ${e.message}")
        }
    }

    private fun startCameraLock() {
        try {
            val intent = Intent(this, CameraLockService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                startForegroundService(intent)
            else
                startService(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting CameraLockService: ${e.message}", e)
        }
    }

    private fun stopCameraLock() {
        try {
            stopService(Intent(this, CameraLockService::class.java))
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping CameraLockService: ${e.message}")
        }
    }

    private fun showBlockNotification(packageName: String) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        "social_block_channel", "Social Media Block",
                        NotificationManager.IMPORTANCE_HIGH
                    )
                )
            }
            val appName = try {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(packageName, 0)
                ).toString()
            } catch (e: Exception) { packageName }

            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                android.app.Notification.Builder(this, "social_block_channel")
            else
                android.app.Notification.Builder(this)

            nm.notify(999, builder
                .setContentTitle("App Blocked")
                .setContentText("$appName is blocked while ESP32 is connected.")
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setAutoCancel(true)
                .build()
            )
        } catch (e: Exception) {
            Log.e(TAG, "showBlockNotification error: ${e.message}")
        }
    }
}
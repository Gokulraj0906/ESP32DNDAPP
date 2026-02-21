//package com.example.esp32dndapp.services
//
//import android.app.Service
//import android.content.Intent
//import android.graphics.PixelFormat
//import android.os.Build
//import android.os.IBinder
//import android.provider.Settings
//import android.util.Log
//import android.view.LayoutInflater
//import android.view.MotionEvent
//import android.view.View
//import android.view.WindowManager
//import com.example.esp32dndapp.R
//import java.util.concurrent.locks.ReentrantReadWriteLock
//
//class CameraLockService : Service() {
//
//    private val TAG = "CameraLockService"
//    private var windowManager: WindowManager? = null
//    private var overlayView: View? = null
//    private var isOverlayAdded = false
//    private val stateLock = ReentrantReadWriteLock()
//
//    override fun onCreate() {
//        super.onCreate()
//        Log.d(TAG, "onCreate called")
//
//        try {
//            // Check overlay permission
//            if (!Settings.canDrawOverlays(this)) {
//                Log.w(TAG, "Overlay permission denied - stopping service")
//                stopSelf()
//                return
//            }
//
//            createAndAddOverlay()
//        } catch (e: Exception) {
//            Log.e(TAG, "Error in onCreate: ${e.message}", e)
//            stopSelf()
//        }
//    }
//
//    private fun createAndAddOverlay() {
//        stateLock.writeLock().lock()
//        try {
//            // Create view if not exists
//            if (overlayView == null) {
//                try {
//                    val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as? LayoutInflater
//                    if (inflater != null) {
//                        overlayView = inflater.inflate(R.layout.overlay_camera_lock, null)
//
//                        // Block all touches
//                        overlayView?.setOnTouchListener { _, event ->
//                            when (event.action) {
//                                MotionEvent.ACTION_DOWN,
//                                MotionEvent.ACTION_MOVE,
//                                MotionEvent.ACTION_UP,
//                                MotionEvent.ACTION_CANCEL,
//                                MotionEvent.ACTION_POINTER_DOWN,
//                                MotionEvent.ACTION_POINTER_UP -> {
//                                    Log.d(TAG, "Touch blocked on overlay")
//                                    true
//                                }
//                                else -> false
//                            }
//                        }
//                        Log.d(TAG, "Overlay view created and configured")
//                    } else {
//                        Log.e(TAG, "LayoutInflater is null")
//                        return
//                    }
//                } catch (e: Exception) {
//                    Log.e(TAG, "Error creating view: ${e.message}", e)
//                    return
//                }
//            }
//
//            // Add view if not already added
//            if (!isOverlayAdded && overlayView != null) {
//                try {
//                    windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
//
//                    if (windowManager == null) {
//                        Log.e(TAG, "WindowManager is null")
//                        return
//                    }
//
//                    val params = createLayoutParams()
//                    windowManager?.addView(overlayView, params)
//                    isOverlayAdded = true
//
//                    Log.d(TAG, "✅ Overlay added successfully - Camera is now BLOCKED")
//                } catch (e: Exception) {
//                    Log.e(TAG, "Error adding overlay: ${e.message}", e)
//                    isOverlayAdded = false
//                    overlayView = null
//                }
//            } else if (isOverlayAdded) {
//                Log.d(TAG, "Overlay already added")
//            }
//        } finally {
//            stateLock.writeLock().unlock()
//        }
//    }
//
//    private fun createLayoutParams(): WindowManager.LayoutParams {
//        return WindowManager.LayoutParams().apply {
//            width = WindowManager.LayoutParams.MATCH_PARENT
//            height = WindowManager.LayoutParams.MATCH_PARENT
//            type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
//            else
//                @Suppress("DEPRECATION")
//                WindowManager.LayoutParams.TYPE_PHONE
//            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
//                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
//                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
//                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
//            format = PixelFormat.TRANSLUCENT
//        }
//    }
//
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        Log.d(TAG, "onStartCommand called")
//
//        try {
//            stateLock.readLock().lock()
//            try {
//                if (!isOverlayAdded && overlayView == null) {
//                    stateLock.readLock().unlock()
//                    stateLock.writeLock().lock()
//                    try {
//                        createAndAddOverlay()
//                    } finally {
//                        stateLock.writeLock().unlock()
//                        stateLock.readLock().lock()
//                    }
//                } else if (!isOverlayAdded && overlayView != null) {
//                    stateLock.readLock().unlock()
//                    stateLock.writeLock().lock()
//                    try {
//                        createAndAddOverlay()
//                    } finally {
//                        stateLock.writeLock().unlock()
//                        stateLock.readLock().lock()
//                    }
//                }
//            } finally {
//                stateLock.readLock().unlock()
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error in onStartCommand: ${e.message}", e)
//        }
//
//        return START_STICKY
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        Log.d(TAG, "onDestroy called - Cleaning up")
//
//        stateLock.writeLock().lock()
//        try {
//            removeOverlayView()
//            overlayView = null
//            windowManager = null
//            isOverlayAdded = false
//            Log.d(TAG, "Service destroyed successfully")
//        } catch (e: Exception) {
//            Log.e(TAG, "Error in onDestroy: ${e.message}", e)
//        } finally {
//            stateLock.writeLock().unlock()
//        }
//    }
//
//    private fun removeOverlayView() {
//        try {
//            if (overlayView != null && isOverlayAdded && windowManager != null) {
//                try {
//                    windowManager?.removeView(overlayView)
//                    Log.d(TAG, "❌ Overlay removed successfully")
//                    isOverlayAdded = false
//                } catch (e: Exception) {
//                    Log.e(TAG, "Error removing view from window: ${e.message}")
//                    isOverlayAdded = false
//                }
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error in removeOverlayView: ${e.message}", e)
//        }
//    }
//
//    override fun onBind(intent: Intent?): IBinder? = null
//}
//

// ============================ fixed version ==================== after that

//package com.example.esp32dndapp.services
//
//import android.app.Notification
//import android.app.NotificationChannel
//import android.app.NotificationManager
//import android.app.Service
//import android.content.Intent
//import android.graphics.PixelFormat
//import android.os.Build
//import android.os.IBinder
//import android.provider.Settings
//import android.util.Log
//import android.view.LayoutInflater
//import android.view.MotionEvent
//import android.view.View
//import android.view.WindowManager
//import com.example.esp32dndapp.R
//
//class CameraLockService : Service() {
//
//    private val TAG = "CameraLockService"
//    private val NOTIF_ID = 2
//    private val CHANNEL_ID = "camera_lock_channel"
//
//    private var windowManager: WindowManager? = null
//    private var overlayView: View? = null
//    private var isOverlayAdded = false
//
//    // ── Lifecycle ─────────────────────────────────────────────────────────────
//
//    override fun onCreate() {
//        super.onCreate()
//        Log.d(TAG, "onCreate")
//
//        if (!Settings.canDrawOverlays(this)) {
//            Log.w(TAG, "No overlay permission — stopping")
//            stopSelf()
//            return
//        }
//
//        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
//        startForegroundCompat()   // Must be a foreground service so Android never kills it
//    }
//
//    /**
//     * Called every time AppMonitorService detects the camera hardware is in use.
//     * We ALWAYS remove the old overlay and add a fresh one — this is the key fix.
//     * Previously the service would skip re-adding if isOverlayAdded == true,
//     * so returning to the camera after navigating away left no overlay.
//     */
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        Log.d(TAG, "onStartCommand — refreshing overlay")
//        showOverlay()
//        return START_STICKY
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        Log.d(TAG, "onDestroy — removing overlay")
//        removeOverlay()
//    }
//
//    override fun onBind(intent: Intent?): IBinder? = null
//
//    // ── Overlay management ────────────────────────────────────────────────────
//
//    /**
//     * Remove any existing overlay then add a fresh one.
//     * Doing remove-then-add on every onStartCommand ensures the overlay is
//     * always visible even after the user navigated to another app and back.
//     */
//    private fun showOverlay() {
//        // Remove first so we never have two overlays stacked
//        removeOverlay()
//
//        if (!Settings.canDrawOverlays(this)) {
//            Log.w(TAG, "showOverlay: no overlay permission")
//            return
//        }
//
//        try {
//            // Inflate a fresh view each time so state is always clean
//            val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
//            overlayView = inflater.inflate(R.layout.overlay_camera_lock, null)
//
//            // Block ALL touches so the user cannot interact with the camera underneath
//            overlayView?.setOnTouchListener { _, _ -> true }
//
//            val params = WindowManager.LayoutParams(
//                WindowManager.LayoutParams.MATCH_PARENT,
//                WindowManager.LayoutParams.MATCH_PARENT,
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
//                else
//                    @Suppress("DEPRECATION")
//                    WindowManager.LayoutParams.TYPE_PHONE,
//                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
//                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
//                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
//                PixelFormat.TRANSLUCENT
//            )
//
//            windowManager?.addView(overlayView, params)
//            isOverlayAdded = true
//            Log.d(TAG, "✅ Overlay added — camera blocked")
//        } catch (e: Exception) {
//            Log.e(TAG, "Error adding overlay: ${e.message}", e)
//            isOverlayAdded = false
//            overlayView = null
//        }
//    }
//
//    private fun removeOverlay() {
//        try {
//            if (isOverlayAdded && overlayView != null) {
//                windowManager?.removeView(overlayView)
//                Log.d(TAG, "Overlay removed")
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error removing overlay: ${e.message}")
//        } finally {
//            overlayView = null
//            isOverlayAdded = false
//        }
//    }
//
//    // ── Foreground notification ───────────────────────────────────────────────
//
//    private fun startForegroundCompat() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            val nm = getSystemService(NotificationManager::class.java)
//            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
//                nm.createNotificationChannel(
//                    NotificationChannel(
//                        CHANNEL_ID,
//                        "Camera Lock",
//                        NotificationManager.IMPORTANCE_LOW
//                    ).apply { setShowBadge(false) }
//                )
//            }
//        }
//
//        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//            Notification.Builder(this, CHANNEL_ID)
//        else
//            Notification.Builder(this)
//
//        startForeground(
//            NOTIF_ID,
//            builder
//                .setContentTitle("Camera Blocked")
//                .setContentText("Camera access is restricted while ESP32 is connected.")
//                .setSmallIcon(R.drawable.ic_launcher_foreground)
//                .setOngoing(true)
//                .build()
//        )
//    }
//}

//package com.example.esp32dndapp.services
//
//import android.app.Notification
//import android.app.NotificationChannel
//import android.app.NotificationManager
//import android.app.Service
//import android.content.Intent
//import android.graphics.PixelFormat
//import android.os.Build
//import android.os.IBinder
//import android.provider.Settings
//import android.util.Log
//import android.view.LayoutInflater
//import android.view.View
//import android.view.WindowManager
//import com.example.esp32dndapp.R
//
//class CameraLockService : Service() {
//
//    private val TAG = "CameraLockService"
//    private val NOTIF_ID = 2
//    private val CHANNEL_ID = "camera_lock_channel"
//
//    private var windowManager: WindowManager? = null
//    private var overlayView: View? = null
//    private var isOverlayAdded = false
//
//    override fun onCreate() {
//        super.onCreate()
//        Log.d(TAG, "onCreate")
//        if (!Settings.canDrawOverlays(this)) {
//            Log.w(TAG, "No overlay permission — stopping")
//            stopSelf()
//            return
//        }
//        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
//        startForegroundCompat()
//    }
//
//    // Called every time the camera opens — always removes old overlay and adds fresh one
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        Log.d(TAG, "onStartCommand — refreshing overlay")
//        showOverlay()
//        return START_STICKY
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        Log.d(TAG, "onDestroy — removing overlay")
//        removeOverlay()
//    }
//
//    override fun onBind(intent: Intent?): IBinder? = null
//
//    // ── Overlay ───────────────────────────────────────────────────────────────
//
//    private fun showOverlay() {
//        removeOverlay()  // always start fresh
//
//        if (!Settings.canDrawOverlays(this)) return
//
//        try {
//            val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
//            overlayView = inflater.inflate(R.layout.overlay_camera_lock, null)
//
//            // Swallow every touch — nothing gets through to the app below
//            overlayView?.setOnTouchListener { _, _ -> true }
//
//            val params = WindowManager.LayoutParams(
//                WindowManager.LayoutParams.MATCH_PARENT,
//                WindowManager.LayoutParams.MATCH_PARENT,
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
//                else
//                    @Suppress("DEPRECATION")
//                    WindowManager.LayoutParams.TYPE_PHONE,
//
//                // FLAG_LAYOUT_IN_SCREEN  → draw behind the status bar
//                // FLAG_LAYOUT_NO_LIMITS  → extend beyond screen edges / nav bar
//                // FLAG_FULLSCREEN        → hide status bar icons (older APIs)
//                // FLAG_NOT_FOCUSABLE     → overlay receives all input events
//                // FLAG_TRANSLUCENT_*     → overlay paints over both system bars
//                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
//                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
//                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
//                        @Suppress("DEPRECATION")
//                        WindowManager.LayoutParams.FLAG_FULLSCREEN or
//                        @Suppress("DEPRECATION")
//                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
//                        @Suppress("DEPRECATION")
//                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION,
//
//                PixelFormat.OPAQUE  // fully opaque — nothing leaks through
//            ).also { lp ->
//                // Cover the camera notch / punch-hole on Android 9+
//                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
//                    lp.layoutInDisplayCutoutMode =
//                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
//                }
//            }
//
//            windowManager?.addView(overlayView, params)
//            isOverlayAdded = true
//            Log.d(TAG, "✅ Full-screen overlay added")
//        } catch (e: Exception) {
//            Log.e(TAG, "Error adding overlay: ${e.message}", e)
//            isOverlayAdded = false
//            overlayView = null
//        }
//    }
//
//    private fun removeOverlay() {
//        try {
//            if (isOverlayAdded && overlayView != null) {
//                windowManager?.removeView(overlayView)
//                Log.d(TAG, "Overlay removed")
//            }
//        } catch (e: Exception) {
//            Log.e(TAG, "Error removing overlay: ${e.message}")
//        } finally {
//            overlayView = null
//            isOverlayAdded = false
//        }
//    }
//
//    // ── Foreground notification ───────────────────────────────────────────────
//
//    private fun startForegroundCompat() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            val nm = getSystemService(NotificationManager::class.java)
//            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
//                nm.createNotificationChannel(
//                    NotificationChannel(CHANNEL_ID, "Camera Lock", NotificationManager.IMPORTANCE_LOW)
//                        .apply { setShowBadge(false) }
//                )
//            }
//        }
//        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
//            Notification.Builder(this, CHANNEL_ID)
//        else
//            Notification.Builder(this)
//
//        startForeground(
//            NOTIF_ID,
//            builder
//                .setContentTitle("Camera Blocked")
//                .setContentText("Camera access is restricted while ESP32 is connected.")
//                .setSmallIcon(R.drawable.ic_launcher_foreground)
//                .setOngoing(true)
//                .build()
//        )
//    }
//}


package com.example.esp32dndapp.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import com.example.esp32dndapp.R

class CameraLockService : Service() {

    private val TAG = "CameraLockService"
    private val NOTIF_ID = 2
    private val CHANNEL_ID = "camera_lock_channel"

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var isOverlayAdded = false

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "onCreate")
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "No overlay permission — stopping")
            stopSelf()
            return
        }
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundCompat()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand — refreshing overlay")
        showOverlay()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy — removing overlay")
        removeOverlay()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ── Overlay ───────────────────────────────────────────────────────────────

    private fun showOverlay() {
        removeOverlay()
        if (!Settings.canDrawOverlays(this)) return

        try {
            val inflater = getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater
            overlayView = inflater.inflate(R.layout.overlay_camera_lock, null)

            // Swallow every touch so nothing reaches the app below
            overlayView?.setOnTouchListener { _, _ -> true }

            // Hide status bar, nav bar, and prevent quick-settings pull-down
            @Suppress("DEPRECATION")
            overlayView?.systemUiVisibility =
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LOW_PROFILE

            // Build window flags as a plain Int to avoid Kotlin 'or' parsing issues
            @Suppress("DEPRECATION")
            val windowFlags =
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_FULLSCREEN or
                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                        WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION

            val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                windowType,
                windowFlags,
                PixelFormat.OPAQUE
            )

            // Cover notch / punch-hole cutout on Android 9+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                params.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }

            windowManager?.addView(overlayView, params)
            isOverlayAdded = true
            Log.d(TAG, "✅ Full-screen overlay added — system bars hidden")

        } catch (e: Exception) {
            Log.e(TAG, "Error adding overlay: ${e.message}", e)
            isOverlayAdded = false
            overlayView = null
        }
    }

    private fun removeOverlay() {
        try {
            if (isOverlayAdded && overlayView != null) {
                windowManager?.removeView(overlayView)
                Log.d(TAG, "Overlay removed")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error removing overlay: ${e.message}")
        } finally {
            overlayView = null
            isOverlayAdded = false
        }
    }

    // ── Foreground notification ───────────────────────────────────────────────

    private fun startForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Camera Lock",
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
                .setContentTitle("Camera Blocked")
                .setContentText("Camera access is restricted while ESP32 is connected.")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                .build()
        )
    }
}
package com.iodine.app

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.max

class IodineAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: IodineAccessibilityService? = null
            private set

        @Volatile
        var lastDiagnostic: String = "Service not connected yet"
            private set

        @Volatile
        var lastProbeInfo: String = "Probe: waiting for lockscreen event"
            private set

        fun testSystemOverlay(): Boolean {
            val svc = instance ?: return false
            svc.mainHandler.post { svc.playOverlayNow("Test overlay") }
            return true
        }

        fun testLockscreenOverlayDelayed(): Boolean {
            val svc = instance ?: return false
            svc.mainHandler.postDelayed({
                svc.playOverlayNow("Lockscreen test")
            }, 3500L)
            return true
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var keyguardManager: KeyguardManager
    private lateinit var powerManager: PowerManager
    private lateinit var displayManager: DisplayManager
    private var overlayView: UnlockOverlayView? = null
    private var watchView: View? = null
    private var cachedBitmap: Bitmap? = null
    private var currentConfig = IodineConfig()
    private var isOverlayAttached = false
    private var isWatchAttached = false
    private var wasLocked = false
    private var blockedByNonFp = false
    private var lastTriggerElapsed = 0L

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgExecutor = Executors.newSingleThreadExecutor()
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    @Suppress("DEPRECATION")
    private val overlayParams by lazy {
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    @Suppress("DEPRECATION")
    private val watchParams by lazy {
        WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {}
        override fun onDisplayRemoved(displayId: Int) {}
        override fun onDisplayChanged(displayId: Int) {
            if (wasLocked && keyguardManager.isKeyguardLocked) {
                lastProbeInfo = "DisplayChanged at ${timeFmt.format(Date())}"
            }
        }
    }

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    wasLocked = true
                    blockedByNonFp = false
                    detachOverlayImmediately()
                    detachLockscreenWatcher()
                }
                Intent.ACTION_SCREEN_ON -> {
                    wasLocked = keyguardManager.isKeyguardLocked
                    blockedByNonFp = false
                    if (wasLocked) {
                        syncLockscreenWatcher()
                    } else {
                        detachLockscreenWatcher()
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    wasLocked = false
                    detachLockscreenWatcher()
                    if (!blockedByNonFp) {
                        fireInstantIfReady("Unlock")
                    } else {
                        detachOverlayImmediately()
                    }
                    blockedByNonFp = false
                }
            }
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val oldVersion = currentConfig.wallpaperVersion
        currentConfig = IodinePrefs.load(this)
        syncLockscreenWatcher()
        if (currentConfig.wallpaperVersion != oldVersion) {
            reloadWallpaperInBackground()
        } else {
            val bmp = cachedBitmap
            val view = overlayView
            if (bmp != null && view != null) {
                view.updateState(currentConfig, bmp)
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WindowManager::class.java)
        keyguardManager = getSystemService(KeyguardManager::class.java)
        powerManager = getSystemService(PowerManager::class.java)
        displayManager = getSystemService(DisplayManager::class.java)
        currentConfig = IodinePrefs.load(this)
        wasLocked = keyguardManager.isKeyguardLocked
        blockedByNonFp = false

        overlayView = UnlockOverlayView(this)
        watchView = object : View(this) {
            override fun dispatchTouchEvent(event: MotionEvent): Boolean {
                val action = event.actionMasked
                if ((action == MotionEvent.ACTION_OUTSIDE || action == MotionEvent.ACTION_DOWN) &&
                    currentConfig.enabled &&
                    currentConfig.instantTouchEnabled &&
                    keyguardManager.isKeyguardLocked &&
                    powerManager.isInteractive &&
                    !blockedByNonFp
                ) {
                    if (!isNearScanner(event)) {
                        return false
                    }
                    if (currentConfig.autoPauseProtected && isProtectedPromptOpen()) {
                        latchKillSwitch("PIN / Quick Settings")
                    } else {
                        fireInstantIfReady("0ms Instant")
                    }
                }
                return super.dispatchTouchEvent(event)
            }
        }

        reloadWallpaperInBackground()

        getSharedPreferences("iodine_prefs", MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(prefListener)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        registerReceiver(unlockReceiver, filter, RECEIVER_EXPORTED)
        displayManager.registerDisplayListener(displayListener, mainHandler)

        syncLockscreenWatcher()
        lastDiagnostic = "Connected • Ready"
    }

    private fun isNearScanner(ev: MotionEvent): Boolean {
        val x = if (ev.rawX != 0f) ev.rawX else ev.x
        val y = if (ev.rawY != 0f) ev.rawY else ev.y
        if (x <= 0f && y <= 0f) return true
        val bounds = windowManager.maximumWindowMetrics.bounds
        val sx = bounds.width() * currentConfig.originX
        val sy = bounds.height() * currentConfig.originY
        val radius = max(240f, 95f * resources.displayMetrics.density)
        return hypot(x - sx, y - sy) <= radius
    }

    private fun latchKillSwitch(reason: String) {
        blockedByNonFp = true
        detachLockscreenWatcher()
        detachOverlayImmediately()
        lastDiagnostic = "Kill switch: $reason"
    }

    private fun detectNonFingerprintEvent(event: AccessibilityEvent): Boolean {
        val pkg = event.packageName?.toString()?.lowercase(Locale.ROOT) ?: ""
        if (pkg.contains("camera") || pkg.contains("googlecamera")) {
            return true
        }

        val type = event.eventType
        if (currentConfig.swipeKillSwitch && type == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            return true
        }
        if (type == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            return true
        }

        val cls = event.className?.toString()?.lowercase(Locale.ROOT) ?: ""
        val desc = event.contentDescription?.toString()?.lowercase(Locale.ROOT) ?: ""
        val txt = event.text?.joinToString(" ")?.lowercase(Locale.ROOT) ?: ""

        val isPinOrShade = cls.contains("pin") || cls.contains("password") || cls.contains("pattern") ||
                cls.contains("numpad") || cls.contains("bouncer") || cls.contains("securitycontainer") ||
                cls.contains("lockpattern") || cls.contains("edittext") || cls.contains("quicksettings") ||
                desc.contains("pin") || desc.contains("digit") || desc.contains("password") ||
                desc.contains("delete") || desc.contains("backspace") || desc.contains("emergency") ||
                desc.contains("quick settings") || desc.contains("brightness") ||
                txt.contains("pin") || txt.contains("password") || txt.contains("emergency")

        val isFace = cls.contains("face") || desc.contains("face") || txt.contains("face")
        return isPinOrShade || isFace
    }

    private fun isProtectedPromptOpen(): Boolean {
        try {
            val winList = windows
            for (win in winList) {
                if (win.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                    return true
                }
                val title = win.title?.toString()?.lowercase(Locale.ROOT) ?: ""
                if (title.contains("bouncer") ||
                    title.contains("quick settings") ||
                    title.contains("pin") ||
                    title.contains("password") ||
                    title.contains("pattern")
                ) {
                    return true
                }
                val winRoot = win.root
                if (winRoot != null) {
                    val pkg = winRoot.packageName?.toString()
                    if (win.isActive && pkg != null && pkg != "com.android.systemui" && pkg != packageName) {
                        return true
                    }
                    if (pkg == "com.android.systemui" && scanTreeForPinOrShade(winRoot)) {
                        return true
                    }
                }
            }

            val activeRoot = rootInActiveWindow
            if (activeRoot != null) {
                val pkg = activeRoot.packageName?.toString()
                if (pkg != null && pkg != "com.android.systemui" && pkg != packageName) {
                    return true
                }
                if (pkg == "com.android.systemui" && scanTreeForPinOrShade(activeRoot)) {
                    return true
                }
            }
        } catch (_: Exception) {
        }
        return false
    }

    private fun scanTreeForPinOrShade(root: AccessibilityNodeInfo): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        var keypadDigits = 0
        var checkableTiles = 0

        while (queue.isNotEmpty() && visited < 800) {
            val node = queue.removeFirst()
            visited++

            if (node.isPassword) return true

            val id = node.viewIdResourceName?.lowercase(Locale.ROOT) ?: ""
            if (id.contains("bouncer") ||
                id.contains("pin_view") ||
                id.contains("pinentry") ||
                id.contains("password") ||
                id.contains("pattern") ||
                id.contains("qs_frame") ||
                id.contains("quick_settings") ||
                id.contains("brightness_slider")
            ) {
                return true
            }

            val txt = node.text?.toString()?.trim() ?: ""
            val desc = node.contentDescription?.toString()?.trim() ?: ""
            val lowerTxt = txt.lowercase(Locale.ROOT)
            val lowerDesc = desc.lowercase(Locale.ROOT)

            if (lowerTxt.contains("emergency") ||
                lowerDesc.contains("emergency") ||
                lowerTxt.contains("enter pin") ||
                lowerTxt.contains("enter password") ||
                lowerTxt.contains("draw pattern") ||
                lowerTxt.contains("edit tiles") ||
                lowerDesc.contains("edit tiles")
            ) {
                return true
            }

            if ((lowerTxt.contains("brightness") || lowerDesc.contains("brightness")) &&
                node.rangeInfo != null
            ) {
                return true
            }

            if (node.isCheckable) {
                checkableTiles++
                if (checkableTiles >= 4) return true
            }

            if (txt.length == 1 && txt[0] in '0'..'9') {
                keypadDigits++
                if (keypadDigits >= 6) return true
            } else if (desc.length == 1 && desc[0] in '0'..'9') {
                keypadDigits++
                if (keypadDigits >= 6) return true
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return false
    }

    private fun isUnlockedAppWindowActive(): Boolean {
        if (keyguardManager.isDeviceLocked) return false
        return try {
            windows.any { win ->
                win.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
                        (win.isActive || win.isFocused)
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun syncLockscreenWatcher() {
        val shouldWatch = currentConfig.enabled &&
                currentConfig.instantTouchEnabled &&
                wasLocked &&
                powerManager.isInteractive &&
                !blockedByNonFp &&
                !(currentConfig.autoPauseProtected && isProtectedPromptOpen())

        if (shouldWatch && !isWatchAttached) {
            val wView = watchView ?: return
            try {
                windowManager.addView(wView, watchParams)
                isWatchAttached = true
            } catch (_: Exception) {
            }
        } else if (!shouldWatch && isWatchAttached) {
            detachLockscreenWatcher()
        }
    }

    private fun detachLockscreenWatcher() {
        if (!isWatchAttached) return
        val wView = watchView ?: return
        try {
            windowManager.removeViewImmediate(wView)
        } catch (_: Exception) {
        } finally {
            isWatchAttached = false
        }
    }

    private fun reloadWallpaperInBackground() {
        bgExecutor.execute {
            val bmp = WallpaperStore.loadGpuBitmap(this)
            mainHandler.post {
                cachedBitmap = bmp
                overlayView?.updateState(currentConfig, bmp)
            }
        }
    }

    private fun fireInstantIfReady(source: String) {
        if (!currentConfig.enabled || blockedByNonFp) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerElapsed < 850L) return
        lastTriggerElapsed = now
        playOverlayNow(source)
    }

    private fun playOverlayNow(source: String) {
        val view = overlayView ?: return
        val bmp = cachedBitmap ?: return

        view.updateState(currentConfig, bmp)

        if (!isOverlayAttached) {
            try {
                windowManager.addView(view, overlayParams)
                isOverlayAttached = true
            } catch (e: Exception) {
                lastDiagnostic = "Overlay error: ${e.javaClass.simpleName}"
                return
            }
        }

        lastDiagnostic = "$source • ${timeFmt.format(Date())}"
        view.play {
            detachOverlayImmediately()
        }
    }

    private fun detachOverlayImmediately() {
        val view = overlayView ?: return
        view.stopImmediately()
        if (isOverlayAttached) {
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {
            } finally {
                isOverlayAttached = false
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!powerManager.isInteractive) {
            detachOverlayImmediately()
            return
        }
        if (event == null) return

        val evtPkg = event.packageName?.toString() ?: ""
        val evtType = event.eventType

        // Fast-path early unlock detection: fires as soon as Home Screen / App takes focus
        if (wasLocked) {
            val unlockedEarly = !keyguardManager.isKeyguardLocked ||
                    (!keyguardManager.isDeviceLocked &&
                            evtPkg.isNotEmpty() &&
                            evtPkg != "com.android.systemui" &&
                            !evtPkg.contains("camera", ignoreCase = true)) ||
                    isUnlockedAppWindowActive()

            if (unlockedEarly) {
                wasLocked = false
                detachLockscreenWatcher()
                if (!blockedByNonFp) {
                    fireInstantIfReady("Fast Unlock")
                } else {
                    detachOverlayImmediately()
                }
                blockedByNonFp = false
                return
            }
        }

        val lockedNow = keyguardManager.isKeyguardLocked
        if (lockedNow) {
            val evtCls = event.className?.toString()?.substringAfterLast('.') ?: ""
            if (evtPkg == "com.android.systemui") {
                lastProbeInfo = "Probe: type=$evtType cls=$evtCls"
            }

            if (currentConfig.instantTouchEnabled) {
                if (currentConfig.autoPauseProtected &&
                    (detectNonFingerprintEvent(event) || isProtectedPromptOpen())
                ) {
                    latchKillSwitch("PIN / Shade / Swipe")
                    return
                }

                if (!blockedByNonFp) {
                    syncLockscreenWatcher()
                    val lowerCls = evtCls.lowercase(Locale.ROOT)
                    val lowerDesc = event.contentDescription?.toString()?.lowercase(Locale.ROOT) ?: ""
                    val isFpView = lowerCls.contains("fingerprint") || lowerCls.contains("udfps") ||
                            lowerDesc.contains("fingerprint")
                    if (isFpView && (evtType == AccessibilityEvent.TYPE_VIEW_CLICKED ||
                                evtType == AccessibilityEvent.TYPE_VIEW_SELECTED ||
                                evtType == AccessibilityEvent.TYPE_VIEW_FOCUSED)
                    ) {
                        fireInstantIfReady("0ms FP Node")
                    }
                }
            }
        }

        wasLocked = lockedNow
    }

    override fun onInterrupt() {
        detachOverlayImmediately()
        detachLockscreenWatcher()
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        lastDiagnostic = "Service stopped"
        try {
            unregisterReceiver(unlockReceiver)
        } catch (_: Exception) {
        }
        try {
            displayManager.unregisterDisplayListener(displayListener)
        } catch (_: Exception) {
        }
        getSharedPreferences("iodine_prefs", MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(prefListener)
        detachOverlayImmediately()
        detachLockscreenWatcher()
        bgExecutor.shutdownNow()
    }
}
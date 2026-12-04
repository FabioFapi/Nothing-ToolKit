/**
 * The single accessibility service of the app, hosting every module so the user grants one permission:
 *
 * - Capsule: a TYPE_ACCESSIBILITY_OVERLAY window (the only kind allowed above the status bar) aligned to
 *   the camera hole measured from the real cutout path (the cutout bounding rect is often inflated to
 *   the status bar height). The window is hidden while the notification shade is open or a full-screen
 *   app hides the status bar; both are read only from the bounds of system windows, never from their
 *   content. On the lock screen the SystemUI window is always full screen, so no decision is made there.
 * - Essential Key: key event filtering delegated to [com.rix.nothingtoolkit.essential.EssentialKeyHandler].
 * - Capsule mirror: optional extension ([com.rix.nothingtoolkit.mirror.Mirrors]) started with the service.
 * - System events: charger, ringer and headphones via [SystemEventsMonitor].
 */
package com.rix.nothingtoolkit.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.KeyEvent
import androidx.compose.runtime.SideEffect
import com.rix.nothingtoolkit.essential.EssentialKeyHandler
import com.rix.nothingtoolkit.mirror.Mirrors
import com.rix.nothingtoolkit.essential.KeyAction
import com.rix.nothingtoolkit.essential.KeyMappingRepository
import android.app.KeyguardManager
import android.os.PowerManager
import android.util.Log
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import com.rix.nothingtoolkit.capsule.CapsuleHost
import com.rix.nothingtoolkit.capsule.CapsuleStore
import com.rix.nothingtoolkit.capsule.CutoutSpec
import com.rix.nothingtoolkit.data.CapsuleSettings
import com.rix.nothingtoolkit.data.settingsRepository
import com.rix.nothingtoolkit.ui.theme.NothingTheme
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.min
import kotlin.math.roundToInt

class ToolkitAccessibilityService : AccessibilityService() {
    private lateinit var windowManager: WindowManager
    private val owner = OverlayLifecycleOwner()
    private val scope = MainScope()
    private val dismissRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val cutout = MutableStateFlow(CutoutSpec.Fallback)
    private var windowSize = IntSize(1, 1)
    private var settings = CapsuleSettings()
    private var root: OverlayRoot? = null
    private val statusBarVisible = MutableStateFlow(true)
    private val keyguardLocked = MutableStateFlow(false)
    private val shadeOpen = MutableStateFlow(false)
    private var shadePoll: Job? = null
    private var unlockWatch: Job? = null
    private val keyguardReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refreshKeyguard()
    }
    private val systemEvents by lazy { SystemEventsMonitor(this) }
    private val mirror = Mirrors.current
    private val keyMappings by lazy { KeyMappingRepository(this) }
    private val essentialKey by lazy { EssentialKeyHandler(this, scope, keyMappings) }

    private val params = WindowManager.LayoutParams(
        1,
        1,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        BASE_FLAGS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
        title = "NothingToolkit"
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WindowManager::class.java)
        owner.create()

        val actions = OverlayCapsuleActions(this)
        val container = OverlayRoot(this) { dismissRequests.tryEmit(Unit) }
        owner.attachTo(container)
        container.addView(
            ComposeView(this).apply {
                setContent {
                    val s by settingsRepository.settings.collectAsState(initial = settings)
                    val state by CapsuleStore.state.collectAsState()
                    val spec by cutout.collectAsState()
                    val barVisible by statusBarVisible.collectAsState()
                    val locked by keyguardLocked.collectAsState()
                    val shade by shadeOpen.collectAsState()
                    NothingTheme(darkTheme = true, dynamicColor = s.dynamicColor) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTapGestures { dismissRequests.tryEmit(Unit) }
                                }
                                .pointerInput(Unit) {
                                    var total = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { total = 0f },
                                        onDragEnd = {
                                            if (total > 12.dp.toPx()) {
                                                dismissRequests.tryEmit(Unit)
                                                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                                            }
                                        },
                                        onVerticalDrag = { _, dy -> total += dy },
                                    )
                                },
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            if (!s.capsuleEnabled || (locked && !s.showOnLockscreen)) {
                                SideEffect { setWindowSize(IntSize(1, 1)) }
                                return@Box
                            }
                            CapsuleHost(
                                state = state,
                                settings = s,
                                cutout = spec,
                                actions = actions,
                                dismissRequests = dismissRequests,
                                onFocusableChange = ::setFocusable,
                                onWindowSizeChange = ::setWindowSize,
                                fullscreen = (s.hideInFullscreen && !barVisible && !locked) || shade,
                            )
                        }
                    }
                }
            },
        )
        root = container
        measureCutout()
        applyGeometry()
        windowManager.addView(container, params)
        owner.resume()
        running.value = true

        scope.launch {
            settingsRepository.settings.collect {
                settings = it
                applyGeometry()
                updateLayout()
            }
        }
        systemEvents.start()
        refreshKeyguard()
        registerReceiver(
            keyguardReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            RECEIVER_NOT_EXPORTED,
        )
        mirror?.start(this, scope)
        startEssentialKey()
    }

    private fun startEssentialKey() {
        serviceInfo = serviceInfo?.apply { flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS }
        essentialKey.start()
        scope.launch { keyMappings.scanCode.collect { essentialKey.scanCode = it } }
        scope.launch {
            keyMappings.mappings.collect { m -> essentialKey.hasMappings = m.values.any { it != KeyAction.Disabled } }
        }
        scope.launch { settingsRepository.settings.map { it.essentialEnabled }.distinctUntilChanged().collect { essentialKey.enabled = it } }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean = essentialKey.onKeyEvent(event)

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        measureCutout()
        applyGeometry()
        updateLayout()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, AccessibilityEvent.TYPE_WINDOWS_CHANGED -> checkWindows()
        }
    }

    private fun checkWindows() {
        val interactive = getSystemService(PowerManager::class.java).isInteractive
        updateKeyguard()
        if (keyguardLocked.value || !interactive) {
            setShade(false)
            statusBarVisible.value = true
            return
        }
        val screen = windowManager.currentWindowMetrics.bounds
        val bar = runCatching {
            windows.filter { it.type == AccessibilityWindowInfo.TYPE_SYSTEM }
                .map { Rect().also(it::getBoundsInScreen) }
                .firstOrNull { it.top == 0 && it.left == 0 && it.width() >= screen.width() * 0.9f }
        }.getOrNull()
        val open = bar != null && bar.height() > screen.height() / 2
        setShade(open)
        statusBarVisible.value = bar != null
        if (open && shadePoll?.isActive != true) {
            shadePoll = scope.launch {
                while (isActive) {
                    delay(400)
                    checkWindows()
                    if (!shadeOpen.value) break
                }
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        running.value = false
        systemEvents.stop()
        essentialKey.stop()
        runCatching { unregisterReceiver(keyguardReceiver) }
        mirror?.stop()
        scope.cancel()
        root?.let { runCatching { windowManager.removeViewImmediate(it) } }
        root = null
        owner.destroy()
        super.onDestroy()
    }

    private fun measureCutout() {
        val metrics = windowManager.currentWindowMetrics
        val density = resources.displayMetrics.density
        val insets = metrics.windowInsets
        val screenWidth = metrics.bounds.width()
        val statusBar = insets.getInsets(WindowInsets.Type.statusBars()).top
        val displayCutout = insets.displayCutout

        val fromPath = displayCutout?.cutoutPath?.let { path ->
            RectF().also { path.computeBounds(it, true) }
        }?.takeIf { !it.isEmpty && it.top < statusBar && it.width() < screenWidth / 2f }

        val fromRect = displayCutout?.boundingRectTop
            ?.takeIf { !it.isEmpty && it.width() < screenWidth / 2 }
            ?.let { r ->

                val d = min(r.width(), r.height()).toFloat()
                RectF(r.exactCenterX() - d / 2, r.exactCenterY() - d / 2, r.exactCenterX() + d / 2, r.exactCenterY() + d / 2)
            }

        val hole = fromPath ?: fromRect
        cutout.value = if (hole != null) {
            CutoutSpec(
                cameraWidth = hole.width() / density,
                cameraHeight = hole.height() / density,
                cameraTopPx = hole.top.roundToInt(),
                cameraCenterOffsetPx = (hole.centerX() - screenWidth / 2f).roundToInt(),
                screenWidth = screenWidth / density,
                detected = true,
            )
        } else {
            val size = 24f
            CutoutSpec(
                cameraWidth = size,
                cameraHeight = size,
                cameraTopPx = ((statusBar - size * density) / 2).roundToInt().coerceAtLeast(0),
                cameraCenterOffsetPx = 0,
                screenWidth = screenWidth / density,
                detected = false,
            )
        }
    }

    private fun applyGeometry() {
        val density = resources.displayMetrics.density
        val spec = cutout.value
        val ringPx = (CutoutSpec.RING_DP * density).roundToInt()
        val adjustPx = (settings.heightAdjustDp * density).roundToInt()
        params.x = spec.cameraCenterOffsetPx + (settings.offsetXDp * density).roundToInt()
        params.y = spec.cameraTopPx - ringPx - adjustPx / 2 + (settings.offsetYDp * density).roundToInt()
    }

    private fun updateLayout() {
        root?.takeIf { it.isAttachedToWindow }?.let { windowManager.updateViewLayout(it, params) }
    }

    private fun setShade(open: Boolean) {
        if (shadeOpen.value != open) Log.i(TAG, "shade open=$open")
        shadeOpen.value = open
    }

    private fun refreshKeyguard() {
        checkWindows()
        startUnlockWatch()
    }

    private fun updateKeyguard() {
        val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
        if (keyguardLocked.value != locked) Log.i(TAG, "keyguard locked=$locked")
        keyguardLocked.value = locked
    }

    /**
     * USER_PRESENT is not delivered reliably on every unlock path (fingerprint, face, smart lock),
     * so while the screen is on and the keyguard is showing the state is polled until it goes away.
     */
    private fun startUnlockWatch() {
        if (unlockWatch?.isActive == true) return
        unlockWatch = scope.launch {
            val power = getSystemService(PowerManager::class.java)
            while (isActive && power.isInteractive && keyguardLocked.value) {
                delay(500)
                checkWindows()
            }
        }
    }

    private fun setWindowSize(size: IntSize) {
        val target = IntSize(size.width.coerceAtLeast(1), size.height.coerceAtLeast(1))
        if (target == windowSize) return
        windowSize = target
        params.width = target.width
        params.height = target.height
        updateLayout()
    }

    private fun setFocusable(focusable: Boolean) {
        params.flags = if (focusable) BASE_FLAGS and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv() else BASE_FLAGS
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or
            if (focusable) WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE else 0
        updateLayout()
    }

    companion object {
        private const val BASE_FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        private val running = MutableStateFlow(false)
        private const val TAG = "CapsuleOverlay"

        val isRunning: StateFlow<Boolean> = running.asStateFlow()
    }
}

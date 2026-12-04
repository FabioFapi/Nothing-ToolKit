/**
 * View model shared by all screens: settings, Essential Key mappings and scan code, permission state
 * (accessibility service, notification access, Nothing's Essential apps disabled) and the demo data
 * used by the capsule preview.
 */
package com.rix.nothingtoolkit.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rix.nothingtoolkit.R
import com.rix.nothingtoolkit.capsule.CallInfo
import com.rix.nothingtoolkit.capsule.MediaInfo
import com.rix.nothingtoolkit.capsule.NotificationInfo
import com.rix.nothingtoolkit.capsule.ProgressInfo
import com.rix.nothingtoolkit.capsule.TimerInfo
import com.rix.nothingtoolkit.data.CapsuleSettings
import com.rix.nothingtoolkit.data.SettingsRepository
import com.rix.nothingtoolkit.essential.GestureType
import com.rix.nothingtoolkit.essential.KeyAction
import com.rix.nothingtoolkit.essential.KeyMappingRepository
import com.rix.nothingtoolkit.service.ToolkitAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DemoMode(@StringRes val label: Int) {
    Media(R.string.demo_media),
    Notification(R.string.demo_notification),
    Progress(R.string.demo_download),
    Call(R.string.demo_call),
    Timer(R.string.demo_timer),
    Idle(R.string.demo_idle),
}

data class PermissionState(
    val accessibility: Boolean = false,
    val notifications: Boolean = false,
    val essentialAppsOff: Boolean = false,
) {
    val core get() = accessibility && notifications
}

class AppViewModel(
    private val settingsRepository: SettingsRepository,
    private val keyMappings: KeyMappingRepository,
) : ViewModel() {
    val settings: StateFlow<CapsuleSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val scanCode: StateFlow<Int?> = keyMappings.scanCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val mappings: StateFlow<Map<GestureType, KeyAction>> = keyMappings.mappings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val scanCodeIsKnownDefault: StateFlow<Boolean> = keyMappings.scanCode
        .map { it != null && it == KeyMappingRepository.knownScanCode() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _permissions = MutableStateFlow(PermissionState())
    val permissions: StateFlow<PermissionState> = _permissions.asStateFlow()

    private val _demo = MutableStateFlow(DemoMode.Media)
    val demo: StateFlow<DemoMode> = _demo.asStateFlow()

    private val _demoPlaying = MutableStateFlow(true)
    val demoPlaying: StateFlow<Boolean> = _demoPlaying.asStateFlow()

    fun update(transform: (CapsuleSettings) -> CapsuleSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun resetGeometry() {
        viewModelScope.launch { settingsRepository.resetGeometry() }
    }

    fun setMapping(gesture: GestureType, action: KeyAction) {
        viewModelScope.launch { keyMappings.setMapping(gesture, action) }
    }

    fun saveScanCode(code: Int) {
        viewModelScope.launch { keyMappings.setScanCode(code) }
    }

    fun selectDemo(mode: DemoMode) = _demo.update { mode }

    fun toggleDemoPlaying() = _demoPlaying.update { !it }

    fun refreshPermissions(context: Context) {
        _permissions.value = PermissionState(
            accessibility = isAccessibilityEnabled(context),
            notifications = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context),
            essentialAppsOff = ESSENTIAL_APPS.all { isDisabledOrMissing(context, it) },
        )
    }

    private fun isAccessibilityEnabled(context: Context): Boolean {
        if (ToolkitAccessibilityService.isRunning.value) return true
        val expected = ComponentName(context, ToolkitAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':').apply { setString(enabled) }
        return splitter.any { ComponentName.unflattenFromString(it) == expected }
    }

    private fun isDisabledOrMissing(context: Context, pkg: String): Boolean = runCatching {
        when (context.packageManager.getApplicationEnabledSetting(pkg)) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> true
            else -> false
        }
    }.getOrDefault(true)

    companion object {
        val ESSENTIAL_APPS = listOf("com.nothing.ntessentialspace", "com.nothing.ntessentialrecorder")
        val ADB_COMMANDS = ESSENTIAL_APPS.map { "adb shell pm disable-user --user 0 $it" }

        fun demoMedia(playing: Boolean) = MediaInfo(
            packageName = "demo.music",
            title = "Dot Composer",
            artist = "Dot Matrix Ensemble",
            art = null,
            isPlaying = playing,
            durationMs = 214_000,
            positionMs = 81_000,
            positionUpdatedAt = SystemClock.elapsedRealtime(),
            speed = 1f,
        )

        val demoNotification = NotificationInfo(
            key = "demo",
            packageName = "demo.chat",
            appLabel = "",
            title = "Giulia",
            text = "",
            smallIcon = null,
            largeIcon = null,
            contentIntent = null,
            reply = null,
            postedAt = 0,
        )

        val demoCall = CallInfo(
            key = "demo-call",
            packageName = "demo.phone",
            appLabel = "Phone",
            caller = "Marco",
            incoming = false,
            startedAt = System.currentTimeMillis() - 83_000,
            avatar = null,
            answer = null,
            decline = null,
            hangUp = null,
            contentIntent = null,
        )

        val demoTimer = TimerInfo(
            key = "demo-timer",
            packageName = "demo.clock",
            appLabel = "Clock",
            title = "",
            base = System.currentTimeMillis() + 4 * 60_000 + 30_000,
            countDown = true,
            smallIcon = null,
            contentIntent = null,
        )

        val demoProgress = ProgressInfo(
            key = "demo",
            packageName = "demo.store",
            appLabel = "Play Store",
            title = "",
            progress = 0.62f,
            smallIcon = null,
        )
    }
}

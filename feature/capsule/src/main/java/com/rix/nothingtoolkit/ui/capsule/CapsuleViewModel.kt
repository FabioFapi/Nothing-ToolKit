/**
 * State of the Capsule module screen: capsule settings and the demo content of the interactive preview.
 */
package com.rix.nothingtoolkit.ui.capsule

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rix.nothingtoolkit.capsule.CallInfo
import com.rix.nothingtoolkit.capsule.MediaInfo
import com.rix.nothingtoolkit.capsule.NotificationInfo
import com.rix.nothingtoolkit.capsule.ProgressInfo
import com.rix.nothingtoolkit.capsule.TimerInfo
import com.rix.nothingtoolkit.core.ui.R
import com.rix.nothingtoolkit.data.CapsuleSettings
import com.rix.nothingtoolkit.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

class CapsuleViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {
    val settings: StateFlow<CapsuleSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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

    fun selectDemo(mode: DemoMode) = _demo.update { mode }

    fun toggleDemoPlaying() = _demoPlaying.update { !it }

    companion object {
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

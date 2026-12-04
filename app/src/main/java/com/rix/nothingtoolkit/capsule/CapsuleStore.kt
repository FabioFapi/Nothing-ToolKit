/**
 * In-process state shared by the notification listener and the media tracker (writers) and by the
 * overlay and the optional capsule mirror (readers). All of them live in the app process, so a singleton
 * [kotlinx.coroutines.flow.StateFlow] is enough; no IPC is involved.
 */
package com.rix.nothingtoolkit.capsule

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface MediaControls {
    fun playPause()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
    fun open()
}

object CapsuleStore {
    private val _state = MutableStateFlow(CapsuleUiState())
    val state: StateFlow<CapsuleUiState> = _state.asStateFlow()

    @Volatile
    var mediaControls: MediaControls? = null
        private set

    fun setMedia(info: MediaInfo?, controls: MediaControls?) {
        mediaControls = controls
        _state.update { it.copy(media = info) }
    }

    fun showNotification(info: NotificationInfo) {
        _state.update { it.copy(notification = info) }
    }

    fun dismissNotification(key: String) {
        _state.update { if (it.notification?.key == key) it.copy(notification = null) else it }
    }

    fun upsertProgress(info: ProgressInfo) {
        _state.update { s -> s.copy(progress = s.progress.filterNot { it.key == info.key } + info) }
    }

    fun upsertCall(info: CallInfo) {
        _state.update { s -> s.copy(calls = s.calls.filterNot { it.key == info.key } + info) }
    }

    fun upsertTimer(info: TimerInfo) {
        _state.update { s -> s.copy(timers = s.timers.filterNot { it.key == info.key } + info) }
    }

    fun showEvent(event: SystemEvent) {
        _state.update { it.copy(event = event) }
    }

    fun dismissEvent(id: Long) {
        _state.update { if (it.event?.id == id) it.copy(event = null) else it }
    }

    fun remove(key: String) {
        _state.update { s ->
            s.copy(
                progress = s.progress.filterNot { it.key == key },
                calls = s.calls.filterNot { it.key == key },
                timers = s.timers.filterNot { it.key == key },
                notification = s.notification?.takeIf { it.key != key },
            )
        }
    }

    fun removeExcept(key: String, keep: String) {
        _state.update { s ->
            s.copy(
                progress = if (keep == "progress") s.progress else s.progress.filterNot { it.key == key },
                calls = if (keep == "call") s.calls else s.calls.filterNot { it.key == key },
                timers = if (keep == "timer") s.timers else s.timers.filterNot { it.key == key },
            )
        }
    }

    fun clearNotifications() {
        _state.update { it.copy(notification = null, progress = emptyList(), calls = emptyList(), timers = emptyList()) }
    }
}

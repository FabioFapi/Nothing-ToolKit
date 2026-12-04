/**
 * Data model of the capsule: media, notifications, Live Updates/downloads, calls, timers and system
 * events, the [CapsuleUiState] aggregate, the [resolve] priority rules
 * (incoming call > notification > system event > ongoing call > timer > playing media > progress >
 * paused media) and the [CapsuleActions] contract implemented by the overlay and by the preview.
 */
package com.rix.nothingtoolkit.capsule

import android.app.PendingIntent
import android.app.RemoteInput
import androidx.compose.ui.graphics.ImageBitmap
import com.rix.nothingtoolkit.data.CapsuleSettings

data class MediaInfo(
    val packageName: String,
    val title: String,
    val artist: String,
    val art: ImageBitmap?,
    val isPlaying: Boolean,
    val durationMs: Long,
    val positionMs: Long,
    val positionUpdatedAt: Long,
    val speed: Float,
) {
    fun positionAt(elapsedRealtime: Long): Long {
        if (!isPlaying) return positionMs
        val p = positionMs + ((elapsedRealtime - positionUpdatedAt) * speed).toLong()
        return if (durationMs > 0) p.coerceIn(0, durationMs) else p.coerceAtLeast(0)
    }
}

data class ReplyAction(
    val remoteInput: RemoteInput,
    val intent: PendingIntent,
    val label: String,
)

data class NotificationInfo(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val smallIcon: ImageBitmap?,
    val largeIcon: ImageBitmap?,
    val contentIntent: PendingIntent?,
    val reply: ReplyAction?,
    val postedAt: Long,
    val onLockscreen: Boolean = false,
)

data class ProgressSegment(val fraction: Float, val color: Int)

data class ProgressInfo(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val progress: Float?,
    val smallIcon: ImageBitmap?,
    val shortText: String? = null,
    val text: String = "",
    val isLive: Boolean = false,
    val points: List<Float> = emptyList(),
    val segments: List<ProgressSegment> = emptyList(),
    val contentIntent: PendingIntent? = null,
)

data class CallInfo(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val caller: String,
    val incoming: Boolean,
    val startedAt: Long?,
    val avatar: ImageBitmap?,
    val answer: PendingIntent?,
    val decline: PendingIntent?,
    val hangUp: PendingIntent?,
    val contentIntent: PendingIntent?,
)

data class TimerInfo(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val base: Long,
    val countDown: Boolean,
    val smallIcon: ImageBitmap?,
    val contentIntent: PendingIntent?,
) {
    fun displayMs(now: Long): Long = if (countDown) (base - now).coerceAtLeast(0) else (now - base).coerceAtLeast(0)
}

sealed interface SystemEvent {
    val id: Long

    data class Charging(val connected: Boolean, val level: Int, override val id: Long) : SystemEvent
    data class Ringer(val mode: Int, override val id: Long) : SystemEvent
    data class AudioDevice(val name: String, val connected: Boolean, override val id: Long) : SystemEvent
}

sealed interface CapsuleContent {
    data object Idle : CapsuleContent
    data class Media(val info: MediaInfo) : CapsuleContent
    data class Notification(val info: NotificationInfo) : CapsuleContent
    data class Progress(val info: ProgressInfo, val others: Int) : CapsuleContent
    data class Call(val info: CallInfo) : CapsuleContent
    data class Timer(val info: TimerInfo) : CapsuleContent
    data class Event(val event: SystemEvent) : CapsuleContent
}

data class Resolved(val primary: CapsuleContent, val secondary: CapsuleContent?)

data class CapsuleUiState(
    val media: MediaInfo? = null,
    val notification: NotificationInfo? = null,
    val progress: List<ProgressInfo> = emptyList(),
    val calls: List<CallInfo> = emptyList(),
    val timers: List<TimerInfo> = emptyList(),
    val event: SystemEvent? = null,
)

fun CapsuleUiState.resolve(settings: CapsuleSettings, forMirror: Boolean = false): Resolved {
    val notification = notification?.takeIf { forMirror || !it.onLockscreen }
    val media = media.takeIf { settings.showMedia }
    val incoming = calls.firstOrNull { it.incoming }.takeIf { settings.showCalls }
    val ongoingCall = calls.firstOrNull { !it.incoming }.takeIf { settings.showCalls }
    val timer = timers.lastOrNull().takeIf { settings.showTimers }
    val progressItem = progress.lastOrNull().takeIf { settings.showProgress }

    val ongoing = listOfNotNull(
        ongoingCall?.let { CapsuleContent.Call(it) },
        timer?.let { CapsuleContent.Timer(it) },
        media?.takeIf { it.isPlaying }?.let { CapsuleContent.Media(it) },
        progressItem?.let { CapsuleContent.Progress(it, progress.size - 1) },
        media?.takeIf { !it.isPlaying }?.let { CapsuleContent.Media(it) },
    )
    val transient = when {
        incoming != null -> CapsuleContent.Call(incoming)
        settings.showNotifications && notification != null -> CapsuleContent.Notification(notification)
        settings.showSystemEvents && event != null -> CapsuleContent.Event(event)
        else -> null
    }
    val primary = transient ?: ongoing.firstOrNull() ?: CapsuleContent.Idle
    val secondary = if (!settings.splitCapsule) null else {
        ongoing.firstOrNull { it != primary && it::class != primary::class }
    }
    return Resolved(primary, secondary)
}

interface CapsuleActions {
    fun playPause()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
    fun openMedia()
    fun openNotification(info: NotificationInfo)
    fun reply(info: NotificationInfo, text: String)
    fun dismissNotification(key: String)
    fun dismissEvent(id: Long)
    fun openPackage(packageName: String)
    fun open(intent: PendingIntent?, packageName: String)
    fun answer(call: CallInfo)
    fun decline(call: CallInfo)
    fun hangUp(call: CallInfo)
}

/**
 * Follows active media sessions (allowed by notification access) and publishes the most relevant one
 * to [com.rix.nothingtoolkit.capsule.CapsuleStore]: the first playing session, otherwise the current
 * or first one. Artwork is downscaled to 192 px and cached per track.
 */
package com.rix.nothingtoolkit.service

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import com.rix.nothingtoolkit.capsule.CapsuleStore
import com.rix.nothingtoolkit.capsule.MediaControls
import com.rix.nothingtoolkit.capsule.MediaInfo
import kotlin.math.max

class MediaTracker(
    private val context: Context,
    private val listener: ComponentName,
) {
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var current: MediaController? = null
    private var artCache: Pair<String, Bitmap?>? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        track(list.orEmpty())
    }

    fun start() {
        runCatching {
            manager.addOnActiveSessionsChangedListener(sessionsListener, listener, handler)
            track(manager.getActiveSessions(listener))
        }
    }

    fun stop() {
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
        callbacks.forEach { (c, cb) -> c.unregisterCallback(cb) }
        callbacks.clear()
        current = null
        CapsuleStore.setMedia(null, null)
    }

    private fun track(controllers: List<MediaController>) {
        val tokens = controllers.map { it.sessionToken }.toSet()
        callbacks.keys.filter { it.sessionToken !in tokens }.forEach { gone ->
            callbacks.remove(gone)?.let(gone::unregisterCallback)
        }
        controllers.filter { c -> callbacks.keys.none { it.sessionToken == c.sessionToken } }.forEach { c ->
            val cb = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) = pick()
                override fun onMetadataChanged(metadata: MediaMetadata?) = pick()
                override fun onSessionDestroyed() {
                    callbacks.remove(c)?.let(c::unregisterCallback)
                    pick()
                }
            }
            c.registerCallback(cb, handler)
            callbacks[c] = cb
        }
        pick()
    }

    private fun pick() {
        val all = callbacks.keys.toList()
        current = all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: current?.takeIf { it in all }
            ?: all.firstOrNull()
        publish()
    }

    private fun publish() {
        val c = current
        val meta = c?.metadata
        if (c == null || meta == null) {
            CapsuleStore.setMedia(null, null)
            return
        }
        val state = c.playbackState
        val title = meta.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString()
            ?: meta.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.toString().orEmpty()
        val artist = meta.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString()
            ?: meta.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.toString()
            ?: meta.getText(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.toString().orEmpty()
        val info = MediaInfo(
            packageName = c.packageName,
            title = title,
            artist = artist,
            art = art(c.packageName + title, meta)?.asImageBitmap(),
            isPlaying = state?.state == PlaybackState.STATE_PLAYING,
            durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0),
            positionMs = state?.position?.coerceAtLeast(0) ?: 0,
            positionUpdatedAt = state?.lastPositionUpdateTime?.takeIf { it > 0 } ?: SystemClock.elapsedRealtime(),
            speed = state?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
        )
        CapsuleStore.setMedia(info, controlsFor(c))
    }

    private fun art(key: String, meta: MediaMetadata): Bitmap? {
        artCache?.let { (k, b) -> if (k == key && b != null) return b }
        val raw = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val scaled = raw?.let {
            val f = 192f / max(it.width, it.height)
            if (f < 1f) it.scale((it.width * f).toInt().coerceAtLeast(1), (it.height * f).toInt().coerceAtLeast(1)) else it
        }
        artCache = key to scaled
        return scaled
    }

    private fun controlsFor(c: MediaController) = object : MediaControls {
        override fun playPause() {
            if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
            else c.transportControls.play()
        }
        override fun next() = c.transportControls.skipToNext()
        override fun previous() = c.transportControls.skipToPrevious()
        override fun seekTo(positionMs: Long) = c.transportControls.seekTo(positionMs)
        override fun open() {
            c.sessionActivity?.sendFromOverlay(context)
                ?: context.packageManager.getLaunchIntentForPackage(c.packageName)?.let {
                    context.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }
        }
    }
}

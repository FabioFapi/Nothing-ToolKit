/**
 * Notification listener feeding the capsule. Classifies notifications as calls (CallStyle),
 * timers/stopwatches (system chronometer), Live Updates/downloads (progress, ProgressStyle, promoted
 * ongoing) or transient notifications, and starts the [MediaTracker].
 *
 * Player notifications are ignored (media comes from sessions); some players expose a chronometer and
 * would otherwise look like timers. Notifications posted while the device is locked or the screen is
 * off are kept only for the optional capsule mirror: the system already shows them, so a capsule pop-up would be
 * a duplicate.
 */
package com.rix.nothingtoolkit.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.rix.nothingtoolkit.capsule.CallInfo
import com.rix.nothingtoolkit.capsule.CapsuleStore
import com.rix.nothingtoolkit.capsule.NotificationInfo
import com.rix.nothingtoolkit.capsule.ProgressInfo
import com.rix.nothingtoolkit.capsule.ProgressSegment
import com.rix.nothingtoolkit.capsule.ReplyAction
import com.rix.nothingtoolkit.capsule.TimerInfo
import com.rix.nothingtoolkit.data.CapsuleSettings
import com.rix.nothingtoolkit.data.settingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class CapsuleNotificationListener : NotificationListenerService() {
    private var mediaTracker: MediaTracker? = null
    private val shownKeys = mutableSetOf<String>()
    private val scope = MainScope()
    private var settings = CapsuleSettings()
    private var settingsJob: Job? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onListenerConnected() {
        settingsJob?.cancel()
        settingsJob = scope.launch { settingsRepository.settings.collect { settings = it } }
        mediaTracker = MediaTracker(this, ComponentName(this, CapsuleNotificationListener::class.java))
            .also { it.start() }

        runCatching { activeNotifications }.getOrNull()?.forEach { sbn ->
            shownKeys += sbn.key
            if (sbn.packageName != packageName && !isMediaNotification(sbn.notification)) classifyOngoing(sbn)
        }
    }

    override fun onListenerDisconnected() {
        mediaTracker?.stop()
        mediaTracker = null
        shownKeys.clear()
        settingsJob?.cancel()
        CapsuleStore.clearNotifications()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification
        if (isMediaNotification(n)) return

        if (classifyOngoing(sbn)) return
        CapsuleStore.remove(sbn.key)

        val alreadyShown = !shownKeys.add(sbn.key)
        if (alreadyShown && n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (sbn.isOngoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return
        if (isSilent(sbn.key)) return

        val onLockscreen = !settings.notificationsOnLockscreen && isLockedOrOff()

        val title = n.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: n.extras.getCharSequence(Notification.EXTRA_TITLE)
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
        if (title.isNullOrBlank() && text.isNullOrBlank()) return

        CapsuleStore.showNotification(
            NotificationInfo(
                key = sbn.key,
                packageName = sbn.packageName,
                appLabel = appLabel(sbn.packageName),
                title = title?.toString().orEmpty(),
                text = text?.toString().orEmpty(),
                smallIcon = smallIcon(sbn),
                largeIcon = largeIcon(n),
                contentIntent = n.contentIntent,
                reply = n.actions?.firstNotNullOfOrNull { action ->
                    action.remoteInputs?.firstOrNull { it.allowFreeFormInput }?.let { input ->
                        ReplyAction(input, action.actionIntent, action.title?.toString().orEmpty())
                    }
                },
                postedAt = sbn.postTime,
                onLockscreen = onLockscreen,
            ),
        )
        if (onLockscreen) {
            val key = sbn.key
            handler.postDelayed({ CapsuleStore.dismissNotification(key) }, settings.notificationSeconds * 1000L + 500)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        shownKeys -= sbn.key
        CapsuleStore.remove(sbn.key)
    }

    private fun classifyOngoing(sbn: StatusBarNotification): Boolean {
        parseCall(sbn)?.let {
            CapsuleStore.removeExcept(sbn.key, keep = "call")
            CapsuleStore.upsertCall(it)
            return true
        }
        parseTimer(sbn)?.let {
            CapsuleStore.removeExcept(sbn.key, keep = "timer")
            CapsuleStore.upsertTimer(it)
            return true
        }
        parseProgress(sbn)?.let {
            CapsuleStore.removeExcept(sbn.key, keep = "progress")
            if (!it.isLive && it.progress != null && it.progress >= 1f) CapsuleStore.remove(sbn.key)
            else CapsuleStore.upsertProgress(it)
            return true
        }
        return false
    }

    private fun parseCall(sbn: StatusBarNotification): CallInfo? {
        val n = sbn.notification
        val e = n.extras
        val callType = e.getInt(Notification.EXTRA_CALL_TYPE, 0)
        val isCallStyle = callType != 0
        if (!isCallStyle && n.category != Notification.CATEGORY_CALL) return null
        if (!isCallStyle && !sbn.isOngoing) return null

        val incoming = when (callType) {
            CALL_TYPE_INCOMING, CALL_TYPE_SCREENING -> true
            CALL_TYPE_ONGOING -> false
            else -> n.fullScreenIntent != null && !e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
        }
        val person = e.parcelable<Person>(Notification.EXTRA_CALL_PERSON)
        val caller = person?.name?.toString()
            ?: e.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val avatar = runCatching { person?.icon?.loadDrawable(this)?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
            ?: largeIcon(n)
        return CallInfo(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = appLabel(sbn.packageName),
            caller = caller,
            incoming = incoming,
            startedAt = n.`when`.takeIf { !incoming && e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) && it > 0 },
            avatar = avatar,
            answer = e.parcelable<PendingIntent>(Notification.EXTRA_ANSWER_INTENT),
            decline = e.parcelable<PendingIntent>(Notification.EXTRA_DECLINE_INTENT),
            hangUp = e.parcelable<PendingIntent>(Notification.EXTRA_HANG_UP_INTENT),
            contentIntent = n.contentIntent,
        )
    }

    private fun parseTimer(sbn: StatusBarNotification): TimerInfo? {
        val n = sbn.notification
        val e = n.extras
        if (!sbn.isOngoing || !e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) || n.`when` <= 0) return null
        if (e.getInt(Notification.EXTRA_PROGRESS_MAX, 0) > 0) return null
        return TimerInfo(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = appLabel(sbn.packageName),
            title = (e.getCharSequence(Notification.EXTRA_TITLE) ?: e.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString().orEmpty(),
            base = n.`when`,
            countDown = e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
            smallIcon = smallIcon(sbn),
            contentIntent = n.contentIntent,
        )
    }

    private fun parseProgress(sbn: StatusBarNotification): ProgressInfo? {
        val n = sbn.notification
        val e = n.extras
        val max = e.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val indeterminate = e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val shortText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            n.shortCriticalText
        } else null
        val promoted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            n.flags and Notification.FLAG_PROMOTED_ONGOING != 0
        val progressStyle = e.getString(Notification.EXTRA_TEMPLATE) == PROGRESS_STYLE_TEMPLATE
        val isLive = progressStyle || promoted || shortText != null
        if (max <= 0 && !indeterminate && !isLive) return null

        var points = emptyList<Float>()
        var segments = emptyList<ProgressSegment>()
        if (progressStyle && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            runCatching {
                val style = Notification.Builder.recoverBuilder(createPackageContext(sbn.packageName, 0), n).style
                    as? Notification.ProgressStyle
                if (style != null) {
                    val total = style.progressSegments.sumOf { it.length }.coerceAtLeast(1).toFloat()
                    segments = style.progressSegments.map { ProgressSegment(it.length / total, it.color) }
                    points = style.progressPoints.map { (it.position / total).coerceIn(0f, 1f) }
                }
            }
        }
        val value = e.getInt(Notification.EXTRA_PROGRESS, 0)
        return ProgressInfo(
            key = sbn.key,
            packageName = sbn.packageName,
            appLabel = appLabel(sbn.packageName),
            title = (e.getCharSequence(Notification.EXTRA_TITLE) ?: e.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString().orEmpty(),
            progress = if (indeterminate || max <= 0) null else (value.toFloat() / max).coerceIn(0f, 1f),
            smallIcon = smallIcon(sbn),
            shortText = shortText,
            text = e.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
            isLive = isLive,
            points = points,
            segments = segments,
            contentIntent = n.contentIntent,
        )
    }

    private fun isMediaNotification(n: Notification): Boolean {
        val template = n.extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        return n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            n.category == Notification.CATEGORY_TRANSPORT ||
            template.endsWith("MediaStyle")
    }

    private fun isLockedOrOff(): Boolean {
        val keyguard = getSystemService(KeyguardManager::class.java)
        val power = getSystemService(PowerManager::class.java)
        return keyguard.isKeyguardLocked || !power.isInteractive
    }

    private fun isSilent(key: String): Boolean {
        val ranking = Ranking()
        if (!currentRanking.getRanking(key, ranking)) return false
        return ranking.importance < NotificationManager.IMPORTANCE_DEFAULT
    }

    private fun largeIcon(n: Notification): ImageBitmap? =
        runCatching { n.getLargeIcon()?.loadDrawable(this)?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()

    private fun smallIcon(sbn: StatusBarNotification): ImageBitmap? = runCatching {
        val ctx = createPackageContext(sbn.packageName, 0)
        sbn.notification.smallIcon?.loadDrawable(ctx)?.toBitmap(64, 64)?.asImageBitmap()
    }.getOrNull()

    private fun appLabel(pkg: String): String = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))).toString()
    }.getOrDefault(pkg)

    private inline fun <reified T> Bundle.parcelable(key: String): T? = runCatching {
        getParcelable(key, T::class.java)
    }.getOrNull()

    private companion object {
        const val CALL_TYPE_INCOMING = 1
        const val CALL_TYPE_ONGOING = 2
        const val CALL_TYPE_SCREENING = 3
        const val PROGRESS_STYLE_TEMPLATE = "android.app.Notification\$ProgressStyle"
    }
}

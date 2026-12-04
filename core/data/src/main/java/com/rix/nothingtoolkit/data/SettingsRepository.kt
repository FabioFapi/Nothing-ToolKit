/**
 * User settings ([CapsuleSettings]) persisted with Preferences DataStore: enabled modules, capsule
 * content and behaviour, geometry overrides, capsule mirror mode, appearance and onboarding state.
 * The Essential Key module defaults to off so the key keeps its stock behaviour until the user opts in.
 */
package com.rix.nothingtoolkit.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class CapsuleSettings(
    val capsuleEnabled: Boolean = true,
    val essentialEnabled: Boolean = false,
    val onboardingDone: Boolean = false,
    val showMedia: Boolean = true,
    val showNotifications: Boolean = true,
    val showProgress: Boolean = true,
    val showWhenIdle: Boolean = false,
    val dotAnimations: Boolean = true,
    val dynamicColor: Boolean = true,
    val showCalls: Boolean = true,
    val showTimers: Boolean = true,
    val showSystemEvents: Boolean = true,
    val showOnLockscreen: Boolean = false,
    val notificationsOnLockscreen: Boolean = false,
    val hideInFullscreen: Boolean = true,
    val splitCapsule: Boolean = true,
    val mirrorMode: Int = MIRROR_FACE_DOWN,
    val haptics: Boolean = true,
    val notificationSeconds: Int = 5,
    val widthDp: Int = 120,
    val heightAdjustDp: Int = 0,
    val offsetXDp: Int = 0,
    val offsetYDp: Int = 0,
) {
    companion object {
        val WidthRange = 96..260
        val HeightRange = -8..24
        val OffsetXRange = -80..80
        val OffsetYRange = -20..40
        val SecondsRange = 3..12
        const val MIRROR_OFF = 0
        const val MIRROR_FACE_DOWN = 1
        const val MIRROR_ALWAYS = 2
    }
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "capsule_settings")

class SettingsRepository private constructor(private val context: Context) {
    companion object {
        @Volatile private var instance: SettingsRepository? = null

        fun get(context: Context): SettingsRepository =
            instance ?: synchronized(this) { instance ?: SettingsRepository(context.applicationContext).also { instance = it } }
    }

    private object Keys {
        val showMedia = booleanPreferencesKey("show_media")
        val showNotifications = booleanPreferencesKey("show_notifications")
        val showProgress = booleanPreferencesKey("show_progress")
        val showWhenIdle = booleanPreferencesKey("show_when_idle")
        val dotAnimations = booleanPreferencesKey("dot_animations")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val capsuleEnabled = booleanPreferencesKey("capsule_enabled")
        val essentialEnabled = booleanPreferencesKey("essential_enabled")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val showCalls = booleanPreferencesKey("show_calls")
        val showTimers = booleanPreferencesKey("show_timers")
        val showSystemEvents = booleanPreferencesKey("show_system_events")
        val showOnLockscreen = booleanPreferencesKey("show_on_lockscreen")
        val notificationsOnLockscreen = booleanPreferencesKey("notifications_on_lockscreen")
        val hideInFullscreen = booleanPreferencesKey("hide_in_fullscreen")
        val splitCapsule = booleanPreferencesKey("split_capsule")
        val mirrorMode = intPreferencesKey("mirror_mode")
        val haptics = booleanPreferencesKey("haptics")
        val notificationSeconds = intPreferencesKey("notification_seconds")

        val widthDp = intPreferencesKey("width_dp_v2")
        val heightAdjustDp = intPreferencesKey("height_adjust_dp")
        val offsetXDp = intPreferencesKey("offset_x_dp")
        val offsetYDp = intPreferencesKey("offset_y_dp")
    }

    val settings: Flow<CapsuleSettings> = context.dataStore.data
        .map { it.toSettings() }
        .distinctUntilChanged()

    suspend fun update(transform: (CapsuleSettings) -> CapsuleSettings) {
        context.dataStore.edit { p ->
            val n = transform(p.toSettings())
            p[Keys.showMedia] = n.showMedia
            p[Keys.showNotifications] = n.showNotifications
            p[Keys.showProgress] = n.showProgress
            p[Keys.showWhenIdle] = n.showWhenIdle
            p[Keys.dotAnimations] = n.dotAnimations
            p[Keys.dynamicColor] = n.dynamicColor
            p[Keys.capsuleEnabled] = n.capsuleEnabled
            p[Keys.essentialEnabled] = n.essentialEnabled
            p[Keys.onboardingDone] = n.onboardingDone
            p[Keys.showCalls] = n.showCalls
            p[Keys.showTimers] = n.showTimers
            p[Keys.showSystemEvents] = n.showSystemEvents
            p[Keys.showOnLockscreen] = n.showOnLockscreen
            p[Keys.notificationsOnLockscreen] = n.notificationsOnLockscreen
            p[Keys.hideInFullscreen] = n.hideInFullscreen
            p[Keys.splitCapsule] = n.splitCapsule
            p[Keys.mirrorMode] = n.mirrorMode
            p[Keys.haptics] = n.haptics
            p[Keys.notificationSeconds] = n.notificationSeconds
            p[Keys.widthDp] = n.widthDp
            p[Keys.heightAdjustDp] = n.heightAdjustDp
            p[Keys.offsetXDp] = n.offsetXDp
            p[Keys.offsetYDp] = n.offsetYDp
        }
    }

    private fun Preferences.toSettings(): CapsuleSettings {
        val d = CapsuleSettings()
        return CapsuleSettings(
            showMedia = this[Keys.showMedia] ?: d.showMedia,
            showNotifications = this[Keys.showNotifications] ?: d.showNotifications,
            showProgress = this[Keys.showProgress] ?: d.showProgress,
            showWhenIdle = this[Keys.showWhenIdle] ?: d.showWhenIdle,
            dotAnimations = this[Keys.dotAnimations] ?: d.dotAnimations,
            dynamicColor = this[Keys.dynamicColor] ?: d.dynamicColor,
            capsuleEnabled = this[Keys.capsuleEnabled] ?: d.capsuleEnabled,
            essentialEnabled = this[Keys.essentialEnabled] ?: d.essentialEnabled,
            onboardingDone = this[Keys.onboardingDone] ?: d.onboardingDone,
            showCalls = this[Keys.showCalls] ?: d.showCalls,
            showTimers = this[Keys.showTimers] ?: d.showTimers,
            showSystemEvents = this[Keys.showSystemEvents] ?: d.showSystemEvents,
            showOnLockscreen = this[Keys.showOnLockscreen] ?: d.showOnLockscreen,
            notificationsOnLockscreen = this[Keys.notificationsOnLockscreen] ?: d.notificationsOnLockscreen,
            hideInFullscreen = this[Keys.hideInFullscreen] ?: d.hideInFullscreen,
            splitCapsule = this[Keys.splitCapsule] ?: d.splitCapsule,
            mirrorMode = this[Keys.mirrorMode] ?: d.mirrorMode,
            haptics = this[Keys.haptics] ?: d.haptics,
            notificationSeconds = this[Keys.notificationSeconds] ?: d.notificationSeconds,
            widthDp = this[Keys.widthDp] ?: d.widthDp,
            heightAdjustDp = this[Keys.heightAdjustDp] ?: d.heightAdjustDp,
            offsetXDp = this[Keys.offsetXDp] ?: d.offsetXDp,
            offsetYDp = this[Keys.offsetYDp] ?: d.offsetYDp,
        )
    }

    suspend fun resetGeometry() = update {
        val d = CapsuleSettings()
        it.copy(widthDp = d.widthDp, heightAdjustDp = d.heightAdjustDp, offsetXDp = d.offsetXDp, offsetYDp = d.offsetYDp)
    }
}

/** Process-wide settings, shared by the activity, the accessibility service and the notification listener. */
val Context.settingsRepository: SettingsRepository
    get() = SettingsRepository.get(this)

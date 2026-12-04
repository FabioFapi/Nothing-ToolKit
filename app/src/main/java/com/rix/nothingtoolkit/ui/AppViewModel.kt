/**
 * View model of the app shell (Home and onboarding): settings, module status for the Home cards and
 * permission state (accessibility service, notification access, Nothing's Essential apps disabled).
 */
package com.rix.nothingtoolkit.ui

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rix.nothingtoolkit.data.CapsuleSettings
import com.rix.nothingtoolkit.data.SettingsRepository
import com.rix.nothingtoolkit.data.ToolkitService
import com.rix.nothingtoolkit.essential.EssentialApps
import com.rix.nothingtoolkit.essential.GestureType
import com.rix.nothingtoolkit.essential.KeyAction
import com.rix.nothingtoolkit.essential.KeyMappingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionState(
    val accessibility: Boolean = false,
    val notifications: Boolean = false,
    val essentialAppsOff: Boolean = false,
) {
    val core get() = accessibility && notifications
}

class AppViewModel(
    private val settingsRepository: SettingsRepository,
    keyMappings: KeyMappingRepository,
) : ViewModel() {
    /** null until DataStore answers (avoids flashing the onboarding). */
    val settings: StateFlow<CapsuleSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val scanCode: StateFlow<Int?> = keyMappings.scanCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val mappings: StateFlow<Map<GestureType, KeyAction>> = keyMappings.mappings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    private val _permissions = MutableStateFlow(PermissionState())
    val permissions: StateFlow<PermissionState> = _permissions.asStateFlow()

    fun update(transform: (CapsuleSettings) -> CapsuleSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }

    fun refreshPermissions(context: Context) {
        _permissions.value = PermissionState(
            accessibility = ToolkitService.isEnabled(context),
            notifications = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context),
            essentialAppsOff = EssentialApps.areDisabled(context),
        )
    }
}

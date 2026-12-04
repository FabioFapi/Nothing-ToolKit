/**
 * State of the Essential Key module screen: module switch, live setup status (accessibility service,
 * Nothing's apps disabled), scan code and gesture mappings.
 */
package com.rix.nothingtoolkit.ui.essential

import android.content.Context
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EssentialSetup(val accessibility: Boolean = false, val appsFreed: Boolean = false)

class EssentialViewModel(
    private val settingsRepository: SettingsRepository,
    private val keyMappings: KeyMappingRepository,
) : ViewModel() {
    val settings: StateFlow<CapsuleSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val scanCode: StateFlow<Int?> = keyMappings.scanCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val mappings: StateFlow<Map<GestureType, KeyAction>> = keyMappings.mappings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The scan code is the one known for this model, not learned by hand. */
    val scanCodeIsKnownDefault: StateFlow<Boolean> = keyMappings.scanCode
        .map { it != null && it == KeyMappingRepository.knownScanCode() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _setup = MutableStateFlow(EssentialSetup())
    val setup: StateFlow<EssentialSetup> = _setup.asStateFlow()

    fun refresh(context: Context) {
        _setup.value = EssentialSetup(
            accessibility = ToolkitService.isEnabled(context),
            appsFreed = EssentialApps.areDisabled(context),
        )
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.update { it.copy(essentialEnabled = enabled) } }
    }

    fun setMapping(gesture: GestureType, action: KeyAction) {
        viewModelScope.launch { keyMappings.setMapping(gesture, action) }
    }

    fun saveScanCode(code: Int) {
        viewModelScope.launch { keyMappings.setScanCode(code) }
    }
}

/**
 * Single activity of Nothing Toolkit. Creates the shared [com.rix.nothingtoolkit.ui.AppViewModel],
 * applies [com.rix.nothingtoolkit.ui.theme.NothingTheme] (dynamic colour follows the user setting)
 * and hands the whole UI to [com.rix.nothingtoolkit.ui.AppRoot].
 */
package com.rix.nothingtoolkit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rix.nothingtoolkit.data.SettingsRepository
import com.rix.nothingtoolkit.essential.KeyMappingRepository
import com.rix.nothingtoolkit.ui.AppRoot
import com.rix.nothingtoolkit.ui.AppViewModel
import com.rix.nothingtoolkit.ui.theme.NothingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm = viewModel {
                AppViewModel(SettingsRepository.get(applicationContext), KeyMappingRepository(applicationContext))
            }
            val settings by vm.settings.collectAsStateWithLifecycle()
            NothingTheme(dynamicColor = settings?.dynamicColor ?: true) {
                AppRoot(vm)
            }
        }
    }
}

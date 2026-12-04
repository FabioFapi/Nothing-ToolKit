/**
 * Navigation of the app: onboarding on first launch, then a simple back stack
 * (Home → Capsule / Essential Key → app picker). Routes are strings so the stack survives
 * configuration changes; transitions slide forward and back.
 */
package com.rix.nothingtoolkit.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rix.nothingtoolkit.essential.GestureType
import com.rix.nothingtoolkit.essential.KeyAction
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rix.nothingtoolkit.data.SettingsRepository
import com.rix.nothingtoolkit.essential.KeyMappingRepository
import com.rix.nothingtoolkit.ui.capsule.CapsuleScreen
import com.rix.nothingtoolkit.ui.capsule.CapsuleViewModel
import com.rix.nothingtoolkit.ui.essential.EssentialViewModel
import com.rix.nothingtoolkit.ui.essential.AppPickerScreen
import com.rix.nothingtoolkit.ui.essential.EssentialScreen
import com.rix.nothingtoolkit.ui.home.HomeScreen
import com.rix.nothingtoolkit.ui.onboarding.OnboardingScreen

@Composable
fun AppRoot(viewModel: AppViewModel) {
    val settings = viewModel.settings.collectAsStateWithLifecycle().value
    if (settings == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    if (!settings.onboardingDone) {
        OnboardingScreen(viewModel) { viewModel.update { it.copy(onboardingDone = true) } }
        return
    }

    val context = LocalContext.current.applicationContext
    val capsuleViewModel = viewModel { CapsuleViewModel(SettingsRepository.get(context)) }
    val essentialViewModel = viewModel { EssentialViewModel(SettingsRepository.get(context), KeyMappingRepository(context)) }

    var stack by rememberSaveable { mutableStateOf(listOf(HOME)) }
    fun push(route: String) { stack = stack + route }
    fun pop() { if (stack.size > 1) stack = stack.dropLast(1) }
    BackHandler(enabled = stack.size > 1) { pop() }

    AnimatedContent(
        targetState = stack.size to stack.last(),
        transitionSpec = {
            val forward = targetState.first > initialState.first
            if (forward) {
                (slideInHorizontally { it / 4 } + fadeIn()).togetherWith(slideOutHorizontally { -it / 10 } + fadeOut())
            } else {
                (slideInHorizontally { -it / 10 } + fadeIn()).togetherWith(slideOutHorizontally { it / 4 } + fadeOut())
            }
        },
        label = "nav",
    ) { (_, route) ->
        when {
            route == CAPSULE -> CapsuleScreen(capsuleViewModel, onBack = ::pop)
            route == ESSENTIAL -> EssentialScreen(essentialViewModel, onBack = ::pop, onPickApp = { push(PICKER + it.name) })
            route.startsWith(PICKER) -> {
                val gesture = GestureType.valueOf(route.removePrefix(PICKER))
                AppPickerScreen(gesture, onBack = ::pop) { pkg, label ->
                    essentialViewModel.setMapping(gesture, KeyAction.OpenApp(pkg, label))
                    pop()
                }
            }
            else -> HomeScreen(viewModel, onOpenCapsule = { push(CAPSULE) }, onOpenEssential = { push(ESSENTIAL) })
        }
    }
}

private const val HOME = "home"
private const val CAPSULE = "capsule"
private const val ESSENTIAL = "essential"
private const val PICKER = "picker:"

/**
 * Essential Key module screen: module switch, guided setup with live status (Nothing apps disabled,
 * accessibility service, key scan code), a live "try the key" strip and the gesture list with the
 * action picker bottom sheet.
 */
package com.rix.nothingtoolkit.ui.essential

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rix.nothingtoolkit.R
import com.rix.nothingtoolkit.essential.EssentialKeyBus
import com.rix.nothingtoolkit.essential.GestureType
import com.rix.nothingtoolkit.essential.KeyAction
import com.rix.nothingtoolkit.ui.AppViewModel
import com.rix.nothingtoolkit.ui.components.IconBadge
import com.rix.nothingtoolkit.ui.components.LiveDot
import com.rix.nothingtoolkit.ui.components.NIcons
import com.rix.nothingtoolkit.ui.components.SectionLabel
import com.rix.nothingtoolkit.ui.components.SettingsGroup
import com.rix.nothingtoolkit.ui.components.StatusCard
import com.rix.nothingtoolkit.ui.components.SwitchRow
import com.rix.nothingtoolkit.ui.components.ToolkitScreen
import com.rix.nothingtoolkit.ui.theme.MonoFamily
import kotlinx.coroutines.delay

@Composable
fun EssentialScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onPickApp: (GestureType) -> Unit,
) {
    val context = LocalContext.current
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val scanCode by viewModel.scanCode.collectAsStateWithLifecycle()
    val knownDefault by viewModel.scanCodeIsKnownDefault.collectAsStateWithLifecycle()
    val mappings by viewModel.mappings.collectAsStateWithLifecycle()
    val learning by EssentialKeyBus.isLearning.collectAsStateWithLifecycle()
    val detected by EssentialKeyBus.detectedScanCode.collectAsStateWithLifecycle()
    var sheetFor by remember { mutableStateOf<GestureType?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions(context) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { EssentialKeyBus.cancelLearning() }

    val settings = viewModel.settings.collectAsStateWithLifecycle().value

    ToolkitScreen(title = stringResource(R.string.module_essential_title), onBack = onBack) {
        item {
            SettingsGroup {
                SwitchRow(
                    stringResource(R.string.es_enable_title),
                    stringResource(R.string.es_enable_desc),
                    settings?.essentialEnabled == true,
                ) { v -> viewModel.update { it.copy(essentialEnabled = v) } }
            }
        }

        item { SectionLabel(stringResource(R.string.es_section_setup)) }

        item {
            Column {
                StatusCard(
                    icon = NIcons.Terminal,
                    title = stringResource(R.string.es_step_apps_title),
                    description = stringResource(R.string.es_step_apps_desc),
                    ok = permissions.essentialAppsOff,
                    okLabel = stringResource(R.string.es_done),
                    todoLabel = stringResource(R.string.es_todo),
                )
                if (!permissions.essentialAppsOff) {
                    Spacer(Modifier.height(8.dp))
                    AppViewModel.ADB_COMMANDS.forEach { CommandRow(it) }
                }
            }
        }

        item {
            StatusCard(
                icon = NIcons.Layers,
                title = stringResource(R.string.perm_overlay_title),
                description = stringResource(R.string.es_step_service_desc),
                ok = permissions.accessibility,
                onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            )
        }

        item {
            KeyCard(
                scanCode = scanCode,
                knownDefault = knownDefault,
                learning = learning,
                detected = detected,
                serviceOn = permissions.accessibility,
                onIdentify = EssentialKeyBus::startLearning,
                onCancel = EssentialKeyBus::cancelLearning,
                onSave = viewModel::saveScanCode,
            )
        }

        item { SectionLabel(stringResource(R.string.es_section_gestures)) }
        item { TryKeyCard() }
        item {
            SettingsGroup {
                GestureType.entries.forEach { gesture ->
                    val action = mappings[gesture] ?: KeyAction.Disabled
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { sheetFor = gesture }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(action.icon(), 40.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(gesture.label()), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                action.label(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (action == KeyAction.Disabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(NIcons.Chevron, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }

    sheetFor?.let { gesture ->
        ActionSheet(
            gesture = gesture,
            current = mappings[gesture] ?: KeyAction.Disabled,
            onDismiss = { sheetFor = null },
            onPick = { action ->
                viewModel.setMapping(gesture, action)
                sheetFor = null
            },
            onPickApp = {
                sheetFor = null
                onPickApp(gesture)
            },
        )
    }
}

@Composable
private fun CommandRow(command: String) {
    val context = LocalContext.current
    var copied by remember(command) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("adb", command))
                copied = true
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            command,
            fontFamily = MonoFamily,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(if (copied) R.string.es_copied else R.string.es_copy).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun KeyCard(
    scanCode: Int?,
    knownDefault: Boolean,
    learning: Boolean,
    detected: Int?,
    serviceOn: Boolean,
    onIdentify: () -> Unit,
    onCancel: () -> Unit,
    onSave: (Int) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(NIcons.EssentialKey)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.es_step_key_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    when {
                        learning -> stringResource(R.string.es_listening)
                        scanCode != null && knownDefault -> stringResource(R.string.es_key_known, scanCode)
                        scanCode != null -> stringResource(R.string.es_key_learned, scanCode)
                        else -> stringResource(R.string.es_key_missing)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            LiveDot(
                size = 8.dp,
                pulsing = scanCode == null || learning,
                color = if (scanCode != null && !learning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (learning) {
                OutlinedButton(onClick = onCancel, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.es_cancel), style = MaterialTheme.typography.labelLarge)
                }
            } else if (detected != null && detected != scanCode) {
                Button(onClick = { onSave(detected) }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.es_save_code, detected), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(onClick = onIdentify, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.es_retry), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                OutlinedButton(onClick = onIdentify, enabled = serviceOn, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(R.string.es_identify), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TryKeyCard() {
    val last by EssentialKeyBus.lastGesture.collectAsStateWithLifecycle()
    var lit by remember { mutableStateOf<GestureType?>(null) }
    LaunchedEffect(last) {
        lit = last?.first
        if (lit != null) {
            delay(1400)
            lit = null
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
    ) {
        Text(stringResource(R.string.es_try_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GestureType.entries.forEach { g ->
                val on = g == lit
                val bg by animateColorAsState(
                    if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                    MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "gesture",
                )
                val fg by animateColorAsState(
                    if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "gestureText",
                )
                Text(
                    stringResource(g.shortLabel()),
                    style = MaterialTheme.typography.labelSmall,
                    color = fg,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .padding(vertical = 10.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ActionSheet(
    gesture: GestureType,
    current: KeyAction,
    onDismiss: () -> Unit,
    onPick: (KeyAction) -> Unit,
    onPickApp: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
        ) {
            Text(
                stringResource(gesture.label()).uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.mapping_dialog_title), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            SheetSection(stringResource(R.string.mapping_section_system))
            listOf(
                KeyAction.Disabled, KeyAction.ToggleFlashlight, KeyAction.LockScreen, KeyAction.TakeScreenshot,
                KeyAction.GoHome, KeyAction.GoBack, KeyAction.OpenRecents, KeyAction.OpenNotifications, KeyAction.OpenQuickSettings,
            ).forEach { ActionRow(it, it == current) { onPick(it) } }

            SheetSection(stringResource(R.string.mapping_section_media))
            listOf(
                KeyAction.MediaPlayPause, KeyAction.MediaNext, KeyAction.MediaPrevious, KeyAction.VolumeUp, KeyAction.VolumeDown,
            ).forEach { ActionRow(it, it == current) { onPick(it) } }

            SheetSection(stringResource(R.string.mapping_section_apps))
            if (current is KeyAction.OpenApp) ActionRow(current, true) { onPick(current) }
            ActionRow(null, false, onPickApp)
        }
    }
}

@Composable
private fun SheetSection(text: String) {
    Spacer(Modifier.height(16.dp))
    SectionLabel(text)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun ActionRow(action: KeyAction?, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(action?.icon() ?: NIcons.Apps, null, Modifier.size(20.dp), tint = fg)
        Spacer(Modifier.width(14.dp))
        Text(
            action?.label() ?: stringResource(R.string.action_open_app_picker),
            style = MaterialTheme.typography.bodyLarge,
            color = fg,
            modifier = Modifier.weight(1f),
        )
        if (action == null) Icon(NIcons.Chevron, null, Modifier.size(16.dp), tint = fg)
    }
}

fun GestureType.label(): Int = when (this) {
    GestureType.SINGLE_PRESS -> R.string.gesture_single_press
    GestureType.DOUBLE_PRESS -> R.string.gesture_double_press
    GestureType.TRIPLE_PRESS -> R.string.gesture_triple_press
    GestureType.LONG_PRESS -> R.string.gesture_long_press
}

private fun GestureType.shortLabel(): Int = when (this) {
    GestureType.SINGLE_PRESS -> R.string.gesture_short_single
    GestureType.DOUBLE_PRESS -> R.string.gesture_short_double
    GestureType.TRIPLE_PRESS -> R.string.gesture_short_triple
    GestureType.LONG_PRESS -> R.string.gesture_short_long
}

@Composable
fun KeyAction.label(): String = when (this) {
    KeyAction.Disabled -> stringResource(R.string.action_none)
    KeyAction.ToggleFlashlight -> stringResource(R.string.action_flashlight)
    KeyAction.LockScreen -> stringResource(R.string.action_lock_screen)
    KeyAction.TakeScreenshot -> stringResource(R.string.action_screenshot)
    KeyAction.GoHome -> stringResource(R.string.action_go_home)
    KeyAction.GoBack -> stringResource(R.string.action_key_back)
    KeyAction.OpenRecents -> stringResource(R.string.action_open_recents)
    KeyAction.OpenNotifications -> stringResource(R.string.action_open_notifications)
    KeyAction.OpenQuickSettings -> stringResource(R.string.action_open_quick_settings)
    KeyAction.MediaPlayPause -> stringResource(R.string.action_media_play_pause)
    KeyAction.MediaNext -> stringResource(R.string.action_media_next)
    KeyAction.MediaPrevious -> stringResource(R.string.action_media_previous)
    KeyAction.VolumeUp -> stringResource(R.string.action_volume_up)
    KeyAction.VolumeDown -> stringResource(R.string.action_volume_down)
    is KeyAction.OpenApp -> stringResource(R.string.action_open_app, label)
}

fun KeyAction.icon(): ImageVector = when (this) {
    KeyAction.Disabled -> NIcons.Block
    KeyAction.ToggleFlashlight -> NIcons.Flashlight
    KeyAction.LockScreen -> NIcons.Lock
    KeyAction.TakeScreenshot -> NIcons.Screenshot
    KeyAction.GoHome -> NIcons.Home
    KeyAction.GoBack -> NIcons.Back
    KeyAction.OpenRecents -> NIcons.Recents
    KeyAction.OpenNotifications -> NIcons.Bell
    KeyAction.OpenQuickSettings -> NIcons.Grid
    KeyAction.MediaPlayPause -> NIcons.Play
    KeyAction.MediaNext -> NIcons.Next
    KeyAction.MediaPrevious -> NIcons.Previous
    KeyAction.VolumeUp -> NIcons.VolumeUp
    KeyAction.VolumeDown -> NIcons.VolumeDown
    is KeyAction.OpenApp -> NIcons.Apps
}

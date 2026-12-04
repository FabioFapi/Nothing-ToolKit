/**
 * Capsule module screen: interactive preview with demo content and every capsule setting
 * (content, behaviour, position and size).
 */
package com.rix.nothingtoolkit.ui.capsule

import android.app.PendingIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rix.nothingtoolkit.R
import com.rix.nothingtoolkit.capsule.CallInfo
import com.rix.nothingtoolkit.capsule.CapsuleActions
import com.rix.nothingtoolkit.capsule.CapsuleHost
import com.rix.nothingtoolkit.capsule.CapsuleUiState
import com.rix.nothingtoolkit.capsule.CutoutSpec
import com.rix.nothingtoolkit.capsule.NotificationInfo
import com.rix.nothingtoolkit.data.CapsuleSettings
import com.rix.nothingtoolkit.ui.AppViewModel
import com.rix.nothingtoolkit.ui.DemoMode
import com.rix.nothingtoolkit.ui.components.ConnectedChoice
import com.rix.nothingtoolkit.ui.components.DotGridBackground
import com.rix.nothingtoolkit.ui.components.NIcons
import com.rix.nothingtoolkit.ui.components.SectionLabel
import com.rix.nothingtoolkit.ui.components.SettingsGroup
import com.rix.nothingtoolkit.ui.components.SliderRow
import com.rix.nothingtoolkit.ui.components.SwitchRow
import com.rix.nothingtoolkit.ui.components.ToolkitScreen
import com.rix.nothingtoolkit.ui.components.signedDp
import com.rix.nothingtoolkit.ui.theme.NColors

@Composable
fun CapsuleScreen(viewModel: AppViewModel, onBack: () -> Unit) {
    val settings = viewModel.settings.collectAsStateWithLifecycle().value ?: return
    val demo by viewModel.demo.collectAsStateWithLifecycle()
    val demoPlaying by viewModel.demoPlaying.collectAsStateWithLifecycle()
    val update = viewModel::update

    ToolkitScreen(title = stringResource(R.string.module_capsule_title), onBack = onBack) {
        item {
            PreviewCard(settings, demo, demoPlaying, viewModel::toggleDemoPlaying, viewModel::selectDemo)
        }

        item { SectionLabel(stringResource(R.string.section_content)) }
        item {
            SettingsGroup {
                SwitchRow(stringResource(R.string.media_title), stringResource(R.string.media_desc), settings.showMedia) { v -> update { it.copy(showMedia = v) } }
                SwitchRow(stringResource(R.string.notif_title), stringResource(R.string.notif_desc), settings.showNotifications) { v -> update { it.copy(showNotifications = v) } }
                SwitchRow(stringResource(R.string.calls_title), stringResource(R.string.calls_desc), settings.showCalls) { v -> update { it.copy(showCalls = v) } }
                SwitchRow(stringResource(R.string.timers_title), stringResource(R.string.timers_desc), settings.showTimers) { v -> update { it.copy(showTimers = v) } }
                SwitchRow(stringResource(R.string.download_title), stringResource(R.string.download_desc), settings.showProgress) { v -> update { it.copy(showProgress = v) } }
                SwitchRow(stringResource(R.string.events_title), stringResource(R.string.events_desc), settings.showSystemEvents) { v -> update { it.copy(showSystemEvents = v) } }
            }
        }

        item { SectionLabel(stringResource(R.string.section_behavior)) }
        item {
            SettingsGroup {
                SwitchRow(stringResource(R.string.split_title), stringResource(R.string.split_desc), settings.splitCapsule) { v -> update { it.copy(splitCapsule = v) } }
                SwitchRow(stringResource(R.string.fullscreen_title), stringResource(R.string.fullscreen_desc), settings.hideInFullscreen) { v -> update { it.copy(hideInFullscreen = v) } }
                SwitchRow(stringResource(R.string.lockscreen_capsule_title), stringResource(R.string.lockscreen_capsule_desc), settings.showOnLockscreen) { v -> update { it.copy(showOnLockscreen = v) } }
                if (settings.showOnLockscreen) {
                    SwitchRow(stringResource(R.string.lockscreen_title), stringResource(R.string.lockscreen_desc), settings.notificationsOnLockscreen) { v -> update { it.copy(notificationsOnLockscreen = v) } }
                }
                SwitchRow(stringResource(R.string.idle_title), stringResource(R.string.idle_desc), settings.showWhenIdle) { v -> update { it.copy(showWhenIdle = v) } }
                SwitchRow(stringResource(R.string.dots_title), stringResource(R.string.dots_desc), settings.dotAnimations) { v -> update { it.copy(dotAnimations = v) } }
                SwitchRow(stringResource(R.string.haptics_title), stringResource(R.string.haptics_desc), settings.haptics) { v -> update { it.copy(haptics = v) } }
                SliderRow(stringResource(R.string.notif_duration), "${settings.notificationSeconds} s", settings.notificationSeconds, CapsuleSettings.SecondsRange) { v ->
                    update { it.copy(notificationSeconds = v) }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.section_geometry), Modifier.weight(1f))
                OutlinedButton(
                    onClick = viewModel::resetGeometry,
                    shapes = ButtonDefaults.shapes(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Icon(NIcons.Reset, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.reset), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item {
            SettingsGroup {
                SliderRow(stringResource(R.string.width), "${settings.widthDp} dp", settings.widthDp, CapsuleSettings.WidthRange) { v -> update { it.copy(widthDp = v) } }
                SliderRow(stringResource(R.string.height), signedDp(settings.heightAdjustDp), settings.heightAdjustDp, CapsuleSettings.HeightRange) { v -> update { it.copy(heightAdjustDp = v) } }
                SliderRow(stringResource(R.string.offset_x), signedDp(settings.offsetXDp), settings.offsetXDp, CapsuleSettings.OffsetXRange) { v -> update { it.copy(offsetXDp = v) } }
                SliderRow(stringResource(R.string.offset_y), signedDp(settings.offsetYDp), settings.offsetYDp, CapsuleSettings.OffsetYRange) { v -> update { it.copy(offsetYDp = v) } }
            }
        }
    }
}

@Composable
private fun PreviewCard(
    settings: CapsuleSettings,
    demo: DemoMode,
    demoPlaying: Boolean,
    onTogglePlaying: () -> Unit,
    onSelect: (DemoMode) -> Unit,
) {
    val media = remember(demoPlaying) { AppViewModel.demoMedia(demoPlaying) }
    val state = when (demo) {
        DemoMode.Media -> CapsuleUiState(media = media)
        DemoMode.Notification -> CapsuleUiState(
            notification = AppViewModel.demoNotification.copy(
                appLabel = stringResource(R.string.demo_messages_app),
                text = stringResource(R.string.demo_message),
            ),
        )
        DemoMode.Progress -> CapsuleUiState(
            progress = listOf(AppViewModel.demoProgress.copy(title = stringResource(R.string.demo_update))),
        )
        DemoMode.Call -> CapsuleUiState(calls = listOf(AppViewModel.demoCall), media = media)
        DemoMode.Timer -> CapsuleUiState(timers = listOf(AppViewModel.demoTimer), media = media)
        DemoMode.Idle -> CapsuleUiState()
    }
    val actions = remember(onTogglePlaying) { PreviewActions(onTogglePlaying) }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 280.dp)) {
            DotGridBackground(Modifier.matchParentSize(), color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = 16.dp).size(PreviewCutout.cameraWidth.dp).clip(CircleShape).background(NColors.Black),
            )
            CapsuleHost(
                state = state,
                settings = settings.copy(showWhenIdle = true, offsetXDp = 0, offsetYDp = 0),
                cutout = PreviewCutout,
                actions = actions,
                preview = true,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp - (CutoutSpec.RING_DP + settings.heightAdjustDp / 2f).dp),
            )
        }
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DemoMode.entries.chunked(3).forEach { row ->
                ConnectedChoice(
                    options = row.map { stringResource(it.label) },
                    selected = row.indexOf(demo),
                    onSelect = { onSelect(row[it]) },
                )
            }
        }
        Text(
            stringResource(R.string.preview_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        )
    }
}

private val PreviewCutout = CutoutSpec(
    cameraWidth = 26f,
    cameraHeight = 26f,
    cameraTopPx = 0,
    cameraCenterOffsetPx = 0,
    screenWidth = 400f,
    detected = true,
)

private class PreviewActions(private val togglePlaying: () -> Unit) : CapsuleActions {
    override fun playPause() = togglePlaying()
    override fun next() = Unit
    override fun previous() = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun openMedia() = Unit
    override fun openNotification(info: NotificationInfo) = Unit
    override fun reply(info: NotificationInfo, text: String) = Unit
    override fun dismissNotification(key: String) = Unit
    override fun openPackage(packageName: String) = Unit
    override fun dismissEvent(id: Long) = Unit
    override fun open(intent: PendingIntent?, packageName: String) = Unit
    override fun answer(call: CallInfo) = Unit
    override fun decline(call: CallInfo) = Unit
    override fun hangUp(call: CallInfo) = Unit
}

/**
 * Home screen: hero, missing permissions, one card per module (status, switch, link to details),
 * appearance settings and the permission summary.
 */
package com.rix.nothingtoolkit.ui.home

import androidx.compose.foundation.layout.heightIn
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rix.nothingtoolkit.core.ui.R
import com.rix.nothingtoolkit.essential.KeyAction
import com.rix.nothingtoolkit.mirror.Mirrors
import com.rix.nothingtoolkit.ui.AppViewModel
import com.rix.nothingtoolkit.ui.PermissionState
import com.rix.nothingtoolkit.ui.components.ModuleCard
import com.rix.nothingtoolkit.ui.components.DotGridBackground
import com.rix.nothingtoolkit.ui.components.IconBadge
import com.rix.nothingtoolkit.ui.components.LiveDot
import com.rix.nothingtoolkit.ui.components.NIcons
import com.rix.nothingtoolkit.ui.components.SectionLabel
import com.rix.nothingtoolkit.ui.components.SettingsGroup
import com.rix.nothingtoolkit.ui.components.StatusCard
import com.rix.nothingtoolkit.ui.components.SwitchRow
import com.rix.nothingtoolkit.ui.components.ToolkitScreen
import com.rix.nothingtoolkit.ui.components.ToolkitSwitch
import com.rix.nothingtoolkit.ui.theme.LocalAccent

@Composable
fun HomeScreen(viewModel: AppViewModel, onOpenCapsule: () -> Unit, onOpenEssential: () -> Unit) {
    val context = LocalContext.current
    val settings = viewModel.settings.collectAsStateWithLifecycle().value ?: return
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val scanCode by viewModel.scanCode.collectAsStateWithLifecycle()
    val mappings by viewModel.mappings.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions(context) }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    ToolkitScreen(title = null, onBack = null) {
        item { Hero(active = permissions.core) }

        if (!permissions.core) {
            item { SectionLabel(stringResource(R.string.section_permissions)) }
            item { PermissionCards(permissions) }
        }

        item { SectionLabel(stringResource(R.string.section_modules)) }
        item {
            ModuleCard(
                icon = NIcons.Capsule,
                title = stringResource(R.string.module_capsule_title),
                description = stringResource(R.string.module_capsule_desc),
                status = stringResource(if (settings.capsuleEnabled) R.string.status_on else R.string.status_off),
                ok = settings.capsuleEnabled && permissions.core,
                checked = settings.capsuleEnabled,
                onCheckedChange = { v -> viewModel.update { it.copy(capsuleEnabled = v) } },
                onClick = onOpenCapsule,
            )
        }
        item {
            val assigned = mappings.values.count { it != KeyAction.Disabled }
            val (status, ok) = when {
                !settings.essentialEnabled -> stringResource(R.string.essential_status_off) to false
                assigned == 0 -> stringResource(R.string.essential_status_unassigned) to false
                !permissions.essentialAppsOff -> stringResource(R.string.essential_status_system_apps) to false
                scanCode == null -> stringResource(R.string.essential_status_no_key) to false
                else -> stringResource(R.string.essential_status_ready, assigned) to permissions.accessibility
            }
            ModuleCard(
                icon = NIcons.EssentialKey,
                title = stringResource(R.string.module_essential_title),
                description = stringResource(R.string.module_essential_desc),
                status = status,
                ok = ok,
                checked = settings.essentialEnabled,
                onCheckedChange = { v -> viewModel.update { it.copy(essentialEnabled = v) } },
                onClick = onOpenEssential,
            )
        }
        Mirrors.current?.let { mirror -> item { mirror.HomeCard() } }

        item { SectionLabel(stringResource(R.string.section_appearance)) }
        item {
            SettingsGroup {
                SwitchRow(stringResource(R.string.dynamic_title), stringResource(R.string.dynamic_desc), settings.dynamicColor) { v ->
                    viewModel.update { it.copy(dynamicColor = v) }
                }
            }
        }

        if (permissions.core) {
            item { SectionLabel(stringResource(R.string.section_permissions)) }
            item { PermissionCards(permissions) }
        }

        item {
            Text(
                "NOTHING TOOLKIT $version · FONT DOTO (SIL OFL 1.1)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            )
        }
    }
}

@Composable
fun PermissionCards(permissions: PermissionState) {
    val context = LocalContext.current
    Column {
        StatusCard(
            icon = NIcons.Layers,
            title = stringResource(R.string.perm_overlay_title),
            description = stringResource(R.string.perm_overlay_desc),
            ok = permissions.accessibility,
            onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
        )
        Spacer(Modifier.height(12.dp))
        StatusCard(
            icon = NIcons.Bell,
            title = stringResource(R.string.perm_notif_title),
            description = stringResource(R.string.perm_notif_desc),
            ok = permissions.notifications,
            onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
        )
        if (!permissions.accessibility) {
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.perm_restricted_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}


@Composable
private fun Hero(active: Boolean) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 210.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        DotGridBackground(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.outlineVariant)
        Column(Modifier.align(Alignment.BottomStart).padding(22.dp).padding(top = 40.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiveDot(size = 8.dp, pulsing = !active, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (active) R.string.status_active else R.string.status_setup),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Wordmark()
        }
    }
}

@Composable
fun Wordmark() {
    Text("NOTHING", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onSurface)
    Row(verticalAlignment = Alignment.Bottom) {
        Text("TOOLKIT", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(".", style = MaterialTheme.typography.displayMedium, color = LocalAccent.current.color)
    }
}

/**
 * First-launch onboarding in a swipeable pager: what the app does (three modules), then the two
 * permissions with live status. Can be finished later.
 */
package com.rix.nothingtoolkit.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import com.rix.nothingtoolkit.ui.AppViewModel
import com.rix.nothingtoolkit.ui.components.DotGridBackground
import com.rix.nothingtoolkit.ui.components.IconBadge
import com.rix.nothingtoolkit.ui.components.NIcons
import com.rix.nothingtoolkit.ui.home.PermissionCards
import com.rix.nothingtoolkit.ui.home.Wordmark
import com.rix.nothingtoolkit.mirror.Mirrors
import com.rix.nothingtoolkit.ui.components.FeatureRow

@Composable
fun OnboardingScreen(viewModel: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val pager = rememberPagerState(pageCount = { PAGES })
    val scope = rememberCoroutineScope()
    val step = pager.currentPage
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions(context) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DotGridBackground(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerHigh)
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
            StepDots(step)

            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f),
                pageSpacing = 24.dp,
                beyondViewportPageCount = 1,
            ) { s ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Bottom) {
                    if (s == 0) {
                        Wordmark()
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.ob_welcome_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(28.dp))
                        FeatureRow(NIcons.Capsule, stringResource(R.string.module_capsule_title), stringResource(R.string.module_capsule_desc))
                        FeatureRow(NIcons.EssentialKey, stringResource(R.string.module_essential_title), stringResource(R.string.module_essential_desc))
                        Mirrors.current?.OnboardingFeature()
                    } else {
                        Text(stringResource(R.string.ob_perm_title).uppercase(), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.ob_perm_body), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(24.dp))
                        PermissionCards(permissions)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (step == 1 && !permissions.core) {
                    TextButton(onClick = onDone) { Text(stringResource(R.string.ob_later), style = MaterialTheme.typography.labelLarge) }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        if (step < PAGES - 1) scope.launch { pager.animateScrollToPage(step + 1) } else onDone()
                    },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = ButtonDefaults.contentPaddingFor(ButtonDefaults.MediumContainerHeight),
                    modifier = Modifier.height(ButtonDefaults.MediumContainerHeight),
                ) {
                    Text(stringResource(if (step == 0) R.string.ob_next else R.string.ob_start), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private const val PAGES = 2

@Composable
private fun StepDots(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PAGES) { i ->
            Box(
                Modifier
                    .size(width = if (i == step) 22.dp else 8.dp, height = 8.dp)
                    .clip(CircleShape)
                    .background(if (i == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}


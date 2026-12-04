/**
 * Optional extension point that mirrors the capsule on an additional output (for example a rear
 * display). The core edition ships without any implementation; an edition can provide one through
 * its own `MirrorProvider` source file. All UI and behaviour of the mirror live in the implementation.
 */
package com.rix.nothingtoolkit.mirror

import android.content.Context
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CoroutineScope

interface CapsuleMirror {
    /** Starts following the capsule state; called once by the accessibility service. */
    fun start(context: Context, scope: CoroutineScope)

    fun stop()

    /** Card shown in the Home modules list. */
    @Composable
    fun HomeCard()

    /** Row shown on the first onboarding page. */
    @Composable
    fun OnboardingFeature()
}

object Mirrors {
    /** The mirror of this edition, or null when the edition has none. */
    val current: CapsuleMirror? by lazy { MirrorProvider.create() }
}

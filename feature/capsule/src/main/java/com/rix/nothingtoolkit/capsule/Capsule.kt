/**
 * Compose UI of the capsule shown around the front camera, used both by the overlay and by the in-app preview.
 *
 * - [CapsuleHost] resolves what to show ([resolve]), owns the expanded/collapsed state, gestures
 *   (tap = expand/collapse, long press = open app, horizontal swipe on compact media = next/previous)
 *   and the split-capsule bubble.
 * - Compact layouts keep a gap exactly as wide as the camera hole; expanded layouts keep a header row
 *   as tall as the compact pill so the camera never covers content.
 * - The overlay window is resized through `onWindowSizeChange`: it keeps a constant width (changing the
 *   width of a centred window makes it jump sideways for a few frames) and only grows in height,
 *   to the maximum during transitions and to the measured capsule height once settled.
 * - Geometry comes from [CutoutSpec], measured by the service from the real cutout path.
 */
package com.rix.nothingtoolkit.capsule

import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import com.rix.nothingtoolkit.core.ui.R
import androidx.compose.ui.res.stringResource
import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rix.nothingtoolkit.data.CapsuleSettings
import com.rix.nothingtoolkit.ui.components.DotEqualizer
import com.rix.nothingtoolkit.ui.components.DotProgressBar
import com.rix.nothingtoolkit.ui.components.DotReveal
import com.rix.nothingtoolkit.ui.components.DotRingProgress
import com.rix.nothingtoolkit.ui.components.LiveDot
import com.rix.nothingtoolkit.ui.components.NIcons
import com.rix.nothingtoolkit.ui.theme.LocalAccent
import com.rix.nothingtoolkit.ui.theme.LocalCapsuleColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CutoutSpec(
    val cameraWidth: Float,
    val cameraHeight: Float,
    val cameraTopPx: Int,
    val cameraCenterOffsetPx: Int,
    val screenWidth: Float,
    val detected: Boolean,
) {
    companion object {
        const val RING_DP = 5f
        val Fallback = CutoutSpec(24f, 24f, 12, 0, 400f, detected = false)
    }
}

private val Cap: com.rix.nothingtoolkit.ui.theme.CapsuleColors
    @Composable get() = LocalCapsuleColors.current

private const val PAUSED_LINGER_MS = 6_000L
private const val EVENT_DURATION_MS = 2_800L
private val BUBBLE_GAP = 6.dp
private const val TRANSITION_SETTLE_MS = 700L
private val MAX_EXPANDED_HEIGHT = 460.dp
private const val MAX_FONT_SCALE = 1.3f

private data class CapsuleGeometry(
    val pillHeight: Dp,
    val cameraGap: Dp,
    val compactWidth: Dp,
    val expandedWidth: Dp,
)

private fun geometry(cutout: CutoutSpec, settings: CapsuleSettings, density: Float): CapsuleGeometry {
    val pill = (cutout.cameraHeight + 2 * CutoutSpec.RING_DP + settings.heightAdjustDp).coerceAtLeast(24f)
    val gap = cutout.cameraWidth + 6f
    val offsetDp = abs(cutout.cameraCenterOffsetPx / density + settings.offsetXDp)
    return CapsuleGeometry(
        pillHeight = pill.dp,
        cameraGap = gap.dp,
        compactWidth = max(settings.widthDp.toFloat(), gap + pill * 2).dp,
        expandedWidth = min(380f, cutout.screenWidth - 24f - 2 * offsetDp).coerceAtLeast(240f).dp,
    )
}

private fun CapsuleContent.key(): String = when (this) {
    CapsuleContent.Idle -> "idle"
    is CapsuleContent.Media -> "media:${info.packageName}"
    is CapsuleContent.Notification -> "notif:${info.key}:${info.postedAt}"
    is CapsuleContent.Progress -> "progress:${info.key}"
    is CapsuleContent.Call -> "call:${info.key}:${info.incoming}"
    is CapsuleContent.Timer -> "timer:${info.key}"
    is CapsuleContent.Event -> "event:${event.id}"
}

private data class Frame(val content: CapsuleContent, val expanded: Boolean) {
    val key = content.key() + if (expanded) "+" else "-"
}

@Composable
fun CapsuleHost(
    state: CapsuleUiState,
    settings: CapsuleSettings,
    cutout: CutoutSpec,
    actions: CapsuleActions,
    modifier: Modifier = Modifier,
    dismissRequests: Flow<Unit> = emptyFlow(),
    onFocusableChange: (Boolean) -> Unit = {},
    onWindowSizeChange: ((IntSize) -> Unit)? = null,
    fullscreen: Boolean = false,
    preview: Boolean = false,
) {
    // The capsule height is tied to the camera hole, like the status bar: text follows the user's
    // font size up to MAX_FONT_SCALE, then stops growing so it is never clipped.
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(MAX_FONT_SCALE))) {
        CapsuleHostImpl(state, settings, cutout, actions, modifier, dismissRequests, onFocusableChange, onWindowSizeChange, fullscreen, preview)
    }
}

@Composable
private fun CapsuleHostImpl(
    state: CapsuleUiState,
    settings: CapsuleSettings,
    cutout: CutoutSpec,
    actions: CapsuleActions,
    modifier: Modifier,
    dismissRequests: Flow<Unit>,
    onFocusableChange: (Boolean) -> Unit,
    onWindowSizeChange: ((IntSize) -> Unit)?,
    fullscreen: Boolean,
    preview: Boolean,
) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val systemHidden = !preview && (landscape || fullscreen)

    var manual by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var replying by remember { mutableStateOf(false) }
    var lastKey by remember { mutableStateOf("") }

    val media = state.media
    var pausedHidden by remember { mutableStateOf(false) }
    LaunchedEffect(media?.packageName, media?.title, media?.isPlaying) {
        pausedHidden = false
        if (media != null && !media.isPlaying && !preview) {
            delay(PAUSED_LINGER_MS)
            pausedHidden = true
        }
    }
    val wasExpanded = manual?.let { it.first == lastKey && it.second } ?: false
    val raw = (if (pausedHidden && !wasExpanded) state.copy(media = null) else state).resolve(settings)

    var promoted by remember { mutableStateOf<String?>(null) }
    val resolved = raw.secondary
        ?.takeIf { promoted != null && it.key() == promoted && !raw.primary.isTransient() }
        ?.let { Resolved(it, raw.primary) }
        ?: raw
    val content = resolved.primary
    val secondary = resolved.secondary
    val density = LocalDensity.current.density
    val g = geometry(cutout, settings, density)
    val haptic = LocalHapticFeedback.current
    val currentSettings by rememberUpdatedState(settings)
    fun buzz(type: HapticFeedbackType = HapticFeedbackType.ContextClick) {
        if (currentSettings.haptics) haptic.performHapticFeedback(type)
    }

    val contentKey = content.key()
    val expanded = manual?.takeIf { it.first == contentKey }?.second
        ?: (content is CapsuleContent.Notification || (content is CapsuleContent.Call && content.info.incoming))
    fun setExpanded(value: Boolean) {
        manual = contentKey to value
        if (!value) replying = false
    }
    SideEffect { lastKey = contentKey }

    LaunchedEffect(contentKey) { replying = false }
    LaunchedEffect(replying) { onFocusableChange(replying) }
    val latestKey by rememberUpdatedState(contentKey)
    LaunchedEffect(dismissRequests) {
        dismissRequests.collect {
            manual = latestKey to false
            replying = false
        }
    }
    if (content is CapsuleContent.Event && !preview) {
        LaunchedEffect(content.event.id) {
            delay(EVENT_DURATION_MS)
            actions.dismissEvent(content.event.id)
        }
    }
    if (content is CapsuleContent.Notification && !preview) {
        LaunchedEffect(content.info.key, content.info.postedAt, replying) {
            if (!replying) {
                delay(settings.notificationSeconds * 1000L)
                actions.dismissNotification(content.info.key)
            }
        }
    }

    val isExpanded = expanded && content !is CapsuleContent.Idle && content !is CapsuleContent.Event
    val motion = MaterialTheme.motionScheme
    val corner by androidx.compose.animation.core.animateDpAsState(
        if (isExpanded) 32.dp else g.pillHeight / 2,
        motion.defaultSpatialSpec(),
        label = "corner",
    )
    val outline by animateColorAsState(
        if (isExpanded) Cap.outline else Color.Transparent,
        motion.defaultEffectsSpec(),
        label = "outline",
    )
    val sizeSpec = motion.defaultSpatialSpec<IntSize>()
    val shape = RoundedCornerShape(corner)
    val incomingCall = content is CapsuleContent.Call && content.info.incoming
    val visible = (content !is CapsuleContent.Idle || settings.showWhenIdle) && (!systemHidden || incomingCall)
    val showBubble = secondary != null && !isExpanded
    var lastSecondary by remember { mutableStateOf<CapsuleContent?>(null) }
    if (secondary != null) lastSecondary = secondary
    val bubbleSlot by androidx.compose.animation.core.animateDpAsState(
        if (showBubble) g.pillHeight + BUBBLE_GAP else 0.dp,
        motion.defaultSpatialSpec(),
        label = "bubble",
    )

    var measured by remember { mutableStateOf(IntSize.Zero) }
    if (onWindowSizeChange != null) {
        val frameKey = Frame(content, isExpanded).key + visible
        var animating by remember { mutableStateOf(true) }
        LaunchedEffect(frameKey) {
            animating = true
            delay(TRANSITION_SETTLE_MS)
            animating = false
        }
        val large = with(LocalDensity.current) {
            IntSize(g.expandedWidth.roundToPx() + 4, MAX_EXPANDED_HEIGHT.roundToPx())
        }

        val target = IntSize(
            large.width,
            when {
                animating -> large.height
                visible -> measured.height
                else -> 1
            },
        )
        SideEffect { onWindowSizeChange(target) }
    }

    val description = describe(content)
    val stateText = stringResource(if (isExpanded) R.string.a11y_expanded else R.string.a11y_collapsed)
    val playPauseLabel = stringResource(
        if ((content as? CapsuleContent.Media)?.info?.isPlaying == true) R.string.cd_pause else R.string.cd_play,
    )
    val nextLabel = stringResource(R.string.cd_next)
    val previousLabel = stringResource(R.string.cd_previous)
    val mediaActions = listOf(
        CustomAccessibilityAction(playPauseLabel) { actions.playPause(); true },
        CustomAccessibilityAction(nextLabel) { actions.next(); true },
        CustomAccessibilityAction(previousLabel) { actions.previous(); true },
    )

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(motion.fastEffectsSpec()) +
            scaleIn(motion.defaultSpatialSpec(), initialScale = 0.4f, transformOrigin = TransformOrigin(0.5f, 0f)),
        exit = fadeOut(motion.fastEffectsSpec()) +
            scaleOut(motion.fastSpatialSpec(), targetScale = 0.4f, transformOrigin = TransformOrigin(0.5f, 0f)),
    ) {
      Row(verticalAlignment = Alignment.Top) {
        Spacer(Modifier.width(bubbleSlot))
        Box(
            Modifier
                .onSizeChanged { measured = it }
                .clip(shape)
                .background(Cap.container)
                .border(BorderStroke(1.dp, outline), shape)
                .combinedClickable(
                    interactionSource = null,
                    indication = null,
                    enabled = content !is CapsuleContent.Idle,
                    onClickLabel = stringResource(if (isExpanded) R.string.a11y_collapse else R.string.a11y_expand),
                    onLongClickLabel = stringResource(R.string.a11y_open_app),
                    onClick = {
                        if (content !is CapsuleContent.Event) {
                            setExpanded(!expanded)
                            buzz()
                        }
                    },
                    onLongClick = {
                        buzz(HapticFeedbackType.LongPress)
                        when (content) {
                            is CapsuleContent.Media -> actions.openMedia()
                            is CapsuleContent.Notification -> actions.openNotification(content.info)
                            is CapsuleContent.Progress -> actions.open(content.info.contentIntent, content.info.packageName)
                            is CapsuleContent.Call -> actions.open(content.info.contentIntent, content.info.packageName)
                            is CapsuleContent.Timer -> actions.open(content.info.contentIntent, content.info.packageName)
                            is CapsuleContent.Event, CapsuleContent.Idle -> Unit
                        }
                        setExpanded(false)
                    },
                )
                .semantics {
                    contentDescription = description
                    if (content !is CapsuleContent.Event && content !is CapsuleContent.Idle) {
                        stateDescription = stateText
                    }
                    liveRegion = LiveRegionMode.Polite
                    if (content is CapsuleContent.Media) customActions = mediaActions
                }
                .then(
                    if (content is CapsuleContent.Media && !isExpanded) {
                        Modifier.pointerInput(contentKey) {
                            var total = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = {
                                    val threshold = 36.dp.toPx()
                                    if (total > threshold) { actions.next(); buzz() }
                                    else if (total < -threshold) { actions.previous(); buzz() }
                                },
                                onHorizontalDrag = { _, dx -> total += dx },
                            )
                        }
                    } else Modifier,
                ),
        ) {
            AnimatedContent(
                targetState = Frame(content, isExpanded),
                contentKey = { it.key },
                contentAlignment = Alignment.TopCenter,
                transitionSpec = {
                    (fadeIn(tween(180, delayMillis = 70)) + scaleIn(tween(260, delayMillis = 40), initialScale = 0.94f))
                        .togetherWith(fadeOut(tween(80)))
                        .using(SizeTransform(clip = true) { _, _ -> sizeSpec })
                },
                label = "capsule",
            ) { frame ->
                val reveal = settings.dotAnimations
                when (val c = frame.content) {
                    CapsuleContent.Idle -> Box(Modifier.width(g.cameraGap + g.pillHeight).height(g.pillHeight))
                    is CapsuleContent.Media ->
                        if (frame.expanded) DotReveal(reveal) { MediaExpanded(c.info, g, actions) }
                        else MediaCompact(c.info, g)
                    is CapsuleContent.Notification ->
                        if (frame.expanded) DotReveal(reveal) {
                            NotificationExpanded(c.info, g, actions, replying, onReplyingChange = { replying = it })
                        }
                        else NotificationCompact(c.info, g)
                    is CapsuleContent.Progress ->
                        if (frame.expanded) DotReveal(reveal) { ProgressExpanded(c, g) }
                        else ProgressCompact(c.info, g)
                    is CapsuleContent.Call ->
                        if (frame.expanded) DotReveal(reveal) { CallExpanded(c.info, g, actions) }
                        else CallCompact(c.info, g)
                    is CapsuleContent.Timer ->
                        if (frame.expanded) DotReveal(reveal) { TimerExpanded(c.info, g, actions) }
                        else TimerCompact(c.info, g)
                    is CapsuleContent.Event -> EventCompact(c.event, g)
                }
            }
        }
        Box(Modifier.width(bubbleSlot).height(g.pillHeight), contentAlignment = Alignment.CenterEnd) {
            val b = lastSecondary
            if (b != null && bubbleSlot > 4.dp) {
                Bubble(b, g.pillHeight) {
                    promoted = b.key()
                    buzz()
                }
            }
        }
      }
    }
}

private fun CapsuleContent.isTransient() = when (this) {
    is CapsuleContent.Notification, is CapsuleContent.Event -> true
    is CapsuleContent.Call -> info.incoming
    else -> false
}

@Composable
private fun rememberNow(): Long {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(500)
        }
    }
    return now
}

@Composable
private fun Bubble(content: CapsuleContent, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Cap.container)
            .pointerInput(content.key()) { detectTapGestures { onClick() } },
        contentAlignment = Alignment.Center,
    ) {
        val inner = size - 12.dp
        when (content) {
            is CapsuleContent.Media -> DotEqualizer(playing = content.info.isPlaying, columns = 3, rows = 3, dotSize = 2.5.dp, gap = 1.5.dp)
            is CapsuleContent.Progress -> DotRingProgress(content.info.progress, Modifier.size(inner), dots = 14, dotSize = 2.dp)
            is CapsuleContent.Timer -> {
                val ms = content.info.displayMs(rememberNow())
                DotRingProgress((ms / 1000 % 60) / 60f, Modifier.size(inner), dots = 14, dotSize = 2.dp)
            }
            is CapsuleContent.Call -> Icon(NIcons.Phone, null, Modifier.size(14.dp), tint = Cap.primary)
            else -> Unit
        }
    }
}

@Composable
private fun CompactRow(
    g: CapsuleGeometry,
    extraWidth: Dp = 0.dp,
    left: @Composable BoxScope.() -> Unit,
    right: @Composable BoxScope.() -> Unit,
) {
    Row(
        Modifier.width(g.compactWidth + extraWidth).height(g.pillHeight).padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = 2.dp), contentAlignment = Alignment.CenterStart, content = left)
        Spacer(Modifier.width(g.cameraGap))
        Box(Modifier.weight(1f).fillMaxHeight().padding(end = 6.dp), contentAlignment = Alignment.CenterEnd, content = right)
    }
}

@Composable
private fun MediaCompact(info: MediaInfo, g: CapsuleGeometry) = CompactRow(
    g,
    left = { ArtThumb(info.art, g.pillHeight - 10.dp, CircleShape) },
    right = { DotEqualizer(playing = info.isPlaying) },
)

@Composable
private fun NotificationCompact(info: NotificationInfo, g: CapsuleGeometry) = CompactRow(
    g,
    extraWidth = 72.dp,
    left = { AppIcon(info.smallIcon, 16.dp) },
    right = {
        Text(
            info.title.ifBlank { info.appLabel },
            style = MaterialTheme.typography.labelMedium,
            color = Cap.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    },
)

@Composable
private fun ProgressCompact(info: ProgressInfo, g: CapsuleGeometry) = CompactRow(
    g,
    extraWidth = if (info.shortText != null) 40.dp else 0.dp,
    left = {
        if (info.isLive && info.smallIcon != null) AppIcon(info.smallIcon, 16.dp)
        else DotRingProgress(info.progress, Modifier.size(g.pillHeight - 12.dp), dots = 16, dotSize = 2.dp)
    },
    right = {
        if (info.shortText != null) {
            Text(info.shortText, style = MaterialTheme.typography.labelMedium, color = Cap.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else Text(
            info.progress?.let { "${(it * 100).roundToInt()}%" } ?: "···",
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 16.sp, lineHeight = 16.sp),
            color = Cap.content,
        )
    },
)

@Composable
private fun ExpandedColumn(g: CapsuleGeometry, content: @Composable () -> Unit) {
    Column(Modifier.width(g.expandedWidth).padding(start = 18.dp, end = 18.dp, bottom = 18.dp)) { content() }
}

@Composable
private fun Header(
    g: CapsuleGeometry,
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(g.pillHeight), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { left() }
        Spacer(Modifier.width(g.cameraGap))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { right() }
    }
}

@Composable
private fun Label(text: String, color: Color = Cap.contentVariant) = Text(
    text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
)

@Composable
private fun MediaExpanded(info: MediaInfo, g: CapsuleGeometry, actions: CapsuleActions) = ExpandedColumn(g) {
    Header(
        g,
        left = {
            Icon(NIcons.Music, null, Modifier.size(12.dp), tint = Cap.contentVariant)
            Spacer(Modifier.width(6.dp))
            Label(if (info.isPlaying) stringResource(R.string.cap_playing) else stringResource(R.string.cap_paused))
        },
        right = { if (info.isPlaying) LiveDot() },
    )
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        ArtThumb(info.art, 56.dp, RoundedCornerShape(16.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                info.title.ifBlank { "—" },
                style = MaterialTheme.typography.titleMedium,
                color = Cap.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Label(info.artist.ifBlank { info.packageName.substringAfterLast('.') })
        }
        Spacer(Modifier.width(10.dp))
        DotEqualizer(playing = info.isPlaying, columns = 5, rows = 5)
    }
    Spacer(Modifier.height(16.dp))

    val now by produceState(SystemClock.elapsedRealtime(), info.isPlaying) {
        while (true) {
            value = SystemClock.elapsedRealtime()
            delay(500)
        }
    }
    val position = info.positionAt(now)
    val fraction = if (info.durationMs > 0) position.toFloat() / info.durationMs else 0f
    DotProgressBar(
        progress = fraction,
        modifier = Modifier.fillMaxWidth().height(16.dp),
        headColor = LocalAccent.current.color,
        onSeek = if (info.durationMs > 0) { f -> actions.seekTo((f * info.durationMs).toLong()) } else null,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Label(formatTime(position), Cap.muted)
        if (info.durationMs > 0) Label("-" + formatTime(info.durationMs - position), Cap.muted)
    }
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions::previous) { Icon(NIcons.Previous, stringResource(R.string.cd_previous), tint = Cap.content) }
        FilledIconButton(
            onClick = actions::playPause,
            shapes = IconButtonDefaults.shapes(
                shape = if (info.isPlaying) RoundedCornerShape(18.dp) else CircleShape,
                pressedShape = RoundedCornerShape(12.dp),
            ),
            modifier = Modifier.size(58.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Cap.primary, contentColor = Cap.onPrimary),
        ) {
            Icon(if (info.isPlaying) NIcons.Pause else NIcons.Play, if (info.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play))
        }
        IconButton(onClick = actions::next) { Icon(NIcons.Next, stringResource(R.string.cd_next), tint = Cap.content) }
    }
}

@Composable
private fun NotificationExpanded(
    info: NotificationInfo,
    g: CapsuleGeometry,
    actions: CapsuleActions,
    replying: Boolean,
    onReplyingChange: (Boolean) -> Unit,
) = ExpandedColumn(g) {
    Header(
        g,
        left = {
            AppIcon(info.smallIcon, 12.dp)
            Spacer(Modifier.width(6.dp))
            Label(info.appLabel)
        },
        right = { Label(stringResource(R.string.cap_now), Cap.muted) },
    )
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.Top) {
        if (info.largeIcon != null) {
            Image(
                info.largeIcon,
                null,
                Modifier.size(44.dp).clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            if (info.title.isNotBlank()) {
                Text(info.title, style = MaterialTheme.typography.titleMedium, color = Cap.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (info.text.isNotBlank()) {
                Text(info.text, style = MaterialTheme.typography.bodyMedium, color = Cap.contentVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    if (replying && info.reply != null) {
        ReplyField(info.reply.label) { text ->
            actions.reply(info, text)
            onReplyingChange(false)
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (info.reply != null) {
                OutlinedButton(
                    onClick = { onReplyingChange(true) },
                    shapes = ButtonDefaults.shapes(),
                    border = BorderStroke(1.dp, Cap.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Cap.content),
                ) {
                    Icon(NIcons.Reply, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.cap_reply), style = MaterialTheme.typography.labelLarge)
                }
            }
            Button(
                onClick = { actions.openNotification(info) },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(containerColor = Cap.primary, contentColor = Cap.onPrimary),
            ) {
                Text(stringResource(R.string.cap_open), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(6.dp))
                Icon(NIcons.Open, null, Modifier.size(16.dp))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { actions.dismissNotification(info.key) }) {
                Icon(NIcons.Close, stringResource(R.string.cd_close), tint = Cap.muted)
            }
        }
    }
}

@Composable
private fun ReplyField(hint: String, onSend: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val fallbackHint = stringResource(R.string.cap_reply_hint)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focus.requestFocus() }
    }
    val shape = RoundedCornerShape(24.dp)
    fun send() {
        if (text.isNotBlank()) onSend(text.trim())
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Cap.content),
            cursorBrush = SolidColor(LocalAccent.current.color),
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send() }),
            modifier = Modifier
                .weight(1f)
                .clip(shape)
                .background(Cap.field)
                .border(1.dp, Cap.outline, shape)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .focusRequester(focus),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) {
                        Text(hint.ifBlank { fallbackHint }, style = MaterialTheme.typography.bodyMedium, color = Cap.muted)
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.width(8.dp))
        FilledIconButton(
            onClick = ::send,
            enabled = text.isNotBlank(),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = LocalAccent.current.color,
                contentColor = LocalAccent.current.onColor,
            ),
        ) { Icon(NIcons.Send, stringResource(R.string.cd_send), Modifier.size(20.dp)) }
    }
}

@Composable
private fun ProgressExpanded(content: CapsuleContent.Progress, g: CapsuleGeometry) = ExpandedColumn(g) {
    val info = content.info
    Header(
        g,
        left = {
            Icon(NIcons.Download, null, Modifier.size(12.dp), tint = Cap.contentVariant)
            Spacer(Modifier.width(6.dp))
            Label(
                when {
                    info.isLive -> info.appLabel
                    content.others > 0 -> stringResource(R.string.cap_download_more, content.others)
                    else -> stringResource(R.string.cap_download)
                },
            )
        },
        right = { Label(if (info.isLive) info.shortText.orEmpty() else info.appLabel, Cap.muted) },
    )
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
            DotRingProgress(info.progress, Modifier.fillMaxSize(), dots = 28)
            Text(
                info.progress?.let { "${(it * 100).roundToInt()}" } ?: "··",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 22.sp),
                color = Cap.content,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                info.title.ifBlank { info.appLabel },
                style = MaterialTheme.typography.titleMedium,
                color = Cap.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (info.isLive && info.text.isNotBlank() && info.text != info.title) {
                Text(info.text, style = MaterialTheme.typography.bodyMedium, color = Cap.contentVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            } else {
                Label(info.progress?.let { stringResource(R.string.cap_percent_done, (it * 100).roundToInt()) } ?: stringResource(R.string.cap_in_progress))
            }
        }
    }
    if (info.progress != null) {
        Spacer(Modifier.height(14.dp))
        DotProgressBar(info.progress, Modifier.fillMaxWidth().height(12.dp), headColor = LocalAccent.current.color, marks = info.points)
    }
}

@Composable
private fun ArtThumb(
    art: ImageBitmap?,
    size: Dp,
    shape: Shape,
    placeholder: androidx.compose.ui.graphics.vector.ImageVector = NIcons.Music,
) {
    if (art != null) {
        Image(art, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(shape).background(Cap.field), contentAlignment = Alignment.Center) {
            Icon(placeholder, null, Modifier.size(size * 0.45f), tint = Cap.contentVariant)
        }
    }
}

@Composable
private fun AppIcon(icon: ImageBitmap?, size: Dp) {
    if (icon != null) {
        Image(icon, null, Modifier.size(size), colorFilter = ColorFilter.tint(Cap.content))
    } else {
        Icon(NIcons.Bell, null, Modifier.size(size), tint = Cap.content)
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

@Composable
private fun CallCompact(info: CallInfo, g: CapsuleGeometry) = CompactRow(
    g,
    extraWidth = if (info.incoming) 0.dp else 28.dp,
    left = {
        if (info.avatar != null) ArtThumb(info.avatar, g.pillHeight - 10.dp, CircleShape)
        else Icon(NIcons.Phone, null, Modifier.size(16.dp), tint = Cap.primary)
    },
    right = {
        if (info.incoming) {
            LiveDot(size = 8.dp, color = Cap.primary)
        } else {
            val ms = info.startedAt?.let { rememberNow() - it } ?: 0L
            Text(
                formatTime(ms),
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 15.sp, lineHeight = 15.sp),
                color = Cap.primary,
            )
        }
    },
)

@Composable
private fun CallExpanded(info: CallInfo, g: CapsuleGeometry, actions: CapsuleActions) = ExpandedColumn(g) {
    Header(
        g,
        left = {
            Icon(NIcons.Phone, null, Modifier.size(12.dp), tint = Cap.contentVariant)
            Spacer(Modifier.width(6.dp))
            Label(stringResource(if (info.incoming) R.string.call_incoming else R.string.call_ongoing))
        },
        right = {
            if (info.incoming) LiveDot(color = Cap.primary)
            else Label(formatTime(info.startedAt?.let { rememberNow() - it } ?: 0L), Cap.primary)
        },
    )
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        ArtThumb(info.avatar, 52.dp, CircleShape, placeholder = NIcons.Phone)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                info.caller.ifBlank { info.appLabel },
                style = MaterialTheme.typography.titleLarge,
                color = Cap.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Label(info.appLabel)
        }
    }
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        val danger = MaterialTheme.colorScheme.error
        FilledIconButton(
            onClick = { if (info.incoming) actions.decline(info) else actions.hangUp(info) },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(width = 72.dp, height = 52.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = danger, contentColor = MaterialTheme.colorScheme.onError),
        ) {
            Icon(NIcons.PhoneDown, stringResource(if (info.incoming) R.string.cd_decline else R.string.cd_hang_up), Modifier.size(24.dp))
        }
        if (info.incoming) {
            FilledIconButton(
                onClick = { actions.answer(info) },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(width = 72.dp, height = 52.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Cap.primary, contentColor = Cap.onPrimary),
            ) {
                Icon(NIcons.Phone, stringResource(R.string.cd_answer), Modifier.size(22.dp))
            }
        } else {
            Button(
                onClick = { actions.open(info.contentIntent, info.packageName) },
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(containerColor = Cap.primary, contentColor = Cap.onPrimary),
            ) {
                Text(stringResource(R.string.cap_open), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(6.dp))
                Icon(NIcons.Open, null, Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TimerCompact(info: TimerInfo, g: CapsuleGeometry) = CompactRow(
    g,
    extraWidth = 28.dp,
    left = { Icon(NIcons.Timer, null, Modifier.size(16.dp), tint = Cap.primary) },
    right = {
        Text(
            formatTime(info.displayMs(rememberNow())),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 15.sp, lineHeight = 15.sp),
            color = Cap.content,
        )
    },
)

@Composable
private fun TimerExpanded(info: TimerInfo, g: CapsuleGeometry, actions: CapsuleActions) = ExpandedColumn(g) {
    val ms = info.displayMs(rememberNow())
    Header(
        g,
        left = {
            Icon(NIcons.Timer, null, Modifier.size(12.dp), tint = Cap.contentVariant)
            Spacer(Modifier.width(6.dp))
            Label(stringResource(if (info.countDown) R.string.timer_label else R.string.stopwatch_label))
        },
        right = { Label(info.appLabel, Cap.muted) },
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            DotRingProgress((ms / 1000 % 60) / 60f, Modifier.fillMaxSize(), dots = 30)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                formatTime(ms),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 42.sp),
                color = Cap.content,
            )
            if (info.title.isNotBlank()) Label(info.title)
        }
        IconButton(onClick = { actions.open(info.contentIntent, info.packageName) }) {
            Icon(NIcons.Open, stringResource(R.string.cap_open), tint = Cap.contentVariant)
        }
    }
}

@Composable
private fun EventCompact(event: SystemEvent, g: CapsuleGeometry) {
    val (icon, text) = when (event) {
        is SystemEvent.Charging ->
            (if (event.connected) NIcons.Bolt else NIcons.Bolt) to "${event.level}%"
        is SystemEvent.Ringer -> when (event.mode) {
            android.media.AudioManager.RINGER_MODE_SILENT -> NIcons.BellOff to stringResource(R.string.ringer_silent)
            android.media.AudioManager.RINGER_MODE_VIBRATE -> NIcons.Vibrate to stringResource(R.string.ringer_vibrate)
            else -> NIcons.Bell to stringResource(R.string.ringer_normal)
        }
        is SystemEvent.AudioDevice -> NIcons.Headphones to event.name
    }
    val wide = event !is SystemEvent.Charging
    CompactRow(
        g,
        extraWidth = if (wide) 72.dp else 0.dp,
        left = {
            if (event is SystemEvent.Charging) {
                Box(Modifier.size(g.pillHeight - 10.dp), contentAlignment = Alignment.Center) {
                    DotRingProgress(event.level / 100f, Modifier.fillMaxSize(), dots = 16, dotSize = 2.dp)
                    Icon(icon, null, Modifier.size(11.dp), tint = if (event.connected) Cap.primary else Cap.muted)
                }
            } else {
                val dim = event is SystemEvent.AudioDevice && !event.connected
                Icon(icon, null, Modifier.size(16.dp), tint = if (dim) Cap.muted else Cap.primary)
            }
        },
        right = {
            Text(
                text,
                style = if (event is SystemEvent.Charging) {
                    MaterialTheme.typography.headlineSmall.copy(fontSize = 15.sp, lineHeight = 15.sp)
                } else MaterialTheme.typography.labelMedium,
                color = Cap.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

/** What TalkBack reads for the capsule. */
@Composable
private fun describe(content: CapsuleContent): String = when (content) {
    CapsuleContent.Idle -> ""
    is CapsuleContent.Media -> {
        val state = stringResource(if (content.info.isPlaying) R.string.cap_playing else R.string.cap_paused)
        listOf(state, content.info.title, content.info.artist).filter { it.isNotBlank() }.joinToString(", ")
    }
    is CapsuleContent.Notification ->
        listOf(content.info.appLabel, content.info.title, content.info.text).filter { it.isNotBlank() }.joinToString(", ")
    is CapsuleContent.Progress -> listOfNotNull(
        content.info.appLabel,
        content.info.title.takeIf { it.isNotBlank() },
        content.info.shortText,
        content.info.progress?.let { stringResource(R.string.a11y_percent, (it * 100).roundToInt()) },
    ).joinToString(", ")
    is CapsuleContent.Call ->
        stringResource(if (content.info.incoming) R.string.call_incoming else R.string.call_ongoing) + ", " +
            content.info.caller.ifBlank { content.info.appLabel }
    is CapsuleContent.Timer ->
        stringResource(if (content.info.countDown) R.string.timer_label else R.string.stopwatch_label) + ", " +
            formatTime(content.info.displayMs(System.currentTimeMillis()))
    is CapsuleContent.Event -> when (val e = content.event) {
        is SystemEvent.Charging -> stringResource(if (e.connected) R.string.a11y_charging else R.string.a11y_unplugged, e.level)
        is SystemEvent.Ringer -> stringResource(
            when (e.mode) {
                android.media.AudioManager.RINGER_MODE_SILENT -> R.string.ringer_silent
                android.media.AudioManager.RINGER_MODE_VIBRATE -> R.string.ringer_vibrate
                else -> R.string.ringer_normal
            },
        )
        is SystemEvent.AudioDevice ->
            stringResource(if (e.connected) R.string.a11y_audio_connected else R.string.a11y_audio_disconnected, e.name)
    }
}

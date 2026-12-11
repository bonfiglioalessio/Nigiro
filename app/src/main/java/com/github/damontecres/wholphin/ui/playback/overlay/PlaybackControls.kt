@file:kotlin.OptIn(ExperimentalMaterial3Api::class)

package com.github.damontecres.wholphin.ui.playback.overlay

import java.util.Locale
import com.github.damontecres.wholphin.ui.AioIcons
import androidx.tv.material3.Surface
import androidx.media3.common.Tracks
import androidx.media3.common.C
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import android.view.Gravity
import com.github.damontecres.wholphin.ui.FaGlyph
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ColorScheme
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.surfaceColorAtElevation
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.ui.AppColors
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.PreviewTvSpec
import com.github.damontecres.wholphin.ui.components.Button
import com.github.damontecres.wholphin.ui.components.SelectedLeadingContent
import com.github.damontecres.wholphin.ui.components.TextButton
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.indexOfFirstOrNull
import com.github.damontecres.wholphin.ui.playback.ControllerViewState
import com.github.damontecres.wholphin.ui.playback.PlaybackDialogType
import com.github.damontecres.wholphin.ui.seekBack
import com.github.damontecres.wholphin.ui.seekForward
import com.github.damontecres.wholphin.ui.skipStringRes
import com.github.damontecres.wholphin.ui.theme.LocalTheme
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.ExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jellyfin.sdk.model.api.MediaSegmentDto
import org.jellyfin.sdk.model.extensions.ticks
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Possible actions the user can take during playback
 */
sealed interface PlaybackAction {
    data object ShowDebug : PlaybackAction

    data object ShowPlaylist : PlaybackAction

    data object ShowVideoFilterDialog : PlaybackAction

    data object SearchCaptions : PlaybackAction

    data class ToggleCaptions(
        val index: Int,
    ) : PlaybackAction

    data class ToggleAudio(
        val index: Int,
    ) : PlaybackAction

    data class PlaybackSpeed(
        val value: Float,
    ) : PlaybackAction

    data class Scale(
        val scale: ContentScale,
    ) : PlaybackAction

    data object Previous : PlaybackAction

    data object Next : PlaybackAction

    data class ChangeBitrate(
        val maxBitrate: Long,
    ) : PlaybackAction
}

/**
 * UI for actual playback controls such as seek bar, play/pause and seek buttons
 */
@OptIn(UnstableApi::class)
@Composable
fun PlaybackControls(
    player: Player,
    controllerViewState: ControllerViewState,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    onClickPlaybackDialogType: (PlaybackDialogType) -> Unit,
    onSeekProgress: (Long) -> Unit,
    showPlay: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    seekEnabled: Boolean,
    seekBarIntervals: Int,
    seekBack: Duration,
    skipBackOnResume: Duration?,
    seekForward: Duration,
    currentSegment: MediaSegmentDto?,
    modifier: Modifier = Modifier,
    initialFocusRequester: FocusRequester = remember { FocusRequester() },
    seekBarInteractionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val scope = rememberCoroutineScope()

    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val onControllerInteraction = {
        scope.launch(ExceptionHandler()) {
            bringIntoViewRequester.bringIntoView()
        }
        controllerViewState.pulseControls()
    }
    LaunchedEffect(controllerViewState.controlsVisible) {
        if (controllerViewState.controlsVisible) {
            initialFocusRequester.tryRequestFocus()
        }
    }
    Column(
        modifier = modifier.bringIntoViewRequester(bringIntoViewRequester),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        SeekBar(
            player = player,
            controllerViewState = controllerViewState,
            onSeekProgress = onSeekProgress,
            interactionSource = seekBarInteractionSource,
            isEnabled = seekEnabled,
            intervals = seekBarIntervals,
            seekBack = seekBack,
            seekForward = seekForward,
            modifier =
                Modifier
                    .padding(vertical = 0.dp)
                    .fillMaxWidth(.95f),
        )
        Box(
            modifier =
                Modifier
                    .padding(horizontal = 8.dp)
                    .fillMaxWidth(),
        ) {
            LeftPlaybackButtons(
                onControllerInteraction = onControllerInteraction,
                onClickPlaybackDialogType = onClickPlaybackDialogType,
                modifier = Modifier.align(Alignment.CenterStart),
            )

            PlaybackButtons(
                player = player,
                initialFocusRequester = initialFocusRequester,
                onControllerInteraction = onControllerInteraction,
                onPlaybackActionClick = onPlaybackActionClick,
                showPlay = showPlay,
                previousEnabled = previousEnabled,
                nextEnabled = nextEnabled,
                seekBack = seekBack,
                seekForward = seekForward,
                skipBackOnResume = skipBackOnResume,
                modifier = Modifier.align(Alignment.Center),
            )

            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                currentSegment?.let { segment ->
                    TextButton(
                        stringRes = segment.type.skipStringRes,
                        onClick = {
                            player.seekTo(segment.endTicks.ticks.inWholeMilliseconds)
                        },
                        modifier =
                            Modifier
                                .align(Alignment.CenterVertically)
                                .padding(end = 32.dp),
                    )
                }
                RightPlaybackButtons(
                    player = player,
                    onControllerInteraction = onControllerInteraction,
                    onClickPlaybackDialogType = onClickPlaybackDialogType,
                    modifier = Modifier,
                )
            }
        }
    }
}

@OptIn(UnstableApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SeekBar(
    player: Player,
    isEnabled: Boolean,
    intervals: Int,
    controllerViewState: ControllerViewState,
    onSeekProgress: (Long) -> Unit,
    seekBack: Duration,
    seekForward: Duration,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var bufferedProgress by remember(player) { mutableFloatStateOf(player.bufferedPosition.toFloat() / player.duration) }
    var position by remember(player) { mutableLongStateOf(player.currentPosition) }
    var progress by remember(player) { mutableFloatStateOf(player.currentPosition.toFloat() / player.duration) }
    LaunchedEffect(player) {
        while (isActive) {
            bufferedProgress = player.bufferedPosition.toFloat() / player.duration
            position = player.currentPosition
            progress = player.currentPosition.toFloat() / player.duration
            delay(250L)
        }
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IntervalSeekBarImpl(
            progress = progress,
            bufferedProgress = bufferedProgress,
            onSeek = {
                onSeekProgress(it)
            },
            controllerViewState = controllerViewState,
//            intervals = intervals,
            modifier = Modifier.fillMaxWidth(),
            interactionSource = interactionSource,
            enabled = isEnabled,
            durationMs = player.duration,
            seekBack = seekBack,
            seekForward = seekForward,
        )
        SeekTimecodes(
            positionMs = position,
            durationMs = player.duration,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun SeekTimecodes(
    positionMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val currentLayoutDirection = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val positionSec = positionMs.coerceAtLeast(0) / 1000
            val remainingSec = if (durationMs > 0 && positionMs >= 0) (durationMs - positionMs) / 1000 else null
            // "0:06" and "-1:09:48", like every player, instead of "6s" and "-1 h 9 min 48 s"
            val positionText = remember(positionSec) { clockTime(positionSec) }
            val remainingText = remember(remainingSec) { remainingSec?.let { "-" + clockTime(it) } ?: "..." }
            val timeStyle = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularNumbers)
            CompositionLocalProvider(LocalLayoutDirection provides currentLayoutDirection) {
                Text(
                    text = positionText,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = timeStyle,
                    modifier =
                        Modifier
                            .padding(8.dp),
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides currentLayoutDirection) {
                Text(
                    text = remainingText,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = timeStyle,
                    modifier =
                        Modifier
                            .padding(8.dp),
                )
            }
        }
    }
}

/** "0:06", "12:30", "1:04:12" */
internal fun clockTime(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) else String.format(Locale.ROOT, "%d:%02d", m, s)
}

val buttonSpacing = 12.dp

@Composable
fun LeftPlaybackButtons(
    onControllerInteraction: () -> Unit,
    onClickPlaybackDialogType: (PlaybackDialogType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        PlaybackVectorButton(
            icon = AioIcons.Cog,
            onClick = {
                onControllerInteraction.invoke()
                onClickPlaybackDialogType.invoke(PlaybackDialogType.SETTINGS)
            },
            enabled = true,
            onControllerInteraction = onControllerInteraction,
            modifier = Modifier,
        )
    }
}

@Composable
fun RightPlaybackButtons(
    player: Player,
    onControllerInteraction: () -> Unit,
    onClickPlaybackDialogType: (PlaybackDialogType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
    ) {
        // Captions
        PlaybackButton(
            enabled = true,
            iconRes = R.drawable.bx_captions,
            onClick = {
                onControllerInteraction.invoke()
                onClickPlaybackDialogType.invoke(PlaybackDialogType.CAPTIONS)
            },
            onControllerInteraction = onControllerInteraction,
            modifier = Modifier,
        )
        // Audio: the language of the track in a small tag like the [CC] one, not a speaker (it read as the TV's volume)
        val language = rememberAudioLanguage(player)
        PlayerControlSurface(
            onClick = {
                onControllerInteraction.invoke()
                onClickPlaybackDialogType.invoke(PlaybackDialogType.AUDIO)
            },
            onControllerInteraction = onControllerInteraction,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .border(1.5.dp, LocalContentColor.current, RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
            ) {
                Text(
                    text = language ?: "AUDIO",
                    fontSize = if (language != null) 10.sp else 7.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LocalContentColor.current,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun PlaybackButtons(
    player: Player,
    initialFocusRequester: FocusRequester,
    onControllerInteraction: () -> Unit,
    onPlaybackActionClick: (PlaybackAction) -> Unit,
    showPlay: Boolean,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    seekBack: Duration,
    skipBackOnResume: Duration?,
    seekForward: Duration,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
            // Play is larger than the other buttons: all of them sit on its centre line
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Previous and next always come as a pair, so Play stays in the middle of the screen: the missing one
            // is greyed out (and skipped by the remote). Neither is shown when there is nothing before or after
            val showSkips = previousEnabled || nextEnabled
            if (showSkips) {
                PlaybackButton(
                    iconRes = R.drawable.baseline_skip_previous_24,
                    enabled = previousEnabled,
                    onClick = {
                        onControllerInteraction.invoke()
                        onPlaybackActionClick.invoke(PlaybackAction.Previous)
                    },
                    onControllerInteraction = onControllerInteraction,
                )
            }
            PlayerControlSurface(
                onClick = {
                    onControllerInteraction.invoke()
                    player.seekBack(seekBack)
                },
                onControllerInteraction = onControllerInteraction,
                modifier = Modifier.align(Alignment.CenterVertically),
            ) {
                SeekStepIcon(seconds = seekBack.inWholeSeconds, forward = false)
            }
            PlaybackButton(
                modifier = Modifier.focusRequester(initialFocusRequester).align(Alignment.CenterVertically),
                size = PlayButtonSize,
                iconRes = if (showPlay) R.drawable.baseline_play_arrow_24 else R.drawable.baseline_pause_24,
                onClick = {
                    onControllerInteraction.invoke()
                    if (showPlay) {
                        player.play()
                        skipBackOnResume?.let {
                            player.seekBack(it)
                        }
                    } else {
                        player.pause()
                    }
                },
                onControllerInteraction = onControllerInteraction,
            )
            PlayerControlSurface(
                onClick = {
                    onControllerInteraction.invoke()
                    player.seekForward(seekForward)
                },
                onControllerInteraction = onControllerInteraction,
                modifier = Modifier.align(Alignment.CenterVertically),
            ) {
                SeekStepIcon(seconds = seekForward.inWholeSeconds, forward = true)
            }
            if (showSkips) {
                PlaybackButton(
                    iconRes = R.drawable.baseline_skip_next_24,
                    enabled = nextEnabled,
                    onClick = {
                        onControllerInteraction.invoke()
                        onPlaybackActionClick.invoke(PlaybackAction.Next)
                    },
                    onControllerInteraction = onControllerInteraction,
                )
            }
        }
    }
}

internal fun playbackButtonFocusedContentColor(
    theme: AppThemeColors,
    colorScheme: ColorScheme,
): Color =
    when (theme) {
        AppThemeColors.OLED_BLACK -> colorScheme.inverseOnSurface
        AppThemeColors.NIGIRO,
        AppThemeColors.UNRECOGNIZED,
        -> colorScheme.onPrimary

        AppThemeColors.PURPLE,
        AppThemeColors.BLUE,
        AppThemeColors.GREEN,
        AppThemeColors.ORANGE,
        AppThemeColors.BOLD_BLUE,
        AppThemeColors.RED,
        AppThemeColors.BROWN,
        -> colorScheme.onSurface
    }

@Composable
private fun playbackButtonColors(): ClickableSurfaceColors {
    val colorScheme = MaterialTheme.colorScheme
    val selectedColor = colorScheme.border
    val focusedContentColor = playbackButtonFocusedContentColor(LocalTheme.current, colorScheme)
    return ClickableSurfaceDefaults.colors(
        containerColor = AppColors.TransparentBlack25,
        contentColor = colorScheme.onSurface,
        focusedContainerColor = selectedColor,
        focusedContentColor = focusedContentColor,
        pressedContainerColor = selectedColor,
        pressedContentColor = focusedContentColor,
        disabledContainerColor = AppColors.TransparentBlack25,
        disabledContentColor = colorScheme.onSurface.copy(alpha = 0.4f),
    )
}

private val ControlButtonSize = 44.dp
private val PlayButtonSize = 56.dp

/**
 * A player control in the app's language: a dark translucent circle with a white icon, solid white with a black
 * icon (and a little larger) under the remote's focus, like Play on the details page
 */
@Composable
internal fun PlayerControlSurface(
    onClick: () -> Unit,
    onControllerInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = ControlButtonSize,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(CircleShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.White.copy(alpha = .14f),
                contentColor = Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = Color.Black,
                pressedContainerColor = Color.White,
                pressedContentColor = Color.Black,
                disabledContainerColor = Color.White.copy(alpha = .06f),
                disabledContentColor = Color.White.copy(alpha = .4f),
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.08f),
        modifier =
            modifier
                .size(size)
                .onFocusChanged { onControllerInteraction.invoke() },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize(), content = content)
    }
}

@Composable
fun PlaybackButton(
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    onControllerInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    size: Dp = ControlButtonSize,
) {
    PlayerControlSurface(
        onClick = onClick,
        onControllerInteraction = onControllerInteraction,
        enabled = enabled,
        interactionSource = interactionSource,
        size = size,
        modifier = modifier,
    ) {
        Icon(
            modifier = Modifier.fillMaxSize(.56f),
            painter = painterResource(iconRes),
            contentDescription = "",
            tint = LocalContentColor.current,
        )
    }
}

@Composable
private fun PlaybackVectorButton(
    icon: ImageVector,
    onClick: () -> Unit,
    onControllerInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    PlayerControlSurface(
        onClick = onClick,
        onControllerInteraction = onControllerInteraction,
        enabled = enabled,
        modifier = modifier,
    ) {
        Icon(icon, contentDescription = null, tint = LocalContentColor.current, modifier = Modifier.fillMaxSize(.52f))
    }
}

/** A round arrow with the seconds of the jump inside, "10" back or forward, instead of the generic << >> */
@Composable
private fun SeekStepIcon(
    seconds: Long,
    forward: Boolean,
) {
    val color = LocalContentColor.current
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize(.66f)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.8.dp.toPx()
            val radius = size.minDimension / 2 - stroke
            val center = Offset(size.width / 2, size.height / 2)
            // Open at the top, the arrowhead at the top pointing the way of the jump
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = if (forward) -300f else 300f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            val head = radius * .42f
            val tipX = if (forward) center.x + head * .55f else center.x - head * .55f
            val baseX = if (forward) center.x - head * .45f else center.x + head * .45f
            val top = center.y - radius
            drawPath(
                Path().apply {
                    moveTo(tipX, top)
                    lineTo(baseX, top - head * .75f)
                    lineTo(baseX, top + head * .75f)
                    close()
                },
                color = color,
            )
        }
        Text(
            text = seconds.toString(),
            fontSize = 9.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.offset(y = .5.dp),
        )
    }
}

/** The audio track's language as a 3-letter code (ITA, ENG), or null when the player doesn't say */
@Composable
private fun rememberAudioLanguage(player: Player): String? {
    var language by remember(player) { mutableStateOf(player.audioLanguageCode()) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onTracksChanged(tracks: Tracks) {
                    language = player.audioLanguageCode()
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    return language
}

private fun Player.audioLanguageCode(): String? {
    val group = currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected } ?: return null
    val index = (0 until group.length).firstOrNull { group.isTrackSelected(it) } ?: return null
    val code = group.getTrackFormat(index).language?.takeIf { it.isNotBlank() && it != "und" } ?: return null
    return runCatching { Locale.forLanguageTag(code).isO3Language }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?.uppercase(Locale.ROOT)
        ?: code.take(3).uppercase(Locale.ROOT)
}

@Composable
fun PlaybackFaButton(
    @StringRes iconRes: Int,
    onClick: () -> Unit,
    onControllerInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    textColor: Color = Color.Unspecified,
) {
    Button(
        enabled = enabled,
        onClick = onClick,
//        shape = ButtonDefaults.shape(CircleShape),
        colors = playbackButtonColors(),
        contentPadding = PaddingValues(4.dp),
        interactionSource = interactionSource,
        modifier =
            modifier
                .size(36.dp, 36.dp)
                .onFocusChanged { onControllerInteraction.invoke() },
    ) {
        FaGlyph(
            text = stringResource(iconRes),
            fontSize = 18.sp,
            fontFamily = FontAwesome,
            textAlign = TextAlign.Center,
            color =
                if (textColor.isSpecified) {
                    textColor
                } else {
                    LocalContentColor.current
                },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.CenterVertically),
        )
    }
}

/**
 * Show a dialog aligned to the bottom of the screen instead of centered.
 *
 * @param gravity The [Gravity] to align the dialog to left or right
 */
@Composable
fun <T> BottomDialog(
    choices: List<BottomDialogItem<T>>,
    onDismissRequest: () -> Unit,
    onSelectChoice: (Int, BottomDialogItem<T>) -> Unit,
    gravity: Int,
    currentChoice: BottomDialogItem<T>? = null,
) {
    val initialIndex =
        remember(choices, currentChoice) { choices.indexOfFirstOrNull { it == currentChoice } } ?: 0
    val listState =
        rememberLazyListState(
            initialFirstVisibleItemIndex = initialIndex,
        )
    val focusRequesters = remember(choices.size) { List(choices.size) { FocusRequester() } }
    val bringIntoViewRequesters =
        remember(choices.size) { List(choices.size) { BringIntoViewRequester() } }
    if (currentChoice != null) {
        LaunchedEffect(Unit) {
            bringIntoViewRequesters.getOrNull(initialIndex)?.bringIntoView()
            focusRequesters.getOrNull(initialIndex)?.tryRequestFocus()
        }
    }
    // TODO enforcing a width ends up ignore the gravity
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true),
    ) {
        val dialogWindowProvider = LocalView.current.parent as? DialogWindowProvider
        dialogWindowProvider?.window?.let { window ->
            window.setGravity(Gravity.BOTTOM or gravity) // Move down, by default dialogs are in the centre
            window.setDimAmount(0f) // Remove dimmed background of ongoing playback
        }

        Box(
            modifier =
                Modifier
                    .wrapContentSize()
                    .padding(8.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                        shape = RoundedCornerShape(8.dp),
                    ),
        ) {
            LazyColumn(
                state = listState,
                modifier =
                    Modifier
                        .fillMaxWidth()
//                        .widthIn(max = 240.dp)
                        .wrapContentWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                itemsIndexed(choices) { index, choice ->
                    val interactionSource = remember { MutableInteractionSource() }
                    ListItem(
                        selected = choice == currentChoice,
                        enabled = choice.enabled,
                        onClick = {
                            onDismissRequest()
                            onSelectChoice(index, choice)
                        },
                        leadingContent = {
                            SelectedLeadingContent(choice == currentChoice)
                        },
                        headlineContent = {
                            Text(
                                text = choice.headline,
                            )
                        },
                        supportingContent = {
                            choice.supporting?.let {
                                Text(
                                    text = it,
                                )
                            }
                        },
                        interactionSource = interactionSource,
                        modifier =
                            Modifier
                                .bringIntoViewRequester(bringIntoViewRequesters[index])
                                .focusRequester(focusRequesters[index]),
                    )
                }
            }
        }
    }
}

data class BottomDialogItem<T>(
    val data: T,
    val headline: String,
    val supporting: String?,
    val enabled: Boolean = true,
)

@PreviewTvSpec
@Composable
private fun ButtonPreview() {
    WholphinTheme {
        Row(Modifier.background(Color.Red)) {
            PlaybackButton(
                iconRes = R.drawable.baseline_play_arrow_24,
                onClick = {},
                onControllerInteraction = {},
            )
            PlaybackFaButton(
                iconRes = R.string.fa_volume_high,
                onClick = {},
                onControllerInteraction = {},
                textColor = Color.Green,
            )
        }
    }
}

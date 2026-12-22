package com.github.damontecres.wholphin.ui.cards

import com.github.damontecres.wholphin.ui.detail.series.airsIn
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.Brush
import java.time.LocalDateTime
import java.util.Locale
import java.time.format.DateTimeFormatter
import com.github.damontecres.wholphin.ui.theme.px
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.theme.pxSp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalViewConfiguration
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.github.damontecres.wholphin.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.components.ConfirmDialog
import com.github.damontecres.wholphin.ui.theme.AioTokens

/*
 * Pieces of the AIOStreams cards (packages/web/src/components/cards.tsx), written for Compose.
 */

/** ring-1 ring-white/5 at rest, the TV focus ring ([data-tv] ring-[3px], --ring) when focused */
@Composable
internal fun aioCardBorder(
    shape: Shape,
    ring: Color = AioTokens.Ring,
    ringWidth: Dp = px(3),
) = CardDefaults.border(
    border = Border.None,
    focusedBorder = Border(BorderStroke(ringWidth, ring), shape = shape),
    pressedBorder = Border(BorderStroke(ringWidth, ring), shape = shape),
)

/**
 * Lightweight TV card replacing androidx.tv.material3.Card on hot Home rows to avoid per-card Surface,
 * tvSurfaceScale graphicsLayer/animateFloatAsState, tvSurfaceGlow, and MutableInteractionSource coroutines.
 * Explicitly handles D-pad center/enter long-press because Compose's combinedClickable ignores onLongClick for keys.
 */
@Composable
internal fun FlatTvCard(
    onClick: () -> Unit,
    shape: Shape,
    containerColor: Color,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    focusedBorderColor: Color = AioTokens.Ring,
    focusedBorderWidth: Dp = px(3),
    unfocusedBorderColor: Color = Color.Unspecified,
    unfocusedBorderWidth: Dp = 0.dp,
    showFocusedBorder: Boolean = true,
    focusedScale: Float = 1f,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnFocusChanged by rememberUpdatedState(onFocusChanged)
    val enableAnimations = LocalInterfaceCustomization.current.enableAnimations
    val longPressTimeoutMs = LocalViewConfiguration.current.longPressTimeoutMillis
    val keyState = remember { FlatTvCardKeyState() }
    val scaleMod =
        if (enableAnimations && focusedScale != 1f && focused) {
            Modifier.graphicsLayer {
                scaleX = focusedScale
                scaleY = focusedScale
            }
        } else {
            Modifier
        }
    val borderMod =
        if (!focused && unfocusedBorderColor != Color.Unspecified && unfocusedBorderWidth > 0.dp) {
            Modifier.border(unfocusedBorderWidth, unfocusedBorderColor, shape)
        } else {
            Modifier
        }
    val dpadKeyMod =
        Modifier.onPreviewKeyEvent { event ->
            val native = event.nativeKeyEvent
            if (!isDpadEnterKeyCode(native.keyCode)) return@onPreviewKeyEvent false
            when (native.action) {
                android.view.KeyEvent.ACTION_DOWN -> {
                    if (native.repeatCount == 0) {
                        keyState.keyDown = true
                        keyState.longPressTriggered = false
                    } else if (
                        keyState.keyDown &&
                        !keyState.longPressTriggered &&
                        currentOnLongClick != null &&
                        (native.isLongPress || (native.eventTime - native.downTime) >= longPressTimeoutMs)
                    ) {
                        keyState.longPressTriggered = true
                        currentOnLongClick?.invoke()
                    }
                    true
                }

                android.view.KeyEvent.ACTION_UP -> {
                    val wasDown = keyState.keyDown
                    val wasLongPress = keyState.longPressTriggered
                    keyState.keyDown = false
                    keyState.longPressTriggered = false
                    if (wasDown) {
                        if (!wasLongPress && !native.isCanceled) {
                            currentOnClick()
                        }
                        true
                    } else {
                        false
                    }
                }

                else -> false
            }
        }
    Box(
        modifier =
            modifier
                .then(scaleMod)
                .onFocusChanged { state ->
                    val nowFocused = state.isFocused
                    if (focused != nowFocused) {
                        focused = nowFocused
                        if (!nowFocused) {
                            keyState.keyDown = false
                            keyState.longPressTriggered = false
                        }
                        currentOnFocusChanged?.invoke(nowFocused)
                    }
                }.then(dpadKeyMod)
                .clip(shape)
                .background(containerColor)
                .combinedClickable(
                    interactionSource = null,
                    indication = null,
                    enabled = true,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ).then(borderMod),
    ) {
        content()
        if (focused && showFocusedBorder && focusedBorderColor != Color.Unspecified && focusedBorderWidth > 0.dp) {
            FocusRing(shape = shape, color = focusedBorderColor, width = focusedBorderWidth)
        }
    }
}

private class FlatTvCardKeyState {
    var keyDown: Boolean = false
    var longPressTriggered: Boolean = false
}

private fun isDpadEnterKeyCode(keyCode: Int): Boolean =
    keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
        keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER

/**
 * ♥ favourite and ✓ watched as flat icons, only those that apply, in the texts under a card or an episode. The
 * check path is lower and thinner than the heart's, so it is drawn a bit larger for the same optical size
 */
@Composable
internal fun AioStatusIcons(
    favorite: Boolean,
    watched: Boolean,
    heartSize: Dp,
    spacing: Dp,
    modifier: Modifier = Modifier,
) {
    if (!favorite && !watched) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (favorite) {
            Icon(AioIcons.HeartFilled, contentDescription = null, tint = AioTokens.Favorite, modifier = Modifier.size(heartSize))
        }
        if (watched) {
            Icon(AioIcons.Check, contentDescription = null, tint = AioTokens.Watched, modifier = Modifier.size(heartSize * 1.2f))
        }
    }
}

/** An age rating ([PG], [TV-14]) or another micro-badge in a flat outlined box, so it doesn't read as one more "·" item */
@Composable
fun AioRatingBox(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = .9f),
) {
    Text(
        text = text,
        fontSize = fontSize,
        fontWeight = FontWeight.Medium,
        color = color,
        maxLines = 1,
        modifier =
            modifier
                .border(px(1), AioTokens.RatingBoxBorder, RoundedCornerShape(AioTokens.RatingBoxRadius))
                .padding(horizontal = px(5), vertical = px(1)),
    )
}

private val ProgressScrim =
    Brush.verticalGradient(
        0f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.78f),
    )
private val ProgressTrackColor = Color.White.copy(alpha = 0.28f)

/**
 * Inset pill progress bar drawn in one pass over a soft bottom scrim with zero nested Boxes or clip layers.
 * [bottomInset] and [sideInset] are its distances from the card's edges, where the focus ring is drawn.
 */
@Composable
internal fun BoxScope.AioProgressBar(
    percent: Double,
    bottomInset: Dp = 7.dp,
    sideInset: Dp = 8.dp,
) {
    if (percent <= 0 || percent >= 100) return
    val fraction = (percent.coerceIn(3.0, 100.0) / 100.0).toFloat()
    Spacer(
        modifier =
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(bottomInset + 19.dp)
                .drawWithCache {
                    val padX = sideInset.toPx()
                    val padBottom = bottomInset.toPx()
                    val barHeight = 5.dp.toPx()
                    val barTop = size.height - padBottom - barHeight
                    val barWidth = (size.width - padX * 2f).coerceAtLeast(0f)
                    val radius = CornerRadius(barHeight / 2f, barHeight / 2f)
                    val fillWidth = barWidth * fraction
                    onDrawBehind {
                        drawRect(brush = ProgressScrim)
                        drawRoundRect(
                            color = ProgressTrackColor,
                            topLeft = Offset(padX, barTop),
                            size = Size(barWidth, barHeight),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(padX, barTop),
                            size = Size(fillWidth, barHeight),
                            cornerRadius = radius,
                        )
                    }
                },
    )
}

/** poster-card-shade / wide-card-play: a black veil shown while focused */
@Composable
internal fun BoxScope.AioFocusShade(
    visible: Boolean,
    alpha: Float,
    content: @Composable BoxScope.() -> Unit = {},
) {
    if (!visible) return
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = alpha)),
        content = content,
    )
}

private val UpcomingDay = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ITALIAN)
private val UpcomingScrim =
    Brush.verticalGradient(
        0f to Color.Black.copy(alpha = .38f),
        .45f to Color.Black.copy(alpha = .66f),
        1f to Color.Black.copy(alpha = .92f),
    )

/**
 * An episode not aired yet: the still under a scrim, with the air day large at the bottom left ("Gio 21 gen") and
 * the countdown in the accent ("tra 6 settimane"), so the card says when instead of only "not yet"
 */
@Composable
internal fun BoxScope.AioUpcomingOverlay(premiere: LocalDateTime?) {
    Box(
        Modifier
            .matchParentSize()
            .background(UpcomingScrim),
    )
    val date = premiere?.toLocalDate()
    val day = remember(date) { date?.let { UpcomingDay.format(it).replaceFirstChar(Char::uppercaseChar) } }
    val countdown = remember(date) { date?.let { airsIn(it).replaceFirstChar(Char::uppercaseChar) } }
    Row(
        horizontalArrangement = Arrangement.spacedBy(px(10)),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .align(Alignment.BottomStart)
                .padding(px(14)),
    ) {
        Icon(AioIcons.Calendar, null, tint = AioTokens.Brand, modifier = Modifier.size(px(26)))
        Column {
            Text(
                text = day ?: "In uscita",
                fontSize = pxSp(20),
                lineHeight = pxSp(22),
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            countdown?.let {
                Text(text = it, fontSize = pxSp(13), fontWeight = FontWeight.Medium, color = AioTokens.Brand)
            }
        }
    }
}

/** Not aired yet: asks whether the user still wants to try playing it */
@Composable
internal fun UnreleasedEpisodeConfirmDialog(
    day: String?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    ConfirmDialog(
        title = stringResource(R.string.unreleased_episode_title),
        body =
            if (!day.isNullOrBlank()) {
                stringResource(R.string.unreleased_episode_body_date, day)
            } else {
                stringResource(R.string.unreleased_episode_body)
            },
        onCancel = onCancel,
        onConfirm = onConfirm,
        cancelStringRes = R.string.cancel,
        confirmStringRes = R.string.play_anyway,
    )
}

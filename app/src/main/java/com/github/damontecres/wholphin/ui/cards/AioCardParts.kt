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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
internal fun aioCardBorder(shape: Shape) =
    CardDefaults.border(
        border = Border(BorderStroke(px(1), AioTokens.BorderFaint), shape = shape),
        focusedBorder = Border(BorderStroke(px(3), AioTokens.Ring), shape = shape),
        pressedBorder = Border(BorderStroke(px(3), AioTokens.Ring), shape = shape),
    )

/** Watched: a solid accent disc with a dark check, top right, readable on dark and light posters alike */
@Composable
internal fun BoxScope.AioWatchedMark(alignment: Alignment = Alignment.TopStart) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .align(alignment)
                .padding(px(8))
                .size(px(28))
                .clip(CircleShape)
                .background(AioTokens.Brand)
                .border(px(1.5), Color.Black.copy(alpha = .35f), CircleShape),
    ) {
        Icon(AioIcons.Check, contentDescription = null, tint = AioTokens.OnBrand, modifier = Modifier.size(px(18)))
    }
}

/** ProgressBar: h-1 bg-black/60 across the bottom, filled bg-brand-500 (at least 2%) */
@Composable
internal fun BoxScope.AioProgressBar(percent: Double) {
    if (percent <= 0 || percent >= 100) return
    Box(
        modifier =
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(px(4))
                .background(Color.Black.copy(alpha = .6f)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((percent.coerceIn(2.0, 100.0) / 100).toFloat())
                    .background(AioTokens.Brand),
        )
    }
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
        0f to Color.Black.copy(alpha = .2f),
        .45f to Color.Black.copy(alpha = .6f),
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

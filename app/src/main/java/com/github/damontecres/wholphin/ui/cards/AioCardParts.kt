package com.github.damontecres.wholphin.ui.cards

import com.github.damontecres.wholphin.ui.theme.px
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.FaGlyph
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
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
internal fun BoxScope.AioWatchedMark() {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .padding(px(8))
                .size(px(28))
                .clip(CircleShape)
                .background(AioTokens.Brand)
                .border(px(1.5), Color.Black.copy(alpha = .35f), CircleShape),
    ) {
        Icon(AioIcons.Check, contentDescription = null, tint = AioTokens.OnBrand, modifier = Modifier.size(px(18)))
    }
}

/** "✓ Visto" pill in the accent colour, for the detail meta row and the expanded card */
@Composable
fun AioWatchedBadge(
    fontSize: Int = 13,
    // After "Visto", eg the day it was watched
    detail: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(px(4)),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .clip(RoundedCornerShape(50))
                .background(AioTokens.Brand)
                .padding(start = px(6), end = px(9), top = px(2), bottom = px(2)),
    ) {
        Icon(AioIcons.Check, contentDescription = null, tint = AioTokens.OnBrand, modifier = Modifier.size(px(fontSize + 3)))
        Text(
            text = stringResource(R.string.watched_badge) + (detail?.let { " · $it" } ?: ""),
            fontSize = pxSp(fontSize),
            fontWeight = FontWeight.SemiBold,
            color = AioTokens.OnBrand,
            maxLines = 1,
        )
    }
}

/** Favourite: the same circle with a red heart, top left */
@Composable
internal fun BoxScope.AioFavoriteMark() {
    CardMark(Alignment.TopStart) {
        FaGlyph(text = stringResource(R.string.fa_heart), fontFamily = FontAwesome, fontSize = pxSp(11), color = FavoriteRed)
    }
}

private val FavoriteRed = Color(0xFFFF4D6D)

@Composable
private fun BoxScope.CardMark(
    alignment: Alignment,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .align(alignment)
                .padding(px(8))
                .size(px(26))
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = .6f))
                .border(px(1), Color.White.copy(alpha = .18f), CircleShape),
    ) {
        content()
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

/** "In uscita": an episode not aired yet, top left, as a compact dark chip like the on-disk one */
@Composable
internal fun BoxScope.AioUnreleasedChip() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .align(Alignment.TopStart)
                .padding(px(8))
                .background(Color.Black.copy(alpha = .72f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Icon(AioIcons.Calendar, null, tint = AioTokens.Ring, modifier = Modifier.size(12.dp))
        Text(text = "In uscita", fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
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

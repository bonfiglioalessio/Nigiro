package com.github.damontecres.wholphin.ui.cards

import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.github.damontecres.wholphin.services.ImageUrlService
import coil3.size.Size
import coil3.size.Scale
import coil3.request.crossfade
import coil3.request.ImageRequest
import coil3.SingletonImageLoader
import android.content.Context
import com.github.damontecres.wholphin.ui.theme.px
import com.github.damontecres.wholphin.ui.theme.pxSp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.main.cardMeta
import com.github.damontecres.wholphin.ui.theme.AioTokens
import org.jellyfin.sdk.model.api.ImageType
import kotlin.math.roundToInt

private val PosterCardShape = RoundedCornerShape(AioTokens.Radius)

/**
 * Computes the horizontal pixel offset for an expanded overlay card relative to its poster slot's left edge,
 * keeping the overlay inside the parent viewport `[0, viewportWidthPx - endMarginPx]` whenever possible.
 */
internal fun computeExpandedOverlayOffsetPx(
    posterLeftPx: Float,
    wideWidthPx: Float,
    viewportWidthPx: Float,
    endMarginPx: Float = 0f,
): Int {
    if (viewportWidthPx <= 0f || wideWidthPx <= 0f) return 0
    val maxLeft = (viewportWidthPx - endMarginPx - wideWidthPx).coerceAtLeast(0f)
    val clampedLeft = posterLeftPx.coerceIn(0f, maxLeft)
    return (clampedLeft - posterLeftPx).roundToInt()
}

/**
 * A poster with its title and year below. When focused, it immediately shows a 16:9 overlay with the backdrop,
 * logo (or title), details, genres and overview, like the focused cards of AIOStreams.
 *
 * With [pushNeighbors] (rows) the focused card takes the wide width in the layout, so the next cards follow right
 * after it. Without it (fixed-column grids) the card keeps its poster slot and the wide card is drawn over the
 * neighbors, clamped within the viewport.
 */
@Composable
fun ExpandingPosterCard(
    item: BaseItem?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    cardHeight: Dp,
    modifier: Modifier = Modifier,
    onDisk: Boolean = false,
    // false: a plain poster card (AIOStreams PosterCard), eg for "More like this"
    expandable: Boolean = true,
    // The heart is left out where every card is a favourite
    showFavorite: Boolean = true,
    rank: Int? = null,
    pushNeighbors: Boolean = true,
    // Overlay mode only: a fixed overlay width and its offset from the poster slot (grids line it up with whole
    // columns), instead of 16:9 clamped within the parent
    overlaySpan: OverlaySpan? = null,
    // The items next to this one: while it is focused their backdrop and logo are loaded ahead, so moving on
    // shows the expanded card complete at once instead of filling in
    prefetchNeighbors: (() -> List<BaseItem?>)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val expanded = focused && expandable && item != null
    val inline = expanded && pushNeighbors
    val density = LocalDensity.current
    val posterWidth = cardHeight * AspectRatios.TALL
    val wideWidth = if (!pushNeighbors && overlaySpan != null) overlaySpan.width else cardHeight * AspectRatios.WIDE
    val spanOffsetPx = overlaySpan?.let { with(density) { it.offset.roundToPx() } }
    if (expanded && prefetchNeighbors != null) {
        val context = LocalContext.current
        val imageUrlService = LocalImageUrlService.current
        val widthPx = with(density) { wideWidth.roundToPx() }
        val heightPx = with(density) { cardHeight.roundToPx() }
        // Cancelled when focus moves on: only a card the user rests on loads its neighbors (slow TV, little RAM)
        LaunchedEffect(item?.id, widthPx, heightPx) {
            delay(PREFETCH_DELAY_MS)
            val loader = SingletonImageLoader.get(context)
            prefetchNeighbors().filterNotNull().take(2).forEach { neighbor ->
                expandedImageRequests(context, imageUrlService, neighbor, widthPx, heightPx).forEach(loader::enqueue)
            }
        }
    }
    val wideWidthPx = with(density) { wideWidth.toPx() }
    val endMarginPx = with(density) { px(4).toPx() }

    var slotLeftPx by remember { mutableFloatStateOf(0f) }
    var parentWidthPx by remember { mutableFloatStateOf(0f) }
    val rootMod =
        modifier
            .zIndex(if (expanded) 1f else 0f)
            .onPlaced { coordinates ->
                slotLeftPx = coordinates.positionInParent().x
                parentWidthPx = coordinates.parentLayoutCoordinates?.size?.width?.toFloat() ?: 0f
            }

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val rankGlyph = rank?.let { rememberTop10RankGlyph(it, cardHeight) }

    if (rankGlyph != null) {
        val rankOffsetPx = with(density) { rankGlyph.posterOffset.toPx() }
        Box(
            modifier = rootMod.width(rankGlyph.posterOffset + if (inline) wideWidth else posterWidth),
        ) {
            Top10RankNumber(
                glyph = rankGlyph,
                focused = focused,
                cardHeight = cardHeight,
                modifier = Modifier.align(Alignment.TopStart),
            )
            PosterCardColumn(
                item = item,
                posterWidth = posterWidth,
                wideWidth = wideWidth,
                cardHeight = cardHeight,
                onDisk = onDisk,
                showFavorite = showFavorite,
                focused = focused,
                expanded = expanded,
                interactionSource = interactionSource,
                onClick = { currentOnClick() },
                onLongClick = { currentOnLongClick() },
                offsetXProvider = if (inline) NoOverlayOffset else if (spanOffsetPx != null) {
                    { spanOffsetPx }
                } else {
                    {
                        computeExpandedOverlayOffsetPx(
                            posterLeftPx = slotLeftPx + rankOffsetPx,
                            wideWidthPx = wideWidthPx,
                            viewportWidthPx = parentWidthPx,
                            endMarginPx = endMarginPx,
                        )
                    }
                },
                inline = inline,
                modifier =
                    Modifier
                        .padding(start = rankGlyph.posterOffset)
                        .width(if (inline) wideWidth else posterWidth),
            )
        }
    } else {
        PosterCardColumn(
            item = item,
            posterWidth = posterWidth,
            wideWidth = wideWidth,
            cardHeight = cardHeight,
            onDisk = onDisk,
            showFavorite = showFavorite,
            focused = focused,
            expanded = expanded,
            interactionSource = interactionSource,
            onClick = { currentOnClick() },
            onLongClick = { currentOnLongClick() },
            offsetXProvider = if (inline) NoOverlayOffset else if (spanOffsetPx != null) {
                { spanOffsetPx }
            } else {
                {
                    computeExpandedOverlayOffsetPx(
                        posterLeftPx = slotLeftPx,
                        wideWidthPx = wideWidthPx,
                        viewportWidthPx = parentWidthPx,
                        endMarginPx = endMarginPx,
                    )
                }
            },
            inline = inline,
            modifier = rootMod.width(if (inline) wideWidth else posterWidth),
        )
    }
}

@Composable
private fun PosterCardColumn(
    item: BaseItem?,
    posterWidth: Dp,
    wideWidth: Dp,
    cardHeight: Dp,
    onDisk: Boolean,
    showFavorite: Boolean,
    focused: Boolean,
    expanded: Boolean,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    offsetXProvider: () -> Int,
    inline: Boolean,
    modifier: Modifier = Modifier,
) {
    val data = item?.data
    Column(
        verticalArrangement = Arrangement.spacedBy(px(4)),
        modifier = modifier,
    ) {
        // poster-card-image: rounded-lg bg-gray-900 ring-1 ring-white/5
        val shape = PosterCardShape
        // Inline: the slot itself is wide, so the focus bounds cover the whole card and the row scrolls to show it
        Box(modifier = Modifier.size(if (inline) wideWidth else posterWidth, cardHeight)) {
            Card(
                onClick = onClick,
                onLongClick = onLongClick,
                interactionSource = interactionSource,
                shape = CardDefaults.shape(shape),
                border = if (expanded) noCardBorder() else aioCardBorder(shape),
                scale = cardScale(focusedScale = 1f),
                glow = noCardGlow(),
                colors = CardDefaults.colors(containerColor = if (expanded) Color.Transparent else AioTokens.Gray900),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Kept under the expanded card too, so the poster is still there when focus leaves (no reload flash)
                Box(modifier = Modifier.size(posterWidth, cardHeight)) {
                    PosterContent(item, posterWidth, cardHeight, onDisk, showFavorite)
                    // poster-card-shade: bg-black/20 while focused
                    AioFocusShade(visible = focused && !expanded, alpha = .2f)
                }
            }
            if (expanded && item != null) {
                ExpandedCardOverlay(
                    item = item,
                    wideWidth = wideWidth,
                    cardHeight = cardHeight,
                    posterWidth = posterWidth,
                    shape = shape,
                    offsetXProvider = offsetXProvider,
                )
            }
        }
        // Over the neighbors the title and year follow the expanded card, which may be shifted left of the slot
        val textMod =
            if (expanded && !inline) {
                Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = wideWidth.roundToPx()))
                    layout(minOf(placeable.width, constraints.maxWidth), placeable.height) {
                        placeable.place(offsetXProvider(), 0)
                    }
                }
            } else {
                Modifier
            }
        // poster-card-text: text-sm font-medium, then text-xs muted
        Text(
            text = item?.title ?: item?.name.orEmpty(),
            fontSize = pxSp(14),
            fontWeight = FontWeight.Medium,
            color = AioTokens.Foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = textMod.padding(horizontal = px(2)),
        )
        data?.productionYear?.let { year ->
            Text(
                text = year.toString(),
                fontSize = pxSp(12),
                color = AioTokens.Muted,
                maxLines = 1,
                modifier = textMod.padding(horizontal = px(2)),
            )
        }
    }
}

private val NoOverlayOffset: () -> Int = { 0 }

private const val PREFETCH_DELAY_MS = 250L
private const val EXPANDED_FADE_MS = 180
private const val EXPANDED_BACKDROP_FILL_WIDTH = 640

private fun expandedLogoUrl(
    item: BaseItem,
    imageUrlService: ImageUrlService,
): String? =
    item
        .takeIf { it.data.imageTags?.containsKey(ImageType.LOGO) == true }
        ?.let { imageUrlService.getItemImageUrl(it, ImageType.LOGO, fillWidth = 360, fillHeight = 100) }

// Original size (at most 360x100 from the server): any logo slot reads it from the memory cache
private fun logoRequest(
    context: Context,
    url: String,
): ImageRequest =
    ImageRequest
        .Builder(context)
        .data(url)
        .size(Size.ORIGINAL)
        .build()

/**
 * The backdrop and logo requests the expanded card of [item] makes, with the same data, size and scale, so
 * enqueuing them fills the memory cache entries it reads
 */
private fun expandedImageRequests(
    context: Context,
    imageUrlService: ImageUrlService,
    item: BaseItem,
    widthPx: Int,
    heightPx: Int,
): List<ImageRequest> {
    val backdrop =
        buildBackdropCandidateUrls(item, imageUrlService, fillWidth = EXPANDED_BACKDROP_FILL_WIDTH).firstOrNull()?.let {
            ImageRequest
                .Builder(context)
                .data(it)
                .size(widthPx, heightPx)
                .scale(Scale.FILL)
                .build()
        }
    val logo = expandedLogoUrl(item, imageUrlService)?.let { logoRequest(context, it) }
    return listOfNotNull(backdrop, logo)
}

/** Width of the expanded overlay and its horizontal offset from the focused poster slot (negative: to the left) */
@androidx.compose.runtime.Immutable
data class OverlaySpan(
    val width: Dp,
    val offset: Dp,
)

@Composable
private fun noCardBorder() =
    CardDefaults.border(
        border = Border.None,
        focusedBorder = Border.None,
        pressedBorder = Border.None,
    )

@Composable
private fun ExpandedCardOverlay(
    item: BaseItem,
    wideWidth: Dp,
    cardHeight: Dp,
    posterWidth: Dp,
    shape: Shape,
    offsetXProvider: () -> Int,
) {
    Box(
        modifier =
            Modifier
                .zIndex(2f)
                .layout { measurable, _ ->
                    val wideW = wideWidth.roundToPx()
                    val h = cardHeight.roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(wideW, h))
                    layout(0, 0) {
                        placeable.place(offsetXProvider(), 0)
                    }
                }.clip(shape)
                .border(AioTokens.TvRingWidth, AioTokens.Ring, shape)
                .testTag("expanded_poster_overlay"),
    ) {
        ExpandedContent(item, wideWidth, cardHeight, posterWidth)
    }
}

/** The poster URLs of [item]; the expanded card asks for the same ones, so its placeholder is a memory-cache hit */
@Composable
private fun rememberPosterCandidates(
    item: BaseItem?,
    height: Dp,
): List<String> {
    val imageUrlService = LocalImageUrlService.current
    val density = LocalDensity.current
    return remember(
        item?.id,
        item?.imageUrlOverride,
        item?.data?.imageTags,
        item?.data?.backdropImageTags,
        item?.data?.parentThumbItemId,
        item?.data?.parentBackdropImageTags,
        height,
        density,
    ) {
        buildPosterCandidateUrls(
            item = item,
            imageUrlService = imageUrlService,
            fillHeight = with(density) { height.roundToPx() },
        )
    }
}

@Composable
private fun PosterContent(
    item: BaseItem?,
    width: Dp,
    height: Dp,
    onDisk: Boolean,
    showFavorite: Boolean,
) {
    val candidates = rememberPosterCandidates(item, height)
    val played = item?.data?.userData?.played == true
    val playPercent = item?.data?.userData?.playedPercentage ?: 0.0
    Box(modifier = Modifier.fillMaxSize()) {
        ResilientCardImage(
            candidates = candidates,
            width = width,
            height = height,
            modifier = Modifier.fillMaxSize(),
            fallback = { NameFallback(item?.name) },
        )
        // No unwatched-episodes count: the details page shows the episodes
        if (played && (playPercent <= 0 || playPercent >= 100)) {
            AioWatchedMark()
        }
        if (showFavorite && item?.data?.userData?.isFavorite == true) {
            AioFavoriteMark()
        }
        if (onDisk) {
            OnDiskCardBadge(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(px(6)),
            )
        }
        AioProgressBar(playPercent)
    }
}

@Composable
private fun ExpandedContent(
    item: BaseItem,
    width: Dp,
    height: Dp,
    posterWidth: Dp,
) {
    val imageUrlService = LocalImageUrlService.current
    val data = item.data
    val backdropCandidates =
        remember(
            item.id,
            data.imageTags,
            data.backdropImageTags,
            data.parentThumbItemId,
            data.parentBackdropImageTags,
        ) {
            buildBackdropCandidateUrls(
                item = item,
                imageUrlService = imageUrlService,
                fillWidth = EXPANDED_BACKDROP_FILL_WIDTH,
            )
        }
    val context = LocalContext.current
    val logoRequest =
        remember(item.id, data.imageTags) {
            expandedLogoUrl(item, imageUrlService)?.let { logoRequest(context, it).newBuilder().crossfade(EXPANDED_FADE_MS).build() }
        }
    val meta =
        remember(item.id) {
            cardMeta(
                year = data.productionYear,
                communityRating = data.communityRating,
                criticRating = data.criticRating,
                runTimeTicks = data.runTimeTicks,
                officialRating = data.officialRating,
            )
        }
    val genres = remember(item.id) { data.genres?.take(3)?.joinToString(" · ") }
    val scrim =
        remember {
            Brush.verticalGradient(
                0f to Color.Transparent,
                .35f to Color.Black.copy(alpha = .25f),
                1f to Color.Black.copy(alpha = .9f),
            )
        }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(AioTokens.Gray900),
    ) {
        // The poster is already in the memory cache: it fills the card at once instead of a black box,
        // and the backdrop covers it as soon as it loads
        ResilientCardImage(
            candidates = rememberPosterCandidates(item, height),
            width = posterWidth,
            height = height,
            modifier = Modifier.fillMaxSize(),
        )
        ResilientCardImage(
            candidates = backdropCandidates,
            width = width,
            height = height,
            crossfadeMillis = EXPANDED_FADE_MS,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(scrim),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(px(4), Alignment.Bottom),
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = px(18), vertical = px(16)),
        ) {
            var logoFailed by remember(logoRequest) { mutableStateOf(false) }
            if (logoRequest != null && !logoFailed) {
                AsyncImage(
                    model = logoRequest,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomStart,
                    onError = { logoFailed = true },
                    modifier =
                        Modifier
                            .padding(bottom = px(6))
                            .fillMaxWidth(.6f)
                            .height(height * .26f),
                )
            } else {
                Text(
                    text = item.title ?: item.name.orEmpty(),
                    fontSize = pxSp(20),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = px(6)),
                )
            }
            if (meta.isNotEmpty()) {
                Text(text = meta, fontSize = pxSp(12), color = Color.White.copy(alpha = .9f), maxLines = 1)
            }
            genres?.takeIf { it.isNotEmpty() }?.let {
                Text(text = it, fontSize = pxSp(12), color = Color.White.copy(alpha = .7f), maxLines = 1)
            }
            data.overview?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    fontSize = pxSp(12),
                    lineHeight = pxSp(17),
                    color = Color.White.copy(alpha = .85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    // Overview set apart from the meta lines above
                    modifier = Modifier.padding(top = px(6)),
                )
            }
        }
        // Same watched check as the poster, so it doesn't disappear when the card expands
        val playPercent = data.userData?.playedPercentage ?: 0.0
        if (data.userData?.played == true && (playPercent <= 0 || playPercent >= 100)) {
            AioWatchedMark()
        }
        AioProgressBar(playPercent)
    }
}



@Composable
private fun BoxScope.NameFallback(name: String?) {
    Text(
        text = name.orEmpty(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.titleMedium,
        modifier =
            Modifier
                .align(Alignment.Center)
                .padding(px(12)),
    )
}

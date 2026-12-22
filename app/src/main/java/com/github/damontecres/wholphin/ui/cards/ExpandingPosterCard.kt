package com.github.damontecres.wholphin.ui.cards

import org.jellyfin.sdk.model.api.BaseItemDto
import androidx.compose.foundation.layout.Spacer
import java.util.Locale
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.res.stringResource
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.main.italianGenre
import com.github.damontecres.wholphin.ui.detail.movie.aioDuration
import kotlinx.coroutines.awaitCancellation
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.theme.AioTokens
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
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
    // Plain posters only: the soft white ring and a slight scale of the Favourites grid, instead of the beige ring
    softFocus: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    var expanded by remember(item?.id) { mutableStateOf(false) }
    if (focused && expandable && item != null) {
        LaunchedEffect(item.id) {
            try {
                delay(EXPAND_DELAY_MS)
                expanded = true
                awaitCancellation()
            } finally {
                expanded = false
            }
        }
    }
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
    val needsPlacement = !pushNeighbors && overlaySpan == null
    val rootMod =
        modifier
            .zIndex(if (expanded) 1f else 0f)
            .then(
                if (needsPlacement) {
                    Modifier.onPlaced { coordinates ->
                        slotLeftPx = coordinates.positionInParent().x
                        parentWidthPx = coordinates.parentLayoutCoordinates?.size?.width?.toFloat() ?: 0f
                    }
                } else {
                    Modifier
                },
            )

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val handleClick = remember { { currentOnClick() } }
    val handleLongClick = remember { { currentOnLongClick() } }
    val handleFocusChanged = remember { { nowFocused: Boolean -> focused = nowFocused } }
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
                onFocusChanged = handleFocusChanged,
                onClick = handleClick,
                onLongClick = handleLongClick,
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
                softFocus = softFocus,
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
            onFocusChanged = handleFocusChanged,
            onClick = handleClick,
            onLongClick = handleLongClick,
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
            softFocus = softFocus,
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
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    offsetXProvider: () -> Int,
    inline: Boolean,
    softFocus: Boolean,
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
            FlatTvCard(
                onClick = onClick,
                onLongClick = onLongClick,
                shape = shape,
                containerColor = if (expanded) Color.Transparent else AioTokens.Gray900,
                showFocusedBorder = !expanded,
                focusedBorderColor = if (softFocus) AioTokens.ExpandedCardBorder else AioTokens.Ring,
                focusedBorderWidth = if (softFocus) AioTokens.ExpandedCardBorderWidth else px(3),
                focusedScale = if (softFocus) 1.04f else 1f,
                onFocusChanged = onFocusChanged,
                modifier = Modifier.fillMaxSize(),
            ) {
                // Kept under the expanded card too, so the poster is still there when focus leaves (no reload flash)
                Box(modifier = Modifier.size(posterWidth, cardHeight)) {
                    PosterContent(item, posterWidth, cardHeight)
                    // poster-card-shade: bg-black/20 while focused
                    AioFocusShade(visible = focused && !expanded, alpha = .2f)
                }
            }
            if (expanded && item != null) {
                ExpandedCardOverlay(
                    item = item,
                    onDisk = onDisk,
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
        // Title and the title's own data. The artwork stays clean: ♥ and ✓ are in the texts, at the right of
        // "year · ★ score" on the poster, and before the score (centred on the two lines) on the expanded card
        val score = data?.communityRating?.takeIf { it > 0f && expanded }
        val favorite = showFavorite && data?.userData?.isFavorite == true
        val watched = isFullyWatched(data)
        val footerFavorite = expanded && favorite
        val footerWatched = expanded && watched
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = textMod.fillMaxWidth(),
        ) {
            Column(Modifier.weight(1f)) {
                // poster-card-text: text-sm font-medium, then text-xs muted
                Text(
                    text = item?.title ?: item?.name.orEmpty(),
                    fontSize = pxSp(14),
                    fontWeight = FontWeight.Medium,
                    color = AioTokens.Foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = px(2)),
                )
                PosterInfoLine(data, expanded, favorite = favorite && !expanded, watched = watched && !expanded)
            }
            if (score != null || footerFavorite || footerWatched) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(px(9)),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = px(10), end = px(4)),
                ) {
                    AioStatusIcons(favorite = footerFavorite, watched = footerWatched, heartSize = px(16), spacing = px(9))
                    score?.let {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(px(4)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = "★", fontSize = pxSp(15), color = ScoreYellow)
                            Text(
                                text = remember(it) { String.format(Locale.ROOT, "%.1f", it) },
                                fontSize = pxSp(15),
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * "2025 · ★ 7.3", then ♥ ✓ at the right; expanded only the year, the score and the marks move to the right of the
 * texts
 */
@Composable
private fun PosterInfoLine(
    data: BaseItemDto?,
    expanded: Boolean,
    favorite: Boolean,
    watched: Boolean,
) {
    val year = data?.productionYear
    val score = data?.communityRating?.takeIf { it > 0f && !expanded }
    val infoText =
        remember(year, score) {
            if (year == null && score == null) {
                null
            } else {
                buildAnnotatedString {
                    if (year != null) {
                        withStyle(SpanStyle(color = AioTokens.Muted)) {
                            append(year.toString())
                        }
                    }
                    if (score != null) {
                        if (year != null) {
                            withStyle(SpanStyle(color = AioTokens.Muted)) {
                                append(" · ")
                            }
                        }
                        withStyle(SpanStyle(color = ScoreYellow)) {
                            append("★ ")
                        }
                        withStyle(SpanStyle(color = AioTokens.Foreground)) {
                            append(String.format(Locale.ROOT, "%.1f", score))
                        }
                    }
                }
            }
        }
    // Always drawn, also empty: every card keeps the same height
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(px(18))
                .padding(horizontal = px(2)),
    ) {
        if (infoText != null) {
            Text(
                text = infoText,
                fontSize = pxSp(12),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (favorite || watched) {
            AioStatusIcons(
                favorite = favorite,
                watched = watched,
                heartSize = px(14),
                spacing = px(5),
                modifier = Modifier.padding(start = px(6)),
            )
        }
    }
}

private val NoOverlayOffset: () -> Int = { 0 }

private val ScoreYellow = Color(0xFFFACC15)

// Expanded card: padding of the text block
private val ExpandedContentPadding = px(16)

/** Played to the end: a partly watched item shows its progress bar instead */
private fun isFullyWatched(data: BaseItemDto?): Boolean {
    val playPercent = data?.userData?.playedPercentage ?: 0.0
    return data?.userData?.played == true && (playPercent <= 0 || playPercent >= 100)
}


private const val EXPAND_DELAY_MS = 380L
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
private fun ExpandedCardOverlay(
    item: BaseItem,
    onDisk: Boolean,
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
                .border(AioTokens.ExpandedCardBorderWidth, AioTokens.ExpandedCardBorder, shape)
                .testTag("expanded_poster_overlay"),
    ) {
        ExpandedContent(item, onDisk, wideWidth, cardHeight, posterWidth)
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
) {
    val candidates = rememberPosterCandidates(item, height)
    val playPercent = item?.data?.userData?.playedPercentage ?: 0.0
    Box(modifier = Modifier.fillMaxSize()) {
        ResilientCardImage(
            candidates = candidates,
            width = width,
            height = height,
            modifier = Modifier.fillMaxSize(),
            fallback = { NameFallback(item?.name) },
        )
        AioProgressBar(playPercent)
    }
}

@Composable
private fun ExpandedContent(
    item: BaseItem,
    onDisk: Boolean,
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
    val enableAnimations = LocalInterfaceCustomization.current.enableAnimations
    val logoRequest =
        remember(item.id, data.imageTags, enableAnimations) {
            expandedLogoUrl(item, imageUrlService)?.let { url ->
                logoRequest(context, url)
                    .newBuilder()
                    .apply { if (enableAnimations) crossfade(EXPANDED_FADE_MS) }
                    .build()
            }
        }
    // 1h 36m · [PG] · "Su disco": the year is under the card, with the title
    val duration = remember(item.id) { aioDuration(data.runTimeTicks) }
    val rating = data.officialRating?.takeIf { it.isNotBlank() }
    val genres = remember(item.id) { data.genres?.take(3)?.joinToString(" · ", transform = ::italianGenre) }
    // Two scrims: from the bottom up to ~62% of the height, and from the left edge to ~58% of the width, so logo,
    // meta and overview are readable while the right side of the backdrop stays bright
    val bottomScrim =
        remember {
            Brush.verticalGradient(
                .38f to Color.Transparent,
                .7f to Color.Black.copy(alpha = .6f),
                1f to Color.Black.copy(alpha = .92f),
            )
        }
    val leftScrim =
        remember {
            Brush.horizontalGradient(
                0f to Color.Black.copy(alpha = .6f),
                .58f to Color.Transparent,
            )
        }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(AioTokens.Gray900),
    ) {
        // Poster stays mounted underneath in PosterCardColumn; only decode the backdrop here
        ResilientCardImage(
            candidates = backdropCandidates,
            width = width,
            height = height,
            crossfadeMillis = if (enableAnimations) EXPANDED_FADE_MS else 0,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(leftScrim)
                    .background(bottomScrim),
        )
        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(ExpandedContentPadding),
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
                            .padding(bottom = px(10))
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
                    modifier = Modifier.padding(bottom = px(10)),
                )
            }
            val metaColor = Color.White.copy(alpha = .9f)
            if (duration != null || rating != null || onDisk) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(px(6)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    var parts = 0

                    @Composable
                    fun Dot() {
                        if (parts++ > 0) Text(text = "·", fontSize = pxSp(12), color = metaColor)
                    }
                    duration?.let {
                        Dot()
                        Text(text = it, fontSize = pxSp(12), color = metaColor, maxLines = 1)
                    }
                    rating?.let {
                        Dot()
                        AioRatingBox(it, fontSize = pxSp(10.5))
                    }
                    if (onDisk) {
                        Dot()
                        Icon(
                            AioIcons.HddLine,
                            contentDescription = null,
                            tint = AioTokens.Brand,
                            modifier = Modifier.size(px(14)),
                        )
                        Text(
                            text = stringResource(R.string.on_disk),
                            fontSize = pxSp(12),
                            fontWeight = FontWeight.Medium,
                            color = AioTokens.Brand,
                            maxLines = 1,
                        )
                    }
                }
            }
            genres?.takeIf { it.isNotEmpty() }?.let {
                // Lighter than the line above and close to it: one meta block
                Text(
                    text = it,
                    fontSize = pxSp(12),
                    color = Color.White.copy(alpha = .68f),
                    maxLines = 1,
                    modifier = Modifier.padding(top = px(3)),
                )
            }
            data.overview?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    fontSize = pxSp(12),
                    lineHeight = pxSp(17),
                    color = Color.White.copy(alpha = .85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    // Overview set apart from the meta block above
                    modifier = Modifier.padding(top = px(9)),
                )
            }
        }
        // No status marks on the artwork: ♥ and ✓ are under the card, next to the score
        AioProgressBar(data.userData?.playedPercentage ?: 0.0)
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

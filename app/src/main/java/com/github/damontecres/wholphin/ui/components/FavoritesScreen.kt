@file:OptIn(ExperimentalCoilApi::class)

package com.github.damontecres.wholphin.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.useExistingImageAsPlaceholder
import coil3.request.ImageRequest
import coil3.request.transitionFactory
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.CrossFadeFactory
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.AioRatingBox
import com.github.damontecres.wholphin.ui.cards.ExpandingPosterCard
import com.github.damontecres.wholphin.ui.detail.movie.AioOnDiskInline
import com.github.damontecres.wholphin.ui.detail.movie.AioWatchedInline
import com.github.damontecres.wholphin.ui.detail.movie.HeroTextStyle
import com.github.damontecres.wholphin.ui.detail.movie.aioDuration
import com.github.damontecres.wholphin.ui.detail.movie.bleedHorizontally
import com.github.damontecres.wholphin.ui.explore.ExploreSort
import com.github.damontecres.wholphin.ui.main.HomeMediaFilter
import com.github.damontecres.wholphin.ui.main.HomeMediaFilterBar
import com.github.damontecres.wholphin.ui.main.NigiroDimens
import com.github.damontecres.wholphin.ui.main.isOnDisk
import com.github.damontecres.wholphin.ui.theme.AioTokens
import com.github.damontecres.wholphin.ui.theme.colors.NigiroPalette
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/**
 * Favourites in two bands: on top a preview of the focused title over its backdrop (with the header and the
 * filters), below a grid of uniform 2:3 posters. With a few titles nothing is left as an empty black page, and with
 * dozens the grid scrolls under the fixed preview.
 */
@Composable
internal fun FavoritesScreen(
    title: String,
    items: List<BaseItem?>,
    seasonCounts: Map<java.util.UUID, Int>,
    filter: HomeMediaFilter,
    onSelectFilter: (HomeMediaFilter) -> Unit,
    sortOptions: List<ExploreSort>,
    sort: ExploreSort,
    onSelectSort: (ExploreSort) -> Unit,
    onClickItem: (Int, BaseItem) -> Unit,
    onLongClickItem: (Int, BaseItem) -> Unit,
    firstFocusRequester: FocusRequester,
    filterFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bandHeight = maxHeight * PreviewBandFraction
        val overviewMaxWidth = maxWidth * .58f

        // The focused poster drives the preview; it stays on the last one while the focus is in the header
        var focusedIndex by remember { mutableIntStateOf(0) }
        LaunchedEffect(filter, sort) { focusedIndex = 0 }
        val focusedItem = items.getOrNull(focusedIndex) ?: items.firstOrNull()
        // A short debounce: moving fast across the grid doesn't flash every backdrop on the way
        var previewItem by remember { mutableStateOf(focusedItem) }
        LaunchedEffect(focusedItem?.id) {
            if (previewItem != null && focusedItem != null) delay(PREVIEW_DEBOUNCE_MS)
            previewItem = focusedItem
        }

        val background = MaterialTheme.colorScheme.background
        PreviewBackdrop(
            item = previewItem,
            background = background,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(bandHeight)
                    .bleedHorizontally(NigiroDimens.HeroBleedStart, NigiroDimens.HeroBleedEnd),
        )

        // Header on top of the band, the preview texts at its bottom
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(bandHeight)
                    .padding(start = NigiroDimens.ContentStart, end = NigiroDimens.ContentEnd, top = 20.dp, bottom = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text =
                        buildAnnotatedString {
                            append(title)
                            withStyle(SpanStyle(color = NigiroPalette.Text.copy(alpha = .4f), fontWeight = FontWeight.Normal)) {
                                append("  ·  ${items.size}")
                            }
                        },
                    style = NigiroDimens.RowTitle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                    color = NigiroPalette.Text,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    HomeMediaFilterBar(
                        selectedFilter = filter,
                        onSelectFilter = onSelectFilter,
                        firstButtonFocusRequester = filterFocusRequester,
                    )
                    ExploreSortButton(options = sortOptions, selected = sort, onSelect = onSelectSort)
                }
            }
            Spacer(Modifier.weight(1f))
            previewItem?.let { PreviewTexts(it, seasonCounts[it.id], overviewMaxWidth) }
        }

        // Grid: under the band, scrolling on its own while the preview stays put
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = bandHeight),
        ) {
            if (items.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_results),
                    color = NigiroPalette.TextMuted,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                PosterGrid(
                    items = items,
                    onFocusIndex = { focusedIndex = it },
                    onClickItem = onClickItem,
                    onLongClickItem = onLongClickItem,
                    firstFocusRequester = firstFocusRequester,
                )
            }
        }
    }
}

@Composable
private fun PreviewBackdrop(
    item: BaseItem?,
    background: Color,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val imageUrlService = LocalImageUrlService.current
    val request =
        remember(item?.id) {
            item
                ?.let { imageUrlService.getItemImageUrl(it, ImageType.BACKDROP, fillWidth = 1280) }
                ?.let {
                    ImageRequest
                        .Builder(context)
                        .data(it)
                        .size(1280, 720)
                        .useExistingImageAsPlaceholder(true)
                        .transitionFactory(CrossFadeFactory(PREVIEW_CROSSFADE_MS.milliseconds))
                        .build()
                }
        }
    // Bottom: solid exactly where the grid starts; left: behind the texts; top: behind the header
    val bottomShade =
        remember(background) {
            Brush.verticalGradient(.3f to background.copy(alpha = 0f), .72f to background.copy(alpha = .72f), 1f to background)
        }
    val sideShade =
        remember(background) {
            Brush.horizontalGradient(0f to background.copy(alpha = .92f), .36f to background.copy(alpha = .7f), .64f to Color.Transparent)
        }
    val topShade =
        remember(background) {
            Brush.verticalGradient(0f to background.copy(alpha = .55f), .32f to Color.Transparent)
        }
    Box(modifier = modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // Wide band: keep the upper-middle of the backdrop, where faces usually are
                alignment = BiasAlignment(.6f, -.35f),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(Modifier.fillMaxSize().background(sideShade).background(topShade).background(bottomShade))
    }
}

@Composable
private fun PreviewTexts(
    item: BaseItem,
    seasonCount: Int?,
    overviewMaxWidth: androidx.compose.ui.unit.Dp,
) {
    val imageUrlService = LocalImageUrlService.current
    val logoUrl =
        remember(item.id) {
            item
                .takeIf { it.data.imageTags?.containsKey(ImageType.LOGO) == true }
                ?.let { imageUrlService.getItemImageUrl(it, ImageType.LOGO, fillWidth = 620, fillHeight = 160) }
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var logoFailed by remember(logoUrl) { mutableStateOf(false) }
        if (logoUrl != null && !logoFailed) {
            AsyncImage(
                model = logoUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomStart,
                onError = { logoFailed = true },
                modifier = Modifier.size(width = 300.dp, height = 72.dp),
            )
        } else {
            Text(
                text = item.title ?: item.name.orEmpty(),
                fontSize = 30.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = HeroTextStyle,
            )
        }
        PreviewMeta(item, seasonCount)
        item.data.overview?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                color = AioTokens.Gray300,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = HeroTextStyle,
                modifier = Modifier.widthIn(max = overviewMaxWidth),
            )
        }
    }
}

/** `2013 · [TV-MA] · 3 stagioni · ★ 8.5 · ✓ Visto · Su disco`: no ♥, every title here is a favourite */
@Composable
private fun PreviewMeta(
    item: BaseItem,
    seasonCount: Int?,
) {
    val data = item.data
    val parts =
        remember(item.id, data.userData?.played, seasonCount) {
            val length =
                if (data.type == BaseItemKind.SERIES) {
                    seasonCount?.let { if (it == 1) "1 stagione" else "$it stagioni" }
                } else {
                    aioDuration(data.runTimeTicks)
                }
            listOfNotNull(
                data.productionYear?.toString(),
                data.officialRating?.takeIf { it.isNotBlank() }?.let { "r:$it" },
                length,
                data.communityRating?.takeIf { it > 0f }?.let { "s:" + String.format(Locale.ROOT, "%.1f", it) },
            )
        }
    val watched = data.userData?.played == true
    val onDisk = remember(item.id) { item.isOnDisk() }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        var drawn = 0
        val separator = @Composable { if (drawn++ > 0) Text(text = "•", fontSize = 14.sp, color = Color(0xFF5A5A5A)) }
        parts.forEach { part ->
            separator()
            val value = part.substringAfter(':')
            when {
                part.startsWith("r:") -> AioRatingBox(value, fontSize = 12.sp, color = AioTokens.Foreground)
                part.startsWith("s:") ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(AioIcons.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(text = value, fontSize = 14.sp, color = AioTokens.Foreground, style = HeroTextStyle)
                    }
                else -> Text(text = part, fontSize = 14.sp, color = AioTokens.Foreground, maxLines = 1, style = HeroTextStyle)
            }
        }
        if (watched) {
            separator()
            AioWatchedInline(watchedOn = null)
        }
        if (onDisk) {
            separator()
            AioOnDiskInline()
        }
    }
}

/** Uniform 2:3 posters (no expanded card), footer `anno · ★` with only the ✓ on the right */
@Composable
private fun PosterGrid(
    items: List<BaseItem?>,
    onFocusIndex: (Int) -> Unit,
    onClickItem: (Int, BaseItem) -> Unit,
    onLongClickItem: (Int, BaseItem) -> Unit,
    firstFocusRequester: FocusRequester,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // The page margins are inside the grid's padding, so the focused poster's scale isn't clipped at the edges
        val width = maxWidth - NigiroDimens.ContentStart - NigiroDimens.ContentEnd
        val columns = ((width + NigiroDimens.CardGap) / (MinPosterWidth + NigiroDimens.CardGap)).toInt().coerceIn(5, 6)
        val cardWidth = (width - NigiroDimens.CardGap * (columns - 1)) / columns
        val cardHeight = cardWidth / AspectRatios.TALL
        val state = rememberLazyGridState()
        val scrolled by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0 } }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = state,
            horizontalArrangement = Arrangement.spacedBy(NigiroDimens.CardGap),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding =
                PaddingValues(
                    start = NigiroDimens.ContentStart,
                    end = NigiroDimens.ContentEnd,
                    top = 10.dp,
                    bottom = 48.dp,
                ),
            modifier =
                Modifier
                    .fillMaxSize()
                    .focusRestorer()
                    // Scrolled rows fade under the preview instead of being cut by a hard line
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (scrolled) {
                            val fade = 28.dp.toPx() / size.height
                            drawRect(
                                Brush.verticalGradient(0f to Color.Transparent, fade to Color.Black),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
        ) {
            items(items.size, key = { items[it]?.id ?: it }, contentType = { "poster" }) { index ->
                val item = items[index]
                ExpandingPosterCard(
                    item = item,
                    onClick = { item?.let { onClickItem(index, it) } },
                    onLongClick = { item?.let { onLongClickItem(index, it) } },
                    cardHeight = cardHeight,
                    onDisk = item?.isOnDisk() == true,
                    expandable = false,
                    showFavorite = false,
                    softFocus = true,
                    modifier =
                        (if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier)
                            .onFocusChanged { if (it.isFocused) onFocusIndex(index) },
                )
            }
        }
    }
}

private const val PreviewBandFraction = .44f
private const val PREVIEW_DEBOUNCE_MS = 150L
private const val PREVIEW_CROSSFADE_MS = 280
private val MinPosterWidth = 118.dp

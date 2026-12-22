@file:OptIn(ExperimentalCoilApi::class)

package com.github.damontecres.wholphin.ui.main

import androidx.compose.ui.focus.focusProperties
import com.github.damontecres.wholphin.launcher.LauncherHelper
import com.github.damontecres.wholphin.ui.cards.AioRatingBox
import com.github.damontecres.wholphin.ui.components.LauncherClock
import com.github.damontecres.wholphin.ui.detail.movie.aioDuration
import org.jellyfin.sdk.model.api.BaseItemKind
import com.github.damontecres.wholphin.ui.theme.px
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.theme.pxSp
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.useExistingImageAsPlaceholder
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.bitmapConfig
import coil3.request.transitionFactory
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.RemoteHeroConfig
import com.github.damontecres.wholphin.ui.CrossFadeFactory
import com.github.damontecres.wholphin.ui.cards.buttonScale
import com.github.damontecres.wholphin.ui.cards.noButtonGlow
import com.github.damontecres.wholphin.ui.theme.AioTokens
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun HomeHeroBanner(
    slides: List<HeroSlide>,
    config: RemoteHeroConfig,
    watchFocusRequester: FocusRequester,
    onPlay: (BaseItem) -> Unit,
    onDetails: (BaseItem) -> Unit,
    onToggleFavorite: (BaseItem, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    // While scrolling or out of view the slides don't advance
    isPaused: () -> Boolean = { false },
) {
    if (slides.isEmpty()) return

    // Saveable so the hero doesn't restart from the first slide after scrolling it out of view
    var currentIndex by rememberSaveable(slides.size) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, slides.lastIndex)
    val slide = slides[safeIndex]

    var isHeroFocused by remember { mutableStateOf(false) }
    val settingsFocusRequester = remember { FocusRequester() }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isResumed = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val currentIsPaused by rememberUpdatedState(isPaused)

    LaunchedEffect(slides.size, config.enabled, config.intervalMs, isHeroFocused, isResumed) {
        if (config.enabled && slides.size > 1 && !isHeroFocused && isResumed) {
            val interval = config.intervalMs.coerceAtLeast(3_000L)
            snapshotFlow { currentIsPaused() }.collectLatest { paused ->
                if (!paused) {
                    while (true) {
                        delay(interval)
                        currentIndex = (currentIndex + 1) % slides.size
                    }
                }
            }
        }
    }

    val background = MaterialTheme.colorScheme.background

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(NigiroDimens.AioHeroHeight)
                .onFocusChanged { focusState ->
                    isHeroFocused = focusState.hasFocus
                },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            if (!slide.backdropUrl.isNullOrBlank()) {
                val context = LocalContext.current
                val enableAnimations = LocalInterfaceCustomization.current.enableAnimations
                // Remembered so that recompositions (eg focus entering the hero) don't restart the load & fade
                val request =
                    remember(context, slide.backdropUrl, config.crossfadeMs, enableAnimations) {
                        ImageRequest
                            .Builder(context)
                            .data(slide.backdropUrl)
                            // 720p RGB_565 cuts texture bandwidth/RAM in half on the 330 dp opaque hero
                            .size(1280, 720)
                            .bitmapConfig(Bitmap.Config.RGB_565)
                            // ~4 MB per slide: ten slides would push every Home poster out of Coil's memory cache.
                            // The slide on screen stays in the hero's layer, the others come back from the disk cache
                            .memoryCachePolicy(CachePolicy.DISABLED)
                            .useExistingImageAsPlaceholder(true)
                            .apply {
                                if (enableAnimations) {
                                    transitionFactory(
                                        CrossFadeFactory(config.crossfadeMs.coerceIn(100, 700).milliseconds),
                                    )
                                }
                            }.build()
                    }
                AsyncImage(
                    model = request,
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopEnd,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Single node drawing side + bottom gradient; bottom shade skips the top 30% transparent band
            Spacer(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val sideShade =
                                Brush.horizontalGradient(
                                    0f to background,
                                    0.35f to background.copy(alpha = 0.7f),
                                    1f to background.copy(alpha = 0f),
                                    startX = 0f,
                                    endX = size.width,
                                )
                            val bottomTop = size.height * 0.30f
                            val bottomHeight = size.height - bottomTop
                            val bottomShade =
                                Brush.verticalGradient(
                                    0f to background.copy(alpha = 0f),
                                    0.54f to background.copy(alpha = 0.65f),
                                    1f to background,
                                    startY = bottomTop,
                                    endY = size.height,
                                )
                            onDrawBehind {
                                drawRect(brush = sideShade)
                                drawRect(
                                    brush = bottomShade,
                                    topLeft = Offset(0f, bottomTop),
                                    size = Size(size.width, bottomHeight),
                                )
                            }
                        },
            )
        }

        // Part of the hero, so it scrolls away with it instead of covering the rows
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 20.dp, end = NigiroDimens.ContentEnd + NigiroDimens.HeroBleedEnd),
        ) {
            val context = LocalContext.current
            HeroButton(
                primary = false,
                onClick = { LauncherHelper.openSystemSettings(context) },
                contentPadding = PaddingValues(0.dp),
                modifier =
                    Modifier
                        .width(px(40))
                        .focusRequester(settingsFocusRequester)
                        // Far from the other buttons: without these, focus would skip them for the rows below
                        .focusProperties {
                            down = watchFocusRequester
                            left = watchFocusRequester
                        },
            ) {
                Icon(
                    imageVector = AioIcons.Cog,
                    contentDescription = stringResource(R.string.launcher_tv_settings),
                    modifier = Modifier.size(px(20)),
                )
            }
            LauncherClock()
        }

        // hero-content: balanced bottom-left stack for 330 dp hero above Continue Watching
        Column(
            verticalArrangement = Arrangement.spacedBy(px(14), Alignment.Bottom),
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = NigiroDimens.ContentStart + NigiroDimens.HeroBleedStart,
                        end = NigiroDimens.ContentEnd + NigiroDimens.HeroBleedEnd,
                        bottom = 22.dp,
                    ),
        ) {
            var logoFailed by remember(slide.logoUrl) { mutableStateOf(false) }
            if (!slide.logoUrl.isNullOrBlank() && !logoFailed) {
                val context = LocalContext.current
                val logoRequest =
                    remember(context, slide.logoUrl) {
                        ImageRequest
                            .Builder(context)
                            .data(slide.logoUrl)
                            .size(640, 220)
                            .build()
                    }
                // Taller than AIOStreams' hero-logo so square and vertical logos read from the sofa; wide ones stay
                // bounded by the width
                AsyncImage(
                    model = logoRequest,
                    contentDescription = slide.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomStart,
                    onError = { logoFailed = true },
                    modifier = Modifier.size(width = HeroLogoMaxWidth, height = HeroLogoMaxHeight),
                )
            } else {
                // hero-title: 2-line fallback title when no logo image is available
                Text(
                    text = slide.title,
                    fontSize = pxSp(28),
                    lineHeight = pxSp(34),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(px(560)),
                )
            }
            HeroMeta(slide)
            if (!slide.overview.isNullOrBlank()) {
                // hero-overview: max-w-2xl text-gray-300, 2 lines
                Text(
                    text = slide.overview,
                    fontSize = pxSp(15),
                    lineHeight = pxSp(21),
                    color = AioTokens.Gray300,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(px(560)),
                )
            }
            // hero-actions: wider than AIOStreams' gap-2, the focused button grows by 6%
            Row(
                horizontalArrangement = Arrangement.spacedBy(px(16)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroButton(
                    primary = true,
                    onClick = { onPlay(slide.item) },
                    modifier =
                        Modifier
                            .focusRequester(watchFocusRequester)
                            .focusProperties { up = settingsFocusRequester },
                ) {
                    Icon(
                        imageVector = AioIcons.Play,
                        contentDescription = null,
                        modifier = Modifier.size(px(20)),
                    )
                    Spacer(Modifier.width(px(8)))
                    Text(text = stringResource(R.string.play), fontWeight = FontWeight.SemiBold, fontSize = pxSp(14))
                }
                HeroButton(
                    primary = false,
                    onClick = { onDetails(slide.item) },
                    modifier =
                        Modifier.focusProperties { up = settingsFocusRequester }.onPreviewKeyEvent { event ->
                            // Right on the last button shows the next slide
                            if (slides.size > 1 &&
                                event.type == KeyEventType.KeyDown &&
                                event.key == Key.DirectionRight
                            ) {
                                currentIndex = (safeIndex + 1) % slides.size
                                true
                            } else {
                                false
                            }
                        },
                ) {
                    Icon(
                        imageVector = AioIcons.Info,
                        contentDescription = null,
                        modifier = Modifier.size(px(20)),
                    )
                    Spacer(Modifier.width(px(8)))
                    Text(text = stringResource(R.string.hero_more_info), fontWeight = FontWeight.SemiBold, fontSize = pxSp(14))
                }
            }
        }

        // hero-dots: absolute bottom-6 right-4, gap-1.5; h-1.5 rounded-full, current w-6 white, others w-1.5 white/40
        if (slides.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(px(6)),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 26.dp, end = px(16) + NigiroDimens.HeroBleedEnd),
            ) {
                repeat(slides.size) { idx ->
                    val active = idx == safeIndex
                    Box(
                        modifier =
                            Modifier
                                .size(width = if (active) px(24) else px(6), height = px(6))
                                .clip(RoundedCornerShape(50))
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.4f)),
                    )
                }
            }
        }
    }
}

private val HeroLogoMaxWidth = 320.dp
private val HeroLogoMaxHeight = 104.dp

/**
 * hero-meta: one line, parts separated by a gray-500 "•": year, [age rating], runtime or seasons, ★ score, genres.
 * No watched/favorite/on-disk state: the hero stays essential.
 */
@Composable
private fun HeroMeta(slide: HeroSlide) {
    val data = slide.item.data
    val parts =
        remember(slide) {
            val length =
                if (data.type == BaseItemKind.SERIES) {
                    slide.seasonCount?.let { if (it == 1) "1 stagione" else "$it stagioni" }
                } else {
                    aioDuration(data.runTimeTicks)
                }
            listOfNotNull(
                slide.yearText,
                data.officialRating?.takeIf { it.isNotBlank() }?.let { "r:$it" },
                length,
                data.communityRating?.takeIf { it > 0f }?.let { "★ " + String.format(java.util.Locale.ROOT, "%.1f", it) },
                data.genres?.take(3)?.takeIf { it.isNotEmpty() }?.joinToString(", ", transform = ::italianGenre),
            )
        }
    if (parts.isEmpty()) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(px(10)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        parts.forEachIndexed { index, part ->
            if (index > 0) {
                Text(text = "•", fontSize = pxSp(14), color = Color(0xFF5A5A5A))
            }
            if (part.startsWith("r:")) {
                AioRatingBox(part.removePrefix("r:"), fontSize = pxSp(12), color = AioTokens.Foreground)
            } else if (part.startsWith("★ ")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AioIcons.Star,
                        contentDescription = null,
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(px(16)),
                    )
                    Spacer(Modifier.width(px(4)))
                    Text(text = part.removePrefix("★ "), fontSize = pxSp(14), color = AioTokens.Foreground)
                }
            } else {
                Text(
                    text = part,
                    fontSize = pxSp(14),
                    color = AioTokens.Foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * AIOStreams Button, size md (h-10), rounded-full. On the TV only the focused button is white with black text (and a
 * little larger): with play always white, focus on another button was hard to see. Unfocused, play is a frosted
 * pill and the rest take the details page's dark translucent fill, with no border.
 */
@Composable
private fun HeroButton(
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = px(16)),
    content: @Composable RowScope.() -> Unit,
) {
    val pill = RoundedCornerShape(50)
    val container = if (primary) Color.White.copy(alpha = 0.18f) else AioTokens.ControlFill
    Button(
        onClick = onClick,
        shape = ButtonDefaults.shape(pill),
        colors =
            ButtonDefaults.colors(
                containerColor = container,
                contentColor = Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = Color.Black,
                pressedContainerColor = Color.White,
                pressedContentColor = Color.Black,
            ),
        border =
            ButtonDefaults.border(
                border = Border.None,
                focusedBorder = Border.None,
            ),
        scale = buttonScale(focusedScale = 1.06f),
        glow = noButtonGlow(),
        contentPadding = contentPadding,
        modifier = modifier.height(px(40)),
    ) {
        // The button has a fixed height, so the content has to fill it to be centered
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxHeight(),
            content = content,
        )
    }
}

private fun runtimeText(item: BaseItem): String? {
    val minutes = (item.data.runTimeTicks ?: return null) / 600_000_000L
    if (minutes <= 0) return null
    val hours = minutes / 60
    val rest = minutes % 60
    return if (hours > 0) "$hours h $rest min" else "$rest min"
}

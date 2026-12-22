package com.github.damontecres.wholphin.ui.cards

import android.graphics.Bitmap
import coil3.request.bitmapConfig
import coil3.request.crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.network.HttpException
import coil3.request.ImageRequest
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.logCoilError
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageFormat
import org.jellyfin.sdk.model.api.ImageType
import kotlin.math.roundToInt

private val PERMANENT_HTTP_CODES = setOf(400, 401, 403, 404, 410)
private val RETRY_DELAYS_MS = longArrayOf(600L, 1800L)

internal fun isPermanentImageError(throwable: Throwable?): Boolean =
    throwable is HttpException && throwable.response.code in PERMANENT_HTTP_CODES

internal fun buildPosterCandidateUrls(
    item: BaseItem?,
    imageUrlService: ImageUrlService,
    fillHeight: Int,
): List<String> {
    if (item == null) return emptyList()
    val data = item.data
    val tags = data.imageTags.orEmpty()
    val hasPrimary =
        ImageType.PRIMARY in tags ||
            (item.useSeriesForPrimary && !data.seriesPrimaryImageTag.isNullOrBlank())
    val hasThumb = ImageType.THUMB in tags || data.parentThumbItemId != null
    val hasBackdrop =
        !data.backdropImageTags.isNullOrEmpty() ||
            !data.parentBackdropImageTags.isNullOrEmpty()

    val urls = LinkedHashSet<String>()
    item.imageUrlOverride?.takeIf { it.isNotBlank() }?.let { urls.add(it) }

    fun addPrimaryFormats() {
        imageUrlService
            .getItemImageUrl(item, ImageType.PRIMARY, fillHeight = fillHeight, format = ImageFormat.WEBP)
            ?.let { urls.add(it) }
        imageUrlService
            .getItemImageUrl(item, ImageType.PRIMARY, fillHeight = fillHeight, format = null)
            ?.let { urls.add(it) }
    }

    if (hasPrimary || (!hasThumb && !hasBackdrop)) {
        addPrimaryFormats()
    }
    if (hasThumb) {
        imageUrlService
            .getItemImageUrl(item, ImageType.THUMB, fillHeight = fillHeight, format = ImageFormat.WEBP)
            ?.let { urls.add(it) }
        imageUrlService
            .getItemImageUrl(item, ImageType.THUMB, fillHeight = fillHeight, format = null)
            ?.let { urls.add(it) }
    }
    if (hasBackdrop) {
        imageUrlService
            .getItemImageUrl(item, ImageType.BACKDROP, fillHeight = fillHeight, format = ImageFormat.WEBP)
            ?.let { urls.add(it) }
        imageUrlService
            .getItemImageUrl(item, ImageType.BACKDROP, fillHeight = fillHeight, format = null)
            ?.let { urls.add(it) }
    }
    if (!hasPrimary && (hasThumb || hasBackdrop)) {
        imageUrlService
            .getItemImageUrl(item, ImageType.PRIMARY, fillHeight = fillHeight, format = ImageFormat.WEBP)
            ?.let { urls.add(it) }
    }
    return urls.toList()
}

internal fun buildBackdropCandidateUrls(
    item: BaseItem?,
    imageUrlService: ImageUrlService,
    fillWidth: Int,
): List<String> {
    if (item == null) return emptyList()
    val data = item.data
    val tags = data.imageTags.orEmpty()
    val hasThumb = ImageType.THUMB in tags || data.parentThumbItemId != null
    val urls = LinkedHashSet<String>()
    imageUrlService
        .getItemImageUrl(item, ImageType.BACKDROP, fillWidth = fillWidth, format = ImageFormat.WEBP)
        ?.let { urls.add(it) }
    imageUrlService
        .getItemImageUrl(item, ImageType.BACKDROP, fillWidth = fillWidth, format = null)
        ?.let { urls.add(it) }
    if (hasThumb) {
        imageUrlService
            .getItemImageUrl(item, ImageType.THUMB, fillWidth = fillWidth, format = ImageFormat.WEBP)
            ?.let { urls.add(it) }
    }
    imageUrlService
        .getItemImageUrl(item, ImageType.PRIMARY, fillWidth = fillWidth, format = ImageFormat.WEBP)
        ?.let { urls.add(it) }
    imageUrlService
        .getItemImageUrl(item, ImageType.PRIMARY, fillWidth = fillWidth, format = null)
        ?.let { urls.add(it) }
    return urls.toList()
}

internal fun buildContinueWatchingCandidateUrls(
    item: BaseItem?,
    imageUrlService: ImageUrlService,
    fillWidth: Int,
): List<String> {
    if (item == null) return emptyList()
    val data = item.data
    val tags = data.imageTags.orEmpty()
    val isEpisode = item.type == BaseItemKind.EPISODE
    val hasThumb = ImageType.THUMB in tags || data.parentThumbItemId != null

    val urls = LinkedHashSet<String>()
    if (isEpisode && ImageType.PRIMARY in tags) {
        imageUrlService
            .getItemImageUrl(
                item,
                ImageType.PRIMARY,
                fillWidth = fillWidth,
                useSeriesForPrimary = false,
                format = ImageFormat.WEBP,
            )?.let { urls.add(it) }
        imageUrlService
            .getItemImageUrl(
                item,
                ImageType.PRIMARY,
                fillWidth = fillWidth,
                useSeriesForPrimary = false,
                format = null,
            )?.let { urls.add(it) }
    }
    if (hasThumb) {
        imageUrlService
            .getItemImageUrl(item, ImageType.THUMB, fillWidth = fillWidth, format = ImageFormat.WEBP)
            ?.let { urls.add(it) }
        imageUrlService
            .getItemImageUrl(item, ImageType.THUMB, fillWidth = fillWidth, format = null)
            ?.let { urls.add(it) }
    }
    imageUrlService
        .getItemImageUrl(item, ImageType.BACKDROP, fillWidth = fillWidth, format = ImageFormat.WEBP)
        ?.let { urls.add(it) }
    imageUrlService
        .getItemImageUrl(item, ImageType.BACKDROP, fillWidth = fillWidth, format = null)
        ?.let { urls.add(it) }
    imageUrlService
        .getItemImageUrl(item, ImageType.PRIMARY, fillWidth = fillWidth, format = ImageFormat.WEBP)
        ?.let { urls.add(it) }
    return urls.toList()
}

/**
 * Displays a card image from ordered candidate URLs, retrying transient network/server errors with backoff
 * and falling back through secondary image formats/types before rendering [fallback].
 */
@Composable
internal fun ResilientCardImage(
    candidates: List<String>,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
    // Fade-in when the image comes from disk or network; images already in memory show at once
    crossfadeMillis: Int = 0,
    opaque: Boolean = true,
    fallback: @Composable BoxScope.() -> Unit = {},
) {
    var candidateIndex by remember(candidates) { mutableIntStateOf(0) }
    var retryAttempt by remember(candidates) { mutableIntStateOf(0) }
    var pendingRetry by remember(candidates) { mutableStateOf(false) }
    var exhausted by remember(candidates) { mutableStateOf(false) }

    LaunchedEffect(pendingRetry, candidates) {
        if (pendingRetry) {
            val delayMs = RETRY_DELAYS_MS[retryAttempt.coerceIn(0, RETRY_DELAYS_MS.lastIndex)]
            delay(delayMs)
            retryAttempt += 1
            pendingRetry = false
        }
    }

    if (candidates.isEmpty() || exhausted) {
        Box(modifier = modifier, content = fallback)
        return
    }

    val currentUrl = candidates[candidateIndex.coerceIn(0, candidates.lastIndex)]
    val context = LocalContext.current
    val density = LocalDensity.current
    val wPx = with(density) { width.toPx() }.roundToInt().coerceAtLeast(1)
    val hPx = with(density) { height.toPx() }.roundToInt().coerceAtLeast(1)
    val request =
        remember(context, currentUrl, wPx, hPx, crossfadeMillis, opaque) {
            ImageRequest
                .Builder(context)
                .data(currentUrl)
                .size(wPx, hPx)
                .apply {
                    if (opaque) bitmapConfig(Bitmap.Config.RGB_565)
                    if (crossfadeMillis > 0) crossfade(crossfadeMillis)
                }.build()
        }

    key(currentUrl, retryAttempt) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = contentScale,
            alpha = alpha,
            onError = { state ->
                logCoilError(currentUrl, state.result)
                if (pendingRetry) return@AsyncImage
                if (!isPermanentImageError(state.result.throwable) && retryAttempt < RETRY_DELAYS_MS.size) {
                    pendingRetry = true
                } else if (candidateIndex + 1 < candidates.size) {
                    candidateIndex += 1
                    retryAttempt = 0
                } else {
                    exhausted = true
                }
            },
            modifier = modifier.fillMaxSize(),
        )
    }
}

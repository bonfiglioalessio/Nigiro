package com.github.damontecres.wholphin.ui.detail.movie

import com.github.damontecres.wholphin.ui.cards.AioWatchedBadge
import com.github.damontecres.wholphin.ui.theme.px
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.FaGlyph
import com.github.damontecres.wholphin.ui.theme.pxSp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.Person
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.cards.noButtonGlow
import com.github.damontecres.wholphin.ui.theme.AioTokens
import com.github.damontecres.wholphin.ui.FontAwesome
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.PersonKind
import java.util.Locale
import kotlin.time.Duration

/*
 * The movie page of the AIOStreams app (packages/web/src/pages/item.tsx, components/people.tsx,
 * components/overview.tsx, ui button/badge variants), written for Compose on a 960x540 dp TV screen.
 */

private val DetailPosterShape = RoundedCornerShape(AioTokens.RadiusXl)
private val DetailRadiusShape = RoundedCornerShape(AioTokens.Radius)
private val DetailPillShape = RoundedCornerShape(50)

/**
 * item-backdrop (lg): top 85vh, image right-aligned within 2.6x its height and faded in over its first 12rem,
 * side shade from-background via-background/60 at 40%, bottom 3/4 from-background via-background/70
 */
@Composable
fun AioDetailBackdrop(
    movie: BaseItem,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val imageUrlService = LocalImageUrlService.current
    val context = LocalContext.current
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val height = screenHeight * .85f
    val request =
        remember(movie.id) {
            imageUrlService.getItemImageUrl(movie, ImageType.BACKDROP, fillWidth = 1920)?.let {
                ImageRequest
                    .Builder(context)
                    .data(it)
                    .size(1920, 1080)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .build()
            }
        } ?: return
    // mask-image linear-gradient(to right, transparent, black 12rem) on the frame
    val leftFade =
        remember(background) {
            Brush.horizontalGradient(0f to background, 0.15f to background.copy(alpha = 0f))
        }
    val sideShade =
        remember(background) {
            Brush.horizontalGradient(
                0f to background,
                0.4f to background.copy(alpha = 0.6f),
                1f to background.copy(alpha = 0f),
            )
        }
    // bottom: h-3/4 from-background via-background/70 to-transparent
    val bottomShade =
        remember(background) {
            Brush.verticalGradient(
                0.25f to background.copy(alpha = 0f),
                0.625f to background.copy(alpha = 0.7f),
                1f to background,
            )
        }
    // Image and shades composed once into an offscreen layer: scrolling the page only moves
    // (translationY) one cached texture instead of redrawing the image and three gradients
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(height)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(sideShade)
                    drawRect(bottomShade)
                },
    ) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .fillMaxHeight()
                    .widthIn(max = height * 2.6f)
                    .fillMaxWidth()
                    .drawWithContent {
                        drawContent()
                        drawRect(leftFade)
                    },
        )
    }
}

/** item-poster: lg:w-56 aspect-[2/3] rounded-xl ring-1 ring-white/10 */
@Composable
fun AioPoster(
    movie: BaseItem,
    modifier: Modifier = Modifier,
) {
    val imageUrlService = LocalImageUrlService.current
    val context = LocalContext.current
    val request =
        remember(movie.id) {
            imageUrlService.getItemImageUrl(movie, ImageType.PRIMARY, fillWidth = 384)?.let {
                ImageRequest
                    .Builder(context)
                    .data(it)
                    .size(384, 576)
                    .build()
            }
        }
    val shape = DetailPosterShape
    Box(
        modifier =
            modifier
                .width(px(224))
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(AioTokens.Gray900)
                .border(px(1), Color.White.copy(alpha = .1f), shape),
    ) {
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** item-logo (lg:max-h-32, max-w min(26rem, 85%)) or item-title (lg:text-5xl bold) */
@Composable
fun AioTitle(
    movie: BaseItem,
    showLogo: Boolean,
) {
    val imageUrlService = LocalImageUrlService.current
    val logoUrl =
        remember(movie.id, showLogo) {
            movie
                .takeIf { showLogo && it.data.imageTags?.containsKey(ImageType.LOGO) == true }
                ?.let { imageUrlService.getItemImageUrl(it, ImageType.LOGO, fillWidth = 832, fillHeight = 192) }
        }
    var logoFailed by remember(logoUrl) { mutableStateOf(false) }
    if (logoUrl != null && !logoFailed) {
        AsyncImage(
            model = logoUrl,
            contentDescription = movie.name,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomStart,
            onError = { logoFailed = true },
            modifier = Modifier.size(width = px(416), height = px(128)),
        )
    } else {
        Text(
            text = movie.title ?: movie.name.orEmpty(),
            fontSize = pxSp(48),
            lineHeight = pxSp(52),
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** item-tagline: text-base italic text-gray-300 */
@Composable
fun AioTagline(text: String) {
    Text(text = text, fontSize = pxSp(16), fontStyle = FontStyle.Italic, color = AioTokens.Gray300)
}

private val WatchedDayThisYear = java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)
private val WatchedDayOtherYear = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

/** "3 dic", or "3 dic 2024" for another year: when the item was last played (the server sends UTC) */
fun watchedDay(lastPlayed: java.time.LocalDateTime): String {
    val day =
        lastPlayed
            .atZone(java.time.ZoneOffset.UTC)
            .withZoneSameInstant(java.time.ZoneId.systemDefault())
            .toLocalDate()
    return (if (day.year == java.time.LocalDate.now().year) WatchedDayThisYear else WatchedDayOtherYear).format(day)
}

/** "2h 35m" like the AIOStreams duration() */
fun aioDuration(runTimeTicks: Long?): String? {
    val minutes = (runTimeTicks ?: return null) / 600_000_000L
    if (minutes <= 0) return null
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0L -> "${m}m"
        m == 0L -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

/** item-meta: year • [age rating box] • runtime • ★ score (• 🍅 critics), text-sm text-gray-200 */
@Composable
fun AioMetaRow(movie: BaseItem) {
    val data = movie.data
    val year = data.productionYear?.toString()
    val ageRating = data.officialRating?.takeIf { it.isNotBlank() }
    val position = data.userData?.playbackPositionTicks ?: 0L
    val runtimeTicks = data.runTimeTicks
    val left =
        if (position > 0 && runtimeTicks != null && runtimeTicks > position) aioDuration(runtimeTicks - position) else null
    val timeLeft = left?.let { stringResource(R.string.time_left, it) }
    val runtime =
        remember(runtimeTicks, timeLeft) { aioDuration(runtimeTicks)?.let { rt -> timeLeft?.let { "$rt · $it" } ?: rt } }
    val watchedOn = remember(data.userData?.lastPlayedDate) { data.userData?.lastPlayedDate?.let(::watchedDay) }
    val score = data.communityRating?.takeIf { it > 0f }?.let { String.format(Locale.ROOT, "%.1f", it) }
    val critics = data.criticRating?.takeIf { it > 0f }?.let { "\uD83C\uDF45 ${it.toInt()}%" }
    val watched = data.userData?.played == true
    val count = listOfNotNull(year, ageRating, runtime, score, critics).size
    if (count == 0 && !watched) return
    var drawn = 0
    @Composable
    fun Separator() {
        if (drawn++ > 0) Text(text = "•", fontSize = pxSp(14), color = Color(0xFF5A5A5A))
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(px(10)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // First thing in the row, in the accent colour: watched must read at a glance
        if (watched) AioWatchedBadge(detail = watchedOn)
        year?.let {
            Separator()
            MetaText(it)
        }
        ageRating?.let {
            Separator()
            Text(
                text = it,
                fontSize = pxSp(12),
                color = AioTokens.Foreground,
                modifier =
                    Modifier
                        .border(px(1), Color.White.copy(alpha = .3f), RoundedCornerShape(px(4)))
                        .padding(horizontal = px(6), vertical = px(1)),
            )
        }
        runtime?.let {
            Separator()
            MetaText(it)
        }
        score?.let {
            Separator()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AioIcons.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(px(16)))
                Spacer(Modifier.width(px(4)))
                MetaText(it)
            }
        }
        critics?.let {
            Separator()
            MetaText(it)
        }
    }
}

@Composable
private fun MetaText(text: String) {
    Text(text = text, fontSize = pxSp(14), color = AioTokens.Foreground, maxLines = 1)
}

/** item-genres: Badge intent white size md (h-6 px-2 text-xs semibold tracking-wide rounded-full, gray border) */
@Composable
fun AioGenres(genres: List<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(px(6))) {
        genres.take(4).forEach { genre ->
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .height(px(24))
                        .clip(DetailPillShape)
                        .background(Color(0xFF1C1C1C).copy(alpha = .1f))
                        .border(px(1), Color(0xFF5A5A5A).copy(alpha = .4f), DetailPillShape)
                        .padding(horizontal = px(8)),
            ) {
                Text(
                    text = genre,
                    fontSize = pxSp(12),
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = .3.sp,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

/** overview: text-base leading-relaxed text-gray-300, at most 4 lines, "More" (muted, medium) to open it all */
@Composable
fun AioOverview(
    overview: String,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onMore,
        interactionSource = interaction,
        shape = ClickableSurfaceDefaults.shape(DetailRadiusShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = Color.White.copy(alpha = .06f),
                contentColor = AioTokens.Gray300,
                focusedContentColor = Color.White,
            ),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(AioTokens.RingWidth, AioTokens.Ring), shape = DetailRadiusShape),
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = modifier,
    ) {
        // "More" floats at the end of the last line, over a fade so the clipped text runs under it
        val background = androidx.tv.material3.MaterialTheme.colorScheme.background
        var cut by remember(overview) { mutableStateOf(false) }
        Box(modifier = Modifier.padding(horizontal = px(4), vertical = px(2))) {
            Text(
                text = overview,
                onTextLayout = { cut = it.hasVisualOverflow },
                fontSize = pxSp(16),
                lineHeight = pxSp(24),
                maxLines = 4,
                overflow = TextOverflow.Clip,
            )
            if (cut) Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.BottomEnd),
            ) {
                Box(
                    Modifier
                        .width(px(48))
                        .height(px(24))
                        .background(Brush.horizontalGradient(listOf(background.copy(alpha = 0f), background))),
                )
                Text(
                    text = stringResource(R.string.more),
                    fontSize = pxSp(16),
                    lineHeight = pxSp(24),
                    fontWeight = FontWeight.Medium,
                    color = AioTokens.Muted,
                    modifier =
                        Modifier
                            .background(background)
                            .padding(start = px(4)),
                )
            }
        }
    }
}

/**
 * Button size md (h-10 px-4 text-sm font-medium) rounded-full. Only the focused button is white with black text (and a
 * little larger), so focus is clear on the TV; unfocused, the "white" one is a frosted pill and the rest are outlined.
 */
@Composable
fun AioPillButton(
    white: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val pill = DetailPillShape
    val container = if (white) Color.White.copy(alpha = .18f) else Color.Transparent
    val contentColor = if (white) Color.White else AioTokens.Gray300
    Button(
        onClick = onClick,
        shape = ButtonDefaults.shape(pill),
        colors =
            ButtonDefaults.colors(
                containerColor = container,
                contentColor = contentColor,
                focusedContainerColor = Color.White,
                focusedContentColor = Color.Black,
                pressedContainerColor = Color.White,
                pressedContentColor = Color.Black,
            ),
        border =
            ButtonDefaults.border(
                border =
                    Border(
                        BorderStroke(px(1), if (white) Color.Transparent else Color(0xFF8F8F8F).copy(alpha = .35f)),
                        shape = pill,
                    ),
                focusedBorder = Border(BorderStroke(px(1), Color.Transparent), shape = pill),
            ),
        scale = ButtonDefaults.scale(focusedScale = 1.06f),
        glow = noButtonGlow(),
        contentPadding = PaddingValues(horizontal = px(16)),
        modifier = modifier.height(px(40)),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxHeight(),
            content = content,
        )
    }
}

/** IconButton size md (40x40, icon text-2xl) rounded-full, "gray-subtle" or an active intent */
@Composable
fun AioIconButton(
    icon: ImageVector?,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeTint: Color? = null,
    // Active state as a solid disc (activeTint background, dark icon) instead of a faint tinted one
    activeFilled: Boolean = false,
    // A FontAwesome glyph instead of [icon], for icons the bundled Material set lacks (eg shuffle)
    glyph: String? = null,
) {
    val circle = CircleShape
    val filled = activeFilled && activeTint != null
    val tint = if (filled) AioTokens.OnBrand else activeTint ?: Color(0xFFE1E1E1)
    val container =
        when {
            filled -> activeTint!!
            else -> activeTint?.copy(alpha = .12f) ?: Color.White.copy(alpha = .1f)
        }
    Button(
        onClick = onClick,
        shape = ButtonDefaults.shape(circle),
        colors =
            ButtonDefaults.colors(
                containerColor = container,
                contentColor = tint,
                focusedContainerColor = if (filled) activeTint!! else activeTint?.copy(alpha = .2f) ?: Color.White.copy(alpha = .2f),
                focusedContentColor = if (filled) AioTokens.OnBrand else activeTint ?: Color.White,
                pressedContainerColor = container,
                pressedContentColor = tint,
            ),
        border =
            ButtonDefaults.border(
                focusedBorder = Border(BorderStroke(AioTokens.RingWidth, AioTokens.Ring), shape = circle),
            ),
        scale = ButtonDefaults.scale(focusedScale = 1f),
        glow = noButtonGlow(),
        contentPadding = PaddingValues(px(0)),
        modifier = modifier.size(px(40)),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (glyph != null) {
                FaGlyph(text = glyph, fontFamily = FontAwesome, fontSize = pxSp(18), lineHeight = pxSp(18))
            } else if (icon != null) {
                Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(px(22)))
            }
        }
    }
}

/** item-actions: Play/Resume (+ restart), Trailer, watched, favourite, more */
@Composable
fun AioActions(
    resumePosition: Duration,
    watched: Boolean,
    favorite: Boolean,
    hasTrailer: Boolean,
    onPlay: (Duration) -> Unit,
    onTrailer: () -> Unit,
    onWatched: () -> Unit,
    onFavorite: () -> Unit,
    onMore: () -> Unit,
    playFocusRequester: FocusRequester,
    onButtonFocused: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusMod = Modifier.onFocusChanged { if (it.isFocused) onButtonFocused() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(px(16)),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        val resuming = resumePosition > Duration.ZERO
        AioPillButton(
            white = true,
            onClick = { onPlay(resumePosition) },
            modifier = focusMod.focusRequester(playFocusRequester),
        ) {
            Icon(AioIcons.Play, contentDescription = null, modifier = Modifier.size(px(20)))
            Spacer(Modifier.width(px(8)))
            Text(
                text = if (resuming) stringResource(R.string.resume_from, clock(resumePosition)) else stringResource(R.string.play),
                fontSize = pxSp(14),
                fontWeight = FontWeight.Medium,
            )
        }
        if (resuming) {
            AioIconButton(
                icon = AioIcons.Refresh,
                contentDescription = stringResource(R.string.restart),
                onClick = { onPlay(Duration.ZERO) },
                modifier = focusMod,
            )
        }
        if (hasTrailer) {
            AioPillButton(white = false, onClick = onTrailer, modifier = focusMod) {
                // BiMoviePlay: the FontAwesome film glyph bundled with the app
                FaGlyph(text = stringResource(R.string.fa_film), fontFamily = FontAwesome, fontSize = pxSp(15))
                Spacer(Modifier.width(px(8)))
                Text(text = "Trailer", fontSize = pxSp(14), fontWeight = FontWeight.Medium)
            }
        }
        AioIconButton(
            icon = AioIcons.Check,
            contentDescription = stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched),
            onClick = onWatched,
            // Solid accent disc when watched, so the state is obvious next to the plain buttons
            activeTint = if (watched) AioTokens.Brand else null,
            activeFilled = watched,
            modifier = focusMod,
        )
        AioIconButton(
            icon = if (favorite) AioIcons.HeartFilled else AioIcons.Heart,
            contentDescription = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
            onClick = onFavorite,
            // alert-subtle when a favourite
            activeTint = if (favorite) Color(0xFFFCA5A5) else null,
            modifier = focusMod,
        )
        AioIconButton(
            icon = AioIcons.MoreVertical,
            contentDescription = stringResource(R.string.more),
            onClick = onMore,
            modifier = focusMod,
        )
    }
}

/** section-title: text-xl font-semibold */
@Composable
fun AioSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = pxSp(20),
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        modifier = modifier,
    )
}

/** A crew member with every job they held, like the AIOStreams CastAndCrew */
data class AioPersonEntry(
    val person: Person,
    val detail: String?,
)

fun crewEntries(
    crew: List<Person>,
    jobName: (PersonKind) -> String,
): List<AioPersonEntry> =
    crew
        .groupBy { it.id }
        .map { (_, roles) ->
            AioPersonEntry(roles.first(), roles.map { jobName(it.type) }.distinct().joinToString(" "))
        }

/** MediaRow of person-cards: 120 dp wide, size-24 round photo with ring, name and role text-xs centered */
@Composable
fun AioPeopleRow(
    title: String,
    people: List<AioPersonEntry>,
    onClick: (Person) -> Unit,
    onLongClick: (Int, Person) -> Unit,
    contentStart: Dp,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(px(16)), modifier = modifier) {
        AioSectionTitle(title, Modifier.padding(start = contentStart))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(px(0)),
            contentPadding = PaddingValues(start = contentStart, end = px(32)),
        ) {
            itemsIndexed(people.take(40), key = { i, e -> "${e.person.id}_$i" }) { index, entry ->
                AioPersonCard(entry, onClick = { onClick(entry.person) }, onLongClick = { onLongClick(index, entry.person) })
            }
        }
    }
}

@Composable
private fun AioPersonCard(
    entry: AioPersonEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = interaction,
        shape = ClickableSurfaceDefaults.shape(DetailPosterShape),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                contentColor = Color.White,
                focusedContentColor = Color.White,
            ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        modifier = Modifier.width(px(120)),
    ) {
        val focused by interaction.collectIsFocusedAsState()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = px(6), vertical = px(4)),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(px(96))
                        .clip(CircleShape)
                        .background(AioTokens.Gray900)
                        .border(
                            if (focused) px(3) else px(1),
                            if (focused) AioTokens.Ring else Color.White.copy(alpha = .1f),
                            CircleShape,
                        ),
            ) {
                // The initials sit under the photo: they show while it loads and stay when it can't be loaded
                // (a person with an image tag whose file is missing gave an empty circle)
                Text(
                    text = initials(entry.person.name.orEmpty()),
                    fontSize = pxSp(18),
                    fontWeight = FontWeight.SemiBold,
                    color = AioTokens.Muted,
                )
                if (entry.person.imageUrl != null) {
                    AsyncImage(
                        model = entry.person.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                    )
                }
            }
            Spacer(Modifier.height(px(8)))
            Text(
                text = entry.person.name.orEmpty(),
                fontSize = pxSp(12),
                lineHeight = pxSp(16),
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            entry.detail?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    fontSize = pxSp(12),
                    lineHeight = pxSp(16),
                    color = AioTokens.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun initials(name: String): String =
    name
        .split(' ')
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

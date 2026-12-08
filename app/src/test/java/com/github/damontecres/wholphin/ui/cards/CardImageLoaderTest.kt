package com.github.damontecres.wholphin.ui.cards

import coil3.network.HttpException
import coil3.network.NetworkResponse
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.api.operations.ImageApi
import org.jellyfin.sdk.model.UUID
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class CardImageLoaderTest {
    private val mockApiClient = mockk<ApiClient>()
    private val imageUrlService = ImageUrlService(mockApiClient)

    private val itemId = UUID.randomUUID()
    private val seriesId = UUID.randomUUID()

    @Before
    fun setup() {
        every { mockApiClient.baseUrl } returns "http://localhost"
        every { mockApiClient.createUrl(any(), any(), any(), any()) } answers { callOriginal() }
        every { mockApiClient.imageApi } returns ImageApi(mockApiClient)
    }

    private fun httpError(code: Int): HttpException = HttpException(NetworkResponse(code = code))

    @Test
    fun `isPermanentImageError treats client missing errors as permanent and server or network timeouts as transient`() {
        assertTrue(isPermanentImageError(httpError(400)))
        assertTrue(isPermanentImageError(httpError(401)))
        assertTrue(isPermanentImageError(httpError(403)))
        assertTrue(isPermanentImageError(httpError(404)))
        assertTrue(isPermanentImageError(httpError(410)))

        assertFalse(isPermanentImageError(httpError(429)))
        assertFalse(isPermanentImageError(httpError(500)))
        assertFalse(isPermanentImageError(httpError(502)))
        assertFalse(isPermanentImageError(httpError(503)))
        assertFalse(isPermanentImageError(SocketTimeoutException("timeout")))
        assertFalse(isPermanentImageError(IOException("reset")))
        assertFalse(isPermanentImageError(null))
    }

    @Test
    fun `buildPosterCandidateUrls returns empty list for null item`() {
        assertEquals(emptyList<String>(), buildPosterCandidateUrls(null, imageUrlService, fillHeight = 284))
    }

    @Test
    fun `buildPosterCandidateUrls orders primary webp, primary original, then backdrop`() {
        val item =
            BaseItem(
                BaseItemDto(
                    id = itemId,
                    type = BaseItemKind.MOVIE,
                    imageTags = mapOf(ImageType.PRIMARY to "p1"),
                    backdropImageTags = listOf("b1"),
                ),
            )

        val urls = buildPosterCandidateUrls(item, imageUrlService, fillHeight = 284)

        assertEquals(4, urls.size)
        assertTrue(urls[0].contains("/Images/Primary") && urls[0].contains("format=Webp"))
        assertTrue(urls[1].contains("/Images/Primary") && !urls[1].contains("format="))
        assertTrue(urls[2].contains("/Images/Backdrop") && urls[2].contains("format=Webp"))
        assertTrue(urls[3].contains("/Images/Backdrop") && !urls[3].contains("format="))
        assertEquals(urls.size, urls.toSet().size)
    }

    @Test
    fun `buildPosterCandidateUrls puts backdrop first when primary tag is missing`() {
        val item =
            BaseItem(
                BaseItemDto(
                    id = itemId,
                    type = BaseItemKind.MOVIE,
                    imageTags = emptyMap(),
                    backdropImageTags = listOf("b1"),
                ),
            )

        val urls = buildPosterCandidateUrls(item, imageUrlService, fillHeight = 284)

        assertTrue(urls.isNotEmpty())
        assertTrue(urls[0].contains("/Images/Backdrop") && urls[0].contains("format=Webp"))
        assertTrue(urls[1].contains("/Images/Backdrop") && !urls[1].contains("format="))
        assertTrue(urls.last().contains("/Images/Primary"))
    }

    @Test
    fun `buildPosterCandidateUrls puts imageUrlOverride first and preserves fallbacks`() {
        val item =
            BaseItem(
                data =
                    BaseItemDto(
                        id = itemId,
                        type = BaseItemKind.MOVIE,
                        imageTags = mapOf(ImageType.PRIMARY to "p1"),
                    ),
                imageUrlOverride = "https://cdn.example.com/custom.webp",
            )

        val urls = buildPosterCandidateUrls(item, imageUrlService, fillHeight = 284)

        assertEquals("https://cdn.example.com/custom.webp", urls.first())
        assertTrue(urls.any { it.contains("/Images/Primary") })
    }

    @Test
    fun `buildBackdropCandidateUrls falls back from backdrop to primary`() {
        val noBackdrop =
            BaseItem(
                BaseItemDto(
                    id = itemId,
                    type = BaseItemKind.MOVIE,
                    imageTags = mapOf(ImageType.PRIMARY to "p1"),
                    backdropImageTags = emptyList(),
                ),
            )

        val urls = buildBackdropCandidateUrls(noBackdrop, imageUrlService, fillWidth = 640)

        assertEquals(2, urls.size)
        assertTrue(urls[0].contains("/Images/Primary") && urls[0].contains("format=Webp"))
        assertTrue(urls[1].contains("/Images/Primary") && !urls[1].contains("format="))

        val withBackdrop =
            BaseItem(
                BaseItemDto(
                    id = itemId,
                    type = BaseItemKind.MOVIE,
                    imageTags = mapOf(ImageType.PRIMARY to "p1"),
                    backdropImageTags = listOf("b1"),
                ),
            )

        val backdropUrls = buildBackdropCandidateUrls(withBackdrop, imageUrlService, fillWidth = 640)
        assertTrue(backdropUrls[0].contains("/Images/Backdrop") && backdropUrls[0].contains("format=Webp"))
        assertTrue(backdropUrls[1].contains("/Images/Backdrop") && !backdropUrls[1].contains("format="))
        assertTrue(backdropUrls.any { it.contains("/Images/Primary") })
    }

    @Test
    fun `buildContinueWatchingCandidateUrls handles episode primary and movie thumb priorities`() {
        val episode =
            BaseItem(
                data =
                    BaseItemDto(
                        id = itemId,
                        type = BaseItemKind.EPISODE,
                        seriesId = seriesId,
                        imageTags = mapOf(ImageType.PRIMARY to "ep1"),
                        seriesPrimaryImageTag = "seriesP1",
                        parentBackdropImageTags = listOf("seriesB1"),
                    ),
                useSeriesForPrimary = true,
            )

        val epUrls = buildContinueWatchingCandidateUrls(episode, imageUrlService, fillWidth = 340)
        assertTrue(epUrls[0].contains("/Items/$itemId/Images/Primary") && epUrls[0].contains("format=Webp"))
        assertTrue(epUrls[1].contains("/Items/$itemId/Images/Primary") && !epUrls[1].contains("format="))
        assertTrue(epUrls.any { it.contains("/Items/$seriesId/Images/Backdrop") })
        assertTrue(epUrls.any { it.contains("/Items/$seriesId/Images/Primary") })

        val movieWithThumb =
            BaseItem(
                BaseItemDto(
                    id = itemId,
                    type = BaseItemKind.MOVIE,
                    imageTags = mapOf(ImageType.PRIMARY to "p1", ImageType.THUMB to "t1"),
                    backdropImageTags = listOf("b1"),
                ),
            )

        val movieUrls = buildContinueWatchingCandidateUrls(movieWithThumb, imageUrlService, fillWidth = 340)
        assertTrue(movieUrls[0].contains("/Images/Thumb") && movieUrls[0].contains("format=Webp"))
        assertTrue(movieUrls[1].contains("/Images/Thumb") && !movieUrls[1].contains("format="))
        assertTrue(movieUrls.any { it.contains("/Images/Backdrop") })
        assertTrue(movieUrls.any { it.contains("/Images/Primary") })
    }
}

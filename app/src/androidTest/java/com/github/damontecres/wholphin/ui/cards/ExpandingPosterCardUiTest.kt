package com.github.damontecres.wholphin.ui.cards

import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.services.ImageUrlService
import com.github.damontecres.wholphin.ui.LocalImageUrlService
import com.github.damontecres.wholphin.ui.main.NigiroDimens
import com.github.damontecres.wholphin.ui.theme.AioTokens
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs

class ExpandingPosterCardUiTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun movieItem(
        title: String,
        overview: String,
        year: Int = 2025,
    ): BaseItem =
        BaseItem(
            BaseItemDto(
                id = UUID.randomUUID(),
                type = BaseItemKind.MOVIE,
                name = title,
                productionYear = year,
                communityRating = 8.2f,
                runTimeTicks = 7200L * 10_000_000L,
                genres = listOf("Azione", "Sci-Fi"),
                overview = overview,
            ),
        )

    private fun maybeCaptureScreenshot(name: String) {
        val args = InstrumentationRegistry.getArguments()
        if (args.getString("captureScreenshots") != "true") return
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val outFile = File(instrumentation.targetContext.cacheDir, "$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        bitmap.recycle()
    }

    private fun assertDpEquals(
        expected: Dp,
        actual: Dp,
        tolerance: Dp = 1.dp,
        label: String,
    ) {
        assertTrue(
            "$label expected ~$expected, got $actual",
            abs(expected.value - actual.value) <= tolerance.value,
        )
    }

    @Test
    fun immediateOverlayExpansionHasZeroLayoutShiftAndClampsWithinViewport() {
        val regularItems =
            (1..6).map { i ->
                movieItem(
                    title = "Film $i",
                    overview = "Trama del film $i molto interessante",
                    year = 2020 + i,
                )
            }
        val rankedItems =
            (1..6).map { i ->
                movieItem(
                    title = "Top $i",
                    overview = "Trama del titolo Top $i molto interessante",
                    year = 2020 + i,
                )
            }
        val firstFocus = FocusRequester()
        val imageUrlService = mockk<ImageUrlService>(relaxed = true)

        composeTestRule.setContent {
            WholphinTheme {
                CompositionLocalProvider(LocalImageUrlService provides imageUrlService) {
                    val modifier = remember { Modifier }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(NigiroDimens.SectionGap),
                        modifier =
                            modifier
                                .fillMaxSize()
                                .background(AioTokens.Background)
                                .padding(top = 24.dp),
                    ) {
                        ItemRow(
                            title = "In Evidenza",
                            items = regularItems,
                            onClickItem = { _, _ -> },
                            onLongClickItem = { _, _ -> },
                            horizontalPadding = NigiroDimens.CardGap,
                            contentStartPadding = NigiroDimens.ContentStart,
                            titleStartPadding = NigiroDimens.ContentStart,
                            titleStyle = NigiroDimens.RowTitle,
                            titleGap = NigiroDimens.TitleGap,
                            cardContent = { index, item, cardMod, onClick, onLongClick ->
                                ExpandingPosterCard(
                                    item = item,
                                    onClick = onClick,
                                    onLongClick = onLongClick,
                                    cardHeight = NigiroDimens.PosterHeight,
                                    // Overlay mode (fixed-column grids): rows push their neighbors instead
                                    pushNeighbors = false,
                                    modifier =
                                        cardMod
                                            .testTag("card_$index")
                                            .then(if (index == 0) Modifier.focusRequester(firstFocus) else Modifier),
                                )
                            },
                        )
                        ItemRow(
                            title = "Top 10 Italia",
                            items = rankedItems,
                            onClickItem = { _, _ -> },
                            onLongClickItem = { _, _ -> },
                            horizontalPadding = NigiroDimens.CardGap,
                            contentStartPadding = NigiroDimens.ContentStart,
                            titleStartPadding = NigiroDimens.ContentStart,
                            titleStyle = NigiroDimens.RowTitle,
                            titleGap = NigiroDimens.TitleGap,
                            cardContent = { index, item, cardMod, onClick, onLongClick ->
                                ExpandingPosterCard(
                                    item = item,
                                    onClick = onClick,
                                    onLongClick = onLongClick,
                                    cardHeight = NigiroDimens.PosterHeight,
                                    rank = index + 1,
                                    pushNeighbors = false,
                                    modifier = cardMod.testTag("ranked_$index"),
                                )
                            },
                        )
                    }
                }
            }
        }

        composeTestRule.runOnIdle { firstFocus.requestFocus() }
        composeTestRule.waitForIdle()

        val rootBounds = composeTestRule.onRoot().getUnclippedBoundsInRoot()

        // Immediately expanded on focus with zero delay
        composeTestRule.onNodeWithText("Trama del film 1 molto interessante").assertExists()
        composeTestRule.onNodeWithTag("expanded_poster_overlay").assertExists()

        val initialBounds = (0 until 6).map { composeTestRule.onNodeWithTag("card_$it").getUnclippedBoundsInRoot() }
        val expectedSlotWidth = initialBounds[0].right - initialBounds[0].left
        val expectedGap = initialBounds[1].left - initialBounds[0].right
        maybeCaptureScreenshot("shot_card0")

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        for (step in 1 until 6) {
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
            composeTestRule.waitForIdle()

            // Single-step focus progression and immediate overlay expansion
            composeTestRule.onNodeWithText("Trama del film ${step + 1} molto interessante").assertExists()
            composeTestRule.onNodeWithText("Trama del film $step molto interessante").assertDoesNotExist()

            val currentBounds = (0 until 6).map { composeTestRule.onNodeWithTag("card_$it").getUnclippedBoundsInRoot() }
            // Check every card keeps exact poster slot width and spacing (no layout shift)
            for (k in 0 until 6) {
                val width = currentBounds[k].right - currentBounds[k].left
                assertDpEquals(expectedSlotWidth, width, label = "card_$k width at step $step")
                assertDpEquals(initialBounds[k].left, currentBounds[k].left, label = "card_$k left at step $step")
                assertDpEquals(initialBounds[k].right, currentBounds[k].right, label = "card_$k right at step $step")
                if (k < 5) {
                    val gap = currentBounds[k + 1].left - currentBounds[k].right
                    assertDpEquals(expectedGap, gap, label = "gap $k->${k + 1} at step $step")
                }
            }

            // Expanded overlay must stay within viewport bounds (no right/left clipping)
            val overlayBounds = composeTestRule.onNodeWithTag("expanded_poster_overlay").getUnclippedBoundsInRoot()
            assertTrue(
                "Overlay left (${overlayBounds.left}) clipped at step $step",
                overlayBounds.left >= (-1).dp,
            )
            assertTrue(
                "Overlay right (${overlayBounds.right}) exceeds root right (${rootBounds.right}) at step $step",
                overlayBounds.right <= rootBounds.right + 1.dp,
            )

            if (step == 2) maybeCaptureScreenshot("shot_card2")
            if (step == 5) maybeCaptureScreenshot("shot_card5_right")
        }

        // Navigate back left one step: must hit card 4 without skipping
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Trama del film 5 molto interessante").assertExists()
        composeTestRule.onNodeWithText("Trama del film 6 molto interessante").assertDoesNotExist()

        // Navigate down to Top 10 ranked row and verify immediate overlay inside viewport
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        composeTestRule.waitForIdle()
        val rankedExpanded =
            (1..6).any { i ->
                runCatching {
                    composeTestRule.onNodeWithText("Trama del titolo Top $i molto interessante").assertExists()
                }.isSuccess
            }
        assertTrue("Expected a Top 10 ranked card to expand immediately on DPAD_DOWN", rankedExpanded)
        val rankedOverlayBounds = composeTestRule.onNodeWithTag("expanded_poster_overlay").getUnclippedBoundsInRoot()
        assertTrue("Ranked overlay left clipped: ${rankedOverlayBounds.left}", rankedOverlayBounds.left >= (-1).dp)
        assertTrue(
            "Ranked overlay right (${rankedOverlayBounds.right}) exceeds root right (${rootBounds.right})",
            rankedOverlayBounds.right <= rootBounds.right + 1.dp,
        )
        maybeCaptureScreenshot("shot_ranked")
    }
}

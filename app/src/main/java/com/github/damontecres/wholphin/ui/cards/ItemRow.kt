package com.github.damontecres.wholphin.ui.cards

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.ui.detail.LocalRowStyle
import com.github.damontecres.wholphin.ui.rememberInt
import com.github.damontecres.wholphin.ui.tryRequestFocus

@Composable
fun <T> ItemRow(
    title: String,
    items: List<T?>,
    onClickItem: (Int, T) -> Unit,
    onLongClickItem: (Int, T) -> Unit,
    cardContent: @Composable (
        index: Int,
        item: T?,
        modifier: Modifier,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp,
    showViewMore: Boolean = false,
    viewMoreCardContent: @Composable (Modifier) -> Unit = {},
    itemKey: ((T) -> Any)? = null,
    contentStartPadding: Dp = horizontalPadding,
    titleStartPadding: Dp = 8.dp,
    titleStyle: TextStyle? = null,
    titleGap: Dp = 8.dp,
    // Whether a row that is just appearing adds its first cards over a few frames, instead of all in one
    revealGradually: () -> Boolean = { false },
) {
    // Compose a whole screenful of a row's cards ahead while the row above is shown, not only the first two:
    // otherwise moving down composes most of the next row in one frame, the stutter seen on the TV
    @OptIn(ExperimentalFoundationApi::class)
    val state = rememberLazyListState(prefetchStrategy = remember { LazyListPrefetchStrategy(NESTED_PREFETCH_CARDS) })
    // Stable keys keep focus & card state on the same item when the list changes (eg a refresh reorders it).
    // Duplicates fall back to the index since keys must be unique.
    val keys =
        remember(items, itemKey) {
            itemKey?.let { keyOf ->
                val seen = HashSet<Any>()
                items.mapIndexed { index, item -> item?.let(keyOf)?.takeIf { seen.add(it) } ?: "index_$index" }
            }
        }
    val keySelector: ((Int, T?) -> Any)? =
        remember(keys) {
            keys?.let { k -> { index, _ -> k[index] } }
        }
    var revealedCards by
        remember {
            // Not observed: it only matters when the row appears. A row coming back scrolled needs its cards at once
            val gradually = Snapshot.withoutReadObservation { revealGradually() && state.firstVisibleItemIndex == 0 }
            mutableIntStateOf(if (gradually) REVEAL_STEP else Int.MAX_VALUE)
        }
    if (revealedCards != Int.MAX_VALUE) {
        LaunchedEffect(Unit) {
            while (revealedCards < REVEAL_CARDS) {
                withFrameNanos { }
                revealedCards += REVEAL_STEP
            }
            revealedCards = Int.MAX_VALUE
        }
    }
    val allRevealed = revealedCards >= items.size
    val shownItems = if (allRevealed) items else items.subList(0, revealedCards)
    val firstFocus = remember { FocusRequester() }
    val focusRequester = remember { FocusRequester() }
    var position by rememberInt()

    val currentOnClickItem by rememberUpdatedState(onClickItem)
    val currentOnLongClickItem by rememberUpdatedState(onLongClickItem)

    Column(
        verticalArrangement = Arrangement.spacedBy(titleGap),
        modifier =
            modifier.focusProperties {
                onEnter = {
                    focusRequester.tryRequestFocus()
                }
            },
    ) {
        ItemRowTitle(title, startPadding = titleStartPadding, style = titleStyle)

        LazyRow(
            state = state,
            horizontalArrangement = Arrangement.spacedBy(horizontalPadding),
            contentPadding =
                PaddingValues(
                    start =
                        LocalRowStyle.current.let {
                            (if (it.alignContentToTitle) titleStartPadding else contentStartPadding) + it.startInset
                        },
                    end = horizontalPadding,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusGroup()
                    .focusRestorer(firstFocus)
                    .focusRequester(focusRequester),
        ) {
            itemsIndexed(
                shownItems,
                key = keySelector,
                contentType = { _, _ -> "row_card" },
            ) { index, item ->
                val isFocusedIndex = index == position
                val cardModifier =
                    remember(index, isFocusedIndex) {
                        if (isFocusedIndex) {
                            Modifier.focusRequester(firstFocus)
                        } else {
                            Modifier
                        }
                    }

                val currentItem by rememberUpdatedState(item)
                val onClick =
                    remember(index) {
                        {
                            position = index
                            currentItem?.let { currentOnClickItem(index, it) }
                            Unit
                        }
                    }

                val onLongClick =
                    remember(index) {
                        {
                            position = index
                            currentItem?.let { currentOnLongClickItem(index, it) }
                            Unit
                        }
                    }

                cardContent.invoke(
                    index,
                    item,
                    cardModifier,
                    onClick,
                    onLongClick,
                )
            }
            if (showViewMore && allRevealed) {
                item {
                    val isLastFocused = position == items.size
                    val cardModifier =
                        remember(isLastFocused) {
                            if (isLastFocused) {
                                Modifier.focusRequester(firstFocus)
                            } else {
                                Modifier
                            }
                        }
                    viewMoreCardContent.invoke(cardModifier)
                }
            }
        }
    }
}

@Composable
@NonRestartableComposable
fun ItemRowTitle(
    title: String,
    modifier: Modifier = Modifier,
    startPadding: Dp = 8.dp,
    style: TextStyle? = null,
) {
    val rowStyle = LocalRowStyle.current
    Text(
        text = title,
        style = style ?: rowStyle.titleStyle ?: MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(start = startPadding + rowStyle.startInset),
    )
}

/** Prefetch just enough cards for the visible row without bursting composition on slow 32-bit TVs */
private const val NESTED_PREFETCH_CARDS = 4

/** Gradual reveal: cards added per frame, and how many fill the width of the screen */
private const val REVEAL_STEP = 1
internal const val REVEAL_CARDS = 8

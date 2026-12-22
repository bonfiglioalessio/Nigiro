package com.github.damontecres.wholphin.ui.launcher

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.launcher.InstalledApp
import com.github.damontecres.wholphin.ui.cards.ItemRowTitle
import com.github.damontecres.wholphin.ui.main.NigiroDimens

@Composable
fun HomeAppsRow(
    apps: List<InstalledApp>,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongClickApp: (InstalledApp) -> Unit,
    onOpenAllApps: () -> Unit,
    rowFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val currentOnLaunch by rememberUpdatedState(onLaunchApp)
    val currentOnLongClick by rememberUpdatedState(onLongClickApp)
    val currentOnOpenAllApps by rememberUpdatedState(onOpenAllApps)

    Column(
        verticalArrangement = Arrangement.spacedBy(NigiroDimens.TitleGap),
        modifier = modifier.fillMaxWidth(),
    ) {
        ItemRowTitle(
            stringResource(R.string.launcher_apps),
            startPadding = NigiroDimens.ContentStart,
            style = NigiroDimens.RowTitle,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(NigiroDimens.CardGap),
            contentPadding =
                PaddingValues(
                    start = NigiroDimens.ContentStart,
                    end = NigiroDimens.ContentEnd,
                    top = 6.dp,
                    bottom = 6.dp,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRestorer()
                    .focusGroup(),
        ) {
            itemsIndexed(
                items = apps,
                key = { _, app -> app.packageName },
                contentType = { _, _ -> "launcher_app_tile" },
            ) { index, app ->
                val currentApp by rememberUpdatedState(app)
                val onClick = remember(app.packageName) { { currentOnLaunch(currentApp) } }
                val onLongClick = remember(app.packageName) { { currentOnLongClick(currentApp) } }
                AppTileCard(
                    app = app,
                    pinned = true,
                    showPinBadge = false,
                    width = NigiroDimens.PlatformTileWidth,
                    height = NigiroDimens.PlatformTileHeight,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    modifier = if (index == 0) Modifier.focusRequester(rowFocusRequester) else Modifier,
                )
            }
            item(key = "all_apps_tile", contentType = "launcher_all_apps") {
                AllAppsTileCard(
                    width = NigiroDimens.PlatformTileWidth,
                    height = NigiroDimens.PlatformTileHeight,
                    onClick = { currentOnOpenAllApps() },
                    modifier = if (apps.isEmpty()) Modifier.focusRequester(rowFocusRequester) else Modifier,
                )
            }
        }
    }
}

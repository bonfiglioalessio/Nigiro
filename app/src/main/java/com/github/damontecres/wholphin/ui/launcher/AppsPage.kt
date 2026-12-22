package com.github.damontecres.wholphin.ui.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.launcher.InstalledApp
import com.github.damontecres.wholphin.launcher.LauncherHelper
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.cards.buttonScale
import com.github.damontecres.wholphin.ui.cards.noButtonGlow
import com.github.damontecres.wholphin.ui.components.LauncherClock
import com.github.damontecres.wholphin.ui.main.NigiroDimens
import com.github.damontecres.wholphin.ui.theme.AioTokens
import com.github.damontecres.wholphin.ui.theme.colors.NigiroPalette
import com.github.damontecres.wholphin.ui.tryRequestFocus
import kotlinx.coroutines.delay

private val AppGridTileWidth = 190.dp
private val AppGridTileHeight = 107.dp
private const val APPS_COLUMNS = 4

@Composable
fun AppsPage(
    modifier: Modifier = Modifier,
    standaloneOffline: Boolean = false,
    onBackOffline: (() -> Unit)? = null,
    onChangeServer: (() -> Unit)? = null,
    viewModel: AppsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    if (standaloneOffline && onBackOffline != null) {
        BackHandler(onBack = onBackOffline)
    }

    LifecycleStartEffect(Unit) {
        viewModel.refresh()
        onStopOrDispose { }
    }

    val allApps by viewModel.allApps.collectAsState()
    val pinnedApps by viewModel.pinnedApps.collectAsState()
    val pinnedSet by viewModel.pinnedPackageSet.collectAsState()
    val hiddenPackages by viewModel.hiddenPackages.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val showHidden by viewModel.showHidden.collectAsState()

    val visibleApps =
        remember(allApps, filter, hiddenPackages, showHidden) {
            allApps.filter { app ->
                val matchesType = filter == AppListFilter.ALL || app.isTvApp
                val matchesHidden = showHidden || app.packageName !in hiddenPackages
                matchesType && matchesHidden
            }
        }
    val appRows = remember(visibleApps) { visibleApps.chunked(APPS_COLUMNS) }

    val filterFocusRequester = remember { FocusRequester() }
    val tileFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    fun tileFocus(pkg: String) = tileFocusRequesters.getOrPut(pkg) { FocusRequester() }

    var lastFocusedPkg by rememberSaveable { mutableStateOf<String?>(null) }
    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }

    val firstPkg = visibleApps.firstOrNull()?.packageName
    LaunchedEffect(firstPkg != null) {
        val target = lastFocusedPkg ?: firstPkg
        if (target != null) {
            repeat(8) {
                if (tileFocus(target).tryRequestFocus()) return@LaunchedEffect
                delay(40)
            }
        } else {
            filterFocusRequester.tryRequestFocus()
        }
    }

    val startPadding = if (standaloneOffline) 48.dp else NigiroDimens.ContentStart
    val endPadding = if (standaloneOffline) 48.dp else NigiroDimens.ContentEnd

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(NigiroDimens.SectionGap),
            contentPadding = PaddingValues(top = 20.dp, bottom = 48.dp),
            modifier = Modifier.fillMaxSize().focusRestorer(),
        ) {
            item(key = "apps_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = startPadding, end = endPadding),
                ) {
                    if (standaloneOffline && onBackOffline != null) {
                        HeaderActionButton(
                            label = stringResource(R.string.launcher_apps),
                            icon = AioIcons.ArrowLeft,
                            selected = false,
                            onClick = onBackOffline,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.launcher_apps),
                            style = NigiroDimens.RowTitle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                            color = NigiroPalette.Text,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppFilterBar(
                            selectedFilter = filter,
                            onSelectFilter = viewModel::setFilter,
                            firstButtonFocusRequester = filterFocusRequester,
                        )
                        if (hiddenPackages.isNotEmpty()) {
                            HeaderActionButton(
                                label = stringResource(R.string.launcher_show_hidden),
                                icon = if (showHidden) AioIcons.Show else AioIcons.Hide,
                                selected = showHidden,
                                onClick = viewModel::toggleShowHidden,
                            )
                        }
                        if (onChangeServer != null) {
                            HeaderActionButton(
                                label = stringResource(R.string.switch_servers),
                                icon = AioIcons.Refresh,
                                selected = false,
                                onClick = onChangeServer,
                            )
                        }
                        HeaderActionButton(
                            label = stringResource(R.string.launcher_tv_settings),
                            icon = AioIcons.Cog,
                            selected = false,
                            onClick = { LauncherHelper.openSystemSettings(context) },
                        )
                    }
                    LauncherClock(modifier = Modifier.padding(start = 24.dp))
                }
            }

            if (onChangeServer != null) {
                item(key = "apps_offline") {
                    Text(
                        text = stringResource(R.string.launcher_offline_message),
                        color = NigiroPalette.TextMuted,
                        style = NigiroDimens.Body,
                        modifier = Modifier.padding(start = startPadding, end = endPadding),
                    )
                }
            }

            if (appRows.isEmpty()) {
                item(key = "apps_empty") {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier =
                            Modifier
                                .padding(start = startPadding, end = endPadding, top = 24.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.launcher_no_apps),
                            color = NigiroPalette.TextMuted,
                            style = NigiroDimens.Body,
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = appRows,
                    key = { idx, row -> "apps_row_${row.firstOrNull()?.packageName ?: idx}" },
                ) { rowIndex, row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(NigiroDimens.CardGap),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(start = startPadding, end = endPadding)
                                .then(
                                    if (rowIndex == 0) {
                                        Modifier.focusProperties { up = filterFocusRequester }
                                    } else {
                                        Modifier
                                    },
                                ),
                    ) {
                        row.forEach { app ->
                            val isPinned = app.packageName in pinnedSet
                            AppTileCard(
                                app = app,
                                pinned = isPinned,
                                showPinBadge = true,
                                width = AppGridTileWidth,
                                height = AppGridTileHeight,
                                onClick = { viewModel.launchApp(app) },
                                onLongClick = { contextMenuApp = app },
                                modifier =
                                    Modifier
                                        .focusRequester(tileFocus(app.packageName))
                                        .onFocusChanged { if (it.isFocused) lastFocusedPkg = app.packageName },
                            )
                        }
                    }
                }
            }
        }
    }

    contextMenuApp?.let { app ->
        val pinnedIndex = pinnedApps.indexOfFirst { it.packageName == app.packageName }
        val isPinned = pinnedIndex >= 0
        val isHidden = app.packageName in hiddenPackages
        AppContextMenuDialog(
            app = app,
            isPinned = isPinned,
            isHidden = isHidden,
            canMoveLeft = pinnedIndex > 0,
            canMoveRight = isPinned && pinnedIndex < pinnedApps.lastIndex,
            onDismiss = { contextMenuApp = null },
            onTogglePin = {
                contextMenuApp = null
                viewModel.togglePin(app.packageName)
            },
            onMoveLeft = {
                contextMenuApp = null
                viewModel.movePinLeft(app.packageName)
            },
            onMoveRight = {
                contextMenuApp = null
                viewModel.movePinRight(app.packageName)
            },
            onToggleHidden = {
                contextMenuApp = null
                viewModel.toggleHidden(app.packageName)
            },
            onAppInfo = {
                contextMenuApp = null
                LauncherHelper.openAppInfo(context, app.packageName)
            },
            onUninstall = {
                contextMenuApp = null
                LauncherHelper.requestUninstall(context, app.packageName)
            },
        )
    }
}

@Composable
private fun AppFilterBar(
    selectedFilter: AppListFilter,
    onSelectFilter: (AppListFilter) -> Unit,
    firstButtonFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val filters =
        listOf(
            AppListFilter.TV_ONLY to stringResource(R.string.launcher_filter_tv),
            AppListFilter.ALL to stringResource(R.string.launcher_filter_all),
        )
    val trackShape = RoundedCornerShape(50)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .height(36.dp)
                .background(AioTokens.ControlFill, trackShape)
                .padding(3.dp)
                .focusGroup(),
    ) {
        filters.forEachIndexed { idx, (filter, label) ->
            val selected = filter == selectedFilter
            Button(
                onClick = { onSelectFilter(filter) },
                shape = ButtonDefaults.shape(RoundedCornerShape(50)),
                colors =
                    ButtonDefaults.colors(
                        containerColor = if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent,
                        contentColor = if (selected) Color.White else Color.White.copy(alpha = 0.75f),
                        focusedContainerColor = Color.White,
                        focusedContentColor = NigiroPalette.Background,
                    ),
                scale = buttonScale(),
                glow = noButtonGlow(),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier =
                    Modifier
                        .height(30.dp)
                        .then(if (idx == 0) Modifier.focusRequester(firstButtonFocusRequester) else Modifier),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxHeight()) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = ButtonDefaults.shape(RoundedCornerShape(50)),
        colors =
            ButtonDefaults.colors(
                containerColor = if (selected) Color.White.copy(alpha = 0.22f) else AioTokens.ControlFill,
                contentColor = Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = NigiroPalette.Background,
            ),
        scale = buttonScale(),
        glow = noButtonGlow(),
        contentPadding = PaddingValues(horizontal = 14.dp),
        modifier = modifier.height(36.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

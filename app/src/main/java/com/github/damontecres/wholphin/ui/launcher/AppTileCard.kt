package com.github.damontecres.wholphin.ui.launcher

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.launcher.AppArtCache
import com.github.damontecres.wholphin.launcher.InstalledApp
import com.github.damontecres.wholphin.launcher.LoadedAppArt
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.cards.cardScale
import com.github.damontecres.wholphin.ui.cards.noCardGlow
import com.github.damontecres.wholphin.ui.components.AioItemMenu
import com.github.damontecres.wholphin.ui.components.DialogItem
import com.github.damontecres.wholphin.ui.components.DialogItemDivider
import com.github.damontecres.wholphin.ui.components.rememberFocusAnchor
import com.github.damontecres.wholphin.ui.theme.colors.NigiroPalette

private val AppTileShape = RoundedCornerShape(10.dp)

@Composable
fun AppTileCard(
    app: InstalledApp,
    pinned: Boolean,
    showPinBadge: Boolean,
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val art by produceState<LoadedAppArt?>(
        initialValue = null,
        key1 = app.packageName,
        key2 = app.activityName,
    ) {
        value =
            AppArtCache.loadArt(
                context = context,
                packageName = app.packageName,
                activityName = app.activityName,
                preferBanner = true,
            )
    }
    val iconSize =
        when {
            height >= 90.dp -> 44.dp
            height >= 64.dp -> 32.dp
            else -> 24.dp
        }
    val labelSize = if (height >= 90.dp) 13.sp else 11.sp

    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    Card(
        onClick = { currentOnClick() },
        onLongClick = { currentOnLongClick() },
        shape = CardDefaults.shape(AppTileShape),
        colors = CardDefaults.colors(containerColor = NigiroPalette.SurfaceRaised),
        border =
            CardDefaults.border(
                border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), shape = AppTileShape),
                focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = AppTileShape),
            ),
        scale = cardScale(),
        glow = noCardGlow(),
        modifier =
            modifier
                .size(width = width, height = height)
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    if (native.keyCode == KeyEvent.KEYCODE_MENU &&
                        native.action == KeyEvent.ACTION_DOWN &&
                        native.repeatCount == 0
                    ) {
                        currentOnLongClick()
                        true
                    } else {
                        false
                    }
                },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val loaded = art
            if (loaded?.isBanner == true) {
                Image(
                    bitmap = loaded.bitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    if (loaded != null) {
                        Image(
                            bitmap = loaded.bitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(iconSize),
                        )
                    } else {
                        Icon(
                            imageVector = AioIcons.Grid,
                            contentDescription = null,
                            tint = NigiroPalette.TextMuted,
                            modifier = Modifier.size(iconSize * 0.7f),
                        )
                    }
                    Text(
                        text = app.label,
                        color = NigiroPalette.Text,
                        fontSize = labelSize,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (showPinBadge && pinned) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(7.dp)
                            .background(NigiroPalette.Pink, CircleShape),
                )
            }
        }
    }
}

@Composable
fun AllAppsTileCard(
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        shape = CardDefaults.shape(AppTileShape),
        colors = CardDefaults.colors(containerColor = NigiroPalette.Card),
        border =
            CardDefaults.border(
                border = Border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), shape = AppTileShape),
                focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = AppTileShape),
            ),
        scale = cardScale(),
        glow = noCardGlow(),
        modifier = modifier.size(width = width, height = height),
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = AioIcons.Grid,
                contentDescription = null,
                tint = NigiroPalette.Text,
                modifier = Modifier.size(if (height >= 64.dp) 22.dp else 18.dp),
            )
            Text(
                text = stringResource(R.string.launcher_all_apps),
                color = NigiroPalette.Text,
                fontSize = if (height >= 64.dp) 12.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun AppContextMenuDialog(
    app: InstalledApp,
    isPinned: Boolean,
    isHidden: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val anchor = rememberFocusAnchor()
    val items =
        buildList {
            add(
                DialogItem(
                    text =
                        stringResource(
                            if (isPinned) R.string.launcher_unpin_home else R.string.launcher_pin_home,
                        ),
                    icon = if (isPinned) AioIcons.Close else AioIcons.Plus,
                    onClick = onTogglePin,
                ),
            )
            if (isPinned && canMoveLeft) {
                add(
                    DialogItem(
                        text = stringResource(R.string.launcher_move_left),
                        icon = AioIcons.ArrowLeft,
                        onClick = onMoveLeft,
                    ),
                )
            }
            if (isPinned && canMoveRight) {
                add(
                    DialogItem(
                        text = stringResource(R.string.launcher_move_right),
                        icon = AioIcons.ArrowRight,
                        onClick = onMoveRight,
                    ),
                )
            }
            add(DialogItemDivider)
            add(
                DialogItem(
                    text =
                        stringResource(
                            if (isHidden) R.string.launcher_unhide_app else R.string.launcher_hide_app,
                        ),
                    icon = if (isHidden) AioIcons.Show else AioIcons.Hide,
                    onClick = onToggleHidden,
                ),
            )
            add(
                DialogItem(
                    text = stringResource(R.string.launcher_app_info),
                    icon = AioIcons.Info,
                    onClick = onAppInfo,
                ),
            )
            if (!app.isSystemApp) {
                add(
                    DialogItem(
                        text = stringResource(R.string.launcher_uninstall),
                        icon = AioIcons.Trash,
                        iconColor = Color.Red.copy(alpha = 0.85f),
                        onClick = onUninstall,
                    ),
                )
            }
        }
    AioItemMenu(
        title = app.label,
        entries = items,
        anchor = anchor,
        fromLongClick = true,
        onDismissRequest = onDismiss,
        dismissOnClick = true,
    )
}

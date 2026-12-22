package com.github.damontecres.wholphin.ui.nav
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.background
import com.github.damontecres.wholphin.ui.AioIcons
import com.github.damontecres.wholphin.ui.FaGlyph

import com.github.damontecres.wholphin.ui.theme.px
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import com.github.damontecres.wholphin.ui.theme.pxSp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Image
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.DrawerState
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.NavigationDrawerItemDefaults
import androidx.tv.material3.NavigationDrawerScope
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.JellyfinServer
import com.github.damontecres.wholphin.data.model.JellyfinUser
import com.github.damontecres.wholphin.launcher.LauncherHelper
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.services.BackdropService
import com.github.damontecres.wholphin.services.MusicService
import com.github.damontecres.wholphin.services.NavDrawerService
import com.github.damontecres.wholphin.services.NavigationManager
import com.github.damontecres.wholphin.services.SetupDestination
import com.github.damontecres.wholphin.services.SetupNavigationManager
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.components.TimeDisplay
import com.github.damontecres.wholphin.ui.enableMarquee
import com.github.damontecres.wholphin.ui.ifElse
import com.github.damontecres.wholphin.ui.launchDefault
import com.github.damontecres.wholphin.ui.preferences.PreferenceScreenOption
import com.github.damontecres.wholphin.ui.setup.UserIconCardImage
import com.github.damontecres.wholphin.ui.spacedByWithFooter
import com.github.damontecres.wholphin.ui.theme.LocalTheme
import com.github.damontecres.wholphin.ui.util.LocalInterfaceCustomization
import com.github.damontecres.wholphin.ui.toServerString
import com.github.damontecres.wholphin.ui.tryRequestFocus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.imageApi
import org.jellyfin.sdk.model.api.CollectionType
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NavDrawerViewModel
    @Inject
    constructor(
        private val api: ApiClient,
        private val navDrawerService: NavDrawerService,
        val navigationManager: NavigationManager,
        val setupNavigationManager: SetupNavigationManager,
        val backdropService: BackdropService,
        private val musicService: MusicService,
    ) : ViewModel() {
        val serviceState = navDrawerService.state

        private val _state = MutableStateFlow(NavDrawerState())
        val state: StateFlow<NavDrawerState> = _state

        fun onClickDrawerItem(
            index: Int,
            item: NavDrawerItem,
        ) {
            when (item) {
                NavDrawerItem.Favorites -> {
                    setIndex(index)
                    navigationManager.navigateToFromDrawer(
                        Destination.Favorites,
                    )
                }

                NavDrawerItem.More -> {
                    setShowMore(!state.value.moreExpanded)
                }

                NavDrawerItem.Discover -> {
                    setIndex(index)
                    navigationManager.navigateToFromDrawer(
                        Destination.Discover,
                    )
                }

                NavDrawerItem.Explore -> {
                    setIndex(index)
                    navigationManager.navigateToFromDrawer(Destination.Explore)
                }

                is ServerNavDrawerItem -> {
                    setIndex(index)
                    navigationManager.navigateToFromDrawer(item.destination)
                }
            }
        }

        fun setIndex(index: Int) {
            _state.update { it.copy(selectedIndex = index) }
        }

        fun setShowMore(value: Boolean) {
            _state.update { it.copy(moreExpanded = value) }
        }

        fun getUserImage(user: JellyfinUser): String = api.imageApi.getUserImageUrl(user.id)

        /**
         * Determine which nav drawer item should be highlighted as currently selected
         */
        fun updateSelectedIndex() {
            viewModelScope.launchDefault {
                val asDestinations =
                    buildList {
                        addAll(serviceState.value.items)
                        addAll(serviceState.value.moreItems)
                    }.map {
                        when (it) {
                            is ServerNavDrawerItem -> it.destination
                            is NavDrawerItem.Favorites -> Destination.Favorites
                            is NavDrawerItem.Discover -> Destination.Discover
                            is NavDrawerItem.Explore -> Destination.Explore
                            else -> null
                        }
                    }

                val backstack = navigationManager.backStack.toList().reversed()
                for (i in 0..<backstack.size) {
                    val key = backstack[i]
                    val index =
                        if (key is Destination.Home) {
                            HOME_INDEX
                        } else if (key is Destination.Search) {
                            SEARCH_INDEX
                        } else if (key is Destination.Apps) {
                            APPS_INDEX
                        } else {
                            val idx = asDestinations.indexOf(key)
                            if (idx >= 0) {
                                idx
                            } else {
                                null
                            }
                        }
                    Timber.v("Found $index => $key")
                    if (index != null) {
                        _state.update { it.copy(selectedIndex = index) }
                        break
                    }
                }
            }
        }

        fun navigateToSetup(userList: SetupDestination) {
            viewModelScope.launchDefault {
                musicService.stop()
                setupNavigationManager.navigateTo(userList)
            }
        }
    }

data class NavDrawerState(
    val selectedIndex: Int = -1,
    val moreExpanded: Boolean = false,
)

/**
 * An item that can be shown in the nav drawer
 *
 * Some are built-in such as Favorites. Others are created dynamically for libraries.
 */
sealed interface NavDrawerItem {
    val id: String

    fun name(context: Context): String

    object Favorites : NavDrawerItem {
        override val id: String
            get() = "a_favorites"

        override fun name(context: Context): String = context.getString(R.string.favorites)
    }

    object More : NavDrawerItem {
        override val id: String
            get() = "a_more"

        override fun name(context: Context): String = context.getString(R.string.more)
    }

    object Discover : NavDrawerItem {
        override val id: String
            get() = "a_discover"

        override fun name(context: Context): String = context.getString(R.string.discover)
    }

    object Explore : NavDrawerItem {
        override val id: String
            get() = "a_explore"

        override fun name(context: Context): String = context.getString(R.string.explore)
    }
}

/**
 * A server provided nav drawer item, typically a library
 */
data class ServerNavDrawerItem(
    val itemId: UUID,
    val name: String,
    val destination: Destination,
    val type: CollectionType,
) : NavDrawerItem {
    override val id: String = getId(itemId)

    override fun name(context: Context): String = name

    companion object {
        fun getId(itemId: UUID) = "s_" + itemId.toServerString()
    }
}

private const val HOME_INDEX = -1
private const val SEARCH_INDEX = -2
private const val APPS_INDEX = -3

/**
 * Display the left side navigation drawer with [DestinationContent] on the right
 */
@Composable
fun NavDrawer(
    destination: Destination,
    preferences: UserPreferences,
    user: JellyfinUser,
    server: JellyfinServer,
    drawerState: DrawerState,
    navDrawerListState: LazyListState,
    onClearBackdrop: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NavDrawerViewModel =
        hiltViewModel(
            LocalView.current.findViewTreeViewModelStoreOwner()!!,
            key = "${server.id}_${user.id}", // Keyed to the server & user to ensure its reset when switching either
        ),
) {
    LaunchedEffect(Unit) { viewModel.updateSelectedIndex() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current

    val focusRequester = remember { FocusRequester() }

    // If the user presses back while on the home page, open the nav drawer, another back press will quit the app
    BackHandler(enabled = (drawerState.currentValue == DrawerValue.Closed && destination is Destination.Home)) {
        drawerState.setValue(DrawerValue.Open)
        focusRequester.requestFocus()
    }
    // When Nigiro is the default launcher, pressing Back again on the open drawer closes it instead of restarting Home
    val isDefaultLauncher = remember(context) { LauncherHelper.isDefaultLauncher(context) }
    BackHandler(enabled = (isDefaultLauncher && drawerState.currentValue == DrawerValue.Open && destination is Destination.Home)) {
        drawerState.setValue(DrawerValue.Closed)
    }
    val serviceState by viewModel.serviceState.collectAsState()
    val state by viewModel.state.collectAsState()
    val moreExpanded = state.moreExpanded
    // A negative index is a built-in page, >=0 is a library
    val selectedIndex = state.selectedIndex

    BackHandler(enabled = moreExpanded && drawerState.currentValue == DrawerValue.Open) {
        viewModel.setShowMore(false)
    }

    val enableAnimations = LocalInterfaceCustomization.current.enableAnimations
    val isNigiroTheme = LocalTheme.current == AppThemeColors.NIGIRO
    val closedDrawerWidth = CollapsedDrawerItemWidth
    val openDrawerWidth = ExpandedDrawerItemWidth
    val targetOffset =
        IntOffset(
            x =
                with(density) {
                    // Nigiro uses an opaque dark overlay drawer, so keep page content fixed (avoids full re-layout and clock collisions)
                    if (!isNigiroTheme && drawerState.isOpen) (openDrawerWidth - closedDrawerWidth).roundToPx() else 0
                },
            y = 0,
        )
    // Kept as State and read inside offset {} (layout phase) so the animation doesn't recompose the page every frame
    val animatedOffset =
        if (enableAnimations && !isNigiroTheme) {
            animateIntOffsetAsState(
                targetValue = targetOffset,
                animationSpec =
                    spring(
                        stiffness = DrawerAnimationStiffness,
                        visibilityThreshold = IntOffset.VisibilityThreshold,
                    ),
            )
        } else {
            null
        }

    ModalNavigationDrawer(
        modifier = modifier,
        drawerState = drawerState,
        drawerContent = { drawerValue ->
            val isOpen = drawerValue.isOpen
            // vertical-menu: gap-1
            val spacedBy = px(4)
            val searchFocusRequester = remember { FocusRequester() }

            ProvideTextStyle(MaterialTheme.typography.labelMedium) {
                // Start-aligned with the same inset open or closed: icons, avatar and divider stay put and only
                // the labels appear (centring moved everything by a few dp when the drawer opened)
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(spacedBy),
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .widthIn(min = CollapsedDrawerItemWidth)
                            .padding(start = DrawerRailInset)
                            .padding(vertical = 8.dp),
                ) {
                    // Even though some must be clicked, focusing on it should clear other focused items
                    val interactionSource = remember { MutableInteractionSource() }
                    val userImageUrl = remember(user) { viewModel.getUserImage(user) }
                    ProfileIcon(
                        user = user,
                        imageUrl = userImageUrl,
                        serverName = server.name ?: server.url,
                        drawerOpen = isOpen,
                        interactionSource = interactionSource,
                        onClick = {
                            viewModel.navigateToSetup(
                                SetupDestination.UserList(server),
                            )
                        },
                        modifier = Modifier,
                    )
                    // AIOStreams: a short divider under the account (h-px w-8 bg-white/10)
                    // Centred under the collapsed pills
                    Box(
                        modifier =
                            Modifier
                                .padding(start = (CollapsedDrawerPillWidth - px(32)) / 2, top = px(8), bottom = px(8))
                                .size(width = px(32), height = 1.dp)
                                .background(Color.White.copy(alpha = .1f)),
                    )
                    LazyColumn(
                        state = navDrawerListState,
                        contentPadding = PaddingValues(0.dp),
                        horizontalAlignment = Alignment.Start,
                        // The footer pins Settings to the bottom; without it, it would pin the last library instead
                        verticalArrangement =
                            item {
                            val interactionSource = remember { MutableInteractionSource() }
                            IconNavItem(
                                text = stringResource(R.string.launcher_apps),
                                icon = AioIcons.Grid,
                                selected = selectedIndex == APPS_INDEX,
                                drawerOpen = isOpen,
                                interactionSource = interactionSource,
                                onClick = {
                                    viewModel.setIndex(APPS_INDEX)
                                    viewModel.navigationManager.navigateToFromDrawer(Destination.Apps)
                                },
                                modifier =
                                    Modifier.ifElse(
                                        selectedIndex == APPS_INDEX,
                                        Modifier.focusRequester(focusRequester),
                                    ),
                            )
                        }
                        if (preferences.appPreferences.interfacePreferences.showTvSettings) {
                                Arrangement.spacedByWithFooter(spacedBy)
                            } else {
                                Arrangement.spacedBy(spacedBy)
                            },
                        modifier =
                            Modifier
                                .focusGroup()
                                .focusProperties {
                                    onEnter = {
                                        if (requestedFocusDirection == FocusDirection.Down) {
                                            searchFocusRequester.tryRequestFocus()
                                        } else {
                                            focusRequester.tryRequestFocus()
                                        }
                                    }
                                }.weight(1f),
                    ) {
                        item {
                            val interactionSource = remember { MutableInteractionSource() }
                            IconNavItem(
                                text = stringResource(R.string.search),
                                icon = AioIcons.Search,
                                selected = selectedIndex == SEARCH_INDEX,
                                drawerOpen = isOpen,
                                interactionSource = interactionSource,
                                onClick = {
                                    viewModel.setIndex(SEARCH_INDEX)
                                    viewModel.navigationManager.navigateToFromDrawer(Destination.Search())
                                },
                                modifier =
                                    Modifier
                                        .focusRequester(searchFocusRequester)
                                        .ifElse(
                                            selectedIndex == SEARCH_INDEX,
                                            Modifier.focusRequester(focusRequester),
                                        ),
                            )
                        }
                        item {
                            val interactionSource = remember { MutableInteractionSource() }
                            IconNavItem(
                                text = stringResource(R.string.home),
                                icon = AioIcons.Home,
                                selected = selectedIndex == HOME_INDEX,
                                drawerOpen = isOpen,
                                interactionSource = interactionSource,
                                onClick = {
                                    viewModel.setIndex(HOME_INDEX)
                                    if (destination is Destination.Home) {
                                        viewModel.navigationManager.reloadHome()
                                        onClearBackdrop.invoke()
                                    } else {
                                        viewModel.navigationManager.goToHome()
                                    }
                                },
                                modifier =
                                    Modifier
                                        .ifElse(
                                            selectedIndex == HOME_INDEX,
                                            Modifier.focusRequester(focusRequester),
                                        ),
                            )
                        }
                        itemsIndexed(
                            serviceState.items,
                            key = { _, it -> it.id },
                            contentType = { _, _ -> "nav_item" },
                        ) { index, it ->
                            val interactionSource = remember { MutableInteractionSource() }
                            val currentItem by rememberUpdatedState(it)
                            val onClick =
                                remember(index, viewModel) {
                                    { viewModel.onClickDrawerItem(index, currentItem) }
                                }
                            NavItem(
                                library = it,
                                selected = selectedIndex == index,
                                moreExpanded = moreExpanded,
                                drawerOpen = isOpen,
                                interactionSource = interactionSource,
                                onClick = onClick,
                                modifier =
                                    Modifier
                                        .ifElse(
                                            selectedIndex == index,
                                            Modifier.focusRequester(focusRequester),
                                        ),
                            )
                        }
                        if (serviceState.moreItems.isNotEmpty()) {
                            item {
                                val index = serviceState.items.size
                                val interactionSource = remember { MutableInteractionSource() }
                                NavItem(
                                    library = NavDrawerItem.More,
                                    selected = false,
                                    moreExpanded = moreExpanded,
                                    drawerOpen = isOpen,
                                    interactionSource = interactionSource,
                                    onClick = {
                                        viewModel.onClickDrawerItem(index, NavDrawerItem.More)
                                    },
                                    modifier =
                                        Modifier
                                            .ifElse(
                                                selectedIndex == index,
                                                Modifier.focusRequester(focusRequester),
                                            ),
                                )
                            }
                        }
                        if (moreExpanded) {
                            itemsIndexed(
                                serviceState.moreItems,
                                key = { _, it -> it.id },
                                contentType = { _, _ -> "nav_more_item" },
                            ) { index, it ->
                                val adjustedIndex = index + serviceState.items.size
                                val interactionSource = remember { MutableInteractionSource() }
                                val currentItem by rememberUpdatedState(it)
                                val onClick =
                                    remember(adjustedIndex, viewModel) {
                                        {
                                            viewModel.onClickDrawerItem(
                                                adjustedIndex,
                                                currentItem,
                                            )
                                        }
                                    }
                                NavItem(
                                    library = it,
                                    selected = selectedIndex == adjustedIndex,
                                    moreExpanded = moreExpanded,
                                    drawerOpen = isOpen,
                                    onClick = onClick,
                                    containerColor =
                                        if (isOpen) {
                                            MaterialTheme.colorScheme.surface.copy(alpha = .5f)
                                        } else {
                                            Color.Unspecified
                                        },
                                    interactionSource = interactionSource,
                                    modifier =
                                        Modifier
                                            .ifElse(
                                                selectedIndex == adjustedIndex,
                                                Modifier.focusRequester(focusRequester),
                                            ),
                                )
                            }
                        }
                        item {
                            val interactionSource = remember { MutableInteractionSource() }
                            IconNavItem(
                                text = stringResource(R.string.launcher_apps),
                                icon = AioIcons.Grid,
                                selected = selectedIndex == APPS_INDEX,
                                drawerOpen = isOpen,
                                interactionSource = interactionSource,
                                onClick = {
                                    viewModel.setIndex(APPS_INDEX)
                                    viewModel.navigationManager.navigateToFromDrawer(Destination.Apps)
                                },
                                modifier =
                                    Modifier.ifElse(
                                        selectedIndex == APPS_INDEX,
                                        Modifier.focusRequester(focusRequester),
                                    ),
                            )
                        }
                        if (preferences.appPreferences.interfacePreferences.showTvSettings) {
                            item {
                                val interactionSource = remember { MutableInteractionSource() }
                                IconNavItem(
                                    text = stringResource(R.string.settings),
                                    icon = AioIcons.Cog,
                                    selected = false,
                                    drawerOpen = isOpen,
                                    interactionSource = interactionSource,
                                    onClick = {
                                        viewModel.navigationManager.navigateTo(
                                            Destination.Settings(
                                                PreferenceScreenOption.BASIC,
                                            ),
                                        )
                                    },
                                    modifier = Modifier,
                                )
                            }
                        }
                    }
                    // The Nigiro logo (the app icon) at the foot of the rail, centred under the icons, its name beside it when open
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(px(12)),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier.padding(
                                start = (CollapsedDrawerPillWidth - LogoSize) / 2,
                                top = px(8),
                                bottom = px(16),
                            ),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.nigiro_logo),
                            contentDescription = "Nigiro",
                            modifier = Modifier.size(LogoSize).clip(RoundedCornerShape(px(8))),
                        )
                        if (isOpen) {
                            Text(
                                text = "Nigiro",
                                fontSize = pxSp(16),
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = .7f),
                            )
                        }
                    }
                }
            }
        },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
        ) {
            // Drawer content
            DestinationContent(
                destination = destination,
                preferences = preferences,
                onClearBackdrop = onClearBackdrop,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .offset {
                            animatedOffset?.value ?: targetOffset
                        }.padding(start = closedDrawerWidth + 12.dp, end = 16.dp),
            )
            if (preferences.appPreferences.interfacePreferences.showClock) {
                TimeDisplay()
            }
        }
    }
}

@Composable
fun NavigationDrawerScope.ProfileIcon(
    user: JellyfinUser,
    imageUrl: String?,
    serverName: String,
    drawerOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val focused by interactionSource.collectIsFocusedAsState()
    NavigationDrawerItem(
        modifier = modifier,
        selected = false,
        onClick = onClick,
        // Same subtle pill as the other entries, not the default light one that hid the server name
        colors = aioDrawerItemColors(),
        leadingContent = {
            UserIconCardImage(
                id = user.id,
                name = user.name,
                imageUrl = imageUrl,
                alpha = if (drawerOpen) 1f else .5f,
                modifier = Modifier.size(DrawerIconSize),
            )
        },
        supportingContent = {
            Text(
                text = serverName,
                maxLines = 1,
                modifier = Modifier.alpha(if (drawerOpen) 1f else 0f),
                color = if (focused) Color.White.copy(alpha = .7f) else AioGray400,
            )
        },
        interactionSource = interactionSource,
    ) {
        Text(
            // Never a clipped residue at the screen's edge while the drawer is closed or closing
            modifier = Modifier.enableMarquee(focused).alpha(if (drawerOpen) 1f else 0f),
            text = user.name ?: user.id.toString(),
            maxLines = 1,
        )
    }
}

@Composable
fun NavigationDrawerScope.IconNavItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    selected: Boolean,
    drawerOpen: Boolean,
    modifier: Modifier = Modifier,
    subtext: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val focused by interactionSource.collectIsFocusedAsState()
    NavigationDrawerItem(
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        colors = aioDrawerItemColors(),
        leadingContent = {
            val color = navItemColor(selected, focused, drawerOpen)
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.requiredSize(DrawerIconSize),
            )
        },
        supportingContent =
            subtext?.let {
                {
                    Text(
                        text = it,
                        maxLines = 1,
                        modifier = Modifier.alpha(if (drawerOpen) 1f else 0f),
                    )
                }
            },
        interactionSource = interactionSource,
    ) {
        Text(
            // Never a clipped residue at the screen's edge while the drawer is closed or closing
            modifier = Modifier.enableMarquee(focused).alpha(if (drawerOpen) 1f else 0f),
            text = text,
            maxLines = 1,
        )
    }
}

@Composable
fun NavigationDrawerScope.NavItem(
    library: NavDrawerItem,
    onClick: () -> Unit,
    selected: Boolean,
    moreExpanded: Boolean,
    drawerOpen: Boolean,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    containerColor: Color = Color.Unspecified,
) {
    val context = LocalContext.current
    // BoxIcons like the AIOStreams sidebar (BiHeart, BiCompass…); live TV keeps its own drawable
    val useFont = false
    val icon =
        remember(library) {
            when (library) {
                NavDrawerItem.Favorites -> R.drawable.bx_heart
                NavDrawerItem.More -> R.drawable.bx_dots_horizontal_rounded
                NavDrawerItem.Discover -> R.drawable.bx_search_alt
                NavDrawerItem.Explore -> R.drawable.bx_compass
                is ServerNavDrawerItem -> {
                    when (library.type) {
                        CollectionType.MOVIES -> R.drawable.bx_movie
                        CollectionType.TVSHOWS -> R.drawable.bx_tv
                        CollectionType.HOMEVIDEOS -> R.drawable.bx_video
                        CollectionType.LIVETV -> R.drawable.gf_dvr
                        CollectionType.MUSIC -> R.drawable.bx_music
                        CollectionType.BOXSETS -> R.drawable.bx_folder_open
                        CollectionType.PLAYLISTS -> R.drawable.bx_list_ul
                        else -> R.drawable.bx_movie
                    }
                }
            }
        }
    val focused by interactionSource.collectIsFocusedAsState()
    NavigationDrawerItem(
        modifier = modifier,
        selected = selected,
        onClick = onClick,
        colors = aioDrawerItemColors(containerColor),
        leadingContent = {
            val color = navItemColor(selected, focused, drawerOpen)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (useFont) {
                    FaGlyph(
                        text = stringResource(icon),
                        textAlign = TextAlign.Center,
                        fontSize = 15.sp,
                        lineHeight = 15.sp,
                        fontFamily = FontAwesome,
                        color = color,
                        modifier = Modifier,
                    )
                } else {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(DrawerIconSize),
                    )
                }
            }
        },
        trailingContent =
            if (library is NavDrawerItem.More) {
                {
                    Icon(
                        imageVector = if (moreExpanded) AioIcons.ChevronDown else AioIcons.ChevronLeft,
                        contentDescription = null,
                    )
                }
            } else {
                null
            },
        interactionSource = interactionSource,
    ) {
        Text(
            // Never a clipped residue at the screen's edge while the drawer is closed or closing
            modifier = Modifier.enableMarquee(focused).alpha(if (drawerOpen) 1f else 0f),
            text = library.name(context),
            maxLines = 1,
        )
    }
}

/**
 * AIOStreams vertical-menu item: transparent, the current page and the focused entry on --subtle (white 6%)
 */
@Composable
fun aioDrawerItemColors(containerColor: Color = Color.Unspecified) =
    // tv-rail items: gray-400 text, the current page white on bg-white/10, focus lighter
    NavigationDrawerItemDefaults.colors(
        containerColor = if (containerColor == Color.Unspecified) Color.Transparent else containerColor,
        contentColor = AioGray400,
        inactiveContentColor = AioGray400,
        focusedContainerColor = Color.White.copy(alpha = .2f),
        focusedContentColor = Color.White,
        pressedContainerColor = Color.White.copy(alpha = .2f),
        pressedContentColor = Color.White,
        selectedContainerColor = Color.White.copy(alpha = .1f),
        selectedContentColor = Color.White,
        focusedSelectedContainerColor = Color.White.copy(alpha = .2f),
    )

private val AioGray400 = Color(0xFF8F8F8F)

@Composable
@ReadOnlyComposable
fun navItemColor(
    selected: Boolean,
    focused: Boolean,
    drawerOpen: Boolean,
): Color {
    val theme = LocalTheme.current
    if (theme == AppThemeColors.NIGIRO) {
        // AIOStreams: gray-400 icons, the current page and the focused entry white
        return when {
            focused -> Color.White
            selected -> Color.White
            drawerOpen -> AioGray400
            else -> Color.White.copy(alpha = .4f)
        }
    }
    if (theme == AppThemeColors.OLED_BLACK) {
        return when {
            selected && focused -> Color.Black
            selected && !drawerOpen -> Color.White.copy(alpha = .5f)
            selected && drawerOpen -> Color.White.copy(alpha = .85f)
            focused -> Color.Black.copy(alpha = .5f)
            drawerOpen -> Color(0xFF707070)
            else -> Color(0xFF505050).copy(alpha = .66f)
        }
    } else {
        val alpha =
            when {
                drawerOpen -> .85f
                selected && !drawerOpen -> .5f
                else -> .2f
            }
        return when {
            selected && focused -> {
                when (theme) {
                    AppThemeColors.UNRECOGNIZED,
                    AppThemeColors.PURPLE,
                    AppThemeColors.BLUE,
                    AppThemeColors.GREEN,
                    AppThemeColors.ORANGE,
                    AppThemeColors.RED,
                    AppThemeColors.BROWN,
                    AppThemeColors.NIGIRO,
                    -> MaterialTheme.colorScheme.border

                    AppThemeColors.BOLD_BLUE,
                    AppThemeColors.OLED_BLACK,
                    -> MaterialTheme.colorScheme.primary
                }
            }

            selected -> {
                MaterialTheme.colorScheme.border
            }

            focused -> {
                LocalContentColor.current
            }

            else -> {
                MaterialTheme.colorScheme.onSurface
            }
        }.copy(alpha = alpha)
    }
}

val DrawerState.isOpen: Boolean get() = this.currentValue.isOpen

val DrawerValue.isOpen: Boolean get() = this == DrawerValue.Open

private val LogoSize = px(36)

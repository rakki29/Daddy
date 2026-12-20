package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.AppTab
import com.example.ui.components.AddChannelDialog
import com.example.ui.components.rememberIsAndroidTv
import com.example.ui.components.tvFocusHighlight
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PortalBrowserScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.MainViewModel
import com.example.ui.theme.MalaebLiveTheme

private data class NavItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    NavItem(
        tab = AppTab.CHANNELS,
        labelRes = R.string.nav_channels,
        selectedIcon = Icons.Filled.LiveTv,
        unselectedIcon = Icons.Outlined.LiveTv,
        testTag = "nav_channels",
    ),
    NavItem(
        tab = AppTab.FAVORITES,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Outlined.StarOutline,
        testTag = "nav_favorites",
    ),
    NavItem(
        tab = AppTab.PORTAL,
        labelRes = R.string.nav_portal,
        selectedIcon = Icons.Filled.Language,
        unselectedIcon = Icons.Outlined.Language,
        testTag = "nav_portal",
    ),
    NavItem(
        tab = AppTab.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

@Composable
fun MalaebLiveApp(
    viewModel: MainViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Force Arabic RTL layout direction for natural right-to-left reading
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MalaebLiveTheme(themeMode = state.settings.themeMode) {
            val activeChannel = state.activePlayerChannel

            Crossfade(
                targetState = activeChannel != null,
                label = "player_transition",
            ) { showPlayer ->
                if (showPlayer && activeChannel != null) {
                    PlayerScreen(
                        channel = activeChannel,
                        allChannels = state.allChannels,
                        settings = state.settings,
                        onBack = viewModel::closePlayer,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onSwitchChannel = viewModel::openChannel,
                    )
                } else {
                    // Return to Channels tab on back press from secondary tabs
                    BackHandler(enabled = state.selectedTab != AppTab.CHANNELS) {
                        viewModel.selectTab(AppTab.CHANNELS)
                    }

                    val isTv = rememberIsAndroidTv()

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = isTv || maxWidth >= 600.dp

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        navItems.forEach { item ->
                                            val selected = state.selectedTab == item.tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(item.tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = stringResource(item.labelRes),
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(item.labelRes),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        maxLines = 1,
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                ),
                                                modifier = Modifier.testTag(item.testTag),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .windowInsetsPadding(WindowInsets.navigationBars),
                                    ) {
                                        navItems.forEach { item ->
                                            val selected = state.selectedTab == item.tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(item.tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = stringResource(item.labelRes),
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(item.labelRes),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                    )
                                                },
                                                modifier = Modifier
                                                    .tvFocusHighlight(
                                                        focusedBorderWidth = 2.dp,
                                                        focusedScale = 1.05f,
                                                    )
                                                    .testTag(item.testTag),
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    AnimatedContent(
                                        targetState = state.selectedTab,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "tab_content",
                                    ) { tab ->
                                        when (tab) {
                                            AppTab.CHANNELS -> ChannelsScreen(
                                                state = state,
                                                onRefresh = viewModel::refreshChannels,
                                                onOpenPortal = { viewModel.selectTab(AppTab.PORTAL) },
                                                onSearchChange = viewModel::updateSearchQuery,
                                                onCategorySelect = viewModel::selectCategory,
                                                onChannelClick = viewModel::openChannel,
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onDeleteCustom = viewModel::deleteCustomChannel,
                                                onAddChannelClick = { viewModel.setShowAddChannelDialog(true) },
                                            )

                                            AppTab.FAVORITES -> FavoritesScreen(
                                                favorites = state.favoriteChannels,
                                                recentHistory = state.recentHistory,
                                                onChannelClick = viewModel::openChannel,
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onDeleteCustom = viewModel::deleteCustomChannel,
                                                onClearHistory = viewModel::clearWatchHistory,
                                            )

                                            AppTab.PORTAL -> PortalBrowserScreen(
                                                settings = state.settings,
                                                onExtractChannels = viewModel::importExtractedChannels,
                                            )

                                            AppTab.SETTINGS -> SettingsScreen(
                                                settings = state.settings,
                                                onSavePortalUrl = viewModel::updatePortalUrl,
                                                onPopupShieldChange = viewModel::updatePopupShield,
                                                onStrictDomainLockChange = viewModel::updateStrictDomainLock,
                                                onAutoLandscapeChange = viewModel::updateAutoLandscape,
                                                onKeepScreenOnChange = viewModel::updateKeepScreenOn,
                                                onThemeModeChange = viewModel::updateThemeMode,
                                                onClearCache = viewModel::clearScrapedCache,
                                                onClearHistory = viewModel::clearWatchHistory,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.showAddChannelDialog) {
                        AddChannelDialog(
                            onDismiss = { viewModel.setShowAddChannelDialog(false) },
                            onSave = viewModel::addCustomChannel,
                        )
                    }
                }
            }
        }
    }
}

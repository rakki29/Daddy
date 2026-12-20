package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelCategory
import com.example.data.model.ChannelItem
import com.example.data.model.SyncState
import com.example.ui.components.BroadcastEmptyState
import com.example.ui.components.ChannelCard
import com.example.ui.components.RecentChannelChip
import com.example.ui.components.SyncErrorBanner
import com.example.ui.components.SyncingBanner
import com.example.ui.components.rememberIsAndroidTv
import com.example.ui.components.tvFocusHighlight
import com.example.ui.state.MainUiState
import com.example.ui.theme.LivePulseRed
import com.example.ui.theme.StadiumObsidian
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChannelsScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onOpenPortal: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ChannelCategory) -> Unit,
    onChannelClick: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onAddChannelClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastSyncLabel = remember(state.settings.lastSyncTimestamp) {
        if (state.settings.lastSyncTimestamp <= 0L) {
            null
        } else {
            val fmt = SimpleDateFormat("HH:mm · dd/MM", Locale.getDefault())
            fmt.format(Date(state.settings.lastSyncTimestamp))
        }
    }

    val isTv = rememberIsAndroidTv()
    val horizontalPad = if (isTv) 28.dp else 16.dp

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columnCount = when {
                maxWidth >= 900.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPad,
                    end = horizontalPad,
                    top = if (isTv) 20.dp else 12.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero Stadium Banner
                item(key = "hero") {
                    HeroStadiumBanner(
                        channelCount = state.allChannels.size,
                        lastSyncLabel = lastSyncLabel,
                        isSyncing = state.syncState is SyncState.Loading,
                        onRefresh = onRefresh,
                        onOpenPortal = onOpenPortal,
                    )
                }

                // Sync Status Banner
                item(key = "sync_status") {
                    AnimatedVisibility(visible = state.syncState is SyncState.Loading) {
                        SyncingBanner()
                    }
                    val err = state.syncState as? SyncState.Error
                    AnimatedVisibility(visible = err != null) {
                        if (err != null) {
                            SyncErrorBanner(
                                message = err.message,
                                onRetry = onRefresh,
                                onOpenPortal = onOpenPortal,
                            )
                        }
                    }
                }

                // Search Bar
                item(key = "search") {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("clear_search_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = stringResource(R.string.action_cancel),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_search_input"),
                    )
                }

                // Category Chips
                if (state.availableCategories.size > 1) {
                    item(key = "categories") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.availableCategories, key = { it.id }) { category ->
                                val selected = category == state.selectedCategory
                                FilterChip(
                                    selected = selected,
                                    onClick = { onCategorySelect(category) },
                                    label = {
                                        Text(
                                            text = stringResource(category.labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .tvFocusHighlight(
                                            shape = RoundedCornerShape(12.dp),
                                            focusedBorderWidth = 2.dp,
                                            focusedScale = 1.05f,
                                        )
                                        .testTag("cat_chip_${category.id}"),
                                )
                            }
                        }
                    }
                }

                // Recently Watched Shelf
                if (state.recentHistory.isNotEmpty() && state.searchQuery.isBlank() && state.selectedCategory == ChannelCategory.ALL) {
                    item(key = "recent_header") {
                        Text(
                            text = stringResource(R.string.recent_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    item(key = "recent_row") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.recentHistory.take(10), key = { "recent_${it.id}" }) { ch ->
                                RecentChannelChip(
                                    channel = ch,
                                    onClick = { onChannelClick(ch) },
                                )
                            }
                        }
                    }
                }

                // Section Title for Channels
                if (state.allChannels.isNotEmpty()) {
                    item(key = "list_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.all_channels_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.channels_count_format, state.filteredChannels.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Channels Content or Empty States
                when {
                    state.allChannels.isEmpty() && state.syncState !is SyncState.Loading -> {
                        item(key = "empty_all") {
                            BroadcastEmptyState(
                                title = stringResource(R.string.empty_channels_title),
                                description = stringResource(R.string.empty_channels_desc),
                                showArtwork = true,
                                onPrimaryAction = onRefresh,
                                primaryLabel = stringResource(R.string.action_refresh),
                                onSecondaryAction = onOpenPortal,
                                secondaryLabel = stringResource(R.string.action_open_portal),
                            )
                        }
                    }

                    state.filteredChannels.isEmpty() && state.allChannels.isNotEmpty() -> {
                        item(key = "empty_search") {
                            BroadcastEmptyState(
                                title = stringResource(R.string.empty_search_title),
                                description = stringResource(R.string.empty_search_desc),
                                showArtwork = false,
                            )
                        }
                    }

                    columnCount > 1 -> {
                        val rows = state.filteredChannels.chunked(columnCount)
                        items(rows.size, key = { "row_$it" }) { rowIndex ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rows[rowIndex].forEach { channel ->
                                    ChannelCard(
                                        channel = channel,
                                        onClick = { onChannelClick(channel) },
                                        onToggleFavorite = { onToggleFavorite(channel) },
                                        onDeleteCustom = if (channel.isCustom) {
                                            { onDeleteCustom(channel.id) }
                                        } else null,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columnCount - rows[rowIndex].size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    else -> {
                        items(state.filteredChannels, key = { it.id }) { channel ->
                            ChannelCard(
                                channel = channel,
                                onClick = { onChannelClick(channel) },
                                onToggleFavorite = { onToggleFavorite(channel) },
                                onDeleteCustom = if (channel.isCustom) {
                                    { onDeleteCustom(channel.id) }
                                } else null,
                            )
                        }
                    }
                }
            }
        }

        // FAB for adding a custom channel URL manually
        FloatingActionButton(
            onClick = onAddChannelClick,
            shape = RoundedCornerShape(16.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(if (isTv) 28.dp else 16.dp)
                .tvFocusHighlight(
                    shape = RoundedCornerShape(16.dp),
                    focusedBorderWidth = 2.5.dp,
                    focusedScale = 1.08f,
                )
                .testTag("add_channel_fab"),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = stringResource(R.string.action_add_channel),
            )
        }
    }
}

@Composable
private fun HeroStadiumBanner(
    channelCount: Int,
    lastSyncLabel: String?,
    isSyncing: Boolean,
    onRefresh: () -> Unit,
    onOpenPortal: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(178.dp)
            .clip(RoundedCornerShape(22.dp)),
    ) {
        Image(
            painter = painterResource(R.drawable.img_stadium_hero_1797730372381),
            contentDescription = stringResource(R.string.hero_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Deep obsidian cinematic scrim for crisp Arabic headline readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            StadiumObsidian.copy(alpha = 0.50f),
                            StadiumObsidian.copy(alpha = 0.80f),
                            StadiumObsidian.copy(alpha = 0.96f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LivePulseRed.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, LivePulseRed.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(LivePulseRed)
                        )
                        Text(
                            text = stringResource(R.string.hero_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                    ) {
                        IconButton(
                            onClick = onOpenPortal,
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                .testTag("hero_portal_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = stringResource(R.string.action_open_portal),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                    ) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !isSyncing,
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape, focusedBorderWidth = 2.dp, focusedScale = 1.08f)
                                .testTag("hero_refresh_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (channelCount > 0) {
                            stringResource(R.string.channels_count_format, channelCount)
                        } else {
                            stringResource(R.string.hero_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                    if (lastSyncLabel != null) {
                        Text(
                            text = "· $lastSyncLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

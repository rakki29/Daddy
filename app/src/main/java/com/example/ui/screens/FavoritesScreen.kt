package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelItem
import com.example.ui.components.ChannelCard
import com.example.ui.components.FavoritesEmptyState
import com.example.ui.components.rememberIsAndroidTv
import com.example.ui.components.tvFocusHighlight

@Composable
fun FavoritesScreen(
    favorites: List<ChannelItem>,
    recentHistory: List<ChannelItem>,
    onChannelClick: (ChannelItem) -> Unit,
    onToggleFavorite: (ChannelItem) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = rememberIsAndroidTv()
    val horizontalPad = if (isTv) 28.dp else 16.dp

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = horizontalPad, vertical = if (isTv) 22.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "fav_header") {
                Column {
                    Text(
                        text = stringResource(R.string.favorites_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.favorites_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (favorites.isEmpty()) {
                item(key = "fav_empty") {
                    FavoritesEmptyState()
                }
            } else if (columnCount > 1) {
                val rows = favorites.chunked(columnCount)
                items(rows.size, key = { "fav_row_$it" }) { rowIndex ->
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
            } else {
                items(favorites, key = { "fav_${it.id}" }) { channel ->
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

            if (recentHistory.isNotEmpty()) {
                item(key = "history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.recent_section_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier
                                .tvFocusHighlight(
                                    shape = RoundedCornerShape(10.dp),
                                    focusedBorderWidth = 2.dp,
                                    focusedScale = 1.05f,
                                )
                                .testTag("clear_history_button"),
                        ) {
                            Text(stringResource(R.string.clear_history))
                        }
                    }
                }

                if (columnCount > 1) {
                    val histRows = recentHistory.take(12).chunked(columnCount)
                    items(histRows.size, key = { "hist_row_$it" }) { rowIndex ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            histRows[rowIndex].forEach { channel ->
                                ChannelCard(
                                    channel = channel,
                                    onClick = { onChannelClick(channel) },
                                    onToggleFavorite = { onToggleFavorite(channel) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columnCount - histRows[rowIndex].size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(recentHistory.take(12), key = { "hist_${it.id}" }) { channel ->
                        ChannelCard(
                            channel = channel,
                            onClick = { onChannelClick(channel) },
                            onToggleFavorite = { onToggleFavorite(channel) },
                        )
                    }
                }
            }
        }
    }
}

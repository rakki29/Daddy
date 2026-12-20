package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val categoryId: String,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val channelId: String,
    val channelName: String,
    val channelUrl: String,
    val categoryId: String,
    val lastWatchedAt: Long = System.currentTimeMillis(),
    val watchCount: Int = 1,
)

package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY isCustom DESC, sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeFavorites(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels WHERE isFavorite = 1")
    suspend fun getFavoritesSnapshot(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE isCustom = 1")
    suspend fun getCustomSnapshot(): List<ChannelEntity>

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun getChannelCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: String, isFavorite: Boolean)

    @Query("DELETE FROM channels WHERE isCustom = 0 AND isFavorite = 0")
    suspend fun deleteNonCustomNonFavorite()

    @Query("DELETE FROM channels WHERE id = :channelId AND isCustom = 1")
    suspend fun deleteCustomChannel(channelId: String)

    @Query("DELETE FROM channels WHERE isCustom = 0")
    suspend fun clearScrapedCache()

    @Transaction
    suspend fun replaceScrapedChannels(freshChannels: List<ChannelEntity>) {
        val existingFavorites = getFavoritesSnapshot().associateBy { it.id }
        deleteNonCustomNonFavorite()
        val merged = freshChannels.map { item ->
            val wasFav = existingFavorites[item.id]?.isFavorite == true
            item.copy(isFavorite = wasFav)
        }
        upsertChannels(merged)
    }

    @Query("SELECT * FROM watch_history ORDER BY lastWatchedAt DESC LIMIT 25")
    fun observeWatchHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE channelId = :channelId LIMIT 1")
    suspend fun getHistoryItem(channelId: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history")
    suspend fun clearWatchHistory()
}

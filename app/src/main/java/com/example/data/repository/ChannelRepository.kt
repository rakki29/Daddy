package com.example.data.repository

import com.example.data.local.ChannelDao
import com.example.data.local.ChannelEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.AppSettings
import com.example.data.model.ChannelCategory
import com.example.data.model.ChannelItem
import com.example.data.model.ThemeMode
import com.example.data.network.ChannelHtmlParser
import com.example.data.network.ChannelRemoteSource
import com.example.data.network.FetchResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ChannelRepository(
    private val dao: ChannelDao,
    private val settingsStore: SettingsDataStore,
    private val remoteSource: ChannelRemoteSource = ChannelRemoteSource(),
) {
    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    val channelsFlow: Flow<List<ChannelItem>> = combine(
        dao.observeAllChannels(),
        dao.observeWatchHistory(),
    ) { entities, history ->
        val historyById = history.associateBy { it.channelId }
        entities.map { entity ->
            val h = historyById[entity.id]
            ChannelItem(
                id = entity.id,
                name = entity.name,
                url = entity.url,
                category = ChannelCategory.fromId(entity.categoryId),
                isFavorite = entity.isFavorite,
                isCustom = entity.isCustom,
                sortOrder = entity.sortOrder,
                lastWatchedAt = h?.lastWatchedAt,
                watchCount = h?.watchCount ?: 0,
            )
        }
    }

    val recentHistoryFlow: Flow<List<ChannelItem>> = combine(
        dao.observeWatchHistory(),
        dao.observeFavorites(),
    ) { history, favorites ->
        val favIds = favorites.map { it.id }.toSet()
        history.map { entry ->
            ChannelItem(
                id = entry.channelId,
                name = entry.channelName,
                url = entry.channelUrl,
                category = ChannelCategory.fromId(entry.categoryId),
                isFavorite = entry.channelId in favIds,
                lastWatchedAt = entry.lastWatchedAt,
                watchCount = entry.watchCount,
            )
        }
    }

    suspend fun refreshFromRemote(portalUrl: String): FetchResult {
        val result = remoteSource.fetchChannels(portalUrl)
        if (result is FetchResult.Success) {
            dao.replaceScrapedChannels(result.channels)
            settingsStore.setLastSyncTimestamp(System.currentTimeMillis())
        }
        return result
    }

    suspend fun importFromPortalDomJson(json: String, currentPageUrl: String): Int {
        val extracted = ChannelHtmlParser.parseFromDomJson(json, currentPageUrl)
        if (extracted.isNotEmpty()) {
            dao.replaceScrapedChannels(extracted)
            settingsStore.setLastSyncTimestamp(System.currentTimeMillis())
        }
        return extracted.size
    }

    suspend fun toggleFavorite(channel: ChannelItem) {
        val newFav = !channel.isFavorite
        val existingCount = dao.getChannelCount()
        if (existingCount == 0 || channel.id.isNotBlank()) {
            // Ensure the entity exists in channels table (e.g. if favorited from history after cache clear)
            dao.upsertChannel(
                ChannelEntity(
                    id = channel.id,
                    name = channel.name,
                    url = channel.url,
                    categoryId = channel.category.id,
                    isFavorite = newFav,
                    isCustom = channel.isCustom,
                    sortOrder = channel.sortOrder,
                )
            )
        }
        dao.setFavorite(channel.id, newFav)
    }

    suspend fun addCustomChannel(name: String, url: String): ChannelItem {
        val trimmedName = name.trim()
        val trimmedUrl = url.trim()
        val category = ChannelHtmlParser.classifyCategory(trimmedName)
        val id = ChannelHtmlParser.stableId(trimmedUrl)
        val entity = ChannelEntity(
            id = id,
            name = trimmedName,
            url = trimmedUrl,
            categoryId = category.id,
            isFavorite = true,
            isCustom = true,
            sortOrder = 0,
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsertChannel(entity)
        return ChannelItem(
            id = id,
            name = trimmedName,
            url = trimmedUrl,
            category = category,
            isFavorite = true,
            isCustom = true,
        )
    }

    suspend fun deleteCustomChannel(channelId: String) {
        dao.deleteCustomChannel(channelId)
    }

    suspend fun recordWatch(channel: ChannelItem) {
        val prev = dao.getHistoryItem(channel.id)
        dao.upsertHistory(
            WatchHistoryEntity(
                channelId = channel.id,
                channelName = channel.name,
                channelUrl = channel.url,
                categoryId = channel.category.id,
                lastWatchedAt = System.currentTimeMillis(),
                watchCount = (prev?.watchCount ?: 0) + 1,
            )
        )
    }

    suspend fun clearWatchHistory() = dao.clearWatchHistory()
    suspend fun clearScrapedCache() = dao.clearScrapedCache()
    suspend fun hasCachedChannels(): Boolean = dao.getChannelCount() > 0

    suspend fun updatePortalUrl(url: String) = settingsStore.setPortalUrl(url)
    suspend fun updatePopupShield(enabled: Boolean) = settingsStore.setPopupShield(enabled)
    suspend fun updateStrictDomainLock(enabled: Boolean) = settingsStore.setStrictDomainLock(enabled)
    suspend fun updateAutoLandscape(enabled: Boolean) = settingsStore.setAutoLandscape(enabled)
    suspend fun updateKeepScreenOn(enabled: Boolean) = settingsStore.setKeepScreenOn(enabled)
    suspend fun updateThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)
}

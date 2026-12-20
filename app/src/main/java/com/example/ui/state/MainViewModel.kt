package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AppTab
import com.example.data.model.ChannelCategory
import com.example.data.model.ChannelItem
import com.example.data.model.SyncState
import com.example.data.model.ThemeMode
import com.example.data.network.FetchResult
import com.example.data.repository.ChannelRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val selectedTab: AppTab = AppTab.CHANNELS,
    val allChannels: List<ChannelItem> = emptyList(),
    val filteredChannels: List<ChannelItem> = emptyList(),
    val favoriteChannels: List<ChannelItem> = emptyList(),
    val recentHistory: List<ChannelItem> = emptyList(),
    val availableCategories: List<ChannelCategory> = listOf(ChannelCategory.ALL),
    val selectedCategory: ChannelCategory = ChannelCategory.ALL,
    val searchQuery: String = "",
    val settings: AppSettings = AppSettings(),
    val syncState: SyncState = SyncState.Idle,
    val activePlayerChannel: ChannelItem? = null,
    val showAddChannelDialog: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ChannelRepository

    private val selectedTab = MutableStateFlow(AppTab.CHANNELS)
    private val selectedCategory = MutableStateFlow(ChannelCategory.ALL)
    private val searchQuery = MutableStateFlow("")
    private val syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    private val activePlayerChannel = MutableStateFlow<ChannelItem?>(null)
    private val showAddChannelDialog = MutableStateFlow(false)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    init {
        val db = AppDatabase.getInstance(application)
        val settingsStore = SettingsDataStore(application)
        repository = ChannelRepository(db.channelDao(), settingsStore)

        // Automatically attempt an initial live sync on launch if no channels are cached yet
        viewModelScope.launch {
            val hasCache = repository.hasCachedChannels()
            if (!hasCache) {
                refreshChannels()
            }
        }
    }

    private val filtersFlow = combine(
        selectedTab,
        selectedCategory,
        searchQuery,
        syncState,
        activePlayerChannel,
    ) { tab, category, query, sync, player ->
        FilterBundle(tab, category, query, sync, player)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.channelsFlow,
        repository.recentHistoryFlow,
        repository.settingsFlow,
        filtersFlow,
        showAddChannelDialog,
    ) { channels, history, settings, filters, addDialog ->
        val presentCategories = buildList {
            add(ChannelCategory.ALL)
            ChannelCategory.entries
                .filter { it != ChannelCategory.ALL }
                .forEach { cat ->
                    if (channels.any { it.category == cat }) add(cat)
                }
        }
        val effectiveCategory = if (filters.category in presentCategories) {
            filters.category
        } else {
            ChannelCategory.ALL
        }
        val trimmedQuery = filters.query.trim().lowercase()
        val filtered = channels.filter { ch ->
            val matchesCat = effectiveCategory == ChannelCategory.ALL || ch.category == effectiveCategory
            val matchesQuery = trimmedQuery.isEmpty() ||
                ch.name.lowercase().contains(trimmedQuery) ||
                ch.category.name.lowercase().contains(trimmedQuery)
            matchesCat && matchesQuery
        }
        val syncedPlayer = filters.player?.let { playing ->
            channels.firstOrNull { it.id == playing.id } ?: playing
        }

        MainUiState(
            selectedTab = filters.tab,
            allChannels = channels,
            filteredChannels = filtered,
            favoriteChannels = channels.filter { it.isFavorite },
            recentHistory = history,
            availableCategories = presentCategories,
            selectedCategory = effectiveCategory,
            searchQuery = filters.query,
            settings = settings,
            syncState = filters.sync,
            activePlayerChannel = syncedPlayer,
            showAddChannelDialog = addDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    fun selectTab(tab: AppTab) {
        selectedTab.value = tab
    }

    fun selectCategory(category: ChannelCategory) {
        selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun refreshChannels() {
        viewModelScope.launch {
            syncState.value = SyncState.Loading
            val url = repository.settingsFlow.first().portalUrl
            when (val result = repository.refreshFromRemote(url)) {
                is FetchResult.Success -> {
                    syncState.value = SyncState.Success(result.channels.size)
                    _toastMessage.tryEmit("تم تحديث ${result.channels.size} قناة بنجاح")
                }
                is FetchResult.Failure -> {
                    val hasCache = repository.hasCachedChannels()
                    syncState.value = SyncState.Error(result.reason, hasCache)
                }
            }
        }
    }

    fun importExtractedChannels(json: String, currentPageUrl: String) {
        viewModelScope.launch {
            val count = repository.importFromPortalDomJson(json, currentPageUrl)
            if (count > 0) {
                syncState.value = SyncState.Success(count, fromPortalExtract = true)
                _toastMessage.tryEmit("تم استخراج وحفظ $count قناة من الصفحة")
                selectedTab.value = AppTab.CHANNELS
            } else {
                _toastMessage.tryEmit("لم يتم العثور على روابط قنوات في هذه الصفحة الحالية")
            }
        }
    }

    fun openChannel(channel: ChannelItem) {
        activePlayerChannel.value = channel
        viewModelScope.launch {
            repository.recordWatch(channel)
        }
    }

    fun closePlayer() {
        activePlayerChannel.value = null
    }

    fun toggleFavorite(channel: ChannelItem) {
        viewModelScope.launch {
            repository.toggleFavorite(channel)
        }
    }

    fun setShowAddChannelDialog(visible: Boolean) {
        showAddChannelDialog.value = visible
    }

    fun addCustomChannel(name: String, url: String) {
        viewModelScope.launch {
            repository.addCustomChannel(name, url)
            showAddChannelDialog.value = false
            _toastMessage.tryEmit("تمت إضافة القناة «${name.trim()}» إلى قائمتك")
        }
    }

    fun deleteCustomChannel(channelId: String) {
        viewModelScope.launch {
            repository.deleteCustomChannel(channelId)
        }
    }

    fun updatePortalUrl(url: String) {
        viewModelScope.launch {
            repository.updatePortalUrl(url)
            _toastMessage.tryEmit("تم حفظ رابط المصدر بنجاح")
        }
    }

    fun updatePopupShield(enabled: Boolean) {
        viewModelScope.launch { repository.updatePopupShield(enabled) }
    }

    fun updateStrictDomainLock(enabled: Boolean) {
        viewModelScope.launch { repository.updateStrictDomainLock(enabled) }
    }

    fun updateAutoLandscape(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoLandscape(enabled) }
    }

    fun updateKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { repository.updateKeepScreenOn(enabled) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.updateThemeMode(mode) }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
            _toastMessage.tryEmit("تم مسح سجل المشاهدة")
        }
    }

    fun clearScrapedCache() {
        viewModelScope.launch {
            repository.clearScrapedCache()
            syncState.value = SyncState.Idle
            _toastMessage.tryEmit("تم مسح ذاكرة القنوات المؤقتة")
        }
    }

    private data class FilterBundle(
        val tab: AppTab,
        val category: ChannelCategory,
        val query: String,
        val sync: SyncState,
        val player: ChannelItem?,
    )
}

package com.example.data.model

import androidx.annotation.StringRes
import com.example.R

enum class ChannelCategory(
    val id: String,
    @param:StringRes val labelRes: Int,
    val badgeText: String,
) {
    ALL("all", R.string.cat_all, "ALL"),
    BEIN("bein", R.string.cat_bein, "bS"),
    SKY("sky", R.string.cat_sky, "SKY"),
    TNT("tnt", R.string.cat_tnt, "TNT"),
    ESPN("espn", R.string.cat_espn, "ESPN"),
    FOX("fox", R.string.cat_fox, "FOX"),
    DAZN("dazn", R.string.cat_dazn, "DZ"),
    ARAB("arab", R.string.cat_arab, "AR"),
    US_LEAGUES("us_leagues", R.string.cat_us_leagues, "US"),
    OTHER("other", R.string.cat_other, "TV");

    companion object {
        fun fromId(id: String): ChannelCategory =
            entries.firstOrNull { it.id == id } ?: OTHER
    }
}

enum class ThemeMode(val id: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String): ThemeMode =
            entries.firstOrNull { it.id == id } ?: DARK
    }
}

data class ChannelItem(
    val id: String,
    val name: String,
    val url: String,
    val category: ChannelCategory,
    val isFavorite: Boolean = false,
    val isCustom: Boolean = false,
    val sortOrder: Int = 0,
    val lastWatchedAt: Long? = null,
    val watchCount: Int = 0,
)

data class AppSettings(
    val portalUrl: String = DEFAULT_PORTAL_URL,
    val popupShieldEnabled: Boolean = true,
    val strictDomainLock: Boolean = false,
    val autoLandscape: Boolean = true,
    val keepScreenOn: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val lastSyncTimestamp: Long = 0L,
) {
    companion object {
        const val DEFAULT_PORTAL_URL = "https://dlstreams.pk/24-7-channels.php"
    }
}

sealed interface SyncState {
    data object Idle : SyncState
    data object Loading : SyncState
    data class Success(val count: Int, val fromPortalExtract: Boolean = false) : SyncState
    data class Error(val message: String, val hasCachedData: Boolean) : SyncState
}

enum class AppTab {
    CHANNELS,
    FAVORITES,
    PORTAL,
    SETTINGS,
}

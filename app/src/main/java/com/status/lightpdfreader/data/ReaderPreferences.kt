package com.status.lightpdfreader.data

import android.content.Context
import androidx.core.net.toUri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.status.lightpdfreader.ui.theme.DarkMode
import com.status.lightpdfreader.ui.theme.UserAppearance
import com.status.lightpdfreader.ui.theme.legacyThemeHue
import com.status.lightpdfreader.ui.theme.normalizeThemeHue
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.readerDataStore by preferencesDataStore(name = "reader_preferences")

@Serializable
data class RecentDocument(
    val uri: String,
    val displayName: String,
    val lastOpenedAt: Long,
    val lastPage: Int = 0,
    val pageCount: Int = 0,
    val pinned: Boolean = false,
)

data class ReaderPreferencesState(
    val appearance: UserAppearance = UserAppearance(),
    val orientationMode: ReaderOrientation = ReaderOrientation.SYSTEM,
    val pageFilter: ReaderPageFilter = ReaderPageFilter.NONE,
    val keepScreenOn: Boolean = false,
    val volumeKeyNavigation: Boolean = false,
    val recentDocuments: List<RecentDocument> = emptyList(),
)

enum class ReaderPageFilter(val key: String) {
    NONE("none"),
    NIGHT("night"),
    SEPIA("sepia");

    companion object {
        fun fromKey(key: String?): ReaderPageFilter = entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class ReaderOrientation(val key: String) {
    SYSTEM("system"),
    PORTRAIT("portrait"),
    LANDSCAPE("landscape");

    companion object {
        fun fromKey(key: String?): ReaderOrientation = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

class ReaderPreferences(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val state: Flow<ReaderPreferencesState> = context.readerDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map(::toState)

    suspend fun setThemeHue(hue: Float) {
        context.readerDataStore.edit { it[THEME_HUE] = normalizeThemeHue(hue) }
    }

    suspend fun setDarkMode(mode: DarkMode) {
        context.readerDataStore.edit { it[DARK_MODE] = mode.key }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.readerDataStore.edit { it[USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setOrientationMode(mode: ReaderOrientation) {
        context.readerDataStore.edit { it[ORIENTATION_MODE] = mode.key }
    }

    suspend fun setPageFilter(filter: ReaderPageFilter) {
        context.readerDataStore.edit { it[PAGE_FILTER] = filter.key }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.readerDataStore.edit { it[KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setVolumeKeyNavigation(enabled: Boolean) {
        context.readerDataStore.edit { it[VOLUME_KEY_NAVIGATION] = enabled }
    }

    suspend fun recordOpen(document: RecentDocument) {
        updateRecent { current ->
            val previous = current.firstOrNull { it.uri == document.uri }
            val opened = document.copy(
                lastPage = (previous?.lastPage ?: document.lastPage)
                    .coerceIn(0, (document.pageCount - 1).coerceAtLeast(0)),
                pinned = previous?.pinned ?: document.pinned,
            )
            orderRecentDocuments(listOf(opened) + current.filterNot { it.uri == document.uri })
        }
    }

    suspend fun togglePinned(uri: String) {
        updateRecent { current ->
            val updated = current.map { doc ->
                if (doc.uri == uri) doc.copy(pinned = !doc.pinned) else doc
            }
            orderRecentDocuments(updated)
        }
    }

    suspend fun updateReadingPosition(uri: String, page: Int) {
        context.readerDataStore.edit { preferences ->
            val current = decodeRecent(preferences[RECENT_DOCUMENTS])
            val target = current.firstOrNull { it.uri == uri } ?: return@edit
            if (target.lastPage == page) return@edit
            val updated = current.map { document ->
                if (document.uri == uri) document.copy(lastPage = page) else document
            }
            preferences[RECENT_DOCUMENTS] = json.encodeToString(updated)
        }
    }

    suspend fun removeRecent(uri: String) {
        updateRecent { current -> current.filterNot { it.uri == uri } }
    }

    private suspend fun updateRecent(transform: (List<RecentDocument>) -> List<RecentDocument>) {
        var removedUris = emptyList<String>()
        context.readerDataStore.edit { preferences ->
            val current = decodeRecent(preferences[RECENT_DOCUMENTS])
            val updated = trimRecentDocuments(transform(current), MAX_RECENT)
            removedUris = current.map { it.uri }.filterNot { oldUri ->
                updated.any { it.uri == oldUri }
            }
            preferences[RECENT_DOCUMENTS] = json.encodeToString(updated)
        }
        removedUris.forEach { uri ->
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    uri.toUri(),
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
    }

    private fun toState(preferences: Preferences): ReaderPreferencesState = ReaderPreferencesState(
        appearance = UserAppearance(
            themeHue = preferences[THEME_HUE]?.let(::normalizeThemeHue)
                ?: legacyThemeHue(preferences[THEME_COLOR]),
            darkMode = DarkMode.fromKey(preferences[DARK_MODE]),
            useDynamicColor = preferences[USE_DYNAMIC_COLOR] ?: false,
        ),
        orientationMode = ReaderOrientation.fromKey(preferences[ORIENTATION_MODE]),
        pageFilter = ReaderPageFilter.fromKey(preferences[PAGE_FILTER]),
        keepScreenOn = preferences[KEEP_SCREEN_ON] ?: false,
        volumeKeyNavigation = preferences[VOLUME_KEY_NAVIGATION] ?: false,
        recentDocuments = orderRecentDocuments(decodeRecent(preferences[RECENT_DOCUMENTS])),
    )

    private fun decodeRecent(value: String?): List<RecentDocument> = if (value == null) {
        emptyList()
    } else {
        runCatching { json.decodeFromString<List<RecentDocument>>(value) }.getOrDefault(emptyList())
    }

    private companion object {
        const val MAX_RECENT = 30
        val THEME_HUE = floatPreferencesKey("theme_hue")
        // Kept for migrating settings written by version 0.1.0.
        val THEME_COLOR = stringPreferencesKey("theme_color")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val ORIENTATION_MODE = stringPreferencesKey("reader_orientation")
        val PAGE_FILTER = stringPreferencesKey("reader_page_filter")
        val KEEP_SCREEN_ON = booleanPreferencesKey("reader_keep_screen_on")
        val VOLUME_KEY_NAVIGATION = booleanPreferencesKey("reader_volume_key_navigation")
        val RECENT_DOCUMENTS = stringPreferencesKey("recent_documents")
    }
}

internal fun orderRecentDocuments(documents: List<RecentDocument>): List<RecentDocument> {
    val (pinned, unpinned) = documents.partition { it.pinned }
    return pinned + unpinned
}

internal fun trimRecentDocuments(documents: List<RecentDocument>, maxCount: Int): List<RecentDocument> {
    val ordered = orderRecentDocuments(documents)
    val pinned = ordered.filter { it.pinned }
    if (pinned.size >= maxCount) return pinned.take(maxCount)
    val remaining = maxCount - pinned.size
    return pinned + ordered.filterNot { it.pinned }.take(remaining)
}

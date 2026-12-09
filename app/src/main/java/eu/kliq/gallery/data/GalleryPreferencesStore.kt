package eu.kliq.gallery.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import eu.kliq.gallery.domain.model.AlbumSortOrder
import eu.kliq.gallery.domain.model.GalleryPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val PREFERENCES_FILE = "gallery_prefs"
private const val SORT_KEY = "sorting-type-key"
private const val PROGRESS_KEY = "show-progress-bar-key"

interface GallerySettings {
    val preferences: Flow<GalleryPreferences>
    suspend fun setSortOrder(value: AlbumSortOrder)
    suspend fun setShowProgress(value: Boolean)
}

private val Context.galleryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gallery_preferences",
    produceMigrations = { context -> listOf(SharedPreferencesMigration(context, PREFERENCES_FILE)) },
)

class GalleryPreferencesStore(context: Context) : GallerySettings {
    private val store = context.applicationContext.galleryDataStore
    private val sortOrderKey = intPreferencesKey(SORT_KEY)
    private val progressKey = booleanPreferencesKey(PROGRESS_KEY)

    override val preferences: Flow<GalleryPreferences> = store.data.map { values ->
        GalleryPreferences(
            sortOrder = AlbumSortOrder.fromLegacy(values[sortOrderKey] ?: AlbumSortOrder.DATE_DESC.legacyValue),
            showImageDownloadProgress = values[progressKey] ?: true,
        )
    }

    override suspend fun setSortOrder(value: AlbumSortOrder) {
        store.edit { it[sortOrderKey] = value.legacyValue }
    }

    override suspend fun setShowProgress(value: Boolean) {
        store.edit { it[progressKey] = value }
    }
}

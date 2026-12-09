package eu.kliq.gallery.data

import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import eu.kliq.gallery.domain.model.AlbumSortOrder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyPreferencesMigrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearStoreAndSeedLegacyPreferences() {
        context.preferencesDataStoreFile("gallery_preferences").delete()
        context.getSharedPreferences("gallery_prefs", 0).edit()
            .clear()
            .putInt("sorting-type-key", AlbumSortOrder.NAME_ASC.legacyValue)
            .putBoolean("show-progress-bar-key", false)
            .commit()
    }

    @Test
    fun migratesExistingSortAndProgressValues() = runBlocking {
        val preferences = GalleryPreferencesStore(context).preferences.first()

        assertEquals(AlbumSortOrder.NAME_ASC, preferences.sortOrder)
        assertEquals(false, preferences.showImageDownloadProgress)
    }
}

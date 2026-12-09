package eu.kliq.gallery.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.activity.ComponentActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.kliq.gallery.R
import eu.kliq.gallery.data.GalleryDataSource
import eu.kliq.gallery.data.GallerySettings
import eu.kliq.gallery.domain.model.Album
import eu.kliq.gallery.domain.model.AlbumSortOrder
import eu.kliq.gallery.domain.model.GalleryImage
import eu.kliq.gallery.domain.model.GalleryPreferences
import eu.kliq.gallery.ui.albums.AlbumsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlbumsNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun opensAlbumGridAndPreservesImageOrder() {
        val viewModel = AlbumsViewModel(FakeCatalog, FakeSettings, SavedStateHandle())
        composeRule.setContent { GalleryApp(viewModel) }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Album A").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Album A").performClick()
        composeRule.onNodeWithContentDescription("a").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("b").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("b").performClick()
        composeRule.onNodeWithTag("viewer-page-2").assertIsDisplayed()
        composeRule.onNodeWithTag("viewer-page-2").performTouchInput { swipeLeft() }
        composeRule.onNodeWithTag("viewer-page-3").assertIsDisplayed()
        composeRule.onNodeWithTag("viewer-page-3").performTouchInput { swipeRight() }
        composeRule.onNodeWithTag("viewer-page-2").assertIsDisplayed()
        composeRule.onNodeWithTag("zoomable-b").performTouchInput {
            val middle = center
            down(0, middle + Offset(-40f, 0f))
            down(1, middle + Offset(40f, 0f))
            moveTo(0, middle + Offset(-80f, 0f), delayMillis = 100)
            moveTo(1, middle + Offset(80f, 0f), delayMillis = 100)
            up(0)
            up(1)
        }
        assertEquals(
            composeRule.activity.getString(R.string.image_zoom_level, 200),
            composeRule.onNodeWithTag("zoomable-b")
                .fetchSemanticsNode()
                .config[SemanticsProperties.StateDescription],
        )
        composeRule.onNodeWithTag("viewer-page-2").performTouchInput { swipeLeft() }
        composeRule.onNodeWithTag("viewer-page-2").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity {
            it.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.onNodeWithContentDescription("a").assertIsDisplayed()
    }

    private object FakeCatalog : GalleryDataSource {
        private val resource = "android.resource://eu.kliq.gallery/${R.mipmap.ic_launcher}"
        private val images = listOf("a", "b", "c").map { name ->
            GalleryImage("Album A", name, resource, resource)
        }
        private val album = Album("Album A", "2025-01-01", emptyList(), images, images.first())

        override suspend fun fetchAlbums() = listOf(album)
        override suspend fun fetchVersion() = "fixture"
    }

    private object FakeSettings : GallerySettings {
        private val state = MutableStateFlow(GalleryPreferences())
        override val preferences: Flow<GalleryPreferences> = state

        override suspend fun setSortOrder(value: AlbumSortOrder) {
            state.value = state.value.copy(sortOrder = value)
        }

        override suspend fun setShowProgress(value: Boolean) {
            state.value = state.value.copy(showImageDownloadProgress = value)
        }
    }
}

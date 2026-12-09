package eu.kliq.gallery.domain

import eu.kliq.gallery.domain.model.Album
import eu.kliq.gallery.domain.model.AlbumSortOrder
import eu.kliq.gallery.domain.model.AlbumsUiState
import eu.kliq.gallery.domain.model.GalleryImage
import eu.kliq.gallery.domain.model.GalleryPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumCatalogTest {
    private val albums = listOf(
        album("Beta", "2024-01-01", listOf("travel")),
        album("Alpha", "2025-01-01", listOf("family")),
        album("Gamma", "2023-01-01", listOf("TRAVEL")),
    )

    @Test
    fun supportsAllLegacySortOrdersAndUnknownValues() {
        assertEquals(
            listOf("Gamma", "Beta", "Alpha"),
            visible(AlbumSortOrder.DATE_ASC).map { it.name },
        )
        assertEquals(
            listOf("Alpha", "Beta", "Gamma"),
            visible(AlbumSortOrder.DATE_DESC).map { it.name },
        )
        assertEquals(
            listOf("Alpha", "Beta", "Gamma"),
            visible(AlbumSortOrder.NAME_ASC).map { it.name },
        )
        assertEquals(
            listOf("Gamma", "Beta", "Alpha"),
            visible(AlbumSortOrder.NAME_DESC).map { it.name },
        )
        assertEquals(AlbumSortOrder.DATE_DESC, AlbumSortOrder.fromLegacy(999))
    }

    @Test
    fun filtersNamesAndTagsCaseInsensitively() {
        assertEquals(listOf("Alpha"), visible(AlbumSortOrder.DATE_DESC, "aLP").map { it.name })
        assertEquals(listOf("Beta", "Gamma"), visible(AlbumSortOrder.DATE_DESC, "travel").map { it.name })
        assertEquals(emptyList<Album>(), visible(AlbumSortOrder.DATE_DESC, " "))
        assertEquals(3, visible(AlbumSortOrder.DATE_DESC, "").size)
    }

    private fun visible(order: AlbumSortOrder, query: String = "") =
        AlbumsUiState(
            albums = albums,
            query = query,
            preferences = GalleryPreferences(sortOrder = order),
        ).visibleAlbums

    private fun album(name: String, date: String, tags: List<String>): Album {
        val image = GalleryImage(name, "image.jpg", "thumb", "full")
        return Album(name, date, tags, listOf(image), image)
    }
}

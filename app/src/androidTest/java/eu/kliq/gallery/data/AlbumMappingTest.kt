package eu.kliq.gallery.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
class AlbumMappingTest {
    @Test
    fun mapsDefaultsOrderingUrlsAndCoverFromLegacyContract() {
        val album = mapAlbum(
            AlbumDto(
                name = "summer photos",
                images = listOf("z", "a"),
            ),
            serviceBaseUrl = "https://kliq.eu/galeria",
            random = Random(0),
        )!!

        assertEquals("2007-01-01", album.date)
        assertEquals(listOf("a", "z"), album.images.map { it.name })
        assertEquals(
            "https://kliq.eu/galeria/albums/summer%20photos/a.thumbnail",
            album.images.first().thumbnailUrl,
        )
        assertEquals(
            "https://kliq.eu/galeria/albums/summer%20photos/a.jpg",
            album.images.first().fullImageUrl,
        )
        assertTrue(album.images.contains(album.coverImage))
    }
}

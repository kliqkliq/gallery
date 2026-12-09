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
    fun mapsYearAlbumAndOrientationListsToR2ObjectPaths() {
        val album = mapAlbum(
            AlbumDto(
                name = "00",
                landscape = listOf("IMG_1151"),
                portrait = listOf("IMG_1189", "IMG_1150"),
                square = emptyList(),
            ),
            year = "2016",
            imageStorageBaseUrl = "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/",
            random = Random(0),
        )!!

        assertEquals("2016", album.date)
        assertEquals("00", album.name)
        assertEquals(listOf("IMG_1150", "IMG_1151", "IMG_1189"), album.images.map { it.name })
        assertEquals(
            "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/img/201600IMG_1150.w320.jpg",
            album.images.first().thumbnailUrl,
        )
        assertEquals(
            "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/img/201600IMG_1150.w2048.jpg",
            album.images.first().fullImageUrl,
        )
        assertEquals(
            "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/img/201600IMG_1151.w320.jpg",
            album.images[1].thumbnailUrl,
        )
        assertTrue(album.images.contains(album.coverImage))
    }

    @Test
    fun omitsAlbumsWithoutAUsableYearOrImages() {
        assertEquals(
            null,
            mapAlbum(
                AlbumDto(name = "00", portrait = listOf("IMG_1")),
                year = null,
                imageStorageBaseUrl = "https://example.test",
            ),
        )
        assertEquals(
            null,
            mapAlbum(
                AlbumDto(name = "00"),
                year = "2016",
                imageStorageBaseUrl = "https://example.test",
            ),
        )
    }
}

package eu.kliq.gallery.data

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.io.IOException

class GalleryRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: GalleryRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val serverRoot = server.url("/galeria").toString().trimEnd('/')
        repository = GalleryRepository(
            client = OkHttpClient(),
            catalogUrl = "$serverRoot/data.json",
            versionApiBaseUrl = serverRoot,
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun requestsCatalogObjectPathEvenWhenEmpty() {
        server.enqueue(MockResponse().setBody("[]"))
        assertThrows(IOException::class.java) {
            runBlocking { repository.fetchAlbums() }
        }
        assertEquals("/galeria/data.json", server.takeRequest().path)
    }

    @Test
    fun parsesYearGroupedCatalogAndBuildsR2ImageUrls() = runBlocking {
        server.enqueue(
            MockResponse().setBody(
                """[{"year":"2016","albums":[{"name":"00","landscape":["IMG_1151"],"portrait":["IMG_1150"],"square":[]}]}]""",
            ),
        )

        val album = repository.fetchAlbums().single()

        assertEquals("2016", album.date)
        assertEquals(listOf("IMG_1150", "IMG_1151"), album.images.map { it.name })
        assertEquals(
            "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/img/201600IMG_1150.w320.jpg",
            album.images.first().thumbnailUrl,
        )
        assertEquals(
            "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/img/201600IMG_1150.w2048.jpg",
            album.images.first().fullImageUrl,
        )
        assertEquals("/galeria/data.json", server.takeRequest().path)
    }

    @Test
    fun fetchesVersionFromExistingPathAndPreservesBody() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("v5\n"))

        assertEquals("v5\n", repository.fetchVersion())
        assertEquals("/galeria/version", server.takeRequest().path)
    }

    @Test
    fun rejectsEmptyCatalog() {
        server.enqueue(MockResponse().setBody("[]"))
        assertThrows(IOException::class.java) {
            runBlocking { repository.fetchAlbums() }
        }
    }

    @Test
    fun rejectsUnsuccessfulStatusCode() {
        server.enqueue(MockResponse().setResponseCode(500).setBody("failure"))
        assertThrows(IOException::class.java) {
            runBlocking { repository.fetchVersion() }
        }
    }
}

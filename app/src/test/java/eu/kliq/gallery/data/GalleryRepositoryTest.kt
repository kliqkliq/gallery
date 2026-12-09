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
        repository = GalleryRepository(
            client = OkHttpClient(),
            serviceBaseUrl = server.url("/galeria").toString().trimEnd('/'),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun requestsCatalogFromExistingPathEvenWhenEmpty() {
        server.enqueue(MockResponse().setBody("[]"))
        assertThrows(IOException::class.java) {
            runBlocking { repository.fetchAlbums() }
        }
        assertEquals("/galeria/data_v2.json", server.takeRequest().path)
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

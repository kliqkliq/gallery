package eu.kliq.gallery.data

import android.net.Uri
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import eu.kliq.gallery.domain.model.Album
import eu.kliq.gallery.domain.model.GalleryImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.random.Random

private const val SERVICE_ROOT = "https://kliq.eu/galeria"

interface GalleryDataSource {
    suspend fun fetchAlbums(): List<Album>
    suspend fun fetchVersion(): String
}

data class AlbumDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("images") val images: List<String>? = null,
    @SerializedName("tags") val tags: List<String>? = null,
)

class GalleryRepository(
    private val client: OkHttpClient,
    private val gson: Gson = Gson(),
    private val random: Random = Random.Default,
    private val serviceBaseUrl: String = SERVICE_ROOT,
) : GalleryDataSource {
    override suspend fun fetchAlbums(): List<Album> = withContext(Dispatchers.IO) {
        val json = get("$serviceBaseUrl/data_v2.json")
        val entries = try {
            gson.fromJson(json, Array<AlbumDto>::class.java)
        } catch (error: JsonParseException) {
            throw IOException("Gallery catalog is invalid", error)
        } ?: throw IOException("Gallery catalog is empty")

        entries.mapNotNull { mapAlbum(it, serviceBaseUrl, random) }.also {
            if (it.isEmpty()) throw IOException("Gallery catalog contains no usable albums")
        }
    }

    override suspend fun fetchVersion(): String = withContext(Dispatchers.IO) {
        get("$serviceBaseUrl/version")
    }

    private fun get(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 6.1; WOW64) AppleWebKit/537.11 " +
                    "(KHTML, like Gecko) Chrome/23.0.1271.95 Safari/537.11",
            )
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code != 200 && response.code != 201) {
                throw IOException("Gallery request failed with HTTP ${response.code}")
            }
            return response.body?.string() ?: throw IOException("Gallery response had no body")
        }
    }

    companion object {
        fun createHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}

internal fun mapAlbum(dto: AlbumDto, serviceBaseUrl: String, random: Random = Random.Default): Album? {
    val name = dto.name?.takeIf { it.isNotBlank() } ?: return null
    val imageNames = dto.images.orEmpty().filter { it.isNotBlank() }.sorted()
    if (imageNames.isEmpty()) return null

    val albumPath = "$serviceBaseUrl/albums/${Uri.encode(name)}"
    val images = imageNames.map { imageName ->
        val baseUrl = "$albumPath/$imageName"
        GalleryImage(
            albumName = name,
            name = imageName,
            thumbnailUrl = "$baseUrl.thumbnail",
            fullImageUrl = "$baseUrl.jpg",
        )
    }
    return Album(
        name = name,
        date = dto.date ?: "2007-01-01",
        tags = dto.tags.orEmpty(),
        images = images,
        coverImage = images[random.nextInt(images.size)],
    )
}

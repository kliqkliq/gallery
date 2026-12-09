package eu.kliq.gallery.data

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

private const val CATALOG_URL = "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev/data.json"
private const val VERSION_API_ROOT = "https://kliq.eu/galeria"
private const val IMAGE_STORAGE_ROOT = "https://pub-3dbd444c9f8f4cd189242a10f8dfee0a.r2.dev"

interface GalleryDataSource {
    suspend fun fetchAlbums(): List<Album>
    suspend fun fetchVersion(): String
}

data class GalleryYearDto(
    @SerializedName("year") val year: String? = null,
    @SerializedName("albums") val albums: List<AlbumDto>? = null,
)

data class AlbumDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("landscape") val landscape: List<String>? = null,
    @SerializedName("portrait") val portrait: List<String>? = null,
    @SerializedName("square") val square: List<String>? = null,
)

class GalleryRepository(
    private val client: OkHttpClient,
    private val gson: Gson = Gson(),
    private val random: Random = Random.Default,
    private val catalogUrl: String = CATALOG_URL,
    private val versionApiBaseUrl: String = VERSION_API_ROOT,
    private val imageStorageBaseUrl: String = IMAGE_STORAGE_ROOT,
) : GalleryDataSource {
    override suspend fun fetchAlbums(): List<Album> = withContext(Dispatchers.IO) {
        val json = get(catalogUrl)
        val entries = try {
            gson.fromJson(json, Array<GalleryYearDto>::class.java)
        } catch (error: JsonParseException) {
            throw IOException("Gallery catalog is invalid", error)
        } ?: throw IOException("Gallery catalog is empty")

        entries.flatMap { year ->
            year.albums.orEmpty().mapNotNull { album ->
                mapAlbum(album, year.year, imageStorageBaseUrl, random)
            }
        }.also {
            if (it.isEmpty()) throw IOException("Gallery catalog contains no usable albums")
        }
    }

    override suspend fun fetchVersion(): String = withContext(Dispatchers.IO) {
        get("$versionApiBaseUrl/version")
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

internal fun mapAlbum(
    dto: AlbumDto,
    year: String?,
    imageStorageBaseUrl: String,
    random: Random = Random.Default,
): Album? {
    val name = dto.name?.takeIf { it.isNotBlank() } ?: return null
    val albumYear = year?.takeIf { it.isNotBlank() } ?: return null
    val imageNames = (dto.landscape.orEmpty() + dto.portrait.orEmpty() + dto.square.orEmpty())
        .filter { it.isNotBlank() }
        .sorted()
    if (imageNames.isEmpty()) return null

    val imagePrefix = "${imageStorageBaseUrl.trimEnd('/')}/img/$albumYear$name"
    val images = imageNames.map { imageName ->
        val imageBaseUrl = "$imagePrefix$imageName"
        GalleryImage(
            albumName = name,
            name = imageName,
            thumbnailUrl = "$imageBaseUrl.w320.jpg",
            fullImageUrl = "$imageBaseUrl.w2048.jpg",
        )
    }
    return Album(
        name = name,
        date = albumYear,
        tags = emptyList(),
        images = images,
        coverImage = images[random.nextInt(images.size)],
    )
}

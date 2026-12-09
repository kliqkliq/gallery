package eu.kliq.gallery

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import eu.kliq.gallery.data.GalleryPreferencesStore
import eu.kliq.gallery.data.GalleryRepository
import eu.kliq.gallery.data.ImageProgressTracker
import okhttp3.OkHttpClient

class GalleryApplication : Application(), ImageLoaderFactory {
    val imageProgressTracker = ImageProgressTracker()
    val httpClient: OkHttpClient by lazy {
        GalleryRepository.createHttpClient()
            .newBuilder()
            .addNetworkInterceptor(imageProgressTracker.networkInterceptor())
            .build()
    }
    val galleryRepository: GalleryRepository by lazy { GalleryRepository(httpClient) }
    val preferencesStore: GalleryPreferencesStore by lazy { GalleryPreferencesStore(this) }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(httpClient)
            .crossfade(false)
            .build()
}

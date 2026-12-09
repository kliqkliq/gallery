package eu.kliq.gallery

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import eu.kliq.gallery.ui.GalleryApp
import eu.kliq.gallery.ui.albums.AlbumsViewModel

class MainActivity : androidx.activity.ComponentActivity() {
    private lateinit var albumsViewModel: AlbumsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as GalleryApplication
        val factory = viewModelFactory {
            initializer {
                AlbumsViewModel(
                    app.galleryRepository,
                    app.preferencesStore,
                    createSavedStateHandle(),
                )
            }
        }
        albumsViewModel = ViewModelProvider(this, factory)[AlbumsViewModel::class.java]
        setContent { GalleryApp(albumsViewModel) }
    }

    override fun onResume() {
        super.onResume()
        if (::albumsViewModel.isInitialized) albumsViewModel.checkVersionOnResume()
    }
}

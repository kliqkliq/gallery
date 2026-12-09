package eu.kliq.gallery.domain.model

enum class AlbumSortOrder(val legacyValue: Int) {
    DATE_ASC(101),
    DATE_DESC(102),
    NAME_ASC(201),
    NAME_DESC(202);

    companion object {
        fun fromLegacy(value: Int): AlbumSortOrder =
            entries.firstOrNull { it.legacyValue == value } ?: DATE_DESC
    }
}

data class GalleryImage(
    val albumName: String,
    val name: String,
    val thumbnailUrl: String,
    val fullImageUrl: String,
)

data class Album(
    val name: String,
    val date: String,
    val tags: List<String>,
    val images: List<GalleryImage>,
    val coverImage: GalleryImage,
)

data class GalleryPreferences(
    val sortOrder: AlbumSortOrder = AlbumSortOrder.DATE_DESC,
    val showImageDownloadProgress: Boolean = true,
)

data class AlbumsUiState(
    val albums: List<Album> = emptyList(),
    val query: String = "",
    val preferences: GalleryPreferences = GalleryPreferences(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
) {
    val visibleAlbums: List<Album>
        get() = albums
            .asSequence()
            .filter { album ->
                query.isEmpty() ||
                    album.name.contains(query, ignoreCase = true) ||
                    album.tags.any { it.contains(query, ignoreCase = true) }
            }
            .sortedWith(
                when (preferences.sortOrder) {
                    AlbumSortOrder.DATE_ASC -> compareBy { it.date }
                    AlbumSortOrder.DATE_DESC -> compareByDescending { it.date }
                    AlbumSortOrder.NAME_ASC -> compareBy { it.name }
                    AlbumSortOrder.NAME_DESC -> compareByDescending { it.name }
                },
            )
            .toList()
}

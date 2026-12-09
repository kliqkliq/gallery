package eu.kliq.gallery.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import eu.kliq.gallery.BuildConfig
import eu.kliq.gallery.GalleryApplication
import eu.kliq.gallery.R
import eu.kliq.gallery.domain.model.Album
import eu.kliq.gallery.domain.model.AlbumSortOrder
import eu.kliq.gallery.domain.model.GalleryImage
import eu.kliq.gallery.ui.albums.AlbumsViewModel
import kotlinx.coroutines.launch

private val galleryColors = darkColorScheme(
    primary = Color(0xFF94D0FF),
    secondary = Color(0xFFB4D0F0),
    background = Color(0xFF222222),
    surface = Color(0xFF333333),
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun GalleryApp(viewModel: AlbumsViewModel) {
    MaterialTheme(colorScheme = galleryColors) {
        GalleryNavigation(viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalleryNavigation(viewModel: AlbumsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val isViewer = route == VIEWER_ROUTE
    val isAlbumGrid = route == ALBUM_ROUTE
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var searchActive by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(route) {
        scrollBehavior.state.heightOffset = 0f
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    LaunchedEffect(isViewer) {
        val window = (context as? android.app.Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isViewer) {
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val window = (context as? android.app.Activity)?.window ?: return@onDispose
            WindowCompat.getInsetsController(window, window.decorView)
                .show(WindowInsetsCompat.Type.statusBars())
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isViewer,
        drawerContent = {
            GalleryDrawer(
                selectedOrder = state.preferences.sortOrder,
                showProgress = state.preferences.showImageDownloadProgress,
                onSortChanged = { order ->
                    viewModel.setSortOrder(order)
                    scope.launch { drawerState.close() }
                },
                onProgressChanged = viewModel::setShowProgress,
            )
        },
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                if (!isViewer) {
                    TopAppBar(
                        title = {
                            when {
                                isAlbumGrid -> Text(
                                    backStack?.arguments?.getString(ALBUM_NAME_ARG).orEmpty(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                searchActive -> TextField(
                                    value = state.query,
                                    onValueChange = viewModel::setQuery,
                                    placeholder = { Text(stringResource(R.string.action_search)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                else -> Text(stringResource(R.string.app_name))
                            }
                        },
                        navigationIcon = {
                            if (isAlbumGrid) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.navigation_drawer_close))
                                }
                            } else {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.navigation_drawer_open))
                                }
                            }
                        },
                        actions = {
                            if (!isAlbumGrid) {
                                IconButton(
                                    onClick = {
                                        searchActive = !searchActive
                                        if (!searchActive) viewModel.setQuery("")
                                    },
                                ) {
                                    Icon(
                                        if (searchActive) Icons.Default.Close else Icons.Default.Search,
                                        contentDescription = stringResource(R.string.action_search),
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF444444)),
                        scrollBehavior = scrollBehavior,
                    )
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = ALBUMS_ROUTE,
                modifier = Modifier.padding(padding),
            ) {
                composable(ALBUMS_ROUTE) {
                    AlbumsScreen(
                        state = state,
                        onRetry = viewModel::refreshCatalog,
                        onAlbumSelected = { album ->
                            navController.navigate(
                                "album/${Uri.encode(album.date)}/${Uri.encode(album.name)}",
                            )
                        },
                    )
                }
                composable(
                    route = ALBUM_ROUTE,
                    arguments = listOf(
                        navArgument(YEAR_ARG) { type = NavType.StringType },
                        navArgument(ALBUM_NAME_ARG) { type = NavType.StringType },
                    ),
                ) { entry ->
                    val year = entry.arguments?.getString(YEAR_ARG)
                    val albumName = entry.arguments?.getString(ALBUM_NAME_ARG)
                    val album = state.albums.firstOrNull {
                        it.date == year && it.name == albumName
                    }
                    if (album != null) {
                        AlbumImagesScreen(album) { index ->
                            navController.navigate(
                                "viewer/${Uri.encode(album.date)}/${Uri.encode(album.name)}/$index",
                            )
                        }
                    } else {
                        MissingAlbumScreen { navController.popBackStack() }
                    }
                }
                composable(
                    route = VIEWER_ROUTE,
                    arguments = listOf(
                        navArgument(YEAR_ARG) { type = NavType.StringType },
                        navArgument(ALBUM_NAME_ARG) { type = NavType.StringType },
                        navArgument(INDEX_ARG) { type = NavType.IntType },
                    ),
                ) { entry ->
                    val year = entry.arguments?.getString(YEAR_ARG)
                    val albumName = entry.arguments?.getString(ALBUM_NAME_ARG)
                    val startIndex = entry.arguments?.getInt(INDEX_ARG) ?: 0
                    val album = state.albums.firstOrNull {
                        it.date == year && it.name == albumName
                    }
                    if (album != null) {
                        FullscreenViewer(
                            album = album,
                            startIndex = startIndex,
                            showProgress = state.preferences.showImageDownloadProgress,
                            tracker = (context.applicationContext as GalleryApplication).imageProgressTracker,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryDrawer(
    selectedOrder: AlbumSortOrder,
    showProgress: Boolean,
    onSortChanged: (AlbumSortOrder) -> Unit,
    onProgressChanged: (Boolean) -> Unit,
) {
    ModalDrawerSheet {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(stringResource(R.string.version_name, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.author))
            Text(stringResource(R.string.email), style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
        Text(stringResource(R.string.sort_option), Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
        SortChoice(AlbumSortOrder.DATE_DESC, selectedOrder, stringResource(R.string.date_desc), onSortChanged)
        SortChoice(AlbumSortOrder.DATE_ASC, selectedOrder, stringResource(R.string.date_asc), onSortChanged)
        SortChoice(AlbumSortOrder.NAME_ASC, selectedOrder, stringResource(R.string.name_asc), onSortChanged)
        SortChoice(AlbumSortOrder.NAME_DESC, selectedOrder, stringResource(R.string.name_desc), onSortChanged)
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onProgressChanged(!showProgress) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.progress_bar), Modifier.weight(1f))
            Switch(checked = showProgress, onCheckedChange = onProgressChanged)
        }
    }
}

@Composable
private fun SortChoice(
    value: AlbumSortOrder,
    selected: AlbumSortOrder,
    label: String,
    onClick: (AlbumSortOrder) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick(value) }.padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = value == selected, onClick = { onClick(value) })
        Text(label, Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun AlbumsScreen(
    state: eu.kliq.gallery.domain.model.AlbumsUiState,
    onRetry: () -> Unit,
    onAlbumSelected: (Album) -> Unit,
) {
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.hasError -> Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(painterResource(R.drawable.cloud_off), contentDescription = null, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.error_message))
            Spacer(Modifier.height(12.dp))
            androidx.compose.material3.Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            modifier = Modifier.fillMaxSize().background(Color(0xFF222222)).testTag("album-grid"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.visibleAlbums, key = { "${it.date}/${it.name}" }) { album ->
                AlbumRow(album = album, onClick = { onAlbumSelected(album) })
            }
        }
    }
}

@Composable
private fun AlbumRow(album: Album, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("album-tile-${album.date}-${album.name}")
            .padding(4.dp),
    ) {
        AsyncImage(
            model = album.coverImage.thumbnailUrl,
            contentDescription = "${album.name}, ${album.date}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.small),
        )
    }
}

@Composable
private fun AlbumImagesScreen(album: Album, onImageSelected: (Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(100.dp),
        modifier = Modifier.fillMaxSize().background(Color(0xFF222222)).testTag("album-image-grid"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        itemsIndexed(album.images, key = { index, _ -> index }) { index, image ->
            AsyncImage(
                model = image.thumbnailUrl,
                contentDescription = image.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable { onImageSelected(index) },
            )
        }
    }
}

@Composable
private fun FullscreenViewer(
    album: Album,
    startIndex: Int,
    showProgress: Boolean,
    tracker: eu.kliq.gallery.data.ImageProgressTracker,
) {
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = startIndex.coerceIn(0, album.images.lastIndex),
        pageCount = { album.images.size },
    )
    val progress by tracker.progress.collectAsStateWithLifecycle()
    LaunchedEffect(showProgress) { tracker.setEnabled(showProgress) }

    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val image = album.images[page]
            Box(
                Modifier.fillMaxSize()
                    .testTag("viewer-page-${page + 1}")
                    .semantics { stateDescription = "Image ${page + 1} of ${album.images.size}" },
            ) {
                ZoomableImage(image)
            }
        }
        if (showProgress) {
            val imageUrl = album.images.getOrNull(pagerState.currentPage)?.fullImageUrl
            val imageProgress = imageUrl?.let(progress::get)
            val fraction = imageProgress?.fraction
            if (imageProgress != null && fraction != null) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(16.dp),
                )
            } else if (imageProgress != null) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ZoomableImage(image: GalleryImage) {
    var scale by remember(image.fullImageUrl) { mutableFloatStateOf(1f) }
    var offsetX by remember(image.fullImageUrl) { mutableFloatStateOf(0f) }
    var offsetY by remember(image.fullImageUrl) { mutableFloatStateOf(0f) }
    var fullImageFailed by remember(image.fullImageUrl) { mutableStateOf(false) }
    val zoomDescription = stringResource(R.string.image_zoom_level, (scale * 100).toInt())

    AsyncImage(
        model = image.fullImageUrl,
        contentDescription = image.name,
        contentScale = ContentScale.Fit,
        placeholder = coil.compose.rememberAsyncImagePainter(image.thumbnailUrl),
        error = coil.compose.rememberAsyncImagePainter(image.thumbnailUrl),
        onError = { fullImageFailed = true },
        modifier = Modifier
            .fillMaxSize()
            .testTag(
                if (fullImageFailed) "viewer-thumbnail-fallback-${image.name}"
                else "zoomable-${image.name}",
            )
            .semantics { stateDescription = zoomDescription }
            .pointerInput(image.fullImageUrl) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } > 1 || scale > 1f) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            val maxX = size.width * (scale - 1f) / 2f
                            val maxY = size.height * (scale - 1f) / 2f
                            offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                            offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                            event.changes.forEach { if (it.pressed) it.consume() }
                            if (scale == 1f) {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offsetX
                translationY = offsetY
            },
    )
}

@Composable
private fun MissingAlbumScreen(onBack: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Button(onClick = onBack) { Text(stringResource(R.string.retry)) }
    }
}

private const val YEAR_ARG = "year"
private const val ALBUM_NAME_ARG = "albumName"
private const val INDEX_ARG = "index"
private const val ALBUMS_ROUTE = "albums"
private const val ALBUM_ROUTE = "album/{$YEAR_ARG}/{$ALBUM_NAME_ARG}"
private const val VIEWER_ROUTE = "viewer/{$YEAR_ARG}/{$ALBUM_NAME_ARG}/{$INDEX_ARG}"

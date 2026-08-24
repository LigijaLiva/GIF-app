package com.example.gifapp.ui

import android.content.res.Configuration

// Compose foundation & layout imports
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

// Material 3 UI components & icons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

// Compose runtime & lifecycle imports
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

// Coil 3 image loading library imports
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.GifDecoder
import coil3.request.ImageRequest

// Data models & Theme imports
import com.example.gifapp.network.GifData
import com.example.gifapp.network.GifImage
import com.example.gifapp.network.GifImages
import com.example.gifapp.ui.theme.GifAppTheme
import com.example.gifapp.ui.theme.ThemeMode

// Coroutines flow utilities
import kotlinx.coroutines.flow.distinctUntilChanged

// Koin dependency injection for Compose
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject


// Quick-selection tags displayed in the search UI
private val popularTags = listOf(
    "cats",
    "reaction",
    "funny",
    "love",
    "anime",
    "happy"
)


// Stateful composable wrapper integrating ViewModel and Koin dependencies for search
@Composable
fun GifSearchScreen(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onGifClick: (GifData) -> Unit,
    viewModel: GifViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val imageLoader: ImageLoader = koinInject()

    GifSearchContent(
        state = state,
        themeMode = themeMode,
        onThemeChange = onThemeChange,
        onQueryChanged = viewModel::onQueryChanged,
        onRetry = viewModel::retry,
        onLoadMore = viewModel::loadNextPage,
        onGifClick = onGifClick,
        imageLoader = imageLoader
    )
}

// Main stateless UI content layout for searching and displaying GIFs
@Composable
private fun GifSearchContent(
    state: GifUiState,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onQueryChanged: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onGifClick: (GifData) -> Unit,
    imageLoader: ImageLoader
) {
    val colors = MaterialTheme.colorScheme
    val configuration = LocalConfiguration.current

    val isLandscape =
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val systemDark = isSystemInDarkTheme()

    val gridState = rememberLazyStaggeredGridState()

    var showThemeMenu by remember {
        mutableStateOf(false)
    }

    // Triggers pagination load when scrolling near the end of the grid list
    LaunchedEffect(gridState, state.gifs.size) {
        snapshotFlow {
            gridState.layoutInfo.visibleItemsInfo
                .lastOrNull()
                ?.index ?: -1
        }
            .distinctUntilChanged()
            .collect { lastVisible ->

                if (
                    state.gifs.isNotEmpty() &&
                    lastVisible >= state.gifs.lastIndex - 4
                ) {
                    onLoadMore()
                }
            }
    }


    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isLandscape) 18.dp else 18.dp)
        ) {

            // Portrait orientation search header layout
            if (isLandscape) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "GIF FINDER",
                        color = colors.onBackground,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.6).sp
                    )

                    Spacer(
                        modifier = Modifier.width(22.dp)
                    )

                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQueryChanged,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Search Gif",
                                color = colors.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.onBackground
                            )
                        },
                        shape = RoundedCornerShape(16.dp)
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    IconButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.onBackground)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = colors.background,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    ThemeToggleButton(
                        themeMode = themeMode,
                        onClick = {
                            val next = when (themeMode) {
                                ThemeMode.DARK ->
                                    ThemeMode.LIGHT

                                ThemeMode.LIGHT ->
                                    ThemeMode.DARK

                                ThemeMode.SYSTEM ->
                                    if (systemDark) {
                                        ThemeMode.LIGHT
                                    } else {
                                        ThemeMode.DARK
                                    }
                            }

                            onThemeChange(next)
                        },
                        onLongClick = {
                            showThemeMenu = true
                        }
                    )
                }


                Spacer(
                    modifier = Modifier.height(5.dp)
                )

                // Horizontal row for GIPHY attribution and clickable tag chips (landscape layout)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "Powered by GIPHY",
                        color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                        fontSize = 10.sp
                    )

                    Spacer(
                        modifier = Modifier.width(14.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {

                        items(popularTags) { tag ->

                            TagChip(
                                text = "#$tag",
                                selected = state.query.equals(
                                    tag,
                                    ignoreCase = true
                                ),
                                onClick = {

                                    // Toggle search query when clicking tag chip
                                    if (
                                        state.query.equals(
                                            tag,
                                            ignoreCase = true
                                        )
                                    ) {
                                        onQueryChanged("")
                                    } else {
                                        onQueryChanged(tag)
                                    }
                                }
                            )
                        }
                    }
                }


                Spacer(
                    modifier = Modifier.height(10.dp)
                )

            } else {

                // Portrait orientation search header layout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text(
                        text = "GIF FINDER",
                        modifier = Modifier.weight(1f),
                        color = colors.onBackground,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.6).sp
                    )

                    ThemeToggleButton(
                        themeMode = themeMode,
                        onClick = {

                            // Toggles between light and dark themes.
                            val next = when (themeMode) {
                                ThemeMode.DARK ->
                                    ThemeMode.LIGHT

                                ThemeMode.LIGHT ->
                                    ThemeMode.DARK

                                ThemeMode.SYSTEM ->
                                    if (systemDark) {
                                        ThemeMode.LIGHT
                                    } else {
                                        ThemeMode.DARK
                                    }
                            }

                            onThemeChange(next)
                        },
                        onLongClick = {
                            showThemeMenu = true
                        }
                    )
                }

                // Theme selection menu popup
                DropdownMenu(
                    expanded = showThemeMenu,
                    onDismissRequest = {
                        showThemeMenu = false
                    }
                ) {

                    DropdownMenuItem(
                        text = {
                            Text("Light")
                        },
                        onClick = {
                            onThemeChange(ThemeMode.LIGHT)
                            showThemeMenu = false
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text("Dark")
                        },
                        onClick = {
                            onThemeChange(ThemeMode.DARK)
                            showThemeMenu = false
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text("System")
                        },
                        onClick = {
                            onThemeChange(ThemeMode.SYSTEM)
                            showThemeMenu = false
                        }
                    )
                }


                Text(
                    text = "Find your perfect GIF.",
                    color = colors.onSurfaceVariant,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )


                Spacer(
                    modifier = Modifier.height(18.dp)
                )


                // Portrait mode search input field and search button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQueryChanged,
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp),
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Search Gif",
                                color = colors.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.onBackground
                            )
                        },
                        shape = RoundedCornerShape(18.dp)
                    )


                    IconButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.onBackground)
                    ) {

                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = colors.background,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }


                Text(
                    text = "Powered by GIPHY",
                    color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(
                        top = 5.dp,
                        start = 3.dp
                    )
                )


                Spacer(
                    modifier = Modifier.height(10.dp)
                )


                // Horizontal row for tag chips in portrait orientation
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {

                    items(popularTags) { tag ->

                        TagChip(
                            text = "#$tag",
                            selected = state.query.equals(
                                tag,
                                ignoreCase = true
                            ),
                            onClick = {

                                // Toggle search query when clicking tag chip
                                if (
                                    state.query.equals(
                                        tag,
                                        ignoreCase = true
                                    )
                                ) {
                                    onQueryChanged("")
                                } else {
                                    onQueryChanged(tag)
                                }
                            }
                        )
                    }
                }


                Spacer(
                    modifier = Modifier.height(18.dp)
                )
            }

            // Theme selection menu popup for landscape orientation
            if (isLandscape) {

                DropdownMenu(
                    expanded = showThemeMenu,
                    onDismissRequest = {
                        showThemeMenu = false
                    }
                ) {

                    DropdownMenuItem(
                        text = {
                            Text("Light")
                        },
                        onClick = {
                            onThemeChange(ThemeMode.LIGHT)
                            showThemeMenu = false
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text("Dark")
                        },
                        onClick = {
                            onThemeChange(ThemeMode.DARK)
                            showThemeMenu = false
                        }
                    )

                    DropdownMenuItem(
                        text = {
                            Text("System")
                        },
                        onClick = {
                            onThemeChange(ThemeMode.SYSTEM)
                            showThemeMenu = false
                        }
                    )
                }
            }


            // Staggered grid displaying search results, loading, and error states
            if (
                state.isInitialLoading &&
                state.gifs.isEmpty()
            ) {

                // Show a loading spinner while the initial GIFs are loading
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {

                    CircularProgressIndicator(
                        color = colors.onBackground,
                        strokeWidth = 2.dp
                    )
                }

            } else {

                LazyVerticalStaggeredGrid(

                    columns = StaggeredGridCells.Adaptive(
                        minSize = if (isLandscape) {
                            210.dp
                        } else {
                            155.dp
                        }
                    ),

                    state = gridState,

                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),

                    contentPadding = PaddingValues(
                        bottom = 24.dp
                    ),

                    horizontalArrangement = Arrangement.spacedBy(
                        if (isLandscape) 8.dp else 3.dp
                    ),

                    verticalItemSpacing = if (isLandscape) {
                        8.dp
                    } else {
                        3.dp
                    }
                ) {

                    // Full-width error view on request failure
                    if (
                        state.errorMessage != null &&
                        state.gifs.isEmpty()
                    ) {

                        item(
                            span = StaggeredGridItemSpan.FullLine
                        ) {

                            ErrorState(
                                message = state.errorMessage,
                                onRetry = onRetry
                            )
                        }

                    }

                    // Full-width empty view when no GIFs match search
                    else if (state.gifs.isEmpty()) {

                        item(
                            span = StaggeredGridItemSpan.FullLine
                        ) {

                            EmptyState(
                                isSearch = state.isSearch
                            )
                        }

                    }

                    // GIF item cards grid
                    else {

                        items(state.gifs.size) { index ->

                            val gif = state.gifs[index]

                            GifCard(
                                gif = gif,
                                onClick = {
                                    onGifClick(gif)
                                },
                                imageLoader = imageLoader
                            )
                        }
                    }


                    // Bottom progress indicator during pagination fetching
                    if (state.isLoadingMore) {

                        item(
                            span = StaggeredGridItemSpan.FullLine
                        ) {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {

                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = colors.onBackground,
                                    strokeWidth = 2.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// Clickable tag chip component for search queries
@Composable
private fun TagChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .combinedClickable(
                onClick = onClick
            ),
        shape = RoundedCornerShape(50),
        color = if (selected) {
            colors.onBackground
        } else {
            colors.background
        },
        border = BorderStroke(
            1.dp,
            colors.outline.copy(alpha = 0.75f)
        )
    ) {

        Text(
            text = text,
            color = if (selected) {
                colors.background
            } else {
                colors.onBackground
            },
            fontSize = 13.sp,
            modifier = Modifier.padding(
                horizontal = 13.dp,
                vertical = 7.dp
            )
        )
    }
}


// Grid card component for displaying individual animated GIFs with aspect ratio preservation
@Composable
private fun GifCard(
    gif: GifData,
    onClick: () -> Unit,
    imageLoader: ImageLoader
) {
    val colors = MaterialTheme.colorScheme

    val width =
        gif.images.original.width?.toFloatOrNull()

    val height =
        gif.images.original.height?.toFloatOrNull()

    // Constrain aspect ratio bounds to ensure balanced staggered grid presentation
    val ratio =
        if (
            width != null &&
            height != null &&
            height > 0f
        ) {
            (width / height).coerceIn(
                0.55f,
                1.8f
            )
        } else {
            1f
        }


    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .combinedClickable(
                onClick = onClick
            ),
        color = colors.surface
    ) {

        // Asynchronously loads and renders animated GIF via Coil 3
        AsyncImage(
            model = ImageRequest.Builder(
                LocalContext.current
            )
                .data(gif.images.original.url)
                .build(),

            imageLoader = imageLoader,

            contentDescription = gif.title,

            contentScale = ContentScale.Fit,

            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
        )
    }
}

// Toggle button for switching app theme modes with custom canvas-drawn icon
@Composable
private fun ThemeToggleButton(
    themeMode: ThemeMode,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {

    // Resolves actual dark/light visual state based on explicit selection or system settings
    val isDark = when (themeMode) {

        ThemeMode.DARK ->
            true

        ThemeMode.LIGHT ->
            false

        ThemeMode.SYSTEM ->
            isSystemInDarkTheme()
    }

    val iconColor =
        if (isDark) Color.White else Color.Black


    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(
                if (isDark) {
                    Color(0xFF101010)
                } else {
                    Color.White
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {

        // Draws custom sun/theme icon using Canvas
        Canvas(
            modifier = Modifier.size(32.dp)
        ) {

            val center =
                androidx.compose.ui.geometry.Offset(
                    size.width / 2f,
                    size.height / 2f
                )

            val stroke =
                2.2.dp.toPx()


            // Central circle outline
            drawCircle(
                color = iconColor,
                radius = size.minDimension * 0.26f,
                center = center,
                style = Stroke(
                    width = stroke
                )
            )


            // Draws 8 radiating sun rays
            for (i in 0 until 8) {

                val angle =
                    Math.toRadians(
                        i * 45.0 - 90.0
                    )

                val inner =
                    size.minDimension * 0.37f

                val outer =
                    size.minDimension * 0.45f


                val start =
                    androidx.compose.ui.geometry.Offset(
                        center.x +
                                kotlin.math.cos(angle)
                                    .toFloat() *
                                inner,

                        center.y +
                                kotlin.math.sin(angle)
                                    .toFloat() *
                                inner
                    )


                val end =
                    androidx.compose.ui.geometry.Offset(
                        center.x +
                                kotlin.math.cos(angle)
                                    .toFloat() *
                                outer,

                        center.y +
                                kotlin.math.sin(angle)
                                    .toFloat() *
                                outer
                    )


                drawLine(
                    color = iconColor,
                    start = start,
                    end = end,
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}


// Display a msg when there are no GIFs to show
@Composable
private fun EmptyState(
    isSearch: Boolean
) {

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = if (isSearch) {
                "No GIFs found"
            } else {
                "Nothing to show yet"
            },

            color = colors.onBackground,

            fontSize = 20.sp,

            fontWeight = FontWeight.SemiBold
        )


        Spacer(
            modifier = Modifier.height(5.dp)
        )


        Text(
            text = if (isSearch) {
                "Try another search."
            } else {
                "Try again :)"
            },

            color = colors.onSurfaceVariant,

            fontSize = 14.sp
        )
    }
}

// Error UI component displayed when network request fails, complete with retry button
@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit
) {

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 70.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally
    ) {

        Text(
            text = message,

            modifier = Modifier.padding(
                horizontal = 24.dp
            ),

            color = Color(0xFF6B6B6B),

            fontSize = 24.sp,

            lineHeight = 32.sp,

            fontWeight = FontWeight.Bold,

            textAlign = TextAlign.Center
        )


        Spacer(
            modifier = Modifier.height(28.dp)
        )


        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onRetry
                ),

            color = colors.onBackground
        ) {

            Text(
                text = "Retry",

                color = colors.background,

                fontSize = 18.sp,

                fontWeight = FontWeight.Medium,

                modifier = Modifier.padding(
                    horizontal = 24.dp,
                    vertical = 12.dp
                )
            )
        }
    }
}


// Creates dummy GifData instances to feed Compose layout previews
private fun sampleGif(
    id: String,
    width: String,
    height: String
) = GifData(
    id = id,

    title = "Preview GIF",

    images = GifImages(
        original = GifImage(
            url = "https://media.giphy.com/media/ICOgUNjpvO0PC/giphy.gif",
            width = width,
            height = height
        )
    )
)


// Compose preview for testing the search screen layout in Android Studio
@Preview(
    showBackground = true,
    widthDp = 360,
    heightDp = 780
)
@Composable
private fun GifSearchScreenPreview() {

    GifAppTheme(
        themeMode = ThemeMode.LIGHT
    ) {

        GifSearchContent(

            state = GifUiState(
                isInitialLoading = false,

                gifs = listOf(
                    sampleGif("1", "480", "320"),
                    sampleGif("2", "320", "480"),
                    sampleGif("3", "480", "360"),
                    sampleGif("4", "480", "480")
                )
            ),

            themeMode = ThemeMode.LIGHT,

            onThemeChange = {},

            onQueryChanged = {},

            onRetry = {},

            onLoadMore = {},

            onGifClick = {},

            imageLoader =
                ImageLoader.Builder(
                    LocalContext.current
                )
                    .components {
                        add(
                            GifDecoder.Factory()
                        )
                    }
                    .build()
        )
    }
}
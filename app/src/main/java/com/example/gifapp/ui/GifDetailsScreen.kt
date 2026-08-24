package com.example.gifapp.ui

import android.content.res.Configuration

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.GifDecoder
import coil3.request.ImageRequest

import com.example.gifapp.DownloadState
import com.example.gifapp.ui.theme.GifAppTheme
import com.example.gifapp.ui.theme.ThemeMode

import org.koin.compose.koinInject

// Stateful wrapper injecting dependencies for the GIF details screen
@Composable
fun GifDetailsScreen(
    gifUrl: String,
    title: String,
    width: String,
    height: String,
    onBack: () -> Unit,
    downloadState: DownloadState,
    hasDownloaded: Boolean,
    onDownload: (String) -> Unit
) {
    val imageLoader: ImageLoader = koinInject()

    GifDetailsContent(
        gifUrl = gifUrl,
        title = title,
        width = width,
        height = height,
        onBack = onBack,
        downloadState = downloadState,
        hasDownloaded = hasDownloaded,
        onDownload = onDownload,
        imageLoader = imageLoader
    )
}


// Displays full GIF view along with metadata and download options
@Composable
private fun GifDetailsContent(
    gifUrl: String,
    title: String,
    width: String,
    height: String,
    onBack: () -> Unit,
    downloadState: DownloadState,
    hasDownloaded: Boolean,
    onDownload: (String) -> Unit,
    imageLoader: ImageLoader
) {
    val colors = MaterialTheme.colorScheme

    val configuration = LocalConfiguration.current

    val isLandscape =
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    var showDownloadAgainDialog by remember {
        mutableStateOf(false)
    }


    Surface(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),

        color = colors.background
    ) {
        if (isLandscape) {

            // Horizontal layout split between media preview and controls
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = 18.dp,
                        vertical = 8.dp
                    ),

                horizontalArrangement =
                    Arrangement.spacedBy(20.dp)
            ) {

                // Left pane for navigation bar and GIF image viewport
                Column(
                    modifier = Modifier
                        .weight(1.2f)
                        .fillMaxHeight()
                ) {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),

                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        IconButton(
                            onClick = onBack
                        ) {

                            Icon(
                                imageVector =
                                    Icons.Default.ArrowBack,

                                contentDescription =
                                    "Back",

                                tint =
                                    colors.onBackground
                            )
                        }

                        Text(
                            text = "GIF",

                            color =
                                colors.onBackground,

                            fontSize = 20.sp,

                            fontWeight =
                                FontWeight.SemiBold
                        )
                    }


                    Spacer(
                        modifier = Modifier.height(4.dp)
                    )


                    // Displays the animated GIF while preserving its aspect ratio
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(
                                RoundedCornerShape(12.dp)
                            )
                            .background(
                                colors.surface
                            ),

                        contentAlignment =
                            Alignment.Center
                    ) {

                        AsyncImage(
                            model =
                                ImageRequest.Builder(
                                    LocalContext.current
                                )
                                    .data(gifUrl)
                                    .build(),

                            imageLoader =
                                imageLoader,

                            contentDescription =
                                title,

                            contentScale =
                                ContentScale.Fit,

                            modifier =
                                Modifier.fillMaxSize()
                        )
                    }
                }


                // Right pane containing title details, dimensions, and download action
                Column(
                    modifier = Modifier
                        .weight(0.8f)
                        .fillMaxHeight()
                        .padding(
                            top = 48.dp,
                            bottom = 8.dp
                        ),

                    verticalArrangement =
                        Arrangement.Center
                ) {

                    Text(
                        text =
                            title.ifBlank {
                                "Untitled GIF"
                            },

                        color =
                            colors.onBackground,

                        fontSize = 24.sp,

                        fontWeight =
                            FontWeight.SemiBold,

                        lineHeight = 30.sp,

                        maxLines = 3
                    )


                    // Shows the GIF dimensions when they are available.
                    if (
                        width.isNotBlank() &&
                        height.isNotBlank()
                    ) {

                        Spacer(
                            modifier =
                                Modifier.height(8.dp)
                        )

                        Text(
                            text =
                                "$width × $height",

                            color =
                                colors.onSurfaceVariant,

                            fontSize = 14.sp
                        )
                    }


                    Spacer(
                        modifier =
                            Modifier.height(24.dp)
                    )


                    // Triggers file download or prompts redownload confirmation
                    DownloadButton(
                        downloadState =
                            downloadState,

                        onClick = {

                            if (hasDownloaded) {

                                showDownloadAgainDialog = true

                            } else {

                                onDownload(gifUrl)
                            }
                        }
                    )
                }
            }

        } else {

            // Vertical layout for portrait mode
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    IconButton(
                        onClick = onBack
                    ) {

                        Icon(
                            imageVector =
                                Icons.Default.ArrowBack,

                            contentDescription =
                                "Back",

                            tint =
                                colors.onBackground
                        )
                    }

                    Text(
                        text = "GIF",

                        color =
                            colors.onBackground,

                        fontSize = 20.sp,

                        fontWeight =
                            FontWeight.SemiBold
                    )
                }


                Spacer(
                    modifier =
                        Modifier.height(14.dp)
                )


                // Scaled container rendering full animated GIF
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(
                            RoundedCornerShape(12.dp)
                        )
                        .background(
                            colors.surface
                        ),

                    contentAlignment =
                        Alignment.Center
                ) {

                    AsyncImage(
                        model =
                            ImageRequest.Builder(
                                LocalContext.current
                            )
                                .data(gifUrl)
                                .build(),

                        imageLoader =
                            imageLoader,

                        contentDescription =
                            title,

                        contentScale =
                            ContentScale.Fit,

                        modifier =
                            Modifier.fillMaxWidth()
                    )
                }


                Spacer(
                    modifier =
                        Modifier.height(16.dp)
                )


                Text(
                    text =
                        title.ifBlank {
                            "Untitled GIF"
                        },

                    color =
                        colors.onBackground,

                    fontSize = 20.sp,

                    fontWeight =
                        FontWeight.SemiBold,

                    maxLines = 2
                )


                // Display pixel resolution dimensions if available
                if (
                    width.isNotBlank() &&
                    height.isNotBlank()
                ) {

                    Spacer(
                        modifier =
                            Modifier.height(4.dp)
                    )

                    Text(
                        text =
                            "$width × $height",

                        color =
                            colors.onSurfaceVariant,

                        fontSize = 13.sp
                    )
                }


                Spacer(
                    modifier =
                        Modifier.height(14.dp)
                )


                // Triggers file download or prompts redownload confirmation
                DownloadButton(
                    downloadState =
                        downloadState,

                    onClick = {

                        if (hasDownloaded) {

                            showDownloadAgainDialog = true

                        } else {

                            onDownload(gifUrl)
                        }
                    }
                )


                Spacer(
                    modifier =
                        Modifier.height(12.dp)
                )
            }
        }

        // Re-download confirmation dialog
        if (showDownloadAgainDialog) {

            AlertDialog(

                onDismissRequest = {
                    showDownloadAgainDialog = false
                },

                title = {
                    Text(
                        text = "Download again?"
                    )
                },

                text = {
                    Text(
                        text =
                            "This GIF has already been downloaded. " +
                                    "Do you want to download it again?"
                    )
                },

                confirmButton = {

                    TextButton(
                        onClick = {

                            showDownloadAgainDialog = false

                            onDownload(gifUrl)
                        }
                    ) {

                        Text(
                            text = "Download again"
                        )
                    }
                },

                dismissButton = {

                    TextButton(
                        onClick = {

                            showDownloadAgainDialog = false
                        }
                    ) {

                        Text(
                            text = "Cancel"
                        )
                    }
                }
            )
        }
    }
}


// Download button supporting loading, success, error, and idle states
@Composable
private fun DownloadButton(
    downloadState: DownloadState,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Button(
        onClick = onClick,

        enabled =
            downloadState != DownloadState.DOWNLOADING,

        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),

        shape =
            RoundedCornerShape(15.dp),

        colors =
            ButtonDefaults.buttonColors(

                containerColor =
                    when (downloadState) {

                        DownloadState.ERROR ->
                            colors.error

                        else ->
                            colors.onBackground
                    },

                contentColor =
                    colors.background,

                disabledContainerColor =
                    colors.onBackground.copy(
                        alpha = 0.7f
                    ),

                disabledContentColor =
                    colors.background
            )
    ) {

        when (downloadState) {

            DownloadState.DOWNLOADING -> {

                CircularProgressIndicator(
                    modifier =
                        Modifier.size(20.dp),

                    color =
                        colors.background,

                    strokeWidth = 2.dp
                )

                Spacer(
                    modifier =
                        Modifier.width(8.dp)
                )

                Text(
                    text = "Downloading..."
                )
            }


            DownloadState.SUCCESS -> {
                Text(
                    text = "GIF downloaded"
                )
            }


            DownloadState.ERROR -> {

                Text(
                    text =
                        "Download failed — try again"
                )
            }


            DownloadState.IDLE -> {

                Icon(
                    imageVector =
                        Icons.Default.Download,

                    contentDescription = null,

                    modifier =
                        Modifier.size(20.dp)
                )

                Spacer(
                    modifier =
                        Modifier.width(8.dp)
                )

                Text(
                    text = "Download GIF"
                )
            }
        }
    }
}

// Portrait preview with mock data and custom GIF decoder
@Preview(
    showBackground = true,
    widthDp = 360,
    heightDp = 780
)
@Composable
private fun GifDetailsScreenPreview() {

    val imageLoader =
        ImageLoader.Builder(
            LocalContext.current
        )
            .components {
                add(
                    GifDecoder.Factory()
                )
            }
            .build()


    GifAppTheme(
        themeMode = ThemeMode.LIGHT
    ) {

        GifDetailsContent(

            gifUrl =
                "https://media.giphy.com/media/ICOgUNjpvO0PC/giphy.gif",

            title =
                "Preview GIF",

            width =
                "480",

            height =
                "320",

            onBack = {},

            downloadState =
                DownloadState.IDLE,

            hasDownloaded =
                false,

            onDownload = {},

            imageLoader =
                imageLoader
        )
    }
}


// Landscape preview with mock data and custom GIF decoder
@Preview(
    showBackground = true,
    widthDp = 780,
    heightDp = 360
)
@Composable
private fun GifDetailsScreenLandscapePreview() {

    val imageLoader =
        ImageLoader.Builder(
            LocalContext.current
        )
            .components {
                add(
                    GifDecoder.Factory()
                )
            }
            .build()


    GifAppTheme(
        themeMode = ThemeMode.LIGHT
    ) {

        GifDetailsContent(

            gifUrl =
                "https://media.giphy.com/media/ICOgUNjpvO0PC/giphy.gif",

            title =
                "Preview GIF",

            width =
                "480",

            height =
                "320",

            onBack = {},

            downloadState =
                DownloadState.IDLE,

            hasDownloaded =
                false,

            onDownload = {},

            imageLoader =
                imageLoader
        )
    }
}
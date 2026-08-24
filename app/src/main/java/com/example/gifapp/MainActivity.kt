package com.example.gifapp

// Android system permissions & device services
import android.Manifest
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore

// AndroidX Activity & Compose integration
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts

// Jetpack Compose runtime state management
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// AndroidX Core utilities for notifications and permissions
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

// Coroutine lifecycle integration
import androidx.lifecycle.lifecycleScope

// Jetpack Compose Navigation
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

// Local app UI components and themes
import com.example.gifapp.ui.GifDetailsScreen
import com.example.gifapp.ui.GifSearchScreen
import com.example.gifapp.ui.theme.GifAppTheme
import com.example.gifapp.ui.theme.ThemeMode

// Standard Java utilities for networking and string encoding
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

// Kotlin Coroutines for asynchronous delays and scoping
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Tracks the UI feedback status of an active or recent download
enum class DownloadState {
    IDLE,
    DOWNLOADING,
    SUCCESS,
    ERROR
}


// Saves the list of GIF URLs that have already been downloaded across screen rotations
private val downloadedGifUrlsSaver =
    listSaver<Set<String>, String>(
        save = { it.toList() },
        restore = { it.toSet() }
    )


class MainActivity : ComponentActivity() {

    companion object {
        // Channel ID and name for post-download notifications
        private const val DOWNLOAD_CHANNEL_ID =
            "gif_downloads"

        private const val DOWNLOAD_CHANNEL_NAME =
            "GIF downloads"
    }


    // Stores pending download details while awaiting storage permission on legacy Android
    private var pendingDownloadUrl: String? = null

    private var pendingDownloadSuccess: (() -> Unit)? = null

    private var pendingDownloadError: (() -> Unit)? = null


    // Stores pending download details while awaiting Android 13+ notification permission
    private var pendingNotificationDownloadUrl: String? = null

    private var pendingNotificationDownloadSuccess: (() -> Unit)? = null

    private var pendingNotificationDownloadError: (() -> Unit)? = null


    // Storage permission launcher for legacy Android devices (Android 9 and below)
    private val storagePermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            val url = pendingDownloadUrl

            val success =
                pendingDownloadSuccess

            val error =
                pendingDownloadError


            // Clear the pending values once the permission result is received.
            pendingDownloadUrl = null

            pendingDownloadSuccess = null

            pendingDownloadError = null


            if (granted && url != null) {

                downloadGif(
                    url = url,
                    onSuccess = {
                        success?.invoke()
                    },
                    onError = {
                        error?.invoke()
                    }
                )

            } else {

                error?.invoke()
            }
        }
    // Notification permission launcher for Android 13+
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            val url =
                pendingNotificationDownloadUrl

            val success =
                pendingNotificationDownloadSuccess

            val error =
                pendingNotificationDownloadError


            // Clear pending notification references
            pendingNotificationDownloadUrl = null

            pendingNotificationDownloadSuccess = null

            pendingNotificationDownloadError = null


            // Continue downloading even if notification permission was denied.
            if (url != null) {

                requestGifDownloadAfterNotification(
                    url = url,
                    onSuccess = success ?: {},
                    onError = error ?: {}
                )
            }
        }


    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)


        // Initialize notification channel for download updates
        createDownloadNotificationChannel()


        setContent {

            // Keeps the selected theme after screen rotation.
            var themeMode by rememberSaveable {
                mutableStateOf(
                    ThemeMode.SYSTEM
                )
            }


            // Temporary download status UI state (resets on rotation)
            var downloadState by remember {
                mutableStateOf(
                    DownloadState.IDLE
                )
            }

            // Keeps downloaded GIF URLs across screen rotation.
            var downloadedGifUrls by rememberSaveable(
                stateSaver = downloadedGifUrlsSaver
            ) {
                mutableStateOf(
                    emptySet<String>()
                )
            }


            val navController =
                rememberNavController()


            GifAppTheme(
                themeMode = themeMode
            ) {

                NavHost(
                    navController = navController,
                    startDestination = "search"
                ) {


                    // Search screen navigation route
                    composable("search") {

                        GifSearchScreen(

                            themeMode =
                                themeMode,

                            onThemeChange = {
                                themeMode = it
                            },

                            onGifClick = { gif ->

                                // Reset UI download status when selecting a new GIF
                                downloadState =
                                    DownloadState.IDLE


                                // Encode parameters to safely pass through navigation URIs
                                val url =
                                    Uri.encode(
                                        gif.images.original.url
                                    )

                                val title =
                                    Uri.encode(
                                        gif.title
                                    )

                                val width =
                                    Uri.encode(
                                        gif.images.original.width
                                            .orEmpty()
                                    )

                                val height =
                                    Uri.encode(
                                        gif.images.original.height
                                            .orEmpty()
                                    )


                                navController.navigate(
                                    "details/$url/$title/$width/$height"
                                )
                            }
                        )
                    }


                    // GIF details screen route
                    composable(
                        "details/{url}/{title}/{width}/{height}"
                    ) { backStackEntry ->


                        // Decode URL argument for current GIF
                        val currentGifUrl =
                            decode(
                                backStackEntry
                                    .arguments
                                    ?.getString("url")
                            )


                        GifDetailsScreen(

                            gifUrl =
                                currentGifUrl,

                            title =
                                decode(
                                    backStackEntry
                                        .arguments
                                        ?.getString("title")
                                ),

                            width =
                                decode(
                                    backStackEntry
                                        .arguments
                                        ?.getString("width")
                                ),

                            height =
                                decode(
                                    backStackEntry
                                        .arguments
                                        ?.getString("height")
                                ),

                            onBack = {
                                navController.popBackStack()
                            },

                            downloadState =
                                downloadState,

                            // Checks if this specific GIF is in the downloaded set
                            hasDownloaded =
                                downloadedGifUrls.contains(
                                    currentGifUrl
                                ),

                            onDownload = { url ->

                                // Prevent duplicate concurrent downloads
                                if (
                                    downloadState !=
                                    DownloadState.DOWNLOADING
                                ) {

                                    downloadState =
                                        DownloadState.DOWNLOADING


                                    requestGifDownloadWithNotification(
                                        url = url,

                                        onSuccess = {

                                            // Persist downloaded URL and update UI state
                                            downloadedGifUrls =
                                                downloadedGifUrls + url


                                            downloadState =
                                                DownloadState.SUCCESS


                                            // Revert success indicator back to idle after 2.5 seconds
                                            lifecycleScope.launch {

                                                delay(2500)

                                                downloadState =
                                                    DownloadState.IDLE
                                            }
                                        },

                                        onError = {

                                            downloadState =
                                                DownloadState.ERROR
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Creates the notification channel required on Android 8.0 (API 26) or higher
    private fun createDownloadNotificationChannel() {

        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.O
        ) {

            val channel =
                NotificationChannel(
                    DOWNLOAD_CHANNEL_ID,
                    DOWNLOAD_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {

                    description =
                        "Notifications when GIFs finish downloading"
                }


            val manager =
                getSystemService(
                    Context.NOTIFICATION_SERVICE
                ) as NotificationManager


            manager.createNotificationChannel(
                channel
            )
        }
    }


    // Step 1: Check POST_NOTIFICATIONS permission on Android 13+ before continuing
    private fun requestGifDownloadWithNotification(
        url: String,
        onSuccess: () -> Unit,
        onError: () -> Unit
    ) {

        // Prompt for notification permission on Android 13+ if not already granted
        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            val permission =
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                )


            if (
                permission !=
                PackageManager.PERMISSION_GRANTED
            ) {

                // Save download parameters while permission dialog is showing
                pendingNotificationDownloadUrl =
                    url

                pendingNotificationDownloadSuccess =
                    onSuccess

                pendingNotificationDownloadError =
                    onError


                notificationPermissionLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )

                return
            }
        }


        // Permission granted or not required (Android < 13); proceed to storage check
        requestGifDownloadAfterNotification(
            url = url,
            onSuccess = onSuccess,
            onError = onError
        )
    }


    // Step 2: Handle legacy storage permissions (Android 9-) or jump straight to download (Android 10+)
    private fun requestGifDownloadAfterNotification(
        url: String,
        onSuccess: () -> Unit,
        onError: () -> Unit
    ) {

        // Android 10+ uses Scoped Storage and doesn't require WRITE_EXTERNAL_STORAGE
        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.Q
        ) {

            downloadGif(
                url = url,
                onSuccess = onSuccess,
                onError = onError
            )

            return
        }


        // Check write storage permission for Android 9 and below
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) ==
            PackageManager.PERMISSION_GRANTED
        ) {

            downloadGif(
                url = url,
                onSuccess = onSuccess,
                onError = onError
            )

        } else {

            // Store callbacks and launch storage permission request
            pendingDownloadUrl =
                url

            pendingDownloadSuccess =
                onSuccess

            pendingDownloadError =
                onError


            storagePermissionLauncher.launch(
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
    }

    // Step 3: Downloads the GIF via MediaStore (Android 10+) or DownloadManager (Android 9 and below)
    private fun downloadGif(
        url: String,
        onSuccess: () -> Unit,
        onError: () -> Unit
    ) {

        val fileName =
            "gif_${System.currentTimeMillis()}.gif"


        // MediaStore approach for Android 10+
        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.Q
        ) {

            Thread {

                // Create temporary pending entry in MediaStore
                val values =
                    android.content.ContentValues().apply {

                        put(
                            MediaStore.Downloads.DISPLAY_NAME,
                            fileName
                        )

                        put(
                            MediaStore.Downloads.MIME_TYPE,
                            "image/gif"
                        )

                        put(
                            MediaStore.Downloads.RELATIVE_PATH,
                            Environment.DIRECTORY_DOWNLOADS
                        )

                        put(
                            MediaStore.Downloads.IS_PENDING,
                            1
                        )
                    }


                val uri =
                    contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                    )


                if (uri == null) {

                    runOnUiThread {
                        onError()
                    }

                    return@Thread
                }


                try {

                    // Streams raw GIF bytes from network to destination URI
                    URL(url)
                        .openStream()
                        .use { input ->

                            contentResolver
                                .openOutputStream(uri)
                                ?.use { output ->

                                    input.copyTo(output)
                                }

                                ?: throw Exception(
                                    "Could not open output stream"
                                )
                        }


                    // Clear IS_PENDING flag to expose file in storage
                    values.clear()

                    values.put(
                        MediaStore.Downloads.IS_PENDING,
                        0
                    )


                    contentResolver.update(
                        uri,
                        values,
                        null,
                        null
                    )


                    // Show completion notification then trigger UI success callback
                    showDownloadNotification(
                        uri = uri,
                        fileName = fileName
                    )


                    runOnUiThread {
                        onSuccess()
                    }

                } catch (_: Exception) {

                    // Clean up incomplete MediaStore entry on failure
                    contentResolver.delete(
                        uri,
                        null,
                        null
                    )


                    runOnUiThread {
                        onError()
                    }
                }

            }.start()


        } else {

            // Legacy DownloadManager approach for Android 9 and below
            try {

                val request =
                    DownloadManager.Request(
                        url.toUri()
                    )

                        .setTitle(fileName)

                        .setDescription(
                            "Downloading GIF"
                        )

                        .setMimeType(
                            "image/gif"
                        )

                        .setNotificationVisibility(
                            DownloadManager
                                .Request
                                .VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                        )

                        .setDestinationInExternalPublicDir(
                            Environment.DIRECTORY_DOWNLOADS,
                            fileName
                        )


                val manager =
                    getSystemService(
                        Context.DOWNLOAD_SERVICE
                    ) as DownloadManager


                manager.enqueue(request)


                onSuccess()

            } catch (_: Exception) {

                onError()
            }
        }
    }

    // Displays a local notification when an Android 10+ download completes
    private fun showDownloadNotification(
        uri: Uri,
        fileName: String
    ) {

        // Verify Android 13+ notification permission status
        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }


        // Configure intent to open downloaded GIF on notification tap
        val openIntent =
            Intent(
                Intent.ACTION_VIEW
            ).apply {

                setDataAndType(
                    uri,
                    "image/gif"
                )

                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }


        val pendingIntent =
            android.app.PendingIntent.getActivity(

                this,

                uri.hashCode(),

                openIntent,

                android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                        android.app.PendingIntent.FLAG_IMMUTABLE
            )


        val notification =
            NotificationCompat.Builder(
                this,
                DOWNLOAD_CHANNEL_ID
            )

                .setSmallIcon(
                    android.R.drawable.stat_sys_download_done
                )

                .setContentTitle(
                    "GIF downloaded"
                )

                .setContentText(
                    fileName
                )

                .setContentIntent(
                    pendingIntent
                )

                .setAutoCancel(
                    true
                )

                .setPriority(
                    NotificationCompat.PRIORITY_DEFAULT
                )

                .build()


        NotificationManagerCompat
            .from(this)
            .notify(
                uri.hashCode(),
                notification
            )
    }

    // Decodes navigation string parameters back to standard URL format
    private fun decode(
        value: String?
    ): String =
        URLDecoder.decode(
            value.orEmpty(),
            StandardCharsets.UTF_8.toString()
        )
}
package com.beatlyd

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.beatlyd.data.repository.RoomLibraryRepository
import com.beatlyd.data.local.MediaStoreLibraryScanner
import com.beatlyd.data.local.FolderAccessStore
import com.beatlyd.data.metadata.OnlineMetadataClient
import com.beatlyd.data.local.FolderTreeScanner
import com.beatlyd.presentation.library.LibraryScreen
import com.beatlyd.presentation.library.LibraryViewModel
import com.beatlyd.presentation.theme.BeatlydTheme
import com.beatlyd.playback.PlaybackViewModel

class MainActivity : FragmentActivity() {
    private var openNowPlayingFromWidget by mutableStateOf(false)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openNowPlayingFromWidget = intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)
        enableEdgeToEdge()
        setContent {
            BeatlydTheme {
                val lightSystemBars = MaterialTheme.colorScheme.background.luminance() > .52f
                SideEffect {
                    window.statusBarColor = Color.Transparent.toArgb()
                    window.navigationBarColor = Color.Transparent.toArgb()
                    if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightSystemBars
                        isAppearanceLightNavigationBars = lightSystemBars
                    }
                }
                Surface(Modifier.fillMaxSize()) {
                    val database = (application as BeatlydApp).database
                    val repository = RoomLibraryRepository(database)
                    val scanner = MediaStoreLibraryScanner(applicationContext)
                    val folderScanner = FolderTreeScanner(applicationContext)
                    val folderStore = FolderAccessStore(applicationContext)
                    val model: LibraryViewModel = viewModel(
                        factory = LibraryViewModel.Factory(repository, scanner, folderScanner, folderStore, OnlineMetadataClient(applicationContext), applicationContext),
                    )
                    val playback: PlaybackViewModel = viewModel(factory = PlaybackViewModel.Factory(application))
                    LibraryScreen(model, playback, openNowPlayingFromWidget)
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val shouldOpenPlayer = intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)
        openNowPlayingFromWidget = false
        if (shouldOpenPlayer) window.decorView.post { openNowPlayingFromWidget = true }
    }

    companion object { const val EXTRA_OPEN_NOW_PLAYING = "open_now_playing_from_widget" }
}

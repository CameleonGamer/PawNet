package com.furry.pawbrowser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import com.furry.pawbrowser.engine.GeckoRuntimeProvider
import com.furry.pawbrowser.engine.TabManager
import com.furry.pawbrowser.model.BrowserStorage
import com.furry.pawbrowser.model.FurTheme
import com.furry.pawbrowser.ui.BrowserScreen
import com.furry.pawbrowser.util.ShakeDetector
import com.furry.pawbrowser.util.SmartArtDownloader
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var shakeDetector: ShakeDetector? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val runtime = GeckoRuntimeProvider.get(this)
        val storage = BrowserStorage(this)
        val initialTheme = FurTheme.loadActive(this)
        val initialProfiles = FurTheme.loadProfiles(this)

        setContent {
            val scope = rememberCoroutineScope()
            val snackbarHostState = remember { SnackbarHostState() }
            var furTheme by remember { mutableStateOf(initialTheme) }
            val profiles = remember { mutableStateListOf<FurTheme>().apply { addAll(initialProfiles) } }

            val tabManager = remember {
                TabManager(
                    runtime = runtime,
                    onPageVisited = { title, url, isPrivate ->
                        if (!isPrivate) {
                            storage.recordHistory(title, url)
                        }
                    },
                    onDownloadRequested = { downloadUrl, pageUrl, mimeType ->
                        val result = SmartArtDownloader.enqueueDownload(
                            context = this@MainActivity,
                            storage = storage,
                            downloadUrl = downloadUrl,
                            pageUrl = pageUrl,
                            mimeType = mimeType
                        )
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                result.getOrElse { "Échec du téléchargement : ${it.message}" }
                            )
                        }
                    }
                )
            }

            // Shake-to-Safe-Switch sensor
            DisposableEffect(furTheme.shakeSafeSwitch) {
                if (furTheme.shakeSafeSwitch) {
                    val detector = ShakeDetector(this@MainActivity) {
                        val toggled = furTheme.copy(safeMode = !furTheme.safeMode)
                        furTheme = toggled
                        FurTheme.saveActive(this@MainActivity, toggled)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (toggled.safeMode) "Safe Switch activé (mode discret)"
                                else "Mode Fursona réactivé"
                            )
                        }
                    }
                    detector.start()
                    shakeDetector = detector
                    onDispose {
                        detector.stop()
                        shakeDetector = null
                    }
                } else {
                    onDispose { }
                }
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = furTheme.primary(),
                    secondary = furTheme.secondary(),
                    tertiary = furTheme.accent()
                )
            ) {
                BrowserScreen(
                    tabManager = tabManager,
                    storage = storage,
                    theme = furTheme,
                    profiles = profiles,
                    snackbarHostState = snackbarHostState,
                    onThemeChange = { updated ->
                        furTheme = updated
                        FurTheme.saveActive(this@MainActivity, updated)
                    },
                    onSaveProfile = { saved ->
                        val idx = profiles.indexOfFirst { it.id == saved.id }
                        if (idx >= 0) profiles[idx] = saved else profiles.add(0, saved)
                        FurTheme.saveProfiles(this@MainActivity, profiles)
                    },
                    onDeleteProfile = { id ->
                        if (profiles.size > 1) {
                            profiles.removeAll { it.id == id }
                            FurTheme.saveProfiles(this@MainActivity, profiles)
                        }
                    }
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        shakeDetector?.stop()
    }

    override fun onResume() {
        super.onResume()
        shakeDetector?.start()
    }
}

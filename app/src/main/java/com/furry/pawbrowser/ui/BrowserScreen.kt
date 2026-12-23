package com.furry.pawbrowser.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.furry.pawbrowser.model.FurTheme
import java.net.URLEncoder

private data class QuickLink(val title: String, val url: String)

private val DefaultQuickLinks = listOf(
    QuickLink("DuckDuckGo", "https://duckduckgo.com"),
    QuickLink("Bluesky", "https://bsky.app"),
    QuickLink("FurAffinity", "https://www.furaffinity.net"),
    QuickLink("Toyhouse", "https://toyhou.se"),
    QuickLink("Wikipedia", "https://fr.wikipedia.org")
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    theme: FurTheme,
    onThemeChange: (FurTheme) -> Unit
) {
    var showHome by remember { mutableStateOf(true) }
    var currentUrl by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(100) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showCustomizer by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val focusManager = LocalFocusManager.current

    fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val target = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${URLEncoder.encode(trimmed, "UTF-8")}"
        }
        showHome = false
        currentUrl = target
        urlInput = target
        webViewRef?.loadUrl(target)
        focusManager.clearFocus()
    }

    BackHandler(enabled = !showHome) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            showHome = true
            urlInput = ""
        }
    }

    Scaffold(
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                // Ear silhouette header
                EarSilhouetteOverlay(
                    theme = theme,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                )

                // Interactive fur toolbar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                ) {
                    InteractiveFurSurface(
                        theme = theme,
                        modifier = Modifier.matchParentSize(),
                        interactive = true
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            placeholder = { Text("Rechercher ou saisir une URL…") },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.92f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.86f),
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateTo(urlInput) }),
                            modifier = Modifier.weight(1f)
                        )

                        // Quick Safe Mode switch
                        IconButton(
                            onClick = { onThemeChange(theme.copy(safeMode = !theme.safeMode)) },
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.35f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Safe Mode",
                                tint = if (theme.safeMode) Color(0xFF8AB4F8) else Color.White
                            )
                        }

                        // Open Fursona Customizer
                        IconButton(
                            onClick = { showCustomizer = true },
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.35f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Customiser",
                                tint = theme.accent()
                            )
                        }
                    }
                }

                if (!showHome && progress < 100) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = theme.accent()
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = theme.secondary()) {
                NavigationBarItem(
                    selected = false,
                    onClick = { webViewRef?.goBack() },
                    enabled = !showHome && canGoBack,
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Précédent", tint = Color.White) },
                    label = { Text("Retour", color = Color.White) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { webViewRef?.goForward() },
                    enabled = !showHome && canGoForward,
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Suivant", tint = Color.White) },
                    label = { Text("Avancer", color = Color.White) }
                )
                NavigationBarItem(
                    selected = showHome,
                    onClick = {
                        showHome = true
                        urlInput = ""
                    },
                    icon = { Icon(Icons.Default.Home, "Accueil", tint = theme.accent()) },
                    label = { Text("Accueil", color = Color.White) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { if (!showHome) webViewRef?.reload() },
                    enabled = !showHome,
                    icon = { Icon(Icons.Default.Refresh, "Recharger", tint = Color.White) },
                    label = { Text("Actualiser", color = Color.White) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showHome) {
                HomeFurScreen(
                    theme = theme,
                    onOpenUrl = { navigateTo(it) },
                    onOpenCustomizer = { showCustomizer = true }
                )
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    url?.let {
                                        currentUrl = it
                                        urlInput = it
                                    }
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                }
                            }
                            if (currentUrl.isNotEmpty()) {
                                loadUrl(currentUrl)
                            }
                            webViewRef = this
                        }
                    },
                    update = { wv ->
                        webViewRef = wv
                    }
                )
            }
        }
    }

    if (showCustomizer) {
        CustomizerSheet(
            theme = theme,
            onThemeChange = onThemeChange,
            onDismiss = { showCustomizer = false }
        )
    }
}

@Composable
private fun HomeFurScreen(
    theme: FurTheme,
    onOpenUrl: (String) -> Unit,
    onOpenCustomizer: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Full interactive fur playground background
        InteractiveFurSurface(
            theme = theme,
            modifier = Modifier.matchParentSize(),
            interactive = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (theme.safeMode) "Navigateur" else "PawBrowser",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (!theme.safeMode) {
                        Text(
                            text = "Caresse l'écran pour faire bouger la fourrure !",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.accent()
                        )
                    }
                }
            }

            // Quick links card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Accès rapides",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    DefaultQuickLinks.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { link ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = theme.secondary().copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenUrl(link.url) }
                                ) {
                                    Text(
                                        text = link.title,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)
                                    )
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Button(
                        onClick = onOpenCustomizer,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary())
                    ) {
                        Text("Personnaliser ma fourrure", color = Color.White)
                    }
                }
            }
        }
    }
}

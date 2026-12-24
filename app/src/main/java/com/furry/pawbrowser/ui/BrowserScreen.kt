package com.furry.pawbrowser.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.furry.pawbrowser.engine.TabManager
import com.furry.pawbrowser.model.BrowserStorage
import com.furry.pawbrowser.model.FurTheme
import org.mozilla.geckoview.GeckoView
import java.net.URLEncoder

private data class QuickLink(val title: String, val url: String)

private val DefaultQuickLinks = listOf(
    QuickLink("DuckDuckGo", "https://duckduckgo.com"),
    QuickLink("Bluesky", "https://bsky.app"),
    QuickLink("FurAffinity", "https://www.furaffinity.net"),
    QuickLink("Toyhouse", "https://toyhou.se"),
    QuickLink("Wikipedia", "https://fr.wikipedia.org")
)

@Composable
fun BrowserScreen(
    tabManager: TabManager,
    storage: BrowserStorage,
    theme: FurTheme,
    profiles: List<FurTheme>,
    snackbarHostState: SnackbarHostState,
    onThemeChange: (FurTheme) -> Unit,
    onSaveProfile: (FurTheme) -> Unit,
    onDeleteProfile: (String) -> Unit
) {
    val activeTab = tabManager.activeTab
    var urlInput by remember(activeTab.id, activeTab.url, activeTab.isHome) {
        mutableStateOf(if (activeTab.isHome) "" else activeTab.url)
    }
    var showCustomizer by remember { mutableStateOf(false) }
    var showTabsSheet by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val isBookmarked = !activeTab.isHome && storage.isBookmarked(activeTab.url)

    fun navigateTo(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val target = when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://duckduckgo.com/?q=${URLEncoder.encode(trimmed, "UTF-8")}"
        }
        urlInput = target
        tabManager.loadUrl(activeTab, target)
        focusManager.clearFocus()
    }

    BackHandler(enabled = !activeTab.isHome) {
        if (activeTab.canGoBack) {
            activeTab.session.goBack()
        } else {
            tabManager.goHome(activeTab)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                EarSilhouetteOverlay(
                    theme = theme,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(70.dp)
                ) {
                    InteractiveFurSurface(
                        theme = theme,
                        modifier = Modifier.matchParentSize(),
                        interactive = true,
                        isPrivateTint = activeTab.isPrivate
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
                            placeholder = {
                                Text(
                                    if (activeTab.isPrivate) "Privé (Firefox)…"
                                    else "Rechercher ou URL…"
                                )
                            },
                            leadingIcon = if (activeTab.isPrivate) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = "Mode privé",
                                        tint = Color(0xFF7B2CBF)
                                    )
                                }
                            } else null,
                            trailingIcon = if (!activeTab.isHome && activeTab.url.isNotBlank()) {
                                {
                                    IconButton(onClick = {
                                        storage.toggleBookmark(activeTab.title, activeTab.url)
                                    }) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "Favori",
                                            tint = if (isBookmarked) Color(0xFFFFB703) else Color.DarkGray
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.94f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.88f),
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateTo(urlInput) }),
                            modifier = Modifier.weight(1f)
                        )

                        // Tab count switcher button
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = Color.Black.copy(alpha = 0.48f),
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { showTabsSheet = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tabManager.tabs.size.toString(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        // Safe Mode Paw-Pad button
                        PawPadButton(
                            padColor = if (theme.safeMode) Color(0xFF8AB4F8) else theme.accent(),
                            containerColor = Color.Black.copy(alpha = 0.42f),
                            onClick = { onThemeChange(theme.copy(safeMode = !theme.safeMode)) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = "Safe Mode",
                                tint = if (theme.safeMode) Color(0xFF8AB4F8) else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Studio Fursona Paw-Pad button
                        PawPadButton(
                            padColor = theme.primary(),
                            containerColor = Color.Black.copy(alpha = 0.42f),
                            onClick = { showCustomizer = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Studio Fursona",
                                tint = theme.accent(),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (!activeTab.isHome && activeTab.isLoading && activeTab.progress < 100) {
                    LinearProgressIndicator(
                        progress = { activeTab.progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (activeTab.isPrivate) Color(0xFFE0AAFF) else theme.accent()
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = if (activeTab.isPrivate) Color(0xFF1F0E33) else theme.secondary()
            ) {
                NavigationBarItem(
                    selected = false,
                    onClick = { activeTab.session.goBack() },
                    enabled = !activeTab.isHome && activeTab.canGoBack,
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Précédent", tint = Color.White) },
                    label = { Text("Retour", color = Color.White) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { activeTab.session.goForward() },
                    enabled = !activeTab.isHome && activeTab.canGoForward,
                    icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Suivant", tint = Color.White) },
                    label = { Text("Avancer", color = Color.White) }
                )
                NavigationBarItem(
                    selected = activeTab.isHome,
                    onClick = { tabManager.goHome(activeTab) },
                    icon = { Icon(Icons.Default.Home, "Accueil", tint = theme.accent()) },
                    label = { Text("Accueil", color = Color.White) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { showLibrarySheet = true },
                    icon = { Icon(Icons.Default.Bookmarks, "Bibliothèque", tint = Color.White) },
                    label = { Text("Biblio", color = Color.White) }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { if (!activeTab.isHome) activeTab.session.reload() },
                    enabled = !activeTab.isHome,
                    icon = { Icon(Icons.Default.Refresh, "Actualiser", tint = Color.White) },
                    label = { Text("Reload", color = Color.White) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (activeTab.isHome) {
                HomeFurScreen(
                    theme = theme,
                    isPrivate = activeTab.isPrivate,
                    onOpenUrl = { navigateTo(it) },
                    onOpenCustomizer = { showCustomizer = true },
                    onOpenPrivateTab = { tabManager.createTab(isPrivate = true, select = true) }
                )
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        GeckoView(ctx).apply {
                            setSession(activeTab.session)
                        }
                    },
                    update = { geckoView ->
                        if (geckoView.session !== activeTab.session) {
                            geckoView.releaseSession()
                            geckoView.setSession(activeTab.session)
                        }
                    },
                    onRelease = { geckoView ->
                        geckoView.releaseSession()
                    }
                )
            }
        }
    }

    if (showCustomizer) {
        CustomizerSheet(
            theme = theme,
            profiles = profiles,
            onThemeChange = onThemeChange,
            onSaveProfile = onSaveProfile,
            onDeleteProfile = onDeleteProfile,
            onDismiss = { showCustomizer = false }
        )
    }

    if (showTabsSheet) {
        TabsSheet(
            tabManager = tabManager,
            theme = theme,
            onDismiss = { showTabsSheet = false }
        )
    }

    if (showLibrarySheet) {
        LibrarySheet(
            storage = storage,
            theme = theme,
            onOpenUrl = { navigateTo(it) },
            onDismiss = { showLibrarySheet = false }
        )
    }
}

@Composable
private fun HomeFurScreen(
    theme: FurTheme,
    isPrivate: Boolean,
    onOpenUrl: (String) -> Unit,
    onOpenCustomizer: () -> Unit,
    onOpenPrivateTab: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        InteractiveFurSurface(
            theme = theme,
            modifier = Modifier.matchParentSize(),
            interactive = true,
            isPrivateTint = isPrivate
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
                color = Color.Black.copy(alpha = 0.52f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!theme.safeMode) {
                            PawPadIcon(padColor = theme.accent(), size = 24.dp)
                        }
                        Text(
                            text = when {
                                theme.safeMode -> "Navigateur"
                                isPrivate -> "PawBrowser • Privé"
                                else -> "PawBrowser • ${theme.name}"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    if (!theme.safeMode) {
                        Text(
                            text = if (isPrivate)
                                "GeckoView isolé • Anti-tracking actif"
                            else
                                "Fourrure GPU interactive • Secoue pour Safe Switch",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPrivate) Color(0xFFE0AAFF) else theme.accent()
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.52f),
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
                                    color = if (isPrivate) Color(0xFF3C1666) else theme.secondary().copy(alpha = 0.88f),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenCustomizer,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primary())
                        ) {
                            Text("Studio Fursona", color = Color.White)
                        }
                        if (!isPrivate) {
                            OutlinedButton(
                                onClick = onOpenPrivateTab,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Onglet privé", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

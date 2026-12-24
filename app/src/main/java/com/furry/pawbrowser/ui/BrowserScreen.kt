package com.furry.pawbrowser.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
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
import com.furry.pawbrowser.engine.TabManager
import com.furry.pawbrowser.model.BrowserStorage
import com.furry.pawbrowser.model.BrushMode
import com.furry.pawbrowser.model.FurTheme
import org.mozilla.geckoview.GeckoView
import java.net.URLEncoder

private data class QuickLink(val title: String, val tag: String, val url: String)

private val DefaultQuickLinks = listOf(
    QuickLink("DuckDuckGo", "Recherche", "https://duckduckgo.com"),
    QuickLink("Bluesky", "Social", "https://bsky.app"),
    QuickLink("FurAffinity", "Art", "https://www.furaffinity.net"),
    QuickLink("Toyhouse", "OCs", "https://toyhou.se"),
    QuickLink("WikiFur", "Lore", "https://fr.wikifur.com"),
    QuickLink("YouTube", "Vidéo", "https://m.youtube.com")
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
                        .height(24.dp)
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
                                    if (activeTab.isPrivate) "Privé (Gecko)…"
                                    else if (theme.safeMode) "Rechercher ou URL…"
                                    else "Flairer le web ou URL…"
                                )
                            },
                            leadingIcon = {
                                if (activeTab.isPrivate) {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = "Mode privé",
                                        tint = Color(0xFF7B2CBF)
                                    )
                                } else if (!theme.safeMode) {
                                    PawPadIcon(padColor = theme.primary(), size = 20.dp)
                                }
                            },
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
                            shape = RoundedCornerShape(26.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.95f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.89f),
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black,
                                focusedBorderColor = theme.accent(),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.45f)
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateTo(urlInput) }),
                            modifier = Modifier.weight(1f)
                        )

                        // Tab count switcher button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.50f),
                            border = BorderStroke(1.5.dp, theme.accent()),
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
                            containerColor = Color.Black.copy(alpha = 0.45f),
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
                            containerColor = Color.Black.copy(alpha = 0.45f),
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
                containerColor = if (activeTab.isPrivate) Color(0xFF1F0E33) else theme.secondary(),
                tonalElevation = 8.dp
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
                    icon = {
                        if (theme.safeMode) {
                            Icon(Icons.Default.Home, "Accueil", tint = theme.accent())
                        } else {
                            PawPadIcon(padColor = theme.accent(), size = 24.dp)
                        }
                    },
                    label = { Text(if (theme.safeMode) "Accueil" else "Tanière", color = Color.White) }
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
                    onOpenPrivateTab = { tabManager.createTab(isPrivate = true, select = true) },
                    onToggleBrushMode = {
                        val next = if (theme.brushMode == BrushMode.COMB) BrushMode.RUFFLE else BrushMode.COMB
                        onThemeChange(theme.copy(brushMode = next))
                    }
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
    onOpenPrivateTab: () -> Unit,
    onToggleBrushMode: () -> Unit
) {
    var smoothSignal by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        InteractiveFurSurface(
            theme = theme,
            modifier = Modifier.matchParentSize(),
            interactive = true,
            isPrivateTint = isPrivate,
            smoothResetSignal = smoothSignal
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Fursona Identity Badge
            PlushGlassCard(
                accentColor = if (isPrivate) Color(0xFFE0AAFF) else theme.accent(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPrivate) Color(0xFF5A189A)
                                    else theme.primary().copy(alpha = 0.85f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPrivate) {
                                Icon(Icons.Default.VisibilityOff, null, tint = Color.White)
                            } else if (theme.safeMode) {
                                Icon(Icons.Default.Shield, null, tint = Color.White)
                            } else {
                                PawPadIcon(padColor = Color.White, size = 26.dp)
                            }
                        }

                        Column {
                            Text(
                                text = when {
                                    theme.safeMode -> "Navigateur"
                                    isPrivate -> "Tanière Privée"
                                    else -> "PawBrowser • ${theme.name}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = when {
                                    theme.safeMode -> "Mode discret actif • GeckoView"
                                    isPrivate -> "Session Firefox isolée • Anti-tracking"
                                    else -> "v1.0 • ${theme.pattern.label} • ${theme.earStyle.label}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isPrivate) Color(0xFFE0AAFF) else theme.accent()
                            )
                        }
                    }

                    // Quick fur grooming pills on Home
                    if (!theme.safeMode) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PawPadButton(
                                padColor = theme.accent(),
                                containerColor = Color.White.copy(alpha = 0.12f),
                                onClick = onToggleBrushMode
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Brush,
                                    contentDescription = "Mode brosse",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            PawPadButton(
                                padColor = theme.primary(),
                                containerColor = Color.White.copy(alpha = 0.12f),
                                onClick = { smoothSignal++ }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CleaningServices,
                                    contentDescription = "Lisser la fourrure",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Middle open space lets the user freely pet & comb the live GPU fur!
            if (!theme.safeMode) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.36f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = theme.accent(),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Caresse l'écran (${theme.brushMode.label}) • Secoue pour Safe Switch",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            }

            // Bottom Furry Quick-Launch Deck
            PlushGlassCard(
                accentColor = if (isPrivate) Color(0xFFE0AAFF) else theme.accent(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!theme.safeMode) {
                                Icon(Icons.Default.Pets, null, tint = theme.accent(), modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "Accès rapides",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Firefox GeckoView",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }

                    DefaultQuickLinks.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { link ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isPrivate) Color(0xFF3C1666).copy(alpha = 0.85f)
                                    else theme.secondary().copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenUrl(link.url) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = link.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = link.tag,
                                            color = theme.accent().copy(alpha = 0.9f),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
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
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primary())
                        ) {
                            Icon(Icons.Default.Palette, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Studio Fursona", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                        if (!isPrivate) {
                            OutlinedButton(
                                onClick = onOpenPrivateTab,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0xFFE0AAFF).copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.VisibilityOff, null, tint = Color(0xFFE0AAFF), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Privé", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

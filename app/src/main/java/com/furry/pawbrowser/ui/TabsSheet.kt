package com.furry.pawbrowser.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.furry.pawbrowser.engine.TabManager
import com.furry.pawbrowser.model.FurTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabsSheet(
    tabManager: TabManager,
    theme: FurTheme,
    onDismiss: () -> Unit
) {
    val hasPrivateTabs = tabManager.tabs.any { it.isPrivate }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PawPadIcon(padColor = theme.accent(), size = 24.dp)
                    Text(
                        text = "Onglets (${tabManager.tabs.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (hasPrivateTabs) {
                    TextButton(onClick = { tabManager.closeAllPrivateTabs() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Fermer privés")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        tabManager.createTab(isPrivate = false, select = true)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primary())
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Nouvel onglet", color = Color.White)
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        tabManager.createTab(isPrivate = true, select = true)
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = Color(0xFFE0AAFF))
                    Spacer(Modifier.width(6.dp))
                    Text("Onglet privé")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(tabManager.tabs, key = { _, tab -> tab.id }) { index, tab ->
                    val isSelected = index == tabManager.activeTabIndex
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            tab.isPrivate -> Color(0xFF2B1342)
                            isSelected -> theme.secondary()
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (isSelected) BorderStroke(2.dp, theme.accent()) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                tabManager.selectTab(index)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (tab.isPrivate) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "Privé",
                                    tint = Color(0xFFE0AAFF),
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            } else {
                                PawPadIcon(
                                    padColor = if (isSelected) theme.accent() else Color.White.copy(alpha = 0.45f),
                                    size = 18.dp,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (tab.isHome) {
                                        if (tab.isPrivate) "Accueil privé" else "Tanière (Accueil)"
                                    } else {
                                        tab.title
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!tab.isHome && tab.url.isNotBlank()) {
                                    Text(
                                        text = tab.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(onClick = { tabManager.closeTab(index) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fermer l'onglet",
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

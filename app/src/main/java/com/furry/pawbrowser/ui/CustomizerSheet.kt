package com.furry.pawbrowser.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.furry.pawbrowser.model.EarStyle
import com.furry.pawbrowser.model.FurPattern
import com.furry.pawbrowser.model.FurTheme

private val SwatchColors = listOf(
    0xFFFF7A2F, 0xFFFFB7D5, 0xFF3A0CA3, 0xFF00BBF9,
    0xFF00F5D4, 0xFFFFD166, 0xFFE63946, 0xFFDDB892,
    0xFFE3F2FD, 0xFF2B1B3D, 0xFF10002B, 0xFF22223B
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizerSheet(
    theme: FurTheme,
    onThemeChange: (FurTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var hexInput by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Studio Fursona",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Text("Thèmes rapides", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FurTheme.Presets) { preset ->
                    FilterChip(
                        selected = theme.name == preset.name,
                        onClick = { onThemeChange(preset.copy(safeMode = theme.safeMode)) },
                        label = { Text(preset.name) }
                    )
                }
            }

            ColorRow("Couleur primaire (fourrure)", theme.primaryColor) {
                onThemeChange(theme.copy(name = "Custom", primaryColor = it))
            }
            ColorRow("Couleur de fond (sous-poil)", theme.secondaryColor) {
                onThemeChange(theme.copy(name = "Custom", secondaryColor = it))
            }
            ColorRow("Couleur d'accent (motifs / oreilles)", theme.accentColor) {
                onThemeChange(theme.copy(name = "Custom", accentColor = it))
            }

            // Custom HEX input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { hexInput = it },
                    label = { Text("Code HEX libre (ex: #FF4081)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val parsed = FurTheme.parseHexColor(hexInput)
                    if (parsed != null) {
                        onThemeChange(theme.copy(name = "Custom", primaryColor = parsed))
                        statusMessage = "Couleur primaire appliquée !"
                    } else {
                        statusMessage = "Code HEX invalide (ex: #FF4081)."
                    }
                }) {
                    Text("Appliquer")
                }
            }

            Text("Motif de la fourrure", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FurPattern.entries) { pattern ->
                    FilterChip(
                        selected = theme.pattern == pattern,
                        onClick = { onThemeChange(theme.copy(pattern = pattern)) },
                        label = { Text(pattern.label) }
                    )
                }
            }

            Text("Oreilles de l'interface", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EarStyle.entries) { ear ->
                    FilterChip(
                        selected = theme.earStyle == ear,
                        onClick = { onThemeChange(theme.copy(earStyle = ear)) },
                        label = { Text(ear.label) }
                    )
                }
            }

            SliderRow("Longueur du poil", theme.furLength, 0.2f..1.0f) {
                onThemeChange(theme.copy(furLength = it))
            }
            SliderRow("Densité de la fourrure", theme.furDensity, 0.25f..1.0f) {
                onThemeChange(theme.copy(furDensity = it))
            }
            SliderRow("Réactivité au toucher", theme.touchReactivity, 0.2f..1.0f) {
                onThemeChange(theme.copy(touchReactivity = it))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Vibrations au toucher (haptique)")
                Switch(
                    checked = theme.hapticsEnabled,
                    onCheckedChange = { onThemeChange(theme.copy(hapticsEnabled = it)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Safe Mode (thème discret)")
                Switch(
                    checked = theme.safeMode,
                    onCheckedChange = { onThemeChange(theme.copy(safeMode = it)) }
                )
            }

            Text("Partager ton thème (JSON)", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        clipboard.setText(AnnotatedString(theme.toJson()))
                        statusMessage = "Thème copié dans le presse-papiers !"
                    }
                ) {
                    Text("Exporter JSON")
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val pasted = clipboard.getText()?.text
                        val parsed = pasted?.let { FurTheme.fromJson(it) }
                        if (parsed != null) {
                            onThemeChange(parsed)
                            statusMessage = "Thème importé : ${parsed.name}"
                        } else {
                            statusMessage = "Aucun thème JSON valide dans le presse-papiers."
                        }
                    }
                ) {
                    Text("Importer JSON")
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ColorRow(title: String, selected: Long, onSelect: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(SwatchColors) { colorHex ->
                val isSelected = selected == colorHex
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(colorHex))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Gray,
                            shape = CircleShape
                        )
                        .clickable { onSelect(colorHex) }
                )
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

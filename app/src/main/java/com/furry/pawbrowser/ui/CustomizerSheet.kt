package com.furry.pawbrowser.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.furry.pawbrowser.model.BrushMode
import com.furry.pawbrowser.model.EarStyle
import com.furry.pawbrowser.model.FurPattern
import com.furry.pawbrowser.model.FurTheme
import com.furry.pawbrowser.util.QrCodeGenerator
import java.util.UUID

private enum class ColorTarget(val label: String) {
    PRIMARY("Fourrure"),
    SECONDARY("Sous-poil"),
    ACCENT("Accent / Oreilles")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizerSheet(
    theme: FurTheme,
    profiles: List<FurTheme>,
    onThemeChange: (FurTheme) -> Unit,
    onSaveProfile: (FurTheme) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var colorTarget by remember { mutableStateOf(ColorTarget.PRIMARY) }
    var profileName by remember(theme.id) { mutableStateOf(theme.name) }
    var showQrDialog by remember { mutableStateOf(false) }
    var smoothSignal by remember { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Randomize button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PawPadIcon(padColor = theme.accent(), size = 28.dp)
                    Text(
                        text = "Studio Fursona",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                FilledTonalButton(
                    onClick = {
                        val rand = FurTheme.randomFursona().copy(
                            hapticsEnabled = theme.hapticsEnabled,
                            shakeSafeSwitch = theme.shakeSafeSwitch,
                            gpuShaderEnabled = theme.gpuShaderEnabled,
                            safeMode = theme.safeMode
                        )
                        onThemeChange(rand)
                        statusMessage = "Fursona aléatoire : ${rand.name} !"
                    }
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aléatoire")
                }
            }

            // Live Fur preview banner with brush controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.5.dp, theme.accent(), RoundedCornerShape(20.dp))
            ) {
                InteractiveFurSurface(
                    theme = theme,
                    interactive = true,
                    smoothResetSignal = smoothSignal
                )
                Text(
                    text = "Caresse l'aperçu (${theme.brushMode.label}) !",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.50f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }

            // Brush Mode + Smooth button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrushMode.entries.forEach { mode ->
                    FilterChip(
                        selected = theme.brushMode == mode,
                        onClick = { onThemeChange(theme.copy(brushMode = mode)) },
                        leadingIcon = { Icon(Icons.Default.Brush, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(mode.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(onClick = { smoothSignal++ }) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lisser")
                }
            }

            // Saved Fursona Profiles
            Text("Mes Profils Fursona", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(profiles, key = { it.id }) { prof ->
                    InputChip(
                        selected = prof.id == theme.id,
                        onClick = { onThemeChange(prof.copy(safeMode = theme.safeMode)) },
                        label = { Text(prof.name) },
                        trailingIcon = if (profiles.size > 1) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Supprimer",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDeleteProfile(prof.id) }
                                )
                            }
                        } else null
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text("Nom du fursona") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val saved = theme.copy(
                        id = if (profiles.any { it.id == theme.id }) theme.id else UUID.randomUUID().toString(),
                        name = profileName.ifBlank { "Mon Fursona" }
                    )
                    onThemeChange(saved)
                    onSaveProfile(saved)
                    statusMessage = "Profil « ${saved.name} » sauvegardé !"
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Sauver")
                }
            }

            // Presets
            Text("Modèles rapides", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FurTheme.Presets) { preset ->
                    FilterChip(
                        selected = theme.name == preset.name,
                        onClick = {
                            onThemeChange(
                                preset.copy(
                                    id = UUID.randomUUID().toString(),
                                    safeMode = theme.safeMode,
                                    hapticsEnabled = theme.hapticsEnabled,
                                    shakeSafeSwitch = theme.shakeSafeSwitch,
                                    gpuShaderEnabled = theme.gpuShaderEnabled
                                )
                            )
                        },
                        label = { Text(preset.name) }
                    )
                }
            }

            // Interactive HSV Color Picker
            Text("Couleurs libres (roue chromatique)", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorTarget.entries.forEach { target ->
                    FilterChip(
                        selected = colorTarget == target,
                        onClick = { colorTarget = target },
                        label = { Text(target.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            val selectedColorHex = when (colorTarget) {
                ColorTarget.PRIMARY -> theme.primaryColor
                ColorTarget.SECONDARY -> theme.secondaryColor
                ColorTarget.ACCENT -> theme.accentColor
            }
            HsvColorPicker(
                initialColor = selectedColorHex,
                onColorSelected = { newColor ->
                    val updated = when (colorTarget) {
                        ColorTarget.PRIMARY -> theme.copy(primaryColor = newColor)
                        ColorTarget.SECONDARY -> theme.copy(secondaryColor = newColor)
                        ColorTarget.ACCENT -> theme.copy(accentColor = newColor)
                    }
                    onThemeChange(updated)
                }
            )

            // Pattern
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

            // Ears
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

            // Material & Fur Shader Sliders
            Text("Matière & Reflets (Shader GPU)", style = MaterialTheme.typography.labelLarge)
            SliderRow("Soyeux / Reflet (Sheen)", theme.sheen, 0f..1f) {
                onThemeChange(theme.copy(sheen = it))
            }
            SliderRow("Iridescence (Holographique)", theme.iridescence, 0f..1f) {
                onThemeChange(theme.copy(iridescence = it))
            }
            SliderRow("Touffes (Clumping)", theme.clumping, 0f..1f) {
                onThemeChange(theme.copy(clumping = it))
            }
            SliderRow("Frisottis (Frizz)", theme.frizz, 0f..1f) {
                onThemeChange(theme.copy(frizz = it))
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

            // Switches
            ToggleRow("Shader GPU peluche 10 couches (Android 13+)", theme.gpuShaderEnabled) {
                onThemeChange(theme.copy(gpuShaderEnabled = it))
            }
            ToggleRow("Vibrations haptiques au toucher", theme.hapticsEnabled) {
                onThemeChange(theme.copy(hapticsEnabled = it))
            }
            ToggleRow("Safe Switch en secouant le téléphone", theme.shakeSafeSwitch) {
                onThemeChange(theme.copy(shakeSafeSwitch = it))
            }
            ToggleRow("Safe Mode (thème discret)", theme.safeMode) {
                onThemeChange(theme.copy(safeMode = it))
            }

            // Sharing: QR Code + JSON
            Text("Partager ton thème", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { showQrDialog = true }
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("QR Code")
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        clipboard.setText(AnnotatedString(theme.toJson(compact = true)))
                        statusMessage = "Thème JSON copié !"
                    }
                ) {
                    Text("Copier")
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val pasted = clipboard.getText()?.text
                        val parsed = pasted?.let { FurTheme.fromJson(it) }
                        if (parsed != null) {
                            onThemeChange(parsed)
                            statusMessage = "Importé : ${parsed.name}"
                        } else {
                            statusMessage = "JSON invalide dans le presse-papiers."
                        }
                    }
                ) {
                    Text("Coller")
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

    if (showQrDialog) {
        val qrBitmap = remember(theme) {
            QrCodeGenerator.generate(theme.toJson(compact = true), 512)
        }
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("QR Code — ${theme.name}") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code du thème",
                            modifier = Modifier
                                .size(240.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text(
                        text = "Partage ce QR code ou le JSON sur Discord, Telegram ou Bluesky pour importer ton fursona !",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) {
                    Text("Fermer")
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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

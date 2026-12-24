package com.furry.pawbrowser.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun PawPadIcon(
    padColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val mainPad = Path().apply {
            moveTo(w * 0.50f, h * 0.46f)
            cubicTo(w * 0.28f, h * 0.46f, w * 0.22f, h * 0.72f, w * 0.34f, h * 0.84f)
            cubicTo(w * 0.42f, h * 0.90f, w * 0.48f, h * 0.84f, w * 0.50f, h * 0.82f)
            cubicTo(w * 0.52f, h * 0.84f, w * 0.58f, h * 0.90f, w * 0.66f, h * 0.84f)
            cubicTo(w * 0.78f, h * 0.72f, w * 0.72f, h * 0.46f, w * 0.50f, h * 0.46f)
            close()
        }
        drawPath(mainPad, color = padColor)

        val r = w * 0.11f
        drawCircle(color = padColor, radius = r, center = Offset(w * 0.22f, h * 0.42f))
        drawCircle(color = padColor, radius = r * 1.05f, center = Offset(w * 0.40f, h * 0.26f))
        drawCircle(color = padColor, radius = r * 1.05f, center = Offset(w * 0.60f, h * 0.26f))
        drawCircle(color = padColor, radius = r, center = Offset(w * 0.78f, h * 0.42f))
    }
}

@Composable
fun PawPadButton(
    padColor: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.25f),
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        PawPadIcon(
            padColor = padColor.copy(alpha = 0.26f),
            size = 30.dp
        )
        content()
    }
}

@Composable
fun PlushGlassCard(
    accentColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = Color(0xFF0E0A16).copy(alpha = 0.62f),
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = 0.65f),
                    Color.White.copy(alpha = 0.18f),
                    accentColor.copy(alpha = 0.35f)
                )
            )
        ),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(content = content)
    }
}

@Composable
fun HsvColorPicker(
    initialColor: Long,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialHsv = remember(initialColor) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(Color(initialColor).toArgb(), hsv)
        hsv
    }
    var hue by remember(initialColor) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialColor) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(initialColor) { mutableFloatStateOf(initialHsv[2]) }

    fun emitColor(h: Float, s: Float, v: Float) {
        val argb = AndroidColor.HSVToColor(floatArrayOf(h, s, v))
        onColorSelected(argb.toLong() and 0xFFFFFFFFL)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .pointerInput(hue) {
                    detectTapGestures { offset ->
                        sat = (offset.x / size.width).coerceIn(0f, 1f)
                        value = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                        emitColor(hue, sat, value)
                    }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        sat = (change.position.x / size.width).coerceIn(0f, 1f)
                        value = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                        emitColor(hue, sat, value)
                    }
                }
        ) {
            val hueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = Brush.horizontalGradient(listOf(Color.White, hueColor)))
                drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val cx = sat * size.width
                val cy = (1f - value) * size.height
                drawCircle(color = Color.White, radius = 10f, center = Offset(cx, cy))
                drawCircle(color = Color.Black, radius = 6f, center = Offset(cx, cy))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .pointerInput(sat, value) {
                    detectTapGestures { offset ->
                        hue = ((offset.x / size.width) * 360f).coerceIn(0f, 360f)
                        emitColor(hue, sat, value)
                    }
                }
                .pointerInput(sat, value) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        hue = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                        emitColor(hue, sat, value)
                    }
                }
        ) {
            val rainbow = listOf(
                Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = Brush.horizontalGradient(rainbow))
                val hx = (hue / 360f) * size.width
                drawCircle(color = Color.White, radius = 11f, center = Offset(hx, size.height / 2f))
                drawCircle(color = Color.Black, radius = 7f, center = Offset(hx, size.height / 2f))
            }
        }

        val currentArgb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(currentArgb))
                    .border(1.5.dp, Color.White, CircleShape)
            )
            Text(
                text = String.format("#%06X", currentArgb and 0xFFFFFF),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

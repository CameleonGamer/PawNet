package com.furry.pawbrowser.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.furry.pawbrowser.model.EarStyle
import com.furry.pawbrowser.model.FurPattern
import com.furry.pawbrowser.model.FurTheme
import kotlinx.coroutines.isActive
import kotlin.math.*

private class FurStrand(
    val nx: Float,
    val ny: Float,
    val baseAngle: Float,
    val lengthScale: Float,
    val colorMix: Float,
    var angleOffset: Float = 0f,
    var angularVelocity: Float = 0f
)

@Composable
fun InteractiveFurSurface(
    theme: FurTheme,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    if (theme.safeMode) {
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(color = theme.primary())
        }
        return
    }

    val context = LocalContext.current
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    // Generate deterministic fur grid based on density
    val strands = remember(theme.furDensity) {
        val cols = (16 + (theme.furDensity * 26).toInt()).coerceIn(16, 42)
        val rows = (8 + (theme.furDensity * 18).toInt()).coerceIn(8, 26)
        val list = ArrayList<FurStrand>(cols * rows)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val seed = (r * 73856093 xor c * 19349663)
                val jitterX = ((seed and 0xFF) / 255f - 0.5f) * (1f / cols)
                val jitterY = (((seed shr 8) and 0xFF) / 255f - 0.5f) * (1f / rows)
                val nx = ((c + 0.5f) / cols + jitterX).coerceIn(0f, 1f)
                val ny = ((r + 0.5f) / rows + jitterY).coerceIn(0f, 1f)
                val baseAngle = (Math.PI.toFloat() / 2f) + (((seed shr 16) and 0xFF) / 255f - 0.5f) * 0.45f
                val lenScale = 0.75f + (((seed shr 24) and 0xFF) / 255f) * 0.55f
                val mix = (((r * 31 + c * 17) and 0xFF) / 255f)
                list.add(FurStrand(nx, ny, baseAngle, lenScale, mix))
            }
        }
        list
    }

    var tick by remember { mutableLongStateOf(0L) }
    var lastTouch by remember { mutableStateOf<Offset?>(null) }
    var canvasWidth by remember { mutableFloatStateOf(1f) }
    var canvasHeight by remember { mutableFloatStateOf(1f) }
    var lastHapticMs by remember { mutableLongStateOf(0L) }

    // Physics loop: smooth spring-back to resting fur orientation
    LaunchedEffect(strands) {
        var lastFrameNs = System.nanoTime()
        while (isActive) {
            withFrameNanos { frameNs ->
                val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNs = frameNs
                var anyMoving = false
                for (s in strands) {
                    if (abs(s.angleOffset) > 0.002f || abs(s.angularVelocity) > 0.002f) {
                        val stiffness = 18f
                        val damping = 6.5f
                        val accel = -stiffness * s.angleOffset - damping * s.angularVelocity
                        s.angularVelocity += accel * dt
                        s.angleOffset += s.angularVelocity * dt
                        s.angleOffset = s.angleOffset.coerceIn(-1.6f, 1.6f)
                        anyMoving = true
                    }
                }
                if (anyMoving) {
                    tick++
                }
            }
        }
    }

    val pointerMod = if (interactive) {
        Modifier.pointerInput(strands, theme.touchReactivity, theme.hapticsEnabled) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull() ?: continue
                    if (change.pressed) {
                        val pos = change.position
                        val prev = lastTouch ?: pos
                        val dx = pos.x - prev.x
                        val dy = pos.y - prev.y
                        val speed = hypot(dx, dy)
                        val radius = max(canvasWidth, canvasHeight) * 0.22f
                        val pushStrength = (0.35f + theme.touchReactivity * 1.4f)

                        for (s in strands) {
                            val sx = s.nx * canvasWidth
                            val sy = s.ny * canvasHeight
                            val dist = hypot(sx - pos.x, sy - pos.y)
                            if (dist < radius) {
                                val falloff = 1f - (dist / radius)
                                val dir = if (speed > 1.5f) {
                                    atan2(dy, dx) - s.baseAngle
                                } else {
                                    if (sx < pos.x) -0.9f else 0.9f
                                }
                                val wrapped = atan2(sin(dir), cos(dir))
                                s.angularVelocity += wrapped * falloff * pushStrength * 6f
                            }
                        }
                        tick++

                        // Subtle tactile petting feedback
                        val now = System.currentTimeMillis()
                        if (theme.hapticsEnabled && speed > 6f && now - lastHapticMs > 45L) {
                            lastHapticMs = now
                            vibrator?.let { v ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                                } else {
                                    @Suppress("DEPRECATION")
                                    v.vibrate(8L)
                                }
                            }
                        }
                        lastTouch = pos
                    } else {
                        lastTouch = null
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(modifier = modifier.fillMaxSize().then(pointerMod)) {
        // Read tick to trigger redraw when physics updates
        val currentTick = tick
        canvasWidth = size.width
        canvasHeight = size.height

        val baseColor = theme.secondary()
        val primary = theme.primary()
        val accent = theme.accent()

        // Undercoat background
        drawRect(color = baseColor)

        val maxLen = (min(size.width, size.height) * 0.14f + 22f) * theme.furLength
        val strokeW = (5.5f - theme.furDensity * 2.0f).coerceIn(2.2f, 5.5f)

        for (s in strands) {
            val sx = s.nx * size.width
            val sy = s.ny * size.height
            val angle = s.baseAngle + s.angleOffset + sin((currentTick * 0.02f) + s.nx * 6f) * 0.015f
            val len = maxLen * s.lengthScale
            val ex = sx + cos(angle) * len
            val ey = sy + sin(angle) * len

            val strandColor = when (theme.pattern) {
                FurPattern.SOLID -> lerp(primary, baseColor, s.colorMix * 0.25f)
                FurPattern.GRADIENT -> lerp(primary, accent, s.ny)
                FurPattern.STRIPES -> {
                    val stripe = sin(s.nx * 24f + s.ny * 6f)
                    if (stripe > 0.25f) accent else primary
                }
                FurPattern.SPOTS -> {
                    val spot = sin(s.nx * 18f) * cos(s.ny * 14f)
                    if (spot > 0.42f) accent else primary
                }
            }

            drawLine(
                color = strandColor.copy(alpha = 0.88f),
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun EarSilhouetteOverlay(
    theme: FurTheme,
    modifier: Modifier = Modifier
) {
    if (theme.safeMode || theme.earStyle == EarStyle.NONE) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val outerColor = theme.primary()
        val innerColor = theme.accent()

        fun drawPair(leftOuter: Path, leftInner: Path, rightOuter: Path, rightInner: Path) {
            drawPath(leftOuter, color = outerColor)
            drawPath(leftInner, color = innerColor.copy(alpha = 0.85f))
            drawPath(rightOuter, color = outerColor)
            drawPath(rightInner, color = innerColor.copy(alpha = 0.85f))
        }

        when (theme.earStyle) {
            EarStyle.WOLF -> {
                val lo = Path().apply { moveTo(w * 0.08f, h); lineTo(w * 0.14f, 0f); lineTo(w * 0.24f, h); close() }
                val li = Path().apply { moveTo(w * 0.11f, h); lineTo(w * 0.145f, h * 0.28f); lineTo(w * 0.20f, h); close() }
                val ro = Path().apply { moveTo(w * 0.76f, h); lineTo(w * 0.86f, 0f); lineTo(w * 0.92f, h); close() }
                val ri = Path().apply { moveTo(w * 0.80f, h); lineTo(w * 0.855f, h * 0.28f); lineTo(w * 0.89f, h); close() }
                drawPair(lo, li, ro, ri)
            }
            EarStyle.CAT -> {
                val lo = Path().apply { moveTo(w * 0.10f, h); lineTo(w * 0.15f, h * 0.15f); lineTo(w * 0.25f, h); close() }
                val li = Path().apply { moveTo(w * 0.13f, h); lineTo(w * 0.155f, h * 0.40f); lineTo(w * 0.21f, h); close() }
                val ro = Path().apply { moveTo(w * 0.75f, h); lineTo(w * 0.85f, h * 0.15f); lineTo(w * 0.90f, h); close() }
                val ri = Path().apply { moveTo(w * 0.79f, h); lineTo(w * 0.845f, h * 0.40f); lineTo(w * 0.87f, h); close() }
                drawPair(lo, li, ro, ri)
            }
            EarStyle.BUNNY -> {
                val lo = Path().apply {
                    moveTo(w * 0.12f, h)
                    quadraticTo(w * 0.08f, 0f, w * 0.16f, 0f)
                    quadraticTo(w * 0.22f, 0f, w * 0.20f, h)
                    close()
                }
                val li = Path().apply {
                    moveTo(w * 0.14f, h)
                    quadraticTo(w * 0.12f, h * 0.2f, w * 0.16f, h * 0.2f)
                    quadraticTo(w * 0.19f, h * 0.2f, w * 0.18f, h)
                    close()
                }
                val ro = Path().apply {
                    moveTo(w * 0.80f, h)
                    quadraticTo(w * 0.78f, 0f, w * 0.84f, 0f)
                    quadraticTo(w * 0.92f, 0f, w * 0.88f, h)
                    close()
                }
                val ri = Path().apply {
                    moveTo(w * 0.82f, h)
                    quadraticTo(w * 0.81f, h * 0.2f, w * 0.84f, h * 0.2f)
                    quadraticTo(w * 0.88f, h * 0.2f, w * 0.86f, h)
                    close()
                }
                drawPair(lo, li, ro, ri)
            }
            EarStyle.DRAGON -> {
                // Swept horns
                val lo = Path().apply {
                    moveTo(w * 0.14f, h)
                    quadraticTo(w * 0.06f, h * 0.4f, w * 0.04f, 0f)
                    quadraticTo(w * 0.14f, h * 0.35f, w * 0.22f, h)
                    close()
                }
                val li = Path().apply {
                    moveTo(w * 0.15f, h); lineTo(w * 0.09f, h * 0.35f); lineTo(w * 0.19f, h); close()
                }
                val ro = Path().apply {
                    moveTo(w * 0.78f, h)
                    quadraticTo(w * 0.86f, h * 0.35f, w * 0.96f, 0f)
                    quadraticTo(w * 0.94f, h * 0.4f, w * 0.86f, h)
                    close()
                }
                val ri = Path().apply {
                    moveTo(w * 0.81f, h); lineTo(w * 0.91f, h * 0.35f); lineTo(w * 0.85f, h); close()
                }
                drawPair(lo, li, ro, ri)
            }
            EarStyle.NONE -> Unit
        }
    }
}

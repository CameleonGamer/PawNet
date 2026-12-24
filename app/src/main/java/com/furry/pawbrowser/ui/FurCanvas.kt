package com.furry.pawbrowser.ui

import android.content.Context
import android.graphics.RuntimeShader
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import com.furry.pawbrowser.model.EarStyle
import com.furry.pawbrowser.model.FurPattern
import com.furry.pawbrowser.model.FurTheme
import kotlinx.coroutines.isActive
import kotlin.math.*

private const val FUR_AGSL_SHADER = """
uniform float2 iResolution;
uniform float iTime;
uniform float2 iTouch;
uniform float2 iTouchVel;
uniform float iTouchActive;
uniform float4 iPrimary;
uniform float4 iSecondary;
uniform float4 iAccent;
uniform float iPattern;
uniform float iFurLength;
uniform float iFurDensity;
uniform float iReactivity;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float3 patternColor(float2 uv) {
    float3 p = iPrimary.rgb;
    float3 s = iSecondary.rgb;
    float3 a = iAccent.rgb;

    if (iPattern < 0.5) {
        return mix(p, s, 0.15 * noise(uv * 6.0));
    } else if (iPattern < 1.5) {
        float st = sin(uv.x * 22.0 + uv.y * 7.0 + noise(uv * 5.0) * 1.5);
        return mix(p, a, smoothstep(0.15, 0.55, st));
    } else if (iPattern < 2.5) {
        float sp = sin(uv.x * 16.0) * cos(uv.y * 14.0);
        return mix(p, a, smoothstep(0.32, 0.62, sp));
    } else if (iPattern < 3.5) {
        return mix(p, a, clamp(uv.y + 0.15 * sin(uv.x * 4.0), 0.0, 1.0));
    } else if (iPattern < 4.5) {
        float nebula = noise(uv * 4.5 + float2(0.2, 0.1)) * 0.6 + noise(uv * 10.0) * 0.4;
        float star = smoothstep(0.965, 0.995, hash21(floor(uv * 95.0)));
        return mix(s, mix(p, a, nebula), 0.78) + float3(star * 0.9);
    } else {
        float2 cell = uv * 9.0;
        float n1 = noise(cell);
        float ring = smoothstep(0.50, 0.58, n1) - smoothstep(0.68, 0.76, n1);
        return mix(p, mix(s, a, 0.55), clamp(ring * 1.35, 0.0, 1.0));
    }
}

half4 main(float2 fragCoord) {
    float2 res = max(iResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;

    // Touch combing distortion field
    float2 toTouch = (fragCoord - iTouch) / max(res.x, res.y);
    float dist = length(toTouch);
    float radius = 0.26;
    float influence = smoothstep(radius, 0.0, dist) * iTouchActive * iReactivity;
    float2 flow = iTouchVel * 0.0022 * influence + normalize(toTouch + float2(0.0001)) * 0.012 * influence;

    float densityScale = mix(55.0, 145.0, iFurDensity);
    float lengthScale = mix(10.0, 3.2, iFurLength);

    float3 col = iSecondary.rgb * 0.65;
    float3 pat = patternColor(uv - flow * 0.4);

    // 4 plush shell layers for depth and silky highlights
    for (int i = 0; i < 4; i++) {
        float layer = float(i) / 3.0;
        float2 offsetUv = uv - flow * (0.35 + layer * 1.45);
        float2 furCoord = float2(offsetUv.x * densityScale, offsetUv.y * lengthScale + layer * 1.7);
        float fiber = noise(furCoord + float2(sin(offsetUv.y * 8.0 + iTime * 0.4) * 0.35, 0.0));
        float tip = smoothstep(0.32 - layer * 0.08, 0.85, fiber);

        // Soft anisotropic plush sheen
        float sheen = pow(max(0.0, 1.0 - abs(offsetUv.y - 0.35) * 1.6), 3.0) * (0.14 + 0.16 * layer);
        float3 layerCol = mix(iSecondary.rgb * 0.7, pat, 0.45 + 0.55 * layer) + float3(sheen);
        col = mix(col, layerCol, tip * (0.38 + 0.18 * layer));
    }

    // Subtle glowing highlight under fingertip
    col += iAccent.rgb * (influence * 0.18);
    return half4(clamp(col, 0.0, 1.0), 1.0);
}
"""

private class FurStrand(
    val nx: Float,
    val ny: Float,
    val baseAngle: Float,
    val lengthScale: Float,
    val colorMix: Float,
    var angleOffset: Float = 0f,
    var angularVelocity: Float = 0f,
    var groomedAngle: Float = 0f
)

@Composable
fun InteractiveFurSurface(
    theme: FurTheme,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    isPrivateTint: Boolean = false
) {
    if (theme.safeMode) {
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(color = if (isPrivateTint) Color(0xFF2D1E3E) else theme.primary())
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

    val runtimeShader = remember(theme.gpuShaderEnabled) {
        if (theme.gpuShaderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(FUR_AGSL_SHADER) }.getOrNull()
        } else {
            null
        }
    }

    val strands = remember(theme.furDensity) {
        val cols = (18 + (theme.furDensity * 28).toInt()).coerceIn(18, 46)
        val rows = (8 + (theme.furDensity * 18).toInt()).coerceIn(8, 26)
        val list = ArrayList<FurStrand>(cols * rows)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val seed = (r * 73856093 xor c * 19349663)
                val jitterX = ((seed and 0xFF) / 255f - 0.5f) * (1f / cols)
                val jitterY = (((seed shr 8) and 0xFF) / 255f - 0.5f) * (1f / rows)
                val nx = ((c + 0.5f) / cols + jitterX).coerceIn(0f, 1f)
                val ny = ((r + 0.5f) / rows + jitterY).coerceIn(0f, 1f)
                val baseAngle = (Math.PI.toFloat() / 2f) + (((seed shr 16) and 0xFF) / 255f - 0.5f) * 0.42f
                val lenScale = 0.72f + (((seed shr 24) and 0xFF) / 255f) * 0.58f
                val mix = (((r * 31 + c * 17) and 0xFF) / 255f)
                list.add(FurStrand(nx, ny, baseAngle, lenScale, mix))
            }
        }
        list
    }

    var tick by remember { mutableLongStateOf(0L) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var lastTouch by remember { mutableStateOf<Offset?>(null) }
    var touchPos by remember { mutableStateOf(Offset.Zero) }
    var touchVel by remember { mutableStateOf(Offset.Zero) }
    var touchActive by remember { mutableFloatStateOf(0f) }
    var canvasWidth by remember { mutableFloatStateOf(1f) }
    var canvasHeight by remember { mutableFloatStateOf(1f) }
    var lastHapticMs by remember { mutableLongStateOf(0L) }

    // Battery-friendly physics loop: only triggers redraw while moving or fading touch
    LaunchedEffect(strands) {
        var lastFrameNs = System.nanoTime()
        while (isActive) {
            withFrameNanos { frameNs ->
                val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNs = frameNs
                var anyMoving = false

                if (touchActive > 0.01f && lastTouch == null) {
                    touchActive = (touchActive - dt * 2.4f).coerceAtLeast(0f)
                    touchVel = Offset(touchVel.x * 0.88f, touchVel.y * 0.88f)
                    anyMoving = true
                }

                for (s in strands) {
                    // Groomed orientation relaxes slowly so you can comb/ruffle the plush
                    if (abs(s.groomedAngle) > 0.004f) {
                        s.groomedAngle *= (1f - dt * 0.45f).coerceIn(0f, 1f)
                        anyMoving = true
                    }
                    val target = s.groomedAngle
                    val delta = s.angleOffset - target
                    if (abs(delta) > 0.002f || abs(s.angularVelocity) > 0.002f) {
                        val stiffness = 20f
                        val damping = 6.2f
                        val accel = -stiffness * delta - damping * s.angularVelocity
                        s.angularVelocity += accel * dt
                        s.angleOffset += s.angularVelocity * dt
                        s.angleOffset = s.angleOffset.coerceIn(-1.65f, 1.65f)
                        anyMoving = true
                    }
                }
                if (anyMoving) {
                    animTime += dt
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
                        val radius = max(canvasWidth, canvasHeight) * 0.24f
                        val pushStrength = (0.4f + theme.touchReactivity * 1.45f)

                        touchPos = pos
                        touchVel = Offset(dx.coerceIn(-60f, 60f), dy.coerceIn(-60f, 60f))
                        touchActive = 1f

                        for (s in strands) {
                            val sx = s.nx * canvasWidth
                            val sy = s.ny * canvasHeight
                            val dist = hypot(sx - pos.x, sy - pos.y)
                            if (dist < radius) {
                                val falloff = 1f - (dist / radius)
                                val dir = if (speed > 1.5f) {
                                    atan2(dy, dx) - s.baseAngle
                                } else {
                                    if (sx < pos.x) -0.85f else 0.85f
                                }
                                val wrapped = atan2(sin(dir), cos(dir))
                                s.angularVelocity += wrapped * falloff * pushStrength * 6.5f
                                s.groomedAngle = (s.groomedAngle + wrapped * falloff * 0.35f).coerceIn(-1.25f, 1.25f)
                            }
                        }
                        tick++

                        val now = System.currentTimeMillis()
                        if (theme.hapticsEnabled && speed > 5.5f && now - lastHapticMs > 42L) {
                            lastHapticMs = now
                            vibrator?.let { v ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                                } else {
                                    @Suppress("DEPRECATION")
                                    v.vibrate(7L)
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
        val currentTick = tick
        canvasWidth = size.width
        canvasHeight = size.height

        val baseColor = if (isPrivateTint) lerp(theme.secondary(), Color(0xFF1A0933), 0.65f) else theme.secondary()
        val primary = if (isPrivateTint) lerp(theme.primary(), Color(0xFF7B2CBF), 0.55f) else theme.primary()
        val accent = if (isPrivateTint) Color(0xFFE0AAFF) else theme.accent()

        // Layer 1: GPU AGSL Plush Shader (Android 13+) or undercoat fallback
        if (runtimeShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runtimeShader.setFloatUniform("iResolution", size.width, size.height)
            runtimeShader.setFloatUniform("iTime", animTime)
            runtimeShader.setFloatUniform("iTouch", touchPos.x, touchPos.y)
            runtimeShader.setFloatUniform("iTouchVel", touchVel.x, touchVel.y)
            runtimeShader.setFloatUniform("iTouchActive", touchActive)
            runtimeShader.setFloatUniform("iPrimary", primary.red, primary.green, primary.blue, 1f)
            runtimeShader.setFloatUniform("iSecondary", baseColor.red, baseColor.green, baseColor.blue, 1f)
            runtimeShader.setFloatUniform("iAccent", accent.red, accent.green, accent.blue, 1f)
            runtimeShader.setFloatUniform("iPattern", theme.pattern.shaderId)
            runtimeShader.setFloatUniform("iFurLength", theme.furLength)
            runtimeShader.setFloatUniform("iFurDensity", theme.furDensity)
            runtimeShader.setFloatUniform("iReactivity", theme.touchReactivity)
            drawRect(brush = ShaderBrush(runtimeShader))
        } else {
            drawRect(color = baseColor)
        }

        // Layer 2: Interactive silky foreground tufts for crisp tactile response
        val maxLen = (min(size.width, size.height) * 0.13f + 20f) * theme.furLength
        val strokeW = (5.0f - theme.furDensity * 1.8f).coerceIn(2.0f, 5.0f)
        val strandAlpha = if (runtimeShader != null) 0.58f else 0.90f

        for (s in strands) {
            val sx = s.nx * size.width
            val sy = s.ny * size.height
            val angle = s.baseAngle + s.angleOffset + sin((currentTick * 0.02f) + s.nx * 6f) * 0.012f
            val len = maxLen * s.lengthScale
            val ex = sx + cos(angle) * len
            val ey = sy + sin(angle) * len

            val strandColor = when (theme.pattern) {
                FurPattern.SOLID -> lerp(primary, baseColor, s.colorMix * 0.25f)
                FurPattern.GRADIENT -> lerp(primary, accent, s.ny)
                FurPattern.STRIPES -> if (sin(s.nx * 24f + s.ny * 6f) > 0.25f) accent else primary
                FurPattern.SPOTS -> if (sin(s.nx * 18f) * cos(s.ny * 14f) > 0.42f) accent else primary
                FurPattern.GALAXY -> if (s.colorMix > 0.88f) Color.White else lerp(primary, accent, s.colorMix)
                FurPattern.LEOPARD -> {
                    val v = sin(s.nx * 20f) * cos(s.ny * 16f)
                    when {
                        v > 0.55f -> baseColor
                        v > 0.35f -> accent
                        else -> primary
                    }
                }
            }

            drawLine(
                color = strandColor.copy(alpha = strandAlpha),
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
                val lo = Path().apply {
                    moveTo(w * 0.14f, h)
                    quadraticTo(w * 0.06f, h * 0.4f, w * 0.04f, 0f)
                    quadraticTo(w * 0.14f, h * 0.35f, w * 0.22f, h)
                    close()
                }
                val li = Path().apply { moveTo(w * 0.15f, h); lineTo(w * 0.09f, h * 0.35f); lineTo(w * 0.19f, h); close() }
                val ro = Path().apply {
                    moveTo(w * 0.78f, h)
                    quadraticTo(w * 0.86f, h * 0.35f, w * 0.96f, 0f)
                    quadraticTo(w * 0.94f, h * 0.4f, w * 0.86f, h)
                    close()
                }
                val ri = Path().apply { moveTo(w * 0.81f, h); lineTo(w * 0.91f, h * 0.35f); lineTo(w * 0.85f, h); close() }
                drawPair(lo, li, ro, ri)
            }
            EarStyle.NONE -> Unit
        }
    }
}

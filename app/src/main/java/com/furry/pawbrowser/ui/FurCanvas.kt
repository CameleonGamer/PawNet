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
import com.furry.pawbrowser.model.BrushMode
import com.furry.pawbrowser.model.EarStyle
import com.furry.pawbrowser.model.FurPattern
import com.furry.pawbrowser.model.FurTheme
import kotlinx.coroutines.isActive
import kotlin.math.*

// Inspired by MelodicBloom/fur-shader-playground (MIT):
// 10-shell layered fur, Depth AO, tip taper, clumping, frizz, Kajiya-Kay + Marschner R/TRT sheen,
// thin-film iridescence and ACES tone mapping, optimized in AGSL for mobile GPUs.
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
uniform float iSheen;
uniform float iIridescence;
uniform float iClumping;
uniform float iFrizz;
uniform float iBrushMode;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float2 hash22(float2 p) {
    float n = sin(dot(p, float2(41.0, 289.0)));
    return fract(float2(262144.0, 32768.0) * n);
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

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 3; i++) {
        v += a * noise(p);
        p *= 2.03;
        a *= 0.5;
    }
    return v;
}

float3 thinFilm(float cosTheta, float strength) {
    if (strength <= 0.01) return float3(0.0);
    float phase = (1.0 - clamp(cosTheta, 0.0, 1.0)) * 7.5 + 1.2;
    float3 irid = 0.5 + 0.5 * cos(phase + float3(0.0, 2.094, 4.188));
    return irid * strength * 0.42;
}

float3 acesToneMap(float3 x) {
    const float a = 2.51;
    const float b = 0.03;
    const float c = 2.43;
    const float d = 0.59;
    const float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

float3 patternColor(float2 uv) {
    float3 p = iPrimary.rgb;
    float3 s = iSecondary.rgb;
    float3 a = iAccent.rgb;

    if (iPattern < 0.5) {
        return mix(p, s, 0.14 * noise(uv * 7.0));
    } else if (iPattern < 1.5) {
        float warp = fbm(uv * 5.5) * 1.4;
        float st = sin(uv.x * 20.0 + uv.y * 6.5 + warp);
        return mix(p, a, smoothstep(0.18, 0.58, st));
    } else if (iPattern < 2.5) {
        float sp = sin(uv.x * 16.0 + noise(uv * 6.0)) * cos(uv.y * 14.0);
        return mix(p, a, smoothstep(0.30, 0.62, sp));
    } else if (iPattern < 3.5) {
        return mix(p, a, clamp(uv.y + 0.14 * sin(uv.x * 4.5), 0.0, 1.0));
    } else if (iPattern < 4.5) {
        float neb = fbm(uv * 4.5 + float2(0.2, 0.1));
        float star = smoothstep(0.972, 0.996, hash21(floor(uv * 105.0)));
        return mix(s, mix(p, a, neb), 0.80) + float3(star * 0.95);
    } else if (iPattern < 5.5) {
        float2 cell = uv * 9.5;
        float n1 = noise(cell);
        float ring = smoothstep(0.48, 0.57, n1) - smoothstep(0.68, 0.76, n1);
        float core = smoothstep(0.68, 0.78, n1);
        return mix(mix(p, s * 0.4, clamp(ring * 1.35, 0.0, 1.0)), a, core * 0.45);
    } else {
        // Marble
        float m = sin((uv.x * 5.0 + uv.y * 3.0 + fbm(uv * 6.0) * 3.5) * 3.14159);
        float vein = smoothstep(0.25, 0.85, abs(m));
        return mix(a, mix(p, s, 0.35), vein);
    }
}

half4 main(float2 fragCoord) {
    float2 res = max(iResolution, float2(1.0, 1.0));
    float2 uv = fragCoord / res;
    float aspect = res.x / res.y;
    float2 uvAspect = float2(uv.x * aspect, uv.y);

    // Interactive comb / ruffle distortion field
    float2 toTouch = (fragCoord - iTouch) / max(res.x, res.y);
    float dist = length(toTouch);
    float radius = 0.28;
    float influence = smoothstep(radius, 0.0, dist) * iTouchActive * iReactivity;

    float2 combDir = iTouchVel * 0.0024;
    float2 pushDir = normalize(toTouch + float2(0.0001)) * 0.022;
    float2 flow = mix(combDir + pushDir * 0.35, pushDir * 1.4 - combDir * 0.4, iBrushMode) * influence;

    // Clump grid (Voronoi-like tuft attraction)
    float clumpFreq = mix(10.0, 26.0, iFurDensity);
    float2 clumpCell = floor(uvAspect * clumpFreq);
    float2 clumpCenter = (clumpCell + 0.5 + (hash22(clumpCell) - 0.5) * 0.65) / clumpFreq;
    float2 toClump = (clumpCenter - uvAspect) * iClumping * 0.45;

    float strandFreq = mix(65.0, 170.0, iFurDensity);
    float lengthFactor = mix(0.014, 0.055, iFurLength);

    // Light & view vectors for Kajiya-Kay + Marschner dual lobes
    float3 L = normalize(float3(0.32, -0.58, 0.75));
    float3 V = float3(0.0, 0.0, 1.0);
    float3 H = normalize(L + V);

    // Deep undercoat base
    float3 col = iSecondary.rgb * 0.48;
    float3 basePat = patternColor(uv - flow * 0.35);

    // 10 layered shells from root (h=0) to tip (h=1)
    for (int i = 0; i < 10; i++) {
        float h = float(i) / 9.0;

        // Gravity droop + comb displacement + frizz curl
        float frizzWave = sin(uvAspect.y * 45.0 + float(i) * 1.3 + iTime * 0.6) * iFrizz * 0.008 * h;
        float2 droop = float2(frizzWave, lengthFactor * h * h) + flow * (0.25 + h * 1.65) + toClump * h;
        float2 sampleUv = uvAspect - droop;

        // Strand cell & per-strand length/color jitter
        float2 sGrid = sampleUv * float2(strandFreq, strandFreq * 0.42);
        float2 sId = floor(sGrid);
        float2 sLocal = fract(sGrid) - 0.5;
        float jitter = hash21(sId);
        float strandLen = 0.55 + jitter * 0.48;

        // Tip taper: strands get thinner toward h=1
        float radiusAtH = mix(0.48, 0.09, h);
        float radialDist = length(sLocal * float2(1.0, 0.55));
        float coverage = smoothstep(radiusAtH, radiusAtH * 0.25, radialDist) * step(h, strandLen);

        if (coverage > 0.01) {
            // Tangent along strand direction
            float2 tangent2D = normalize(float2(frizzWave * 12.0 + flow.x * 18.0, 1.0) + float2(0.0001));
            float3 T = normalize(float3(tangent2D.x, tangent2D.y, 0.35 + h * 0.4));

            // Kajiya-Kay diffuse
            float TdotL = dot(T, L);
            float sinTL = sqrt(max(0.001, 1.0 - TdotL * TdotL));
            float kkDiffuse = 0.35 + 0.65 * sinTL;

            // Marschner-style dual specular lobes (primary R + shifted colored TRT)
            float3 T_R = normalize(T + float3(0.0, 0.0, -0.14));
            float3 T_TRT = normalize(T + float3(0.0, 0.0, 0.22));
            float sinTH_R = sqrt(max(0.001, 1.0 - dot(T_R, H) * dot(T_R, H)));
            float sinTH_TRT = sqrt(max(0.001, 1.0 - dot(T_TRT, H) * dot(T_TRT, H)));
            float specR = pow(sinTH_R, 28.0) * iSheen * 0.55;
            float specTRT = pow(sinTH_TRT, 10.0) * iSheen * 0.42;

            // Depth AO (roots darker, tips brighter) + subtle rim & iridescence
            float ao = mix(0.32, 1.08, pow(h, 0.75));
            float3 pat = mix(basePat, patternColor(uv - droop * 0.5), 0.5);
            float colorJitter = 0.90 + jitter * 0.20;
            float3 strandAlbedo = mix(iSecondary.rgb * 0.65, pat * colorJitter, 0.35 + 0.65 * h);

            float3 irid = thinFilm(sinTL, iIridescence) * (0.4 + 0.6 * h);
            float3 lit = strandAlbedo * kkDiffuse * ao
                       + float3(1.0) * specR * h
                       + mix(strandAlbedo, iAccent.rgb, 0.65) * specTRT * h
                       + irid * (0.35 + specTRT);

            col = mix(col, lit, coverage * (0.36 + 0.28 * h));
        }
    }

    // Gentle tactile glow under fingertip
    col += iAccent.rgb * (influence * 0.14);
    col = acesToneMap(col * 1.15);
    return half4(col, 1.0);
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
    isPrivateTint: Boolean = false,
    smoothResetSignal: Int = 0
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
        val cols = (18 + (theme.furDensity * 26).toInt()).coerceIn(18, 44)
        val rows = (8 + (theme.furDensity * 18).toInt()).coerceIn(8, 26)
        val list = ArrayList<FurStrand>(cols * rows)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val seed = (r * 73856093 xor c * 19349663)
                val jitterX = ((seed and 0xFF) / 255f - 0.5f) * (1f / cols)
                val jitterY = (((seed shr 8) and 0xFF) / 255f - 0.5f) * (1f / rows)
                val nx = ((c + 0.5f) / cols + jitterX).coerceIn(0f, 1f)
                val ny = ((r + 0.5f) / rows + jitterY).coerceIn(0f, 1f)
                val baseAngle = (Math.PI.toFloat() / 2f) + (((seed shr 16) and 0xFF) / 255f - 0.5f) * 0.40f
                val lenScale = 0.72f + (((seed shr 24) and 0xFF) / 255f) * 0.56f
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

    // Trigger smooth-out comb when user taps "Lisser"
    LaunchedEffect(smoothResetSignal) {
        if (smoothResetSignal > 0) {
            for (s in strands) {
                s.groomedAngle = 0f
                s.angularVelocity = 0f
            }
            touchActive = 0f
            touchVel = Offset.Zero
            tick++
        }
    }

    // Battery-friendly physics loop: only redraws while moving or relaxing comb
    LaunchedEffect(strands) {
        var lastFrameNs = System.nanoTime()
        while (isActive) {
            withFrameNanos { frameNs ->
                val dt = ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNs = frameNs
                var anyMoving = false

                if (touchActive > 0.01f && lastTouch == null) {
                    touchActive = (touchActive - dt * 1.35f).coerceAtLeast(0f)
                    touchVel = Offset(touchVel.x * 0.92f, touchVel.y * 0.92f)
                    anyMoving = true
                }

                for (s in strands) {
                    if (abs(s.groomedAngle) > 0.004f) {
                        s.groomedAngle *= (1f - dt * 0.35f).coerceIn(0f, 1f)
                        anyMoving = true
                    }
                    val target = s.groomedAngle
                    val delta = s.angleOffset - target
                    if (abs(delta) > 0.002f || abs(s.angularVelocity) > 0.002f) {
                        val stiffness = 20f
                        val damping = 6.4f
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
        Modifier.pointerInput(strands, theme.touchReactivity, theme.hapticsEnabled, theme.brushMode) {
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
                        val radius = max(canvasWidth, canvasHeight) * 0.25f
                        val pushStrength = (0.4f + theme.touchReactivity * 1.45f)
                        val isRuffle = theme.brushMode == BrushMode.RUFFLE

                        touchPos = pos
                        touchVel = Offset(dx.coerceIn(-70f, 70f), dy.coerceIn(-70f, 70f))
                        touchActive = 1f

                        for (s in strands) {
                            val sx = s.nx * canvasWidth
                            val sy = s.ny * canvasHeight
                            val dist = hypot(sx - pos.x, sy - pos.y)
                            if (dist < radius) {
                                val falloff = 1f - (dist / radius)
                                val dir = if (!isRuffle && speed > 1.5f) {
                                    atan2(dy, dx) - s.baseAngle
                                } else {
                                    if (sx < pos.x) -1.05f else 1.05f
                                }
                                val wrapped = atan2(sin(dir), cos(dir))
                                s.angularVelocity += wrapped * falloff * pushStrength * 6.5f
                                s.groomedAngle = (s.groomedAngle + wrapped * falloff * 0.42f).coerceIn(-1.35f, 1.35f)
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

        // Layer 1: GPU AGSL 10-shell Plush Shader (Android 13+)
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
            runtimeShader.setFloatUniform("iSheen", theme.sheen)
            runtimeShader.setFloatUniform("iIridescence", theme.iridescence)
            runtimeShader.setFloatUniform("iClumping", theme.clumping)
            runtimeShader.setFloatUniform("iFrizz", theme.frizz)
            runtimeShader.setFloatUniform("iBrushMode", if (theme.brushMode == BrushMode.RUFFLE) 1f else 0f)
            drawRect(brush = ShaderBrush(runtimeShader))
        } else {
            drawRect(color = baseColor)
        }

        // Layer 2: Interactive silky foreground tufts (crisp combing feedback + Android 8-12 fallback)
        val maxLen = (min(size.width, size.height) * 0.13f + 20f) * theme.furLength
        val strokeW = (4.8f - theme.furDensity * 1.8f).coerceIn(1.8f, 4.8f)
        val strandAlpha = if (runtimeShader != null) 0.36f else 0.90f

        for (s in strands) {
            val sx = s.nx * size.width
            val sy = s.ny * size.height
            val angle = s.baseAngle + s.angleOffset + sin((currentTick * 0.02f) + s.nx * 6f) * 0.010f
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
                FurPattern.MARBLE -> lerp(primary, accent, abs(sin(s.nx * 12f + s.ny * 8f)))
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
        val tipColor = theme.secondary()

        fun drawPair(leftOuter: Path, leftInner: Path, rightOuter: Path, rightInner: Path) {
            drawPath(leftOuter, color = outerColor)
            drawPath(leftInner, color = innerColor.copy(alpha = 0.88f))
            drawPath(rightOuter, color = outerColor)
            drawPath(rightInner, color = innerColor.copy(alpha = 0.88f))
        }

        when (theme.earStyle) {
            EarStyle.WOLF -> {
                val lo = Path().apply { moveTo(w * 0.08f, h); lineTo(w * 0.14f, 0f); lineTo(w * 0.24f, h); close() }
                val li = Path().apply { moveTo(w * 0.11f, h); lineTo(w * 0.145f, h * 0.28f); lineTo(w * 0.20f, h); close() }
                val ro = Path().apply { moveTo(w * 0.76f, h); lineTo(w * 0.86f, 0f); lineTo(w * 0.92f, h); close() }
                val ri = Path().apply { moveTo(w * 0.80f, h); lineTo(w * 0.855f, h * 0.28f); lineTo(w * 0.89f, h); close() }
                drawPair(lo, li, ro, ri)
            }
            EarStyle.FOX -> {
                val lo = Path().apply { moveTo(w * 0.06f, h); lineTo(w * 0.12f, 0f); lineTo(w * 0.25f, h); close() }
                val li = Path().apply { moveTo(w * 0.10f, h); lineTo(w * 0.13f, h * 0.26f); lineTo(w * 0.21f, h); close() }
                val ro = Path().apply { moveTo(w * 0.75f, h); lineTo(w * 0.88f, 0f); lineTo(w * 0.94f, h); close() }
                val ri = Path().apply { moveTo(w * 0.79f, h); lineTo(w * 0.87f, h * 0.26f); lineTo(w * 0.90f, h); close() }
                drawPair(lo, li, ro, ri)
                // Dark fox ear tips
                val lt = Path().apply { moveTo(w * 0.10f, h * 0.34f); lineTo(w * 0.12f, 0f); lineTo(w * 0.16f, h * 0.34f); close() }
                val rt = Path().apply { moveTo(w * 0.84f, h * 0.34f); lineTo(w * 0.88f, 0f); lineTo(w * 0.90f, h * 0.34f); close() }
                drawPath(lt, color = tipColor)
                drawPath(rt, color = tipColor)
            }
            EarStyle.CAT -> {
                val lo = Path().apply { moveTo(w * 0.10f, h); lineTo(w * 0.15f, h * 0.14f); lineTo(w * 0.25f, h); close() }
                val li = Path().apply { moveTo(w * 0.13f, h); lineTo(w * 0.155f, h * 0.40f); lineTo(w * 0.21f, h); close() }
                val ro = Path().apply { moveTo(w * 0.75f, h); lineTo(w * 0.85f, h * 0.14f); lineTo(w * 0.90f, h); close() }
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
            EarStyle.PROTOGEN -> {
                // Sleek cybernetic fin-ears with glowing LED strips
                val lo = Path().apply { moveTo(w * 0.07f, h); lineTo(w * 0.09f, h * 0.10f); lineTo(w * 0.25f, h * 0.65f); lineTo(w * 0.23f, h); close() }
                val li = Path().apply { moveTo(w * 0.10f, h * 0.82f); lineTo(w * 0.11f, h * 0.30f); lineTo(w * 0.21f, h * 0.72f); close() }
                val ro = Path().apply { moveTo(w * 0.93f, h); lineTo(w * 0.91f, h * 0.10f); lineTo(w * 0.75f, h * 0.65f); lineTo(w * 0.77f, h); close() }
                val ri = Path().apply { moveTo(w * 0.90f, h * 0.82f); lineTo(w * 0.89f, h * 0.30f); lineTo(w * 0.79f, h * 0.72f); close() }
                drawPair(lo, li, ro, ri)
            }
            EarStyle.NONE -> Unit
        }
    }
}

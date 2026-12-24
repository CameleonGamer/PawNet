package com.furry.pawbrowser.model

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.random.Random

enum class FurPattern(val label: String, val shaderId: Float) {
    SOLID("Uni", 0f),
    STRIPES("Rayures", 1f),
    SPOTS("Taches", 2f),
    GRADIENT("Dégradé", 3f),
    GALAXY("Galaxie", 4f),
    LEOPARD("Léopard", 5f),
    MARBLE("Marbre", 6f)
}

enum class EarStyle(val label: String) {
    WOLF("Loup"),
    FOX("Renard"),
    CAT("Chat"),
    BUNNY("Lapin"),
    DRAGON("Dragon"),
    PROTOGEN("Protogen"),
    NONE("Aucune")
}

enum class BrushMode(val label: String) {
    COMB("Coiffer"),
    RUFFLE("Ébouriffer")
}

data class FurTheme(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Neon Fox",
    val primaryColor: Long = 0xFFFF7A2F,
    val secondaryColor: Long = 0xFF2B1B3D,
    val accentColor: Long = 0xFFFFD166,
    val pattern: FurPattern = FurPattern.GRADIENT,
    val earStyle: EarStyle = EarStyle.FOX,
    val furLength: Float = 0.72f,
    val furDensity: Float = 0.75f,
    val touchReactivity: Float = 0.85f,
    val sheen: Float = 0.70f,
    val iridescence: Float = 0.25f,
    val clumping: Float = 0.55f,
    val frizz: Float = 0.28f,
    val brushMode: BrushMode = BrushMode.COMB,
    val hapticsEnabled: Boolean = true,
    val shakeSafeSwitch: Boolean = true,
    val gpuShaderEnabled: Boolean = true,
    val safeMode: Boolean = false
) {
    fun primary(): Color = if (safeMode) Color(0xFF202124) else Color(primaryColor)
    fun secondary(): Color = if (safeMode) Color(0xFF303134) else Color(secondaryColor)
    fun accent(): Color = if (safeMode) Color(0xFF8AB4F8) else Color(accentColor)

    fun toJson(compact: Boolean = false): String {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("name", name)
        obj.put("p", String.format("#%08X", primaryColor))
        obj.put("s", String.format("#%08X", secondaryColor))
        obj.put("a", String.format("#%08X", accentColor))
        obj.put("pat", pattern.name)
        obj.put("ear", earStyle.name)
        obj.put("len", furLength.toDouble())
        obj.put("den", furDensity.toDouble())
        obj.put("rea", touchReactivity.toDouble())
        obj.put("shn", sheen.toDouble())
        obj.put("iri", iridescence.toDouble())
        obj.put("clp", clumping.toDouble())
        obj.put("frz", frizz.toDouble())
        obj.put("brs", brushMode.name)
        obj.put("hap", hapticsEnabled)
        obj.put("shk", shakeSafeSwitch)
        obj.put("gpu", gpuShaderEnabled)
        return if (compact) obj.toString() else obj.toString(2)
    }

    companion object {
        val Presets = listOf(
            FurTheme(
                id = "preset_neon_fox",
                name = "Neon Fox",
                primaryColor = 0xFFFF7A2F,
                secondaryColor = 0xFF2B1B3D,
                accentColor = 0xFFFFD166,
                pattern = FurPattern.GRADIENT,
                earStyle = EarStyle.FOX,
                sheen = 0.72f,
                iridescence = 0.22f,
                clumping = 0.52f,
                frizz = 0.26f
            ),
            FurTheme(
                id = "preset_tabby_cat",
                name = "Tabby Plush",
                primaryColor = 0xFFD48C54,
                secondaryColor = 0xFF3B2416,
                accentColor = 0xFFFFE4C4,
                pattern = FurPattern.STRIPES,
                earStyle = EarStyle.CAT,
                sheen = 0.80f,
                iridescence = 0.08f,
                clumping = 0.65f,
                frizz = 0.22f
            ),
            FurTheme(
                id = "preset_snow_leopard",
                name = "Snow Leopard",
                primaryColor = 0xFFE8EEF5,
                secondaryColor = 0xFF3A4454,
                accentColor = 0xFF00D4FF,
                pattern = FurPattern.LEOPARD,
                earStyle = EarStyle.CAT,
                sheen = 0.85f,
                iridescence = 0.18f,
                clumping = 0.60f,
                frizz = 0.20f
            ),
            FurTheme(
                id = "preset_iridescent_dragon",
                name = "Iridescent Dragon",
                primaryColor = 0xFF3A0CA3,
                secondaryColor = 0xFF10002B,
                accentColor = 0xFF72EFDD,
                pattern = FurPattern.MARBLE,
                earStyle = EarStyle.DRAGON,
                sheen = 0.90f,
                iridescence = 0.88f,
                clumping = 0.45f,
                frizz = 0.18f
            ),
            FurTheme(
                id = "preset_galaxy_wolf",
                name = "Galaxy Wolf",
                primaryColor = 0xFF5E60CE,
                secondaryColor = 0xFF0F0426,
                accentColor = 0xFF64DFDF,
                pattern = FurPattern.GALAXY,
                earStyle = EarStyle.WOLF,
                sheen = 0.78f,
                iridescence = 0.62f,
                clumping = 0.58f,
                frizz = 0.30f
            ),
            FurTheme(
                id = "preset_cyber_proto",
                name = "Cyber Protogen",
                primaryColor = 0xFF24243E,
                secondaryColor = 0xFF0D0D1A,
                accentColor = 0xFF00F5D4,
                pattern = FurPattern.STRIPES,
                earStyle = EarStyle.PROTOGEN,
                sheen = 0.88f,
                iridescence = 0.75f,
                clumping = 0.40f,
                frizz = 0.15f
            ),
            FurTheme(
                id = "preset_velvet_moss",
                name = "Velvet Moss",
                primaryColor = 0xFF52B788,
                secondaryColor = 0xFF1B4332,
                accentColor = 0xFFD8F3DC,
                pattern = FurPattern.MARBLE,
                earStyle = EarStyle.BUNNY,
                sheen = 0.68f,
                iridescence = 0.15f,
                clumping = 0.70f,
                frizz = 0.35f
            ),
            FurTheme(
                id = "preset_sakura_cat",
                name = "Sakura Cat",
                primaryColor = 0xFFFFB7D5,
                secondaryColor = 0xFF5E233A,
                accentColor = 0xFFFFF0F5,
                pattern = FurPattern.SPOTS,
                earStyle = EarStyle.CAT,
                sheen = 0.82f,
                iridescence = 0.32f,
                clumping = 0.55f,
                frizz = 0.25f
            )
        )

        fun randomFursona(): FurTheme {
            val baseHue = Random.nextFloat() * 360f
            val accentHue = (baseHue + 40f + Random.nextFloat() * 140f) % 360f
            val primary = AndroidColor.HSVToColor(floatArrayOf(baseHue, 0.68f, 0.92f)).toLong() and 0xFFFFFFFFL
            val secondary = AndroidColor.HSVToColor(floatArrayOf((baseHue + 20f) % 360f, 0.55f, 0.24f)).toLong() and 0xFFFFFFFFL
            val accent = AndroidColor.HSVToColor(floatArrayOf(accentHue, 0.75f, 0.98f)).toLong() and 0xFFFFFFFFL

            val prefixes = listOf("Star", "Fluff", "Neon", "Velvet", "Frost", "Ember", "Mocha", "Luna", "Nova", "Pixel")
            val species = listOf("Fox", "Wolf", "Lynx", "Dragon", "Proto", "Bunny", "Otter", "Husky", "Cat", "Yeen")
            val earChoices = EarStyle.entries.filter { it != EarStyle.NONE }

            return FurTheme(
                id = UUID.randomUUID().toString(),
                name = "${prefixes.random()} ${species.random()}",
                primaryColor = primary,
                secondaryColor = secondary,
                accentColor = accent,
                pattern = FurPattern.entries.random(),
                earStyle = earChoices.random(),
                furLength = 0.50f + Random.nextFloat() * 0.45f,
                furDensity = 0.55f + Random.nextFloat() * 0.40f,
                touchReactivity = 0.75f + Random.nextFloat() * 0.25f,
                sheen = 0.55f + Random.nextFloat() * 0.40f,
                iridescence = Random.nextFloat() * 0.85f,
                clumping = 0.35f + Random.nextFloat() * 0.50f,
                frizz = 0.12f + Random.nextFloat() * 0.38f
            )
        }

        fun parseHexColor(hex: String): Long? {
            return try {
                val cleaned = hex.trim().removePrefix("#")
                if (cleaned.length != 6 && cleaned.length != 8) return null
                val value = cleaned.toLong(16)
                if (cleaned.length == 6) (0xFF000000L or value) else value
            } catch (_: Exception) {
                null
            }
        }

        fun fromJson(raw: String): FurTheme? {
            return try {
                val obj = JSONObject(raw)
                val primaryStr = obj.optString("p", obj.optString("primaryColor", ""))
                val secondaryStr = obj.optString("s", obj.optString("secondaryColor", ""))
                val accentStr = obj.optString("a", obj.optString("accentColor", ""))
                val patStr = obj.optString("pat", obj.optString("pattern", "GRADIENT"))
                val earStr = obj.optString("ear", obj.optString("earStyle", "FOX"))
                val brsStr = obj.optString("brs", "COMB")

                FurTheme(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "Custom Fursona"),
                    primaryColor = parseHexColor(primaryStr) ?: 0xFFFF7A2F,
                    secondaryColor = parseHexColor(secondaryStr) ?: 0xFF2B1B3D,
                    accentColor = parseHexColor(accentStr) ?: 0xFFFFD166,
                    pattern = runCatching { FurPattern.valueOf(patStr) }.getOrDefault(FurPattern.GRADIENT),
                    earStyle = runCatching { EarStyle.valueOf(earStr) }.getOrDefault(EarStyle.FOX),
                    furLength = obj.optDouble("len", obj.optDouble("furLength", 0.72)).toFloat().coerceIn(0.2f, 1.0f),
                    furDensity = obj.optDouble("den", obj.optDouble("furDensity", 0.75)).toFloat().coerceIn(0.25f, 1.0f),
                    touchReactivity = obj.optDouble("rea", obj.optDouble("touchReactivity", 0.85)).toFloat().coerceIn(0.2f, 1.0f),
                    sheen = obj.optDouble("shn", 0.70).toFloat().coerceIn(0f, 1f),
                    iridescence = obj.optDouble("iri", 0.25).toFloat().coerceIn(0f, 1f),
                    clumping = obj.optDouble("clp", 0.55).toFloat().coerceIn(0f, 1f),
                    frizz = obj.optDouble("frz", 0.28).toFloat().coerceIn(0f, 1f),
                    brushMode = runCatching { BrushMode.valueOf(brsStr) }.getOrDefault(BrushMode.COMB),
                    hapticsEnabled = obj.optBoolean("hap", obj.optBoolean("hapticsEnabled", true)),
                    shakeSafeSwitch = obj.optBoolean("shk", true),
                    gpuShaderEnabled = obj.optBoolean("gpu", true)
                )
            } catch (_: Exception) {
                null
            }
        }

        private const val PREFS_NAME = "pawbrowser_prefs_v10"
        private const val KEY_ACTIVE_THEME = "active_theme_json"
        private const val KEY_PROFILES = "fursona_profiles_json"

        fun saveActive(context: Context, theme: FurTheme) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_THEME, theme.toJson(compact = true))
                .apply()
        }

        fun loadActive(context: Context): FurTheme {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ACTIVE_THEME, null)
            return if (raw != null) fromJson(raw) ?: Presets.first() else Presets.first()
        }

        fun loadProfiles(context: Context): List<FurTheme> {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PROFILES, null) ?: return Presets.take(4)
            return try {
                val arr = JSONArray(raw)
                val list = mutableListOf<FurTheme>()
                for (i in 0 until arr.length()) {
                    fromJson(arr.getString(i))?.let { list.add(it) }
                }
                if (list.isEmpty()) Presets.take(4) else list
            } catch (_: Exception) {
                Presets.take(4)
            }
        }

        fun saveProfiles(context: Context, profiles: List<FurTheme>) {
            val arr = JSONArray()
            profiles.forEach { arr.put(it.toJson(compact = true)) }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PROFILES, arr.toString())
                .apply()
        }
    }
}

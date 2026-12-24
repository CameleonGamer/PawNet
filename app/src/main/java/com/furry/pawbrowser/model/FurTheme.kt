package com.furry.pawbrowser.model

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class FurPattern(val label: String, val shaderId: Float) {
    SOLID("Uni", 0f),
    STRIPES("Rayures", 1f),
    SPOTS("Taches", 2f),
    GRADIENT("Dégradé", 3f),
    GALAXY("Galaxie", 4f),
    LEOPARD("Léopard", 5f)
}

enum class EarStyle(val label: String) {
    WOLF("Loup"),
    CAT("Chat"),
    BUNNY("Lapin"),
    DRAGON("Dragon"),
    NONE("Aucune")
}

data class FurTheme(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Neon Fox",
    val primaryColor: Long = 0xFFFF7A2F,
    val secondaryColor: Long = 0xFF2B1B3D,
    val accentColor: Long = 0xFFFFD166,
    val pattern: FurPattern = FurPattern.GRADIENT,
    val earStyle: EarStyle = EarStyle.WOLF,
    val furLength: Float = 0.70f,
    val furDensity: Float = 0.72f,
    val touchReactivity: Float = 0.85f,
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
                earStyle = EarStyle.WOLF
            ),
            FurTheme(
                id = "preset_galaxy_wolf",
                name = "Galaxy Wolf",
                primaryColor = 0xFF5E60CE,
                secondaryColor = 0xFF10002B,
                accentColor = 0xFF64DFDF,
                pattern = FurPattern.GALAXY,
                earStyle = EarStyle.WOLF
            ),
            FurTheme(
                id = "preset_sakura_cat",
                name = "Sakura Cat",
                primaryColor = 0xFFFFB7D5,
                secondaryColor = 0xFF6D2E46,
                accentColor = 0xFFFFF0F5,
                pattern = FurPattern.SPOTS,
                earStyle = EarStyle.CAT
            ),
            FurTheme(
                id = "preset_snow_leopard",
                name = "Snow Leopard",
                primaryColor = 0xFFE8EEF5,
                secondaryColor = 0xFF4A5568,
                accentColor = 0xFF00D4FF,
                pattern = FurPattern.LEOPARD,
                earStyle = EarStyle.CAT
            ),
            FurTheme(
                id = "preset_midnight_dragon",
                name = "Midnight Dragon",
                primaryColor = 0xFF3A0CA3,
                secondaryColor = 0xFF10002B,
                accentColor = 0xFF72EFDD,
                pattern = FurPattern.STRIPES,
                earStyle = EarStyle.DRAGON
            ),
            FurTheme(
                id = "preset_cozy_bunny",
                name = "Cozy Bunny",
                primaryColor = 0xFFDDB892,
                secondaryColor = 0xFF7F5539,
                accentColor = 0xFFFFE5EC,
                pattern = FurPattern.SOLID,
                earStyle = EarStyle.BUNNY
            )
        )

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
                val earStr = obj.optString("ear", obj.optString("earStyle", "WOLF"))

                FurTheme(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "Custom Fursona"),
                    primaryColor = parseHexColor(primaryStr) ?: 0xFFFF7A2F,
                    secondaryColor = parseHexColor(secondaryStr) ?: 0xFF2B1B3D,
                    accentColor = parseHexColor(accentStr) ?: 0xFFFFD166,
                    pattern = runCatching { FurPattern.valueOf(patStr) }.getOrDefault(FurPattern.GRADIENT),
                    earStyle = runCatching { EarStyle.valueOf(earStr) }.getOrDefault(EarStyle.WOLF),
                    furLength = obj.optDouble("len", obj.optDouble("furLength", 0.70)).toFloat().coerceIn(0.2f, 1.0f),
                    furDensity = obj.optDouble("den", obj.optDouble("furDensity", 0.72)).toFloat().coerceIn(0.25f, 1.0f),
                    touchReactivity = obj.optDouble("rea", obj.optDouble("touchReactivity", 0.85)).toFloat().coerceIn(0.2f, 1.0f),
                    hapticsEnabled = obj.optBoolean("hap", obj.optBoolean("hapticsEnabled", true)),
                    shakeSafeSwitch = obj.optBoolean("shk", true),
                    gpuShaderEnabled = obj.optBoolean("gpu", true)
                )
            } catch (_: Exception) {
                null
            }
        }

        private const val PREFS_NAME = "pawbrowser_prefs_v3"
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
                .getString(KEY_PROFILES, null) ?: return Presets.take(3)
            return try {
                val arr = JSONArray(raw)
                val list = mutableListOf<FurTheme>()
                for (i in 0 until arr.length()) {
                    fromJson(arr.getString(i))?.let { list.add(it) }
                }
                if (list.isEmpty()) Presets.take(3) else list
            } catch (_: Exception) {
                Presets.take(3)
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

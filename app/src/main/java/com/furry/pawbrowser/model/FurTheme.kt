package com.furry.pawbrowser.model

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject

enum class FurPattern(val label: String) {
    SOLID("Uni"),
    STRIPES("Rayures"),
    SPOTS("Taches"),
    GRADIENT("Dégradé")
}

enum class EarStyle(val label: String) {
    WOLF("Loup"),
    CAT("Chat"),
    BUNNY("Lapin"),
    DRAGON("Dragon"),
    NONE("Aucune")
}

data class FurTheme(
    val name: String = "Neon Fox",
    val primaryColor: Long = 0xFFFF7A2F,
    val secondaryColor: Long = 0xFF2B1B3D,
    val accentColor: Long = 0xFFFFD166,
    val pattern: FurPattern = FurPattern.GRADIENT,
    val earStyle: EarStyle = EarStyle.WOLF,
    val furLength: Float = 0.65f,       // 0.2f .. 1.0f
    val furDensity: Float = 0.65f,      // 0.25f .. 1.0f
    val touchReactivity: Float = 0.85f, // 0.2f .. 1.0f
    val hapticsEnabled: Boolean = true,
    val safeMode: Boolean = false
) {
    fun primary(): Color = if (safeMode) Color(0xFF202124) else Color(primaryColor)
    fun secondary(): Color = if (safeMode) Color(0xFF303134) else Color(secondaryColor)
    fun accent(): Color = if (safeMode) Color(0xFF8AB4F8) else Color(accentColor)

    fun toJson(): String {
        val obj = JSONObject()
        obj.put("name", name)
        obj.put("primaryColor", String.format("#%08X", primaryColor))
        obj.put("secondaryColor", String.format("#%08X", secondaryColor))
        obj.put("accentColor", String.format("#%08X", accentColor))
        obj.put("pattern", pattern.name)
        obj.put("earStyle", earStyle.name)
        obj.put("furLength", furLength.toDouble())
        obj.put("furDensity", furDensity.toDouble())
        obj.put("touchReactivity", touchReactivity.toDouble())
        obj.put("hapticsEnabled", hapticsEnabled)
        return obj.toString(2)
    }

    companion object {
        val Presets = listOf(
            FurTheme(
                name = "Neon Fox",
                primaryColor = 0xFFFF7A2F,
                secondaryColor = 0xFF2B1B3D,
                accentColor = 0xFFFFD166,
                pattern = FurPattern.GRADIENT,
                earStyle = EarStyle.WOLF
            ),
            FurTheme(
                name = "Arctic Wolf",
                primaryColor = 0xFFE3F2FD,
                secondaryColor = 0xFF5C80BC,
                accentColor = 0xFF00E5FF,
                pattern = FurPattern.STRIPES,
                earStyle = EarStyle.WOLF
            ),
            FurTheme(
                name = "Sakura Cat",
                primaryColor = 0xFFFFB7D5,
                secondaryColor = 0xFF6D2E46,
                accentColor = 0xFFFFF0F5,
                pattern = FurPattern.SPOTS,
                earStyle = EarStyle.CAT
            ),
            FurTheme(
                name = "Midnight Dragon",
                primaryColor = 0xFF3A0CA3,
                secondaryColor = 0xFF10002B,
                accentColor = 0xFF72EFDD,
                pattern = FurPattern.STRIPES,
                earStyle = EarStyle.DRAGON
            ),
            FurTheme(
                name = "Cozy Bunny",
                primaryColor = 0xFFDDB892,
                secondaryColor = 0xFF7F5539,
                accentColor = 0xFFFFE5EC,
                pattern = FurPattern.SOLID,
                earStyle = EarStyle.BUNNY
            )
        )

        private fun parseHexColor(hex: String, fallback: Long): Long {
            return try {
                val cleaned = hex.trim().removePrefix("#")
                val value = cleaned.toLong(16)
                if (cleaned.length <= 6) (0xFF000000L or value) else value
            } catch (_: Exception) {
                fallback
            }
        }

        fun fromJson(raw: String): FurTheme? {
            return try {
                val obj = JSONObject(raw)
                FurTheme(
                    name = obj.optString("name", "Custom Fursona"),
                    primaryColor = parseHexColor(obj.optString("primaryColor", ""), 0xFFFF7A2F),
                    secondaryColor = parseHexColor(obj.optString("secondaryColor", ""), 0xFF2B1B3D),
                    accentColor = parseHexColor(obj.optString("accentColor", ""), 0xFFFFD166),
                    pattern = runCatching { FurPattern.valueOf(obj.optString("pattern", "GRADIENT")) }
                        .getOrDefault(FurPattern.GRADIENT),
                    earStyle = runCatching { EarStyle.valueOf(obj.optString("earStyle", "WOLF")) }
                        .getOrDefault(EarStyle.WOLF),
                    furLength = obj.optDouble("furLength", 0.65).toFloat().coerceIn(0.2f, 1.0f),
                    furDensity = obj.optDouble("furDensity", 0.65).toFloat().coerceIn(0.25f, 1.0f),
                    touchReactivity = obj.optDouble("touchReactivity", 0.85).toFloat().coerceIn(0.2f, 1.0f),
                    hapticsEnabled = obj.optBoolean("hapticsEnabled", true)
                )
            } catch (_: Exception) {
                null
            }
        }

        private const val PREFS_NAME = "pawbrowser_prefs"
        private const val KEY_THEME = "saved_theme_json"

        fun save(context: Context, theme: FurTheme) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME, theme.toJson())
                .apply()
        }

        fun load(context: Context): FurTheme {
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_THEME, null)
            return if (raw != null) fromJson(raw) ?: Presets.first() else Presets.first()
        }
    }
}

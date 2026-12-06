package com.dosevault.app.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class CustomThemeConfig(
    val name: String = "Soft Teal (Default)",
    val primary: Color = Color(0xFF00796B), // Deep Teal
    val secondary: Color = Color(0xFF009688), // Teal Accent
    val background: Color = Color(0xFFF4F6F6), // Extremely soft cool off-white
    val surface: Color = Color(0xFFFFFFFF), // Pure White
    val text: Color = Color(0xFF212121), // Charcoal/Soft Black
    val taken: Color = Color(0xFF2E7D32), // Emerald Green
    val missed: Color = Color(0xFFC62828), // Crimson Red
    val skipped: Color = Color(0xFFEF6C00), // Vibrant Gold/Orange
    val iconBackgroundName: String = "Teal"
) {
    val isDark: Boolean
        get() {
            val r = background.red
            val g = background.green
            val b = background.blue
            val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
            return luminance < 0.5f
        }

    fun toJson(): String {
        return """
        {
          "name": "$name",
          "primary": "${colorToHex(primary)}",
          "secondary": "${colorToHex(secondary)}",
          "background": "${colorToHex(background)}",
          "surface": "${colorToHex(surface)}",
          "text": "${colorToHex(text)}",
          "taken": "${colorToHex(taken)}",
          "missed": "${colorToHex(missed)}",
          "skipped": "${colorToHex(skipped)}",
          "iconBackgroundName": "$iconBackgroundName"
        }
        """.trimIndent()
    }

    companion object {
        fun fromJson(json: String?): CustomThemeConfig {
            if (json.isNullOrBlank()) return CustomThemeConfig()
            return try {
                val nameValue = getValue(json, "name") ?: "Custom"
                val primaryValue = parseColor(getValue(json, "primary"), Color(0xFF00796B))
                val secondaryValue = parseColor(getValue(json, "secondary"), Color(0xFF009688))
                val backgroundValue = parseColor(getValue(json, "background"), Color(0xFFF4F6F6))
                val surfaceValue = parseColor(getValue(json, "surface"), Color(0xFFFFFFFF))
                val textValue = parseColor(getValue(json, "text"), Color(0xFF212121))
                val takenValue = parseColor(getValue(json, "taken"), Color(0xFF2E7D32))
                val missedValue = parseColor(getValue(json, "missed"), Color(0xFFC62828))
                val skippedValue = parseColor(getValue(json, "skipped"), Color(0xFFEF6C00))
                val iconBackgroundNameValue = getValue(json, "iconBackgroundName") ?: "Teal"
                CustomThemeConfig(
                    name = nameValue,
                    primary = primaryValue,
                    secondary = secondaryValue,
                    background = backgroundValue,
                    surface = surfaceValue,
                    text = textValue,
                    taken = takenValue,
                    missed = missedValue,
                    skipped = skippedValue,
                    iconBackgroundName = iconBackgroundNameValue
                )
            } catch (e: Exception) {
                CustomThemeConfig()
            }
        }

        private fun getValue(json: String, key: String): String? {
            val pattern = """"$key"\s*:\s*"([^"]+)"""".toRegex()
            return pattern.find(json)?.groupValues?.get(1)
        }

        private fun parseColor(hex: String?, default: Color): Color {
            if (hex == null || hex == "#00000000" || hex == "#00000001") return default
            return try {
                val parsedInt = android.graphics.Color.parseColor(hex)
                if (parsedInt == 0 || parsedInt == 1) default else Color(parsedInt)
            } catch (e: Exception) {
                default
            }
        }

        fun colorToHex(color: Color): String {
            return try {
                String.format("#%08X", color.toArgb())
            } catch (e: Exception) {
                "#FFFFFFFF"
            }
        }

        // List of presets for first launch
        val PRESETS = listOf(
            CustomThemeConfig(
                name = "Soft Teal (Default)",
                primary = Color(0xFF00796B),
                secondary = Color(0xFF009688),
                background = Color(0xFFF4F6F6),
                surface = Color(0xFFFFFFFF),
                text = Color(0xFF212121),
                taken = Color(0xFF2E7D32),
                missed = Color(0xFFC62828),
                skipped = Color(0xFFEF6C00)
            ),
            CustomThemeConfig(
                name = "Cosmic Dark",
                primary = Color(0xFF1E88E5),
                secondary = Color(0xFF00E676),
                background = Color(0xFF121212),
                surface = Color(0xFF1E1E1E),
                text = Color(0xFFEEEEEE),
                taken = Color(0xFF2E7D32),
                missed = Color(0xFFC62828),
                skipped = Color(0xFFEF6C00)
            )
        )
    }
}

val LocalCustomTheme = compositionLocalOf { CustomThemeConfig() }

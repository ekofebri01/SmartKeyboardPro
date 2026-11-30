package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class KeyboardSettings(
    val themeId: String = "classic_smart_pro",
    val keyHeightPercent: Int = 100, // 80 - 140
    val vibrateOnPress: Boolean = false,
    val vibrationDurationMs: Int = 15, // 5 - 100
    val soundOnPress: Boolean = true,
    val soundVolume: Float = 1.0f,
    val showNumberRow: Boolean = true,
    val showKeyBorders: Boolean = true,
    val autoCapitalize: Boolean = true,
    val autoSpaceAfterPunctuation: Boolean = true,
    val autoSpaceAfterShortcut: Boolean = true,
    val predictionEnabled: Boolean = true,
    val autoCorrectEnabled: Boolean = true,
    val longPressDelayMs: Int = 280,
    val showKeyPreview: Boolean = true,
    val smartPunctuation: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    val autoLearnWords: Boolean = true,
    val activeDictionaryLanguage: String = "ALL", // "ALL", "ID", "EN"
    val isIndonesianDownloaded: Boolean = false,
    val isEnglishDownloaded: Boolean = false,
    // Ergonomic Layout Mode: "NORMAL", "ONE_HANDED_LEFT", "ONE_HANDED_RIGHT", "FLOATING"
    val layoutMode: String = LAYOUT_NORMAL,
    val oneHandedWidthPercent: Int = 82, // 70 - 92
    val floatingWidthPercent: Int = 84, // 65 - 96
    val floatingOffsetX: Float = 24f, // dp from left
    val floatingOffsetY: Float = 90f, // dp from bottom
    // Custom theme & personal photo background parameters
    val customBgColor: Long = 0xFF22262B,
    val customBgColorEnd: Long? = null,
    val customKeyColor: Long = 0xFF353A40,
    val customTextColor: Long = 0xFFFFFFFF,
    val customAccentColor: Long = 0xFF3D82F6,
    val customKeyRadiusDp: Int = 8,
    val customBgImagePath: String = "",
    val customBgImageDimAlpha: Float = 0.45f,
    val customKeyOpacity: Float = 0.85f
) {
    fun resolveTheme(): ThemeColorPalette {
        if (themeId == "custom") {
            return ThemeColorPalette(
                id = "custom",
                name = "Kustom Pengguna",
                backgroundColor = customBgColor,
                backgroundColorEnd = customBgColorEnd,
                keyBackgroundColor = customKeyColor,
                keyAltBackgroundColor = (customKeyColor and 0x00FFFFFFL) or 0xCC000000L,
                keyTextColor = customTextColor,
                keySubTextColor = (customTextColor and 0x00FFFFFFL) or 0x99000000L,
                accentColor = customAccentColor,
                accentTextColor = 0xFFFFFFFF,
                suggestionBgColor = (customBgColor and 0x00FFFFFFL) or 0xCC000000L,
                suggestionTextColor = customTextColor,
                keyBorderColor = 0x26FFFFFF,
                keyCornerRadiusDp = customKeyRadiusDp,
                isGradient = customBgColorEnd != null
            )
        }
        return KeyboardThemes.getThemeById(themeId)
    }

    companion object {
        const val LAYOUT_NORMAL = "NORMAL"
        const val LAYOUT_ONE_HANDED_LEFT = "ONE_HANDED_LEFT"
        const val LAYOUT_ONE_HANDED_RIGHT = "ONE_HANDED_RIGHT"
        const val LAYOUT_FLOATING = "FLOATING"
    }
}

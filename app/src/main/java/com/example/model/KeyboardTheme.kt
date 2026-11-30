package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ThemeColorPalette(
    val id: String,
    val name: String,
    val backgroundColor: Long,
    val backgroundColorEnd: Long? = null,
    val keyBackgroundColor: Long,
    val keyAltBackgroundColor: Long,
    val keyTextColor: Long,
    val keySubTextColor: Long,
    val accentColor: Long,
    val accentTextColor: Long,
    val suggestionBgColor: Long,
    val suggestionTextColor: Long,
    val keyBorderColor: Long = 0x00000000,
    val keyCornerRadiusDp: Int = 8,
    val isGradient: Boolean = backgroundColorEnd != null
)

object KeyboardThemes {
    val ClassicSmartPro = ThemeColorPalette(
        id = "classic_smart_pro",
        name = "Smart Pro Classic",
        backgroundColor = 0xFF2B2E33,
        keyBackgroundColor = 0xFF3C4048,
        keyAltBackgroundColor = 0xFF31353B,
        keyTextColor = 0xFFF0F2F5,
        keySubTextColor = 0xFF9BA3AF,
        accentColor = 0xFF2979FF,
        accentTextColor = 0xFFFFFFFF,
        suggestionBgColor = 0xFF232529,
        suggestionTextColor = 0xFFE0E0E0,
        keyBorderColor = 0x22FFFFFF,
        keyCornerRadiusDp = 6
    )

    val AmoledDark = ThemeColorPalette(
        id = "amoled_dark",
        name = "AMOLED Pitch Black",
        backgroundColor = 0xFF000000,
        keyBackgroundColor = 0xFF141414,
        keyAltBackgroundColor = 0xFF0A0A0A,
        keyTextColor = 0xFFFFFFFF,
        keySubTextColor = 0xFF7A7A7A,
        accentColor = 0xFF00E676,
        accentTextColor = 0xFF000000,
        suggestionBgColor = 0xFF080808,
        suggestionTextColor = 0xFFE0E0E0,
        keyBorderColor = 0x33333333,
        keyCornerRadiusDp = 8
    )

    val MaterialTeal = ThemeColorPalette(
        id = "material_teal",
        name = "Material Teal / crDroid",
        backgroundColor = 0xFF1C2224,
        keyBackgroundColor = 0xFF283134,
        keyAltBackgroundColor = 0xFF21292B,
        keyTextColor = 0xFFE1F5FE,
        keySubTextColor = 0xFF80CBC4,
        accentColor = 0xFF00BFA5,
        accentTextColor = 0xFF002722,
        suggestionBgColor = 0xFF161B1D,
        suggestionTextColor = 0xFFE0F2F1,
        keyBorderColor = 0x2000BFA5,
        keyCornerRadiusDp = 10
    )

    val CyberNeon = ThemeColorPalette(
        id = "cyber_neon",
        name = "Cyberpunk Neon",
        backgroundColor = 0xFF0D0B18,
        keyBackgroundColor = 0xFF1A162B,
        keyAltBackgroundColor = 0xFF141024,
        keyTextColor = 0xFF00F0FF,
        keySubTextColor = 0xFFFF007F,
        accentColor = 0xFFFF007F,
        accentTextColor = 0xFFFFFFFF,
        suggestionBgColor = 0xFF080611,
        suggestionTextColor = 0xFF00F0FF,
        keyBorderColor = 0x4400F0FF,
        keyCornerRadiusDp = 6
    )

    val SlateLight = ThemeColorPalette(
        id = "slate_light",
        name = "Clean Light",
        backgroundColor = 0xFFEBEFF5,
        keyBackgroundColor = 0xFFFFFFFF,
        keyAltBackgroundColor = 0xFFD8DFE8,
        keyTextColor = 0xFF1C2530,
        keySubTextColor = 0xFF64748B,
        accentColor = 0xFF0284C7,
        accentTextColor = 0xFFFFFFFF,
        suggestionBgColor = 0xFFE2E8F0,
        suggestionTextColor = 0xFF0F172A,
        keyBorderColor = 0x22000000,
        keyCornerRadiusDp = 8
    )

    val RetroTerminal = ThemeColorPalette(
        id = "retro_terminal",
        name = "Retro Green Terminal",
        backgroundColor = 0xFF0A0F0A,
        keyBackgroundColor = 0xFF121A12,
        keyAltBackgroundColor = 0xFF0E140E,
        keyTextColor = 0xFF39FF14,
        keySubTextColor = 0xFF1F8A0B,
        accentColor = 0xFF39FF14,
        accentTextColor = 0xFF000000,
        suggestionBgColor = 0xFF070B07,
        suggestionTextColor = 0xFF39FF14,
        keyBorderColor = 0x4439FF14,
        keyCornerRadiusDp = 4
    )

    // Curated Gradient Themes
    val AuroraGrad = ThemeColorPalette(
        id = "grad_aurora",
        name = "Aurora Gradien",
        backgroundColor = 0xFF0F2027,
        backgroundColorEnd = 0xFF2C5364,
        keyBackgroundColor = 0x441B3B48,
        keyAltBackgroundColor = 0x55122933,
        keyTextColor = 0xFFE8F7FF,
        keySubTextColor = 0xFF7DD3FC,
        accentColor = 0xFF38BDF8,
        accentTextColor = 0xFF082F49,
        suggestionBgColor = 0x440B1920,
        suggestionTextColor = 0xFFE0F2FE,
        keyBorderColor = 0x337DD3FC,
        keyCornerRadiusDp = 9,
        isGradient = true
    )

    val SunsetGrad = ThemeColorPalette(
        id = "grad_sunset",
        name = "Sunset Ember",
        backgroundColor = 0xFF2B1055,
        backgroundColorEnd = 0xFFD43F8D,
        keyBackgroundColor = 0x443D1B63,
        keyAltBackgroundColor = 0x55291046,
        keyTextColor = 0xFFFFF1F2,
        keySubTextColor = 0xFFFDA4AF,
        accentColor = 0xFFFB7185,
        accentTextColor = 0xFFFFFFFF,
        suggestionBgColor = 0x441E0B3B,
        suggestionTextColor = 0xFFFFE4E6,
        keyBorderColor = 0x33FDA4AF,
        keyCornerRadiusDp = 10,
        isGradient = true
    )

    val MidnightIndigoGrad = ThemeColorPalette(
        id = "grad_indigo",
        name = "Midnight Indigo",
        backgroundColor = 0xFF0F172A,
        backgroundColorEnd = 0xFF312E81,
        keyBackgroundColor = 0x551E293B,
        keyAltBackgroundColor = 0x66151C2C,
        keyTextColor = 0xFFF8FAFC,
        keySubTextColor = 0xFFA5B4FC,
        accentColor = 0xFF818CF8,
        accentTextColor = 0xFF0F172A,
        suggestionBgColor = 0x550B1120,
        suggestionTextColor = 0xFFE0E7FF,
        keyBorderColor = 0x33818CF8,
        keyCornerRadiusDp = 8,
        isGradient = true
    )

    val EmeraldForestGrad = ThemeColorPalette(
        id = "grad_emerald",
        name = "Emerald Forest",
        backgroundColor = 0xFF062C22,
        backgroundColorEnd = 0xFF0D6E52,
        keyBackgroundColor = 0x440D4032,
        keyAltBackgroundColor = 0x55082B22,
        keyTextColor = 0xFFECFDF5,
        keySubTextColor = 0xFF6EE7B7,
        accentColor = 0xFF10B981,
        accentTextColor = 0xFF022C22,
        suggestionBgColor = 0x44042019,
        suggestionTextColor = 0xFFD1FAE5,
        keyBorderColor = 0x336EE7B7,
        keyCornerRadiusDp = 8,
        isGradient = true
    )

    val allBuiltIn = listOf(
        ClassicSmartPro,
        AmoledDark,
        MaterialTeal,
        CyberNeon,
        SlateLight,
        RetroTerminal,
        AuroraGrad,
        SunsetGrad,
        MidnightIndigoGrad,
        EmeraldForestGrad
    )

    fun getThemeById(id: String): ThemeColorPalette {
        return allBuiltIn.find { it.id == id } ?: ClassicSmartPro
    }
}

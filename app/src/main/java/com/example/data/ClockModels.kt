package com.example.data

import androidx.compose.runtime.Immutable

enum class ClockStyle(
    val id: String,
    val label: String,
    val shortSample: String,
) {
    STACKED_BIG(
        id = "stacked_big",
        label = "Stacked Big",
        shortSample = "02\n30",
    ),
    HORIZONTAL(
        id = "horizontal",
        label = "Horizontal",
        shortSample = "02:30",
    ),
    EDITORIAL_CONDENSED(
        id = "editorial_condensed",
        label = "Editorial",
        shortSample = "02:30",
    );

    companion object {
        fun fromId(id: String?): ClockStyle = entries.firstOrNull { it.id == id } ?: STACKED_BIG
    }
}

enum class ClockColorPreset(
    val id: String,
    val label: String,
    val argb: Int,
) {
    WHITE("white", "White", 0xFFFFFFFF.toInt()),
    WARM_GOLD("warm_gold", "Gold", 0xFFF5C451.toInt()),
    CYAN("cyan", "Cyan", 0xFF38E8FF.toInt()),
    ORANGE("orange", "Orange", 0xFFFF7A3D.toInt()),
    BLACK("black", "Black", 0xFF101116.toInt());
}

enum class StarterArtType {
    ALPINE_DAWN,
    CRIMSON_DUNE,
    OBSIDIAN_ARCH,
}

sealed interface ThemeSource {
    data class Starter(
        val bgDrawableName: String,
        val fgDrawableName: String,
        val fallbackSkyDrawableName: String,
        val artType: StarterArtType,
    ) : ThemeSource

    data class Custom(
        val bgFilePath: String,
        val fgFilePath: String?,
    ) : ThemeSource
}

@Immutable
data class DepthTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val source: ThemeSource,
    val defaultStyle: ClockStyle,
    val defaultColorArgb: Int,
    val defaultSize: Float,
    val defaultYOffset: Float,
    val accentArgb: Int,
) {
    val isCustom: Boolean get() = source is ThemeSource.Custom
    val hasForegroundCutoutConfigured: Boolean
        get() = when (source) {
            is ThemeSource.Starter -> true
            is ThemeSource.Custom -> !source.fgFilePath.isNullOrBlank()
        }
}

@Immutable
data class ClockSettings(
    val selectedThemeId: String = DEFAULT_THEME_ID,
    val clockStyle: ClockStyle = ClockStyle.STACKED_BIG,
    val colorArgb: Int = ClockColorPreset.WHITE.argb,
    val sizeFraction: Float = 1.0f,
    val yOffsetFraction: Float = 0.0f,
    val depthEnabled: Boolean = true,
) {
    companion object {
        const val DEFAULT_THEME_ID = "theme_1"
        const val MIN_SIZE = 0.65f
        const val MAX_SIZE = 1.40f
        const val MIN_Y_OFFSET = -0.22f
        const val MAX_Y_OFFSET = 0.24f
    }
}

object StarterThemes {
    val all: List<DepthTheme> = listOf(
        DepthTheme(
            id = "theme_1",
            title = "Alpine Dawn",
            subtitle = "Aurora • Glacial Peak",
            source = ThemeSource.Starter(
                bgDrawableName = "theme1_bg",
                fgDrawableName = "theme1_fg",
                fallbackSkyDrawableName = "img_theme1_sky",
                artType = StarterArtType.ALPINE_DAWN,
            ),
            defaultStyle = ClockStyle.STACKED_BIG,
            defaultColorArgb = ClockColorPreset.WHITE.argb,
            defaultSize = 1.06f,
            defaultYOffset = -0.04f,
            accentArgb = 0xFF00E599.toInt(),
        ),
        DepthTheme(
            id = "theme_2",
            title = "Crimson Dune",
            subtitle = "Amber • Ridge Cut",
            source = ThemeSource.Starter(
                bgDrawableName = "theme2_bg",
                fgDrawableName = "theme2_fg",
                fallbackSkyDrawableName = "img_theme2_sky",
                artType = StarterArtType.CRIMSON_DUNE,
            ),
            defaultStyle = ClockStyle.EDITORIAL_CONDENSED,
            defaultColorArgb = ClockColorPreset.WARM_GOLD.argb,
            defaultSize = 1.08f,
            defaultYOffset = -0.02f,
            accentArgb = 0xFFFF9A4D.toInt(),
        ),
        DepthTheme(
            id = "theme_3",
            title = "Obsidian Arch",
            subtitle = "Cyan Halo • Monolith",
            source = ThemeSource.Starter(
                bgDrawableName = "theme3_bg",
                fgDrawableName = "theme3_fg",
                fallbackSkyDrawableName = "img_theme3_sky",
                artType = StarterArtType.OBSIDIAN_ARCH,
            ),
            defaultStyle = ClockStyle.HORIZONTAL,
            defaultColorArgb = ClockColorPreset.CYAN.argb,
            defaultSize = 1.02f,
            defaultYOffset = -0.05f,
            accentArgb = 0xFF38E8FF.toInt(),
        ),
    )

    fun defaultSettingsFor(theme: DepthTheme): ClockSettings = ClockSettings(
        selectedThemeId = theme.id,
        clockStyle = theme.defaultStyle,
        colorArgb = theme.defaultColorArgb,
        sizeFraction = theme.defaultSize,
        yOffsetFraction = theme.defaultYOffset,
        depthEnabled = true,
    )
}

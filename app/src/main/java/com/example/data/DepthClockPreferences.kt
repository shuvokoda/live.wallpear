package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class DepthClockPreferences(context: Context) {

    private val appContext = context.applicationContext
    val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): ClockSettings {
        val themeId = prefs.getString(KEY_THEME_ID, ClockSettings.DEFAULT_THEME_ID)
            ?: ClockSettings.DEFAULT_THEME_ID
        val style = ClockStyle.fromId(prefs.getString(KEY_CLOCK_STYLE, ClockStyle.STACKED_BIG.id))
        val colorArgb = prefs.getInt(KEY_COLOR_ARGB, ClockColorPreset.WHITE.argb)
        val size = prefs.getFloat(KEY_SIZE_FRACTION, 1.06f)
            .coerceIn(ClockSettings.MIN_SIZE, ClockSettings.MAX_SIZE)
        val yOffset = prefs.getFloat(KEY_Y_OFFSET_FRACTION, -0.04f)
            .coerceIn(ClockSettings.MIN_Y_OFFSET, ClockSettings.MAX_Y_OFFSET)
        val depthEnabled = prefs.getBoolean(KEY_DEPTH_ENABLED, true)
        return ClockSettings(
            selectedThemeId = themeId,
            clockStyle = style,
            colorArgb = colorArgb,
            sizeFraction = size,
            yOffsetFraction = yOffset,
            depthEnabled = depthEnabled,
        )
    }

    fun saveSettings(settings: ClockSettings) {
        prefs.edit()
            .putString(KEY_THEME_ID, settings.selectedThemeId)
            .putString(KEY_CLOCK_STYLE, settings.clockStyle.id)
            .putInt(KEY_COLOR_ARGB, settings.colorArgb)
            .putFloat(KEY_SIZE_FRACTION, settings.sizeFraction.coerceIn(ClockSettings.MIN_SIZE, ClockSettings.MAX_SIZE))
            .putFloat(KEY_Y_OFFSET_FRACTION, settings.yOffsetFraction.coerceIn(ClockSettings.MIN_Y_OFFSET, ClockSettings.MAX_Y_OFFSET))
            .putBoolean(KEY_DEPTH_ENABLED, settings.depthEnabled)
            .putLong(KEY_LAST_UPDATED, System.currentTimeMillis())
            .apply()
    }

    fun loadCustomThemes(): List<DepthTheme> {
        val raw = prefs.getString(KEY_CUSTOM_THEMES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val title = obj.optString("title").ifBlank { "Custom Theme" }
                    val bgPath = obj.optString("bgPath").takeIf { it.isNotBlank() && File(it).exists() }
                        ?: continue
                    val fgPath = obj.optString("fgPath")
                        .takeIf { it.isNotBlank() && File(it).exists() }
                    val subtitle = if (fgPath != null) "Custom • 3-Layer Cutout" else "Custom • 2D Backdrop"
                    add(
                        DepthTheme(
                            id = id,
                            title = title,
                            subtitle = subtitle,
                            source = ThemeSource.Custom(bgFilePath = bgPath, fgFilePath = fgPath),
                            defaultStyle = ClockStyle.fromId(obj.optString("defaultStyle", ClockStyle.STACKED_BIG.id)),
                            defaultColorArgb = obj.optInt("defaultColor", ClockColorPreset.WHITE.argb),
                            defaultSize = 1.0f,
                            defaultYOffset = -0.04f,
                            accentArgb = 0xFF00E599.toInt(),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun findThemeById(id: String): DepthTheme? {
        StarterThemes.all.firstOrNull { it.id == id }?.let { return it }
        return loadCustomThemes().firstOrNull { it.id == id }
    }

    fun getAllThemes(): List<DepthTheme> = StarterThemes.all + loadCustomThemes()

    suspend fun addCustomTheme(
        title: String,
        bgUri: Uri,
        fgUri: Uri?,
    ): Result<DepthTheme> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(appContext.filesDir, CUSTOM_DIR).apply { mkdirs() }
            val themeId = "custom_${UUID.randomUUID().toString().take(8)}"

            val bgFile = File(dir, "${themeId}_bg.img")
            copyUriToFile(bgUri, bgFile)

            val fgFile = fgUri?.let { uri ->
                File(dir, "${themeId}_fg.png").also { target ->
                    copyUriToFile(uri, target)
                }
            }

            val cleanTitle = title.trim().ifBlank { "Custom #${loadCustomThemes().size + 1}" }
            val newTheme = DepthTheme(
                id = themeId,
                title = cleanTitle,
                subtitle = if (fgFile != null) "Custom • 3-Layer Cutout" else "Custom • 2D Backdrop",
                source = ThemeSource.Custom(
                    bgFilePath = bgFile.absolutePath,
                    fgFilePath = fgFile?.absolutePath,
                ),
                defaultStyle = ClockStyle.STACKED_BIG,
                defaultColorArgb = ClockColorPreset.WHITE.argb,
                defaultSize = 1.02f,
                defaultYOffset = -0.04f,
                accentArgb = 0xFF00E599.toInt(),
            )

            val updated = loadCustomThemes() + newTheme
            saveCustomThemes(updated)
            newTheme
        }
    }

    suspend fun deleteCustomTheme(themeId: String): List<DepthTheme> = withContext(Dispatchers.IO) {
        val current = loadCustomThemes()
        val removed = current.firstOrNull { it.id == themeId }
        if (removed?.source is ThemeSource.Custom) {
            runCatching { File(removed.source.bgFilePath).delete() }
            removed.source.fgFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
        }
        val remaining = current.filterNot { it.id == themeId }
        saveCustomThemes(remaining)

        if (loadSettings().selectedThemeId == themeId) {
            saveSettings(StarterThemes.defaultSettingsFor(StarterThemes.all.first()))
        }
        remaining
    }

    private fun saveCustomThemes(themes: List<DepthTheme>) {
        val array = JSONArray()
        for (theme in themes) {
            val source = theme.source as? ThemeSource.Custom ?: continue
            val obj = JSONObject().apply {
                put("id", theme.id)
                put("title", theme.title)
                put("bgPath", source.bgFilePath)
                put("fgPath", source.fgFilePath ?: "")
                put("defaultStyle", theme.defaultStyle.id)
                put("defaultColor", theme.defaultColorArgb)
            }
            array.put(obj)
        }
        prefs.edit()
            .putString(KEY_CUSTOM_THEMES, array.toString())
            .putLong(KEY_LAST_UPDATED, System.currentTimeMillis())
            .apply()
    }

    private fun copyUriToFile(uri: Uri, destination: File) {
        val input = appContext.contentResolver.openInputStream(uri)
            ?: error("Unable to open selected image.")
        input.use { stream ->
            destination.outputStream().use { out ->
                stream.copyTo(out)
            }
        }
    }

    companion object {
        const val PREFS_NAME = "depth_clock_prefs"
        const val KEY_THEME_ID = "selected_theme_id"
        const val KEY_CLOCK_STYLE = "clock_style"
        const val KEY_COLOR_ARGB = "clock_color_argb"
        const val KEY_SIZE_FRACTION = "clock_size_fraction"
        const val KEY_Y_OFFSET_FRACTION = "clock_y_offset_fraction"
        const val KEY_DEPTH_ENABLED = "depth_enabled"
        const val KEY_CUSTOM_THEMES = "custom_themes_json"
        const val KEY_LAST_UPDATED = "last_updated_ms"
        private const val CUSTOM_DIR = "custom_themes"
    }
}

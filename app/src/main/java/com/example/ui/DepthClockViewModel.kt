package com.example.ui

import android.app.Application
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClockSettings
import com.example.data.ClockStyle
import com.example.data.DepthClockPreferences
import com.example.data.DepthTheme
import com.example.data.StarterThemes
import com.example.service.DepthClockWallpaperService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DepthClockUiState(
    val themes: List<DepthTheme> = StarterThemes.all,
    val activeWallpaperSettings: ClockSettings = ClockSettings(),
    val selectedThemeId: String? = null,
    val editorSettings: ClockSettings = ClockSettings(),
    val isLiveWallpaperApplied: Boolean = false,
    val isSavingCustomTheme: Boolean = false,
    val customThemeError: String? = null,
    val showAboutDialog: Boolean = false,
    val showCustomThemeSheet: Boolean = false,
    val userMessage: String? = null,
) {
    val selectedTheme: DepthTheme?
        get() = selectedThemeId?.let { id -> themes.firstOrNull { it.id == id } }
}

class DepthClockViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DepthClockPreferences(application)

    private val _uiState = MutableStateFlow(
        DepthClockUiState(
            themes = repository.getAllThemes(),
            activeWallpaperSettings = repository.loadSettings(),
            isLiveWallpaperApplied = checkIsDepthClockActive(application),
        ),
    )
    val uiState: StateFlow<DepthClockUiState> = _uiState.asStateFlow()

    fun refreshWallpaperStatus() {
        val active = checkIsDepthClockActive(getApplication())
        _uiState.update { it.copy(isLiveWallpaperApplied = active) }
    }

    fun openThemeEditor(theme: DepthTheme) {
        val saved = repository.loadSettings()
        val settingsForTheme = if (saved.selectedThemeId == theme.id) {
            saved
        } else {
            StarterThemes.defaultSettingsFor(theme)
        }
        _uiState.update {
            it.copy(
                selectedThemeId = theme.id,
                editorSettings = settingsForTheme,
            )
        }
    }

    fun closeThemeEditor() {
        _uiState.update { it.copy(selectedThemeId = null) }
    }

    fun updateClockStyle(style: ClockStyle) {
        updateEditorSettings { it.copy(clockStyle = style) }
    }

    fun updateDepthEnabled(enabled: Boolean) {
        updateEditorSettings { it.copy(depthEnabled = enabled) }
    }

    fun updateSizeFraction(value: Float) {
        updateEditorSettings {
            it.copy(sizeFraction = value.coerceIn(ClockSettings.MIN_SIZE, ClockSettings.MAX_SIZE))
        }
    }

    fun updateYOffsetFraction(value: Float) {
        updateEditorSettings {
            it.copy(yOffsetFraction = value.coerceIn(ClockSettings.MIN_Y_OFFSET, ClockSettings.MAX_Y_OFFSET))
        }
    }

    fun updateColorArgb(argb: Int) {
        updateEditorSettings { it.copy(colorArgb = argb) }
    }

    fun resetCurrentTheme() {
        val theme = _uiState.value.selectedTheme ?: return
        val defaults = StarterThemes.defaultSettingsFor(theme)
        repository.saveSettings(defaults)
        _uiState.update {
            it.copy(
                editorSettings = defaults,
                activeWallpaperSettings = defaults,
                userMessage = "Reset ${theme.title} to default style",
            )
        }
    }

    private fun updateEditorSettings(transform: (ClockSettings) -> ClockSettings) {
        val current = _uiState.value
        val themeId = current.selectedThemeId ?: return
        val updated = transform(current.editorSettings).copy(selectedThemeId = themeId)
        // Persist live so the WallpaperService reflects edits instantaneously
        repository.saveSettings(updated)
        _uiState.update {
            it.copy(
                editorSettings = updated,
                activeWallpaperSettings = updated,
            )
        }
    }

    fun setShowAboutDialog(show: Boolean) {
        _uiState.update { it.copy(showAboutDialog = show) }
    }

    fun setShowCustomThemeSheet(show: Boolean) {
        _uiState.update { it.copy(showCustomThemeSheet = show, customThemeError = null) }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun saveCustomTheme(
        title: String,
        bgUri: Uri?,
        fgUri: Uri?,
    ) {
        if (bgUri == null) {
            _uiState.update { it.copy(customThemeError = "Please pick a background image first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingCustomTheme = true, customThemeError = null) }
            val result = repository.addCustomTheme(title = title, bgUri = bgUri, fgUri = fgUri)
            result.fold(
                onSuccess = { created ->
                    val defaults = StarterThemes.defaultSettingsFor(created)
                    repository.saveSettings(defaults)
                    _uiState.update {
                        it.copy(
                            themes = StarterThemes.all + repository.loadCustomThemes(),
                            isSavingCustomTheme = false,
                            showCustomThemeSheet = false,
                            selectedThemeId = created.id,
                            editorSettings = defaults,
                            activeWallpaperSettings = defaults,
                            userMessage = "Saved \"${created.title}\"",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSavingCustomTheme = false,
                            customThemeError = error.message ?: "Failed to import selected images.",
                        )
                    }
                },
            )
        }
    }

    fun deleteCustomTheme(themeId: String) {
        viewModelScope.launch {
            val remainingCustom = repository.deleteCustomTheme(themeId)
            val saved = repository.loadSettings()
            _uiState.update {
                it.copy(
                    themes = StarterThemes.all + remainingCustom,
                    activeWallpaperSettings = saved,
                    selectedThemeId = if (it.selectedThemeId == themeId) null else it.selectedThemeId,
                    userMessage = "Custom theme deleted",
                )
            }
        }
    }

    fun persistAndCreateWallpaperIntent(context: Context): Intent {
        val current = _uiState.value
        val toSave = if (current.selectedThemeId != null) {
            current.editorSettings.copy(selectedThemeId = current.selectedThemeId)
        } else {
            current.activeWallpaperSettings
        }
        repository.saveSettings(toSave)
        _uiState.update { it.copy(activeWallpaperSettings = toSave) }

        val component = ComponentName(context, DepthClockWallpaperService::class.java)
        return Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchLiveWallpaperPicker(context: Context) {
        val primaryIntent = persistAndCreateWallpaperIntent(context)
        val launched = runCatching {
            context.startActivity(primaryIntent)
            true
        }.getOrDefault(false)

        if (!launched) {
            val fallbackIntent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val fallbackLaunched = runCatching {
                context.startActivity(fallbackIntent)
                true
            }.getOrDefault(false)

            if (!fallbackLaunched) {
                _uiState.update {
                    it.copy(
                        userMessage = "Settings saved. Open device Wallpaper settings and select DepthClock.",
                    )
                }
            }
        }
    }

    private fun checkIsDepthClockActive(context: Context): Boolean = runCatching {
        val wm = WallpaperManager.getInstance(context)
        val info = wm.wallpaperInfo ?: return false
        info.packageName == context.packageName &&
            info.serviceName == DepthClockWallpaperService::class.java.name
    }.getOrDefault(false)
}

package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.CustomThemeSheet
import com.example.ui.DepthClockViewModel
import com.example.ui.HomeGalleryScreen
import com.example.ui.ThemeEditorScreen
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.DepthClockTheme
import com.example.ui.theme.GallerySurfaceElevated
import com.example.ui.theme.TextPrimary

class MainActivity : ComponentActivity() {

    private val viewModel: DepthClockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        setContent {
            DepthClockTheme {
                DepthClockApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun DepthClockApp(viewModel: DepthClockViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Refresh active wallpaper status when returning from system Live Wallpaper picker
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshWallpaperStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.userMessage) {
        val msg = uiState.userMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearUserMessage()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = uiState.selectedTheme,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.98f)) togetherWith fadeOut()
            },
            label = "screen_transition",
        ) { selectedTheme ->
            if (selectedTheme == null) {
                HomeGalleryScreen(
                    uiState = uiState,
                    onSelectTheme = viewModel::openThemeEditor,
                    onAddCustomThemeClick = { viewModel.setShowCustomThemeSheet(true) },
                    onDeleteCustomTheme = viewModel::deleteCustomTheme,
                    onOpenAbout = { viewModel.setShowAboutDialog(true) },
                    onDismissAbout = { viewModel.setShowAboutDialog(false) },
                    onQuickApplyWallpaper = { viewModel.launchLiveWallpaperPicker(context) },
                )
            } else {
                ThemeEditorScreen(
                    theme = selectedTheme,
                    settings = uiState.editorSettings,
                    onBack = viewModel::closeThemeEditor,
                    onStyleChange = viewModel::updateClockStyle,
                    onDepthToggle = viewModel::updateDepthEnabled,
                    onSizeChange = viewModel::updateSizeFraction,
                    onYOffsetChange = viewModel::updateYOffsetFraction,
                    onColorChange = viewModel::updateColorArgb,
                    onReset = viewModel::resetCurrentTheme,
                    onSetAsLiveWallpaper = { viewModel.launchLiveWallpaperPicker(context) },
                )
            }
        }

        if (uiState.showCustomThemeSheet) {
            CustomThemeSheet(
                isSaving = uiState.isSavingCustomTheme,
                errorMessage = uiState.customThemeError,
                onDismiss = { viewModel.setShowCustomThemeSheet(false) },
                onSave = viewModel::saveCustomTheme,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 16.dp, end = 16.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(14.dp),
                containerColor = GallerySurfaceElevated,
                contentColor = TextPrimary,
                actionColor = AccentEmerald,
            )
        }
    }
}

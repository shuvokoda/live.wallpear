package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClockSettings
import com.example.data.DepthTheme
import com.example.data.StarterThemes
import com.example.ui.components.DepthClockPreview
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldContainer
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.GalleryBorder
import com.example.ui.theme.GalleryBorderStrong
import com.example.ui.theme.GallerySurface
import com.example.ui.theme.GallerySurfaceElevated
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnAccentEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeGalleryScreen(
    uiState: DepthClockUiState,
    onSelectTheme: (DepthTheme) -> Unit,
    onAddCustomThemeClick: () -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onDismissAbout: () -> Unit,
    onQuickApplyWallpaper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDeleteTheme by remember { mutableStateOf<DepthTheme?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        val columns = if (maxWidth >= 700.dp) 3 else 2

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist top gallery bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "DepthClock",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 28.sp,
                                letterSpacing = (-0.6).sp,
                            ),
                            color = TextPrimary,
                        )
                        Surface(
                            color = AccentEmeraldContainer,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = "3D LIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = AccentEmerald,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap any theme to customize layers & apply",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onOpenAbout,
                    modifier = Modifier.testTag("settings_about_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.cd_settings_about),
                        tint = TextSecondary,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (uiState.isLiveWallpaperApplied) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            color = AccentEmeraldContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AccentEmerald),
                                )
                                Text(
                                    text = "Live wallpaper active • updates every minute",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = AccentEmerald,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = AccentEmerald,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                items(
                    items = uiState.themes,
                    key = { it.id },
                ) { theme ->
                    val isSelectedAsWallpaper = uiState.activeWallpaperSettings.selectedThemeId == theme.id
                    val previewSettings = remember(theme, isSelectedAsWallpaper, uiState.activeWallpaperSettings) {
                        if (isSelectedAsWallpaper) {
                            uiState.activeWallpaperSettings
                        } else {
                            StarterThemes.defaultSettingsFor(theme)
                        }
                    }

                    ThemeGalleryCard(
                        theme = theme,
                        previewSettings = previewSettings,
                        isSavedActive = isSelectedAsWallpaper,
                        onClick = { onSelectTheme(theme) },
                        onDeleteClick = if (theme.isCustom) {
                            { pendingDeleteTheme = theme }
                        } else {
                            null
                        },
                    )
                }

                item(key = "add_custom_theme_card") {
                    AddCustomThemeCard(onClick = onAddCustomThemeClick)
                }
            }
        }
    }

    if (uiState.showAboutDialog) {
        AboutDepthClockDialog(
            onDismiss = onDismissAbout,
            onOpenWallpaperPicker = {
                onDismissAbout()
                onQuickApplyWallpaper()
            },
        )
    }

    pendingDeleteTheme?.let { theme ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTheme = null },
            containerColor = GallerySurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Delete \"${theme.title}\"?",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "This removes the imported background and cutout files stored locally in DepthClock.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomTheme(theme.id)
                        pendingDeleteTheme = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DangerCoral,
                        contentColor = Color.White,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTheme = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun ThemeGalleryCard(
    theme: DepthTheme,
    previewSettings: ClockSettings,
    isSavedActive: Boolean,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)?,
) {
    val cardShape = RoundedCornerShape(20.dp)
    val borderColor = if (isSavedActive) AccentEmerald.copy(alpha = 0.72f) else GalleryBorder

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = GallerySurface),
        border = BorderStroke(if (isSavedActive) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Live 3-layer composited preview
            DepthClockPreview(
                theme = theme,
                settings = previewSettings,
                modifier = Modifier.fillMaxSize(),
            )

            // Bottom subtle gradient scrim for crisp title legibility
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                ObsidianBackground.copy(alpha = 0.72f),
                                ObsidianBackground.copy(alpha = 0.94f),
                            ),
                        ),
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = theme.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Top-left active badge
            if (isSavedActive) {
                Surface(
                    color = AccentEmerald,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "SELECTED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                        ),
                        color = OnAccentEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            } else if (theme.hasForegroundCutoutConfigured) {
                Surface(
                    color = ObsidianBackground.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = AccentEmerald,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "3D",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TextPrimary,
                        )
                    }
                }
            }

            // Optional delete button for custom imported themes (full 48dp touch target)
            if (onDeleteClick != null) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("delete_theme_${theme.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(ObsidianBackground.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_theme),
                            tint = DangerCoral,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomThemeCard(
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 16f)
            .clip(shape)
            .background(GallerySurface)
            .drawBehind {
                drawRoundRect(
                    color = GalleryBorderStrong,
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(8.dp.toPx(), 6.dp.toPx()),
                            0f,
                        ),
                    ),
                )
            }
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("add_custom_theme_card"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AccentEmeraldContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = AccentEmerald,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "+ Custom Theme",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Pick a background &\ntransparent PNG cutout",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AboutDepthClockDialog(
    onDismiss: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GallerySurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AccentEmeraldContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = AccentEmerald,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = "About DepthClock",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = GallerySurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GalleryBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "DepthClock v1.0 • Developed by Shuvo",
                            style = MaterialTheme.typography.titleSmall,
                            color = AccentEmerald,
                        )
                        Text(
                            text = "3-Layer Live Wallpaper Engine",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                Text(
                    text = "How 3D Depth works:",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "1. Bottom layer displays your background photo.\n" +
                        "2. Middle layer renders live system time & date.\n" +
                        "3. Top layer places a transparent PNG cutout in front of the digits with identical centerCrop alignment.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = TextSecondary,
                )
                Text(
                    text = "Starter drawables auto-load if theme1_bg / theme1_fg (through theme3) are added to res/drawable/.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onOpenWallpaperPicker,
                border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentEmerald),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wallpaper,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Live Wallpaper Picker")
            }
        },
    )
}

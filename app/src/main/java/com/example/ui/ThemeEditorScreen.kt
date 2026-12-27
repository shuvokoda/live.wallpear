package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClockColorPreset
import com.example.data.ClockSettings
import com.example.data.ClockStyle
import com.example.data.DepthTheme
import com.example.ui.components.DepthClockPreview
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldContainer
import com.example.ui.theme.AntonFontFamily
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.GalleryBorder
import com.example.ui.theme.GalleryBorderStrong
import com.example.ui.theme.GallerySurface
import com.example.ui.theme.GallerySurfaceElevated
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnAccentEmerald
import com.example.ui.theme.OswaldFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun ThemeEditorScreen(
    theme: DepthTheme,
    settings: ClockSettings,
    onBack: () -> Unit,
    onStyleChange: (ClockStyle) -> Unit,
    onDepthToggle: (Boolean) -> Unit,
    onSizeChange: (Float) -> Unit,
    onYOffsetChange: (Float) -> Unit,
    onColorChange: (Int) -> Unit,
    onReset: () -> Unit,
    onSetAsLiveWallpaper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var controlsVisible by remember { mutableStateOf(true) }
    var showTapHint by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(2400L)
        showTapHint = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
    ) {
        // Full-bleed live 3-layer preview (tap anywhere to hide/show controls!)
        DepthClockPreview(
            theme = theme,
            settings = settings,
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = "Tap to toggle editor controls"
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        controlsVisible = !controlsVisible
                        showTapHint = false
                    },
                )
                .testTag("editor_preview_canvas"),
        )

        // Top translucent bar
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("editor_back_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ObsidianBackground.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = ObsidianBackground.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = theme.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (settings.depthEnabled) AccentEmerald else TextMuted),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (settings.depthEnabled) "3D" else "2D",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.depthEnabled) AccentEmerald else TextSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("editor_reset_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ObsidianBackground.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_reset),
                            tint = TextPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        // Subtle tap-to-hide hint pill
        AnimatedVisibility(
            visible = showTapHint || !controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(if (controlsVisible) Alignment.Center else Alignment.BottomCenter)
                .then(
                    if (!controlsVisible) Modifier.navigationBarsPadding().padding(bottom = 28.dp)
                    else Modifier.padding(top = 64.dp),
                ),
        ) {
            Surface(
                color = ObsidianBackground.copy(alpha = 0.68f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = AccentEmerald,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (controlsVisible) "Tap preview to hide controls" else "Tap anywhere to edit",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                    )
                }
            }
        }

        // Docked Sleek Bottom Control Sheet
        AnimatedVisibility(
            visible = controlsVisible,
            enter = slideInVertically(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                initialOffsetY = { it },
            ) + fadeIn(),
            exit = slideOutVertically(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                targetOffsetY = { it },
            ) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(
                color = GallerySurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                border = BorderStroke(1.dp, GalleryBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Subtle handle bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(GalleryBorderStrong),
                    )

                    // Depth Effect ON/OFF row
                    Surface(
                        color = if (settings.depthEnabled) {
                            AccentEmeraldContainer.copy(alpha = 0.52f)
                        } else {
                            GallerySurfaceElevated
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (settings.depthEnabled) AccentEmerald.copy(alpha = 0.5f) else GalleryBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = if (settings.depthEnabled) AccentEmerald else TextSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "3D Depth Effect",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = if (!theme.hasForegroundCutoutConfigured) {
                                        "No cutout PNG attached to this theme"
                                    } else if (settings.depthEnabled) {
                                        "Subject sits in front of clock digits"
                                    } else {
                                        "Cutout hidden • flat 2D view"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = if (settings.depthEnabled) AccentEmerald else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(
                                checked = settings.depthEnabled,
                                onCheckedChange = onDepthToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = OnAccentEmerald,
                                    checkedTrackColor = AccentEmerald,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = ObsidianBackground,
                                    uncheckedBorderColor = GalleryBorderStrong,
                                ),
                                modifier = Modifier.testTag("depth_toggle_switch"),
                            )
                        }
                    }

                    // Clock Style Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ClockStyle.entries.forEach { style ->
                            val selected = settings.clockStyle == style
                            ClockStyleChip(
                                style = style,
                                selected = selected,
                                onClick = { onStyleChange(style) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Size & Y-Offset Sliders side-by-side compact
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        EditorSlider(
                            label = "SIZE",
                            valueText = "${(settings.sizeFraction * 100f).roundToInt()}%",
                            value = settings.sizeFraction,
                            valueRange = ClockSettings.MIN_SIZE..ClockSettings.MAX_SIZE,
                            onValueChange = onSizeChange,
                            testTag = "clock_size_slider",
                            modifier = Modifier.weight(1f),
                        )
                        EditorSlider(
                            label = "Y OFFSET",
                            valueText = "${(settings.yOffsetFraction * 100f).roundToInt()}",
                            value = settings.yOffsetFraction,
                            valueRange = ClockSettings.MIN_Y_OFFSET..ClockSettings.MAX_Y_OFFSET,
                            onValueChange = onYOffsetChange,
                            testTag = "clock_y_offset_slider",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Color Swatch Picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "COLOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ClockColorPreset.entries.forEach { preset ->
                                val selected = settings.colorArgb == preset.argb
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { onColorChange(preset.argb) }
                                        .semantics {
                                            contentDescription = "${preset.label} clock color"
                                        }
                                        .testTag("color_swatch_${preset.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 34.dp else 28.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = when {
                                                    selected -> AccentEmerald
                                                    preset == ClockColorPreset.BLACK -> GalleryBorderStrong
                                                    else -> Color.White.copy(alpha = 0.25f)
                                                },
                                                shape = CircleShape,
                                            )
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.argb)),
                                    )
                                }
                            }
                        }
                    }

                    // Glowing primary CTA button
                    Button(
                        onClick = onSetAsLiveWallpaper,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentEmerald,
                            contentColor = OnAccentEmerald,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = RoundedCornerShape(16.dp),
                                ambientColor = AccentEmerald,
                                spotColor = AccentEmerald.copy(alpha = 0.72f),
                            )
                            .testTag("set_live_wallpaper_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Set as Live Wallpaper",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockStyleChip(
    style: ClockStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sampleFont = when (style) {
        ClockStyle.STACKED_BIG -> AntonFontFamily
        ClockStyle.HORIZONTAL -> OswaldFontFamily
        ClockStyle.EDITORIAL_CONDENSED -> BebasNeueFontFamily
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AccentEmeraldContainer else GallerySurfaceElevated,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) AccentEmerald else GalleryBorder,
        ),
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("clock_style_${style.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = if (style == ClockStyle.STACKED_BIG) "02/30" else "02:30",
                fontFamily = sampleFont,
                fontSize = if (style == ClockStyle.EDITORIAL_CONDENSED) 20.sp else 17.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) AccentEmerald else TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = style.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.2.sp,
                ),
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = AccentEmerald,
                ),
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = AccentEmerald,
                activeTrackColor = AccentEmerald,
                inactiveTrackColor = GalleryBorderStrong,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag(testTag),
        )
    }
}

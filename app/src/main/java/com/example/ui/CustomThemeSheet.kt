package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClockSettings
import com.example.data.StarterThemes
import com.example.engine.ThemeBitmapCache
import com.example.ui.components.DepthClockPreview
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldContainer
import com.example.ui.theme.DangerCoral
import com.example.ui.theme.GalleryBorder
import com.example.ui.theme.GallerySurface
import com.example.ui.theme.GallerySurfaceElevated
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnAccentEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomThemeSheet(
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (title: String, bgUri: Uri?, fgUri: Uri?) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var themeTitle by remember { mutableStateOf("") }
    var bgUri by remember { mutableStateOf<Uri?>(null) }
    var fgUri by remember { mutableStateOf<Uri?>(null) }
    var bgPreviewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var fgPreviewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) bgUri = uri
    }

    val fgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) fgUri = uri
    }

    LaunchedEffect(bgUri) {
        bgPreviewBitmap = bgUri?.let { uri ->
            withContext(Dispatchers.IO) {
                ThemeBitmapCache.decodeUriPreview(context, uri, 540, 960)
            }
        }
    }

    LaunchedEffect(fgUri) {
        fgPreviewBitmap = fgUri?.let { uri ->
            withContext(Dispatchers.IO) {
                ThemeBitmapCache.decodeUriPreview(context, uri, 540, 960)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = GallerySurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "New Custom Theme",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Uses Android Photo Picker • zero storage permission",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(
                    onClick = { if (!isSaving) onDismiss() },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = TextMuted,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // Live 9:16 mini preview
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianBackground,
                    border = BorderStroke(1.dp, GalleryBorder),
                    modifier = Modifier
                        .width(122.dp)
                        .aspectRatio(9f / 16f),
                ) {
                    if (bgPreviewBitmap != null) {
                        DepthClockPreview(
                            theme = StarterThemes.all.first(),
                            settings = ClockSettings(depthEnabled = fgPreviewBitmap != null),
                            overrideBgBitmap = bgPreviewBitmap,
                            overrideFgBitmap = fgPreviewBitmap,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Live 3-Layer\nPreview",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                    }
                }

                // Controls column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = themeTitle,
                        onValueChange = { if (it.length <= 28) themeTitle = it },
                        label = { Text("Theme Name") },
                        placeholder = { Text("e.g. Neon Portrait") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentEmerald,
                            unfocusedBorderColor = GalleryBorder,
                            focusedLabelColor = AccentEmerald,
                            unfocusedLabelColor = TextSecondary,
                            cursorColor = AccentEmerald,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = ObsidianBackground,
                            unfocusedContainerColor = ObsidianBackground,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_theme_name_input"),
                    )

                    LayerPickerTile(
                        title = "Background Image",
                        subtitle = if (bgUri != null) "Selected • Required" else "Tap to choose photo",
                        isSelected = bgUri != null,
                        icon = Icons.Rounded.Image,
                        onClick = {
                            bgPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        testTag = "pick_bg_image_button",
                    )

                    LayerPickerTile(
                        title = "Cutout PNG Layer",
                        subtitle = if (fgUri != null) "3D Cutout Ready" else "Optional transparent PNG",
                        isSelected = fgUri != null,
                        icon = Icons.Rounded.Layers,
                        onClick = {
                            fgPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        testTag = "pick_fg_cutout_button",
                    )

                    if (fgUri != null) {
                        Text(
                            text = "Remove cutout",
                            style = MaterialTheme.typography.labelSmall,
                            color = DangerCoral,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { fgUri = null }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = DangerCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerCoral,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            Button(
                onClick = { onSave(themeTitle, bgUri, fgUri) },
                enabled = !isSaving && bgUri != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentEmerald,
                    contentColor = OnAccentEmerald,
                    disabledContainerColor = GallerySurfaceElevated,
                    disabledContentColor = TextMuted,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_custom_theme_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = OnAccentEmerald,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Importing...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        text = "Save & Open in Editor",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun LayerPickerTile(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) AccentEmeraldContainer.copy(alpha = 0.6f) else GallerySurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) AccentEmerald.copy(alpha = 0.65f) else GalleryBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (isSelected) AccentEmerald else TextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = if (isSelected) AccentEmerald else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.example.data.ClockSettings
import com.example.data.DepthTheme
import com.example.engine.DepthClockRenderer
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Live 3-layer Compose preview backed by the exact same DepthClockRenderer
 * Canvas engine used inside DepthClockWallpaperService.
 */
@Composable
fun DepthClockPreview(
    theme: DepthTheme,
    settings: ClockSettings,
    modifier: Modifier = Modifier,
    overrideBgBitmap: Bitmap? = null,
    overrideFgBitmap: Bitmap? = null,
) {
    val context = LocalContext.current
    var clockTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            clockTickMs = now
            val delayUntilNextMinute = (60_000L - (now % 60_000L) + 120L).coerceIn(500L, 60_200L)
            delay(delayUntilNextMinute)
        }
    }

    val fgAlpha by animateFloatAsState(
        targetValue = if (settings.depthEnabled) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "fg_depth_alpha",
    )

    val calendar = remember(clockTickMs) {
        Calendar.getInstance().apply { timeInMillis = clockTickMs }
    }

    Canvas(modifier = modifier) {
        val w = size.width.roundToInt()
        val h = size.height.roundToInt()
        if (w <= 0 || h <= 0) return@Canvas
        drawIntoCanvas { canvas ->
            DepthClockRenderer.drawScene(
                context = context,
                canvas = canvas.nativeCanvas,
                width = w,
                height = h,
                theme = theme,
                settings = settings,
                calendar = calendar,
                fgAlpha = fgAlpha,
                overrideBgBitmap = overrideBgBitmap,
                overrideFgBitmap = overrideFgBitmap,
            )
        }
    }
}

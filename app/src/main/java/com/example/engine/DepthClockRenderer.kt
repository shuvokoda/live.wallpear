package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.ClockSettings
import com.example.data.ClockStyle
import com.example.data.DepthTheme
import com.example.data.StarterArtType
import com.example.data.ThemeSource
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Single-source-of-truth 3-layer compositing engine used by BOTH the
 * Compose previews and DepthClockWallpaperService.
 *
 * Layer 1 (Bottom): Background image drawn with exact centerCrop math
 * Layer 2 (Middle): Live real-time system Clock & Date
 * Layer 3 (Top):    Transparent foreground cutout drawn with identical centerCrop math
 */
object DepthClockRenderer {

    @Volatile
    private var fontsLoaded = false
    private var antonTypeface: Typeface? = null
    private var bebasTypeface: Typeface? = null
    private var oswaldTypeface: Typeface? = null
    private var interTypeface: Typeface? = null

    private fun ensureFonts(context: Context) {
        if (fontsLoaded) return
        synchronized(this) {
            if (fontsLoaded) return
            antonTypeface = runCatching { ResourcesCompat.getFont(context, R.font.anton) }.getOrNull()
                ?: Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            bebasTypeface = runCatching { ResourcesCompat.getFont(context, R.font.bebas_neue) }.getOrNull()
                ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            oswaldTypeface = runCatching { ResourcesCompat.getFont(context, R.font.oswald) }.getOrNull()
                ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            interTypeface = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
                ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            fontsLoaded = true
        }
    }

    fun drawScene(
        context: Context,
        canvas: Canvas,
        width: Int,
        height: Int,
        theme: DepthTheme,
        settings: ClockSettings,
        calendar: Calendar = Calendar.getInstance(),
        fgAlpha: Float = if (settings.depthEnabled) 1f else 0f,
        overrideBgBitmap: Bitmap? = null,
        overrideFgBitmap: Bitmap? = null,
    ) {
        if (width <= 0 || height <= 0) return
        ensureFonts(context)

        val w = width.toFloat()
        val h = height.toFloat()
        val cropMatrix = Matrix()

        // 1. BOTTOM LAYER: Background (user drawable -> generated sky -> rich fallback gradient)
        val bgBitmap = overrideBgBitmap ?: loadBackgroundBitmap(context, theme, width, height)
        if (bgBitmap != null) {
            computeCenterCropMatrix(bgBitmap.width, bgBitmap.height, width, height, cropMatrix)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bgBitmap, cropMatrix, paint)
        } else {
            drawFallbackSkyGradient(canvas, w, h, theme)
        }

        // Subtle top vignette so uppercase date and status bar always remain crisp
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.32f,
                Color.argb(120, 4, 6, 12),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h * 0.32f, vignettePaint)

        // 2. MIDDLE LAYER: Live Real-Time Clock & Date
        drawClockAndDate(context, canvas, w, h, settings, calendar)

        // 3. TOP LAYER: Transparent Foreground Cutout (same centerCrop math for pixel alignment!)
        val clampedAlpha = fgAlpha.coerceIn(0f, 1f)
        if (clampedAlpha > 0.01f) {
            val fgBitmap = overrideFgBitmap ?: loadForegroundBitmap(context, theme, width, height)
            if (fgBitmap != null) {
                val fgMatrix = Matrix()
                computeCenterCropMatrix(fgBitmap.width, fgBitmap.height, width, height, fgMatrix)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (clampedAlpha * 255f).toInt()
                }
                canvas.drawBitmap(fgBitmap, fgMatrix, paint)
            } else if (theme.source is ThemeSource.Starter) {
                drawStarterForegroundCutout(canvas, w, h, theme.source.artType, clampedAlpha)
            }
        }
    }

    private fun loadBackgroundBitmap(
        context: Context,
        theme: DepthTheme,
        width: Int,
        height: Int,
    ): Bitmap? = when (val source = theme.source) {
        is ThemeSource.Starter -> {
            // Prefer user-dropped res/drawable/themeX_bg, gracefully fall back to bundled sky art
            ThemeBitmapCache.getDrawableBitmap(context, source.bgDrawableName, width, height)
                ?: ThemeBitmapCache.getDrawableBitmap(context, source.fallbackSkyDrawableName, width, height)
        }
        is ThemeSource.Custom -> {
            ThemeBitmapCache.getFileBitmap(source.bgFilePath, width, height)
        }
    }

    private fun loadForegroundBitmap(
        context: Context,
        theme: DepthTheme,
        width: Int,
        height: Int,
    ): Bitmap? = when (val source = theme.source) {
        is ThemeSource.Starter -> {
            // Prefer user-dropped res/drawable/themeX_fg PNG cutout
            ThemeBitmapCache.getDrawableBitmap(context, source.fgDrawableName, width, height)
        }
        is ThemeSource.Custom -> {
            ThemeBitmapCache.getFileBitmap(source.fgFilePath, width, height)
        }
    }

    /**
     * Exact centerCrop matrix shared across bg and fg layers so subjects
     * stay pixel-locked regardless of device aspect ratio.
     */
    fun computeCenterCropMatrix(
        srcWidth: Int,
        srcHeight: Int,
        dstWidth: Int,
        dstHeight: Int,
        outMatrix: Matrix,
    ) {
        outMatrix.reset()
        if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) return
        val scale = max(
            dstWidth.toFloat() / srcWidth.toFloat(),
            dstHeight.toFloat() / srcHeight.toFloat(),
        )
        val dx = (dstWidth - srcWidth * scale) * 0.5f
        val dy = (dstHeight - srcHeight * scale) * 0.5f
        outMatrix.setScale(scale, scale)
        outMatrix.postTranslate(dx, dy)
    }

    private fun drawClockAndDate(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        settings: ClockSettings,
        calendar: Calendar,
    ) {
        val is24Hour = DateFormat.is24HourFormat(context)
        val rawHour = if (is24Hour) {
            calendar.get(Calendar.HOUR_OF_DAY)
        } else {
            val h12 = calendar.get(Calendar.HOUR)
            if (h12 == 0) 12 else h12
        }
        val hourStr = String.format(Locale.US, "%02d", rawHour)
        val minStr = String.format(Locale.US, "%02d", calendar.get(Calendar.MINUTE))
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.US)
            .format(calendar.time)
            .uppercase(Locale.US)

        val luminance = Color.luminance(settings.colorArgb)
        val isDarkClock = luminance < 0.25f
        val shadowColor = if (isDarkClock) Color.argb(95, 255, 255, 255) else Color.argb(95, 0, 0, 0)
        val dateColor = if (isDarkClock) Color.argb(215, 16, 17, 22) else Color.argb(220, 246, 247, 250)

        val centerX = w * 0.5f
        val baseUnit = min(w, h * 0.58f)
        val yShift = settings.yOffsetFraction * h

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = interTypeface
            color = dateColor
            textAlign = Paint.Align.CENTER
            textSize = (baseUnit * 0.042f).coerceIn(10f, 64f)
            letterSpacing = 0.24f
            isFakeBoldText = true
            setShadowLayer(baseUnit * 0.015f, 0f, baseUnit * 0.004f, shadowColor)
        }

        val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.colorArgb
            textAlign = Paint.Align.CENTER
            setShadowLayer(baseUnit * 0.045f, 0f, baseUnit * 0.014f, shadowColor)
        }

        val bounds = Rect()
        when (settings.clockStyle) {
            ClockStyle.STACKED_BIG -> {
                clockPaint.typeface = antonTypeface
                clockPaint.textSize = (baseUnit * 0.52f * settings.sizeFraction).coerceAtLeast(18f)
                clockPaint.letterSpacing = -0.02f
                clockPaint.getTextBounds("08", 0, 2, bounds)
                val glyphH = bounds.height().toFloat()
                val lineGap = glyphH * 0.14f
                val topY = (h * 0.18f + yShift).coerceIn(h * 0.05f, h * 0.70f)

                val dateY = topY - datePaint.textSize * 1.15f
                canvas.drawText(dateStr, centerX, dateY.coerceAtLeast(datePaint.textSize * 1.2f), datePaint)

                val hourBaseline = topY + glyphH
                val minBaseline = hourBaseline + glyphH + lineGap
                canvas.drawText(hourStr, centerX, hourBaseline, clockPaint)
                canvas.drawText(minStr, centerX, minBaseline, clockPaint)
            }

            ClockStyle.HORIZONTAL -> {
                val timeStr = "$hourStr:$minStr"
                clockPaint.typeface = oswaldTypeface
                clockPaint.isFakeBoldText = true
                clockPaint.textSize = (baseUnit * 0.34f * settings.sizeFraction).coerceAtLeast(18f)
                clockPaint.letterSpacing = 0.01f
                clockPaint.getTextBounds("08:08", 0, 5, bounds)
                val glyphH = bounds.height().toFloat()
                val topY = (h * 0.25f + yShift).coerceIn(h * 0.07f, h * 0.74f)

                val dateY = topY - datePaint.textSize * 1.35f
                canvas.drawText(dateStr, centerX, dateY.coerceAtLeast(datePaint.textSize * 1.2f), datePaint)
                canvas.drawText(timeStr, centerX, topY + glyphH, clockPaint)
            }

            ClockStyle.EDITORIAL_CONDENSED -> {
                val timeStr = "$hourStr:$minStr"
                clockPaint.typeface = bebasTypeface
                clockPaint.textSize = (baseUnit * 0.56f * settings.sizeFraction).coerceAtLeast(18f)
                clockPaint.letterSpacing = 0.02f
                clockPaint.getTextBounds("08:08", 0, 5, bounds)
                val glyphH = bounds.height().toFloat()
                val topY = (h * 0.21f + yShift).coerceIn(h * 0.06f, h * 0.72f)

                val dateY = topY - datePaint.textSize * 1.3f
                canvas.drawText(dateStr, centerX, dateY.coerceAtLeast(datePaint.textSize * 1.2f), datePaint)
                canvas.drawText(timeStr, centerX, topY + glyphH, clockPaint)
            }
        }
    }

    private fun drawFallbackSkyGradient(
        canvas: Canvas,
        w: Float,
        h: Float,
        theme: DepthTheme,
    ) {
        val artType = (theme.source as? ThemeSource.Starter)?.artType ?: StarterArtType.ALPINE_DAWN
        val colors = when (artType) {
            StarterArtType.ALPINE_DAWN -> intArrayOf(0xFF060911.toInt(), 0xFF0D2B31.toInt(), 0xFF216D69.toInt(), 0xFF091418.toInt())
            StarterArtType.CRIMSON_DUNE -> intArrayOf(0xFF171321.toInt(), 0xFF56323F.toInt(), 0xFFD97D4F.toInt(), 0xFF472023.toInt())
            StarterArtType.OBSIDIAN_ARCH -> intArrayOf(0xFF07070B.toInt(), 0xFF0C1524.toInt(), 0xFF164A66.toInt(), 0xFF07070A.toInt())
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h,
                colors,
                floatArrayOf(0f, 0.36f, 0.66f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
    }

    /**
     * Multi-faceted rim-lit foreground cutouts used out of the box before
     * users replace res/drawable/themeX_fg with custom PNG photography.
     */
    private fun drawStarterForegroundCutout(
        canvas: Canvas,
        w: Float,
        h: Float,
        artType: StarterArtType,
        alpha: Float,
    ) {
        val saveCount = if (alpha < 0.999f) {
            canvas.saveLayerAlpha(0f, 0f, w, h, (alpha * 255f).toInt())
        } else {
            -1
        }
        when (artType) {
            StarterArtType.ALPINE_DAWN -> drawAlpinePeakCutout(canvas, w, h)
            StarterArtType.CRIMSON_DUNE -> drawCrimsonDuneCutout(canvas, w, h)
            StarterArtType.OBSIDIAN_ARCH -> drawObsidianArchCutout(canvas, w, h)
        }
        if (saveCount >= 0) {
            canvas.restoreToCount(saveCount)
        }
    }

    private fun drawAlpinePeakCutout(canvas: Canvas, w: Float, h: Float) {
        // Distant misty ridge behind hero peak
        val farRidge = Path().apply {
            moveTo(0f, h * 0.64f)
            lineTo(w * 0.14f, h * 0.56f)
            lineTo(w * 0.28f, h * 0.61f)
            lineTo(w * 0.42f, h * 0.53f)
            lineTo(w * 0.68f, h * 0.58f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w, h * 0.57f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(
            farRidge,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, h * 0.50f, 0f, h,
                    intArrayOf(0xE0133436.toInt(), 0xF50A1B1F.toInt(), 0xFF060B0F.toInt()),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Hero peak cutting cleanly across lower half of clock digits
        val heroPeak = Path().apply {
            moveTo(-w * 0.05f, h * 0.72f)
            lineTo(w * 0.18f, h * 0.56f)
            lineTo(w * 0.30f, h * 0.59f)
            lineTo(w * 0.51f, h * 0.405f) // main apex overlapping digits!
            lineTo(w * 0.67f, h * 0.55f)
            lineTo(w * 0.77f, h * 0.50f)
            lineTo(w * 1.05f, h * 0.69f)
            lineTo(w * 1.05f, h)
            lineTo(-w * 0.05f, h)
            close()
        }
        canvas.drawPath(
            heroPeak,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, h * 0.405f, 0f, h,
                    intArrayOf(0xFF0C1C22.toInt(), 0xFF080E14.toInt(), 0xFF05070B.toInt()),
                    floatArrayOf(0f, 0.4f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Sunlit right emerald-glacial facet for real 3D rock volume
        val litFacet = Path().apply {
            moveTo(w * 0.51f, h * 0.405f)
            lineTo(w * 0.67f, h * 0.55f)
            lineTo(w * 0.77f, h * 0.50f)
            lineTo(w * 1.02f, h * 0.68f)
            lineTo(w * 0.58f, h * 0.72f)
            lineTo(w * 0.47f, h * 0.59f)
            close()
        }
        canvas.drawPath(
            litFacet,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    w * 0.51f, h * 0.405f, w * 0.78f, h * 0.72f,
                    intArrayOf(0x881FA88A.toInt(), 0x3A104744.toInt(), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Razor-sharp aurora rim light along apex crest
        val rimPath = Path().apply {
            moveTo(w * 0.30f, h * 0.59f)
            lineTo(w * 0.51f, h * 0.405f)
            lineTo(w * 0.67f, h * 0.55f)
            lineTo(w * 0.77f, h * 0.50f)
            lineTo(w * 0.96f, h * 0.635f)
        }
        canvas.drawPath(
            rimPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (w * 0.005f).coerceAtLeast(1.5f)
                strokeJoin = Paint.Join.ROUND
                shader = LinearGradient(
                    w * 0.30f, 0f, w * 0.92f, 0f,
                    intArrayOf(Color.TRANSPARENT, 0xCC7FFFD4.toInt(), 0x9900E599.toInt(), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.32f, 0.72f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )
    }

    private fun drawCrimsonDuneCutout(canvas: Canvas, w: Float, h: Float) {
        // Distant sunlit warm dune crest on right
        val backDune = Path().apply {
            moveTo(w * 0.25f, h * 0.63f)
            cubicTo(w * 0.48f, h * 0.53f, w * 0.68f, h * 0.44f, w * 1.04f, h * 0.52f)
            lineTo(w * 1.04f, h)
            lineTo(w * 0.25f, h)
            close()
        }
        canvas.drawPath(
            backDune,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    w * 0.55f, h * 0.44f, w * 0.75f, h * 0.85f,
                    intArrayOf(0xFF9C4B33.toInt(), 0xFF4B211E.toInt(), 0xFF1D0D12.toInt()),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Hero sculptural S-curve dune overlapping lower digits
        val heroDune = Path().apply {
            moveTo(-w * 0.04f, h * 0.54f)
            cubicTo(w * 0.14f, h * 0.45f, w * 0.28f, h * 0.39f, w * 0.46f, h * 0.435f)
            cubicTo(w * 0.64f, h * 0.48f, w * 0.78f, h * 0.60f, w * 1.04f, h * 0.66f)
            lineTo(w * 1.04f, h)
            lineTo(-w * 0.04f, h)
            close()
        }
        canvas.drawPath(
            heroDune,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    w * 0.25f, h * 0.39f, w * 0.65f, h * 0.92f,
                    intArrayOf(0xFF5A2520.toInt(), 0xFF2B1214.toInt(), 0xFF12080B.toInt()),
                    floatArrayOf(0f, 0.46f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Lit dune ridge face on left-to-center crest
        val litFace = Path().apply {
            moveTo(-w * 0.04f, h * 0.54f)
            cubicTo(w * 0.14f, h * 0.45f, w * 0.28f, h * 0.39f, w * 0.46f, h * 0.435f)
            cubicTo(w * 0.36f, h * 0.52f, w * 0.20f, h * 0.58f, -w * 0.04f, h * 0.67f)
            close()
        }
        canvas.drawPath(
            litFace,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    w * 0.22f, h * 0.39f, w * 0.30f, h * 0.65f,
                    intArrayOf(0xCCE68A47.toInt(), 0x80913F29.toInt(), 0x1A2B1214),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Golden sunset rim highlight along dune ridge
        val rimPath = Path().apply {
            moveTo(0f, h * 0.525f)
            cubicTo(w * 0.16f, h * 0.44f, w * 0.29f, h * 0.39f, w * 0.46f, h * 0.435f)
            cubicTo(w * 0.64f, h * 0.48f, w * 0.78f, h * 0.60f, w, h * 0.65f)
        }
        canvas.drawPath(
            rimPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (w * 0.0055f).coerceAtLeast(1.5f)
                shader = LinearGradient(
                    0f, 0f, w * 0.9f, 0f,
                    intArrayOf(0x99FFD580.toInt(), 0xEEFFE0A3.toInt(), 0x88FF9E5E.toInt(), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.35f, 0.72f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )
    }

    private fun drawObsidianArchCutout(canvas: Canvas, w: Float, h: Float) {
        // Subtle radial glow behind central monolith
        canvas.drawCircle(
            w * 0.5f,
            h * 0.50f,
            w * 0.58f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.5f, h * 0.50f, w * 0.58f,
                    intArrayOf(0x4038E8FF, 0x206E5BFF, Color.TRANSPARENT),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Sweeping dark architectural arch base (left & right wings)
        val wings = Path().apply {
            moveTo(0f, h * 0.58f)
            cubicTo(w * 0.22f, h * 0.54f, w * 0.34f, h * 0.60f, w * 0.50f, h * 0.64f)
            cubicTo(w * 0.66f, h * 0.60f, w * 0.78f, h * 0.54f, w, h * 0.58f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(
            wings,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, h * 0.55f, 0f, h,
                    intArrayOf(0xFF0E131D.toInt(), 0xFF090A0F.toInt(), 0xFF050508.toInt()),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Central brutalist tapered obsidian monolith rising straight through center clock
        val monolith = Path().apply {
            moveTo(w * 0.29f, h * 0.74f)
            lineTo(w * 0.36f, h * 0.41f)
            cubicTo(w * 0.43f, h * 0.355f, w * 0.57f, h * 0.355f, w * 0.64f, h * 0.41f)
            lineTo(w * 0.71f, h * 0.74f)
            lineTo(w * 0.74f, h)
            lineTo(w * 0.26f, h)
            close()
        }
        canvas.drawPath(
            monolith,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    w * 0.30f, h * 0.36f, w * 0.70f, h * 0.85f,
                    intArrayOf(0xFF151924.toInt(), 0xFF0C0D14.toInt(), 0xFF06060A.toInt()),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Crisp bevel facet on left edge of monolith
        val bevelFacet = Path().apply {
            moveTo(w * 0.36f, h * 0.41f)
            lineTo(w * 0.46f, h * 0.382f)
            lineTo(w * 0.42f, h * 0.86f)
            lineTo(w * 0.29f, h * 0.74f)
            close()
        }
        canvas.drawPath(
            bevelFacet,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    w * 0.36f, h * 0.38f, w * 0.42f, h * 0.80f,
                    intArrayOf(0x4538E8FF, 0x1A5270FF, Color.TRANSPARENT),
                    floatArrayOf(0f, 0.4f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Luminous electric cyan -> violet rim along monolith crown
        val crownRim = Path().apply {
            moveTo(w * 0.31f, h * 0.65f)
            lineTo(w * 0.36f, h * 0.41f)
            cubicTo(w * 0.43f, h * 0.355f, w * 0.57f, h * 0.355f, w * 0.64f, h * 0.41f)
            lineTo(w * 0.69f, h * 0.65f)
        }
        canvas.drawPath(
            crownRim,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (w * 0.005f).coerceAtLeast(1.5f)
                shader = LinearGradient(
                    w * 0.31f, 0f, w * 0.69f, 0f,
                    intArrayOf(Color.TRANSPARENT, 0xDD38E8FF.toInt(), 0xCC9D7CFF.toInt(), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.30f, 0.72f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        // Subtle wing edge rim glow
        val wingRim = Path().apply {
            moveTo(0f, h * 0.58f)
            cubicTo(w * 0.22f, h * 0.54f, w * 0.34f, h * 0.60f, w * 0.50f, h * 0.64f)
            cubicTo(w * 0.66f, h * 0.60f, w * 0.78f, h * 0.54f, w, h * 0.58f)
        }
        canvas.drawPath(
            wingRim,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (w * 0.003f).coerceAtLeast(1f)
                color = 0x5538E8FF
            },
        )
    }
}

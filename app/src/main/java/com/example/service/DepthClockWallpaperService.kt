package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.example.data.ClockSettings
import com.example.data.DepthClockPreferences
import com.example.data.StarterThemes
import com.example.engine.DepthClockRenderer
import java.util.Calendar

/**
 * Real Android Live Wallpaper Engine rendering the exact same 3-layer scene
 * as the in-app editor. Updates once per minute synced to the clock boundary
 * and pauses immediately when hidden to keep battery usage near zero.
 */
class DepthClockWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = DepthClockEngine()

    private inner class DepthClockEngine :
        Engine(),
        SharedPreferences.OnSharedPreferenceChangeListener {

        private val handler = Handler(Looper.getMainLooper())
        private lateinit var repository: DepthClockPreferences
        private var visible = false
        private var surfaceWidth = 0
        private var surfaceHeight = 0
        private var receiverRegistered = false

        private val minuteTickRunnable = Runnable {
            if (visible) {
                drawFrame()
                scheduleNextMinuteTick()
            }
        }

        private val timeChangeReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (visible) {
                    drawFrame()
                    scheduleNextMinuteTick()
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            repository = DepthClockPreferences(this@DepthClockWallpaperService)
            repository.prefs.registerOnSharedPreferenceChangeListener(this)
        }

        override fun onDestroy() {
            visible = false
            handler.removeCallbacks(minuteTickRunnable)
            unregisterTimeReceiver()
            runCatching { repository.prefs.unregisterOnSharedPreferenceChangeListener(this) }
            super.onDestroy()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder?) {
            super.onSurfaceCreated(holder)
            val frame = holder?.surfaceFrame
            if (frame != null && frame.width() > 0 && frame.height() > 0) {
                surfaceWidth = frame.width()
                surfaceHeight = frame.height()
            }
            drawFrame()
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder?,
            format: Int,
            width: Int,
            height: Int,
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            handler.removeCallbacks(minuteTickRunnable)
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                registerTimeReceiver()
                drawFrame()
                scheduleNextMinuteTick()
            } else {
                handler.removeCallbacks(minuteTickRunnable)
                unregisterTimeReceiver()
            }
        }

        override fun onSharedPreferenceChanged(
            sharedPreferences: SharedPreferences?,
            key: String?,
        ) {
            if (key == null) return
            if (
                key == DepthClockPreferences.KEY_THEME_ID ||
                key == DepthClockPreferences.KEY_CLOCK_STYLE ||
                key == DepthClockPreferences.KEY_COLOR_ARGB ||
                key == DepthClockPreferences.KEY_SIZE_FRACTION ||
                key == DepthClockPreferences.KEY_Y_OFFSET_FRACTION ||
                key == DepthClockPreferences.KEY_DEPTH_ENABLED ||
                key == DepthClockPreferences.KEY_CUSTOM_THEMES ||
                key == DepthClockPreferences.KEY_LAST_UPDATED
            ) {
                handler.post { drawFrame() }
            }
        }

        private fun scheduleNextMinuteTick() {
            handler.removeCallbacks(minuteTickRunnable)
            if (!visible) return
            val now = System.currentTimeMillis()
            val delayMs = (60_000L - (now % 60_000L) + 80L).coerceIn(500L, 60_200L)
            handler.postDelayed(minuteTickRunnable, delayMs)
        }

        private fun registerTimeReceiver() {
            if (receiverRegistered) return
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(timeChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(timeChangeReceiver, filter)
                }
                receiverRegistered = true
            }
        }

        private fun unregisterTimeReceiver() {
            if (!receiverRegistered) return
            runCatching { unregisterReceiver(timeChangeReceiver) }
            receiverRegistered = false
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            if (!holder.surface.isValid) return

            var canvas: Canvas? = null
            try {
                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    holder.lockHardwareCanvas() ?: holder.lockCanvas()
                } else {
                    holder.lockCanvas()
                }
                if (canvas != null) {
                    val w = if (surfaceWidth > 0) surfaceWidth else canvas.width
                    val h = if (surfaceHeight > 0) surfaceHeight else canvas.height
                    val settings: ClockSettings = repository.loadSettings()
                    val theme = repository.findThemeById(settings.selectedThemeId)
                        ?: StarterThemes.all.first()
                    DepthClockRenderer.drawScene(
                        context = this@DepthClockWallpaperService,
                        canvas = canvas,
                        width = w,
                        height = h,
                        theme = theme,
                        settings = settings,
                        calendar = Calendar.getInstance(),
                        fgAlpha = if (settings.depthEnabled) 1f else 0f,
                    )
                }
            } catch (_: Throwable) {
                // Gracefully skip frame on transient surface teardown (e.g., emulator rotation)
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }
}

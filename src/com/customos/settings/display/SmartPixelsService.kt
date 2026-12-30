/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.display

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.UserHandle
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.View
import android.view.WindowManager

/**
 * OLED Smart Pixels overlay service: turns off a configurable percentage of pixels
 * (12%, 25%, or 50%) with periodic 1-pixel anti-burn-in shifting.
 */
class SmartPixelsService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var overlayView: SmartPixelsOverlayView? = null
    private var shiftIndex = 0

    private val shiftTask = object : Runnable {
        override fun run() {
            shiftIndex = (shiftIndex + 1) % 8
            overlayView?.updatePattern(readPattern(), shiftIndex)
            val intervalMin = Settings.Secure.getIntForUser(
                contentResolver, KEY_SHIFT_MIN, 2, UserHandle.USER_CURRENT
            ).coerceIn(1, 30)
            handler.postDelayed(this, intervalMin * 60_000L)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val enabled = isEffectivelyActive(this)
        if (!enabled) {
            removeOverlay()
            stopSelf()
            return START_NOT_STICKY
        }
        ensureOverlay()
        handler.removeCallbacks(shiftTask)
        handler.post(shiftTask)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(shiftTask)
        removeOverlay()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun readPattern(): Int =
        Settings.Secure.getIntForUser(contentResolver, KEY_PATTERN, 25, UserHandle.USER_CURRENT)

    private fun ensureOverlay() {
        if (overlayView != null) return
        val wm = getSystemService(WindowManager::class.java) ?: return
        val view = SmartPixelsOverlayView(this)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            title = "CustomSmartPixels"
        }
        runCatching {
            wm.addView(view, lp)
            overlayView = view
        }
    }

    private fun removeOverlay() {
        val v = overlayView ?: return
        overlayView = null
        runCatching { getSystemService(WindowManager::class.java)?.removeViewImmediate(v) }
    }

    private class SmartPixelsOverlayView(context: Context) : View(context) {
        private val paint = Paint()

        fun updatePattern(percentOff: Int, shift: Int) {
            val size = when (percentOff) {
                50 -> 2
                12 -> 4
                else -> 2
            }
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val sx = (x + shift) % size
                    val sy = (y + (shift / 2)) % size
                    val off = when (percentOff) {
                        50 -> ((sx + sy) % 2 == 0)
                        12 -> (sx == 0 && sy == 0) || (sx == 2 && sy == 2)
                        else -> (sx == 0 && sy == 0) // 25%
                    }
                    bmp.setPixel(x, y, if (off) Color.BLACK else Color.TRANSPARENT)
                }
            }
            paint.shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            if (paint.shader != null) {
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            }
        }
    }

    companion object {
        const val KEY_ENABLED = "custom_smart_pixels_enabled"
        const val KEY_ON_POWER_SAVE = "custom_smart_pixels_on_power_save"
        const val KEY_PATTERN = "custom_smart_pixels_pattern" // 12, 25, 50
        const val KEY_SHIFT_MIN = "custom_smart_pixels_shift_min"

        fun isEffectivelyActive(context: Context): Boolean {
            val cr = context.contentResolver
            val manual = Settings.Secure.getIntForUser(cr, KEY_ENABLED, 0, UserHandle.USER_CURRENT) == 1
            if (manual) return true
            val onPowerSave = Settings.Secure.getIntForUser(cr, KEY_ON_POWER_SAVE, 0, UserHandle.USER_CURRENT) == 1
            if (!onPowerSave) return false
            val pm = context.getSystemService(PowerManager::class.java)
            return pm != null && pm.isPowerSaveMode
        }

        fun sync(context: Context) {
            val intent = Intent(context, SmartPixelsService::class.java)
            if (isEffectivelyActive(context)) {
                runCatching { context.startService(intent) }
            } else {
                runCatching { context.stopService(intent) }
            }
        }
    }
}

class SmartPixelsBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        SmartPixelsService.sync(context)
    }
}

class SmartPixelsTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val cur = Settings.Secure.getIntForUser(
            contentResolver, SmartPixelsService.KEY_ENABLED, 0, UserHandle.USER_CURRENT
        ) == 1
        Settings.Secure.putIntForUser(
            contentResolver, SmartPixelsService.KEY_ENABLED, if (cur) 0 else 1, UserHandle.USER_CURRENT
        )
        SmartPixelsService.sync(this)
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val active = SmartPixelsService.isEffectivelyActive(this)
        val pct = Settings.Secure.getIntForUser(
            contentResolver, SmartPixelsService.KEY_PATTERN, 25, UserHandle.USER_CURRENT
        )
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (active) "$pct% OLED" else null
        tile.updateTile()
    }
}

class ScreenStabilizationTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val cur = Settings.Secure.getIntForUser(
            contentResolver, "custom_screen_stabilization", 0, UserHandle.USER_CURRENT
        ) == 1
        Settings.Secure.putIntForUser(
            contentResolver, "custom_screen_stabilization", if (cur) 0 else 1, UserHandle.USER_CURRENT
        )
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val active = Settings.Secure.getIntForUser(
            contentResolver, "custom_screen_stabilization", 0, UserHandle.USER_CURRENT
        ) == 1
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}

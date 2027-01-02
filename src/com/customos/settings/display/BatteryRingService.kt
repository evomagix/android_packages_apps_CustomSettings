/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.display

import android.animation.ValueAnimator
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.BatteryManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import kotlin.math.abs

/**
 * Punch-hole neon battery ring around the front camera cutout, with live
 * charging pulse animation, real-time wattage calculation, and optional
 * multi-purpose privacy/status indicators (camera, microphone, in-call).
 */
class BatteryRingService : Service() {

    private var ringView: BatteryRingOverlayView? = null
    private var receiverRegistered = false
    private var indicatorsRegistered = false
    private var observerRegistered = false

    private val mainHandler = Handler(Looper.getMainLooper())
    private val activeCameras = mutableSetOf<String>()
    private var micRecording = false
    private var inCall = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val pct = if (level >= 0) (level * 100 / scale).coerceIn(0, 100) else 50
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
            val bm = getSystemService(BatteryManager::class.java)
            val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
            val watts = if (charging && voltageMv > 0 && currentUa != Int.MIN_VALUE) {
                (abs(currentUa.toDouble()) * voltageMv.toDouble()) / 1_000_000_000.0
            } else {
                0.0
            }
            ringView?.updateBattery(pct, charging, watts)
        }
    }

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            activeCameras.add(cameraId)
            updateIndicatorState()
        }

        override fun onCameraAvailable(cameraId: String) {
            activeCameras.remove(cameraId)
            updateIndicatorState()
        }
    }

    private val audioRecordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) {
            micRecording = configs.isNotEmpty()
            updateIndicatorState()
        }
    }

    private val audioModeListener = AudioManager.OnModeChangedListener { mode ->
        inCall = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
        updateIndicatorState()
    }

    private val indicatorsObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            syncIndicators()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isEnabled(this)) {
            teardown()
            stopSelf()
            return START_NOT_STICKY
        }
        ensureOverlay()
        syncIndicators()
        val strokeDp = Settings.Secure.getIntForUser(
            contentResolver, KEY_THICKNESS, 3, UserHandle.USER_CURRENT
        ).coerceIn(2, 7)
        ringView?.setStrokeDp(strokeDp)
        return START_STICKY
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun ensureOverlay() {
        if (ringView == null) {
            val wm = getSystemService(WindowManager::class.java) ?: return
            val view = BatteryRingOverlayView(this)
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                (96 * resources.displayMetrics.density).toInt(),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                title = "CustomBatteryRing"
            }
            runCatching {
                wm.addView(view, lp)
                ringView = view
            }
        }
        if (!receiverRegistered) {
            registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            receiverRegistered = true
        }
        if (!observerRegistered) {
            runCatching {
                contentResolver.registerContentObserver(
                    Settings.Secure.getUriFor(KEY_INDICATORS),
                    false,
                    indicatorsObserver,
                    UserHandle.USER_CURRENT
                )
                observerRegistered = true
            }
        }
    }

    private fun syncIndicators() {
        if (areIndicatorsEnabled(this)) {
            registerIndicators()
        } else {
            unregisterIndicators()
        }
    }

    private fun registerIndicators() {
        if (indicatorsRegistered) return
        val cm = getSystemService(CameraManager::class.java)
        val am = getSystemService(AudioManager::class.java)
        runCatching {
            cm?.registerAvailabilityCallback(cameraCallback, mainHandler)
        }
        runCatching {
            am?.registerAudioRecordingCallback(audioRecordingCallback, mainHandler)
            micRecording = am?.activeRecordingConfigurations?.isNotEmpty() == true
        }
        runCatching {
            am?.addOnModeChangedListener(mainExecutor, audioModeListener)
            val mode = am?.mode ?: AudioManager.MODE_NORMAL
            inCall = mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION
        }
        indicatorsRegistered = true
        updateIndicatorState()
    }

    private fun unregisterIndicators() {
        if (indicatorsRegistered) {
            val cm = getSystemService(CameraManager::class.java)
            val am = getSystemService(AudioManager::class.java)
            runCatching { cm?.unregisterAvailabilityCallback(cameraCallback) }
            runCatching { am?.unregisterAudioRecordingCallback(audioRecordingCallback) }
            runCatching { am?.removeOnModeChangedListener(audioModeListener) }
            indicatorsRegistered = false
        }
        activeCameras.clear()
        micRecording = false
        inCall = false
        ringView?.updateIndicator(IndicatorState.IDLE)
    }

    private fun updateIndicatorState() {
        val state = when {
            activeCameras.isNotEmpty() -> IndicatorState.CAMERA
            micRecording -> IndicatorState.MIC
            inCall -> IndicatorState.IN_CALL
            else -> IndicatorState.IDLE
        }
        ringView?.updateIndicator(state)
    }

    private fun teardown() {
        unregisterIndicators()
        if (observerRegistered) {
            runCatching { contentResolver.unregisterContentObserver(indicatorsObserver) }
            observerRegistered = false
        }
        if (receiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            receiverRegistered = false
        }
        val v = ringView ?: return
        ringView = null
        v.stopAnimation()
        runCatching { getSystemService(WindowManager::class.java)?.removeViewImmediate(v) }
    }

    private enum class IndicatorState {
        IDLE,
        CAMERA,
        MIC,
        IN_CALL,
    }

    private class BatteryRingOverlayView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private var batteryPct = 100
        private var isCharging = false
        private var watts = 0.0
        private var pulsePhase = 0f
        private var cutoutRect: RectF? = null
        private var indicatorState = IndicatorState.IDLE

        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(65, 255, 255, 255)
            strokeWidth = 3f * density
        }
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 3f * density
        }
        private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 2200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                pulsePhase = it.animatedValue as Float
                invalidate()
            }
        }

        fun setStrokeDp(dp: Int) {
            val px = dp * density
            trackPaint.strokeWidth = px
            arcPaint.strokeWidth = px
            invalidate()
        }

        fun updateBattery(pct: Int, charging: Boolean, powerWatts: Double) {
            batteryPct = pct
            isCharging = charging
            watts = powerWatts
            if (charging && !animator.isRunning) {
                animator.start()
            } else if (!charging && animator.isRunning) {
                animator.cancel()
                pulsePhase = 0f
            }
            invalidate()
        }

        fun updateIndicator(state: IndicatorState) {
            if (indicatorState != state) {
                indicatorState = state
                invalidate()
            }
        }

        fun stopAnimation() {
            animator.cancel()
        }

        override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
            val cutout = insets.displayCutout
            val top = cutout?.boundingRectTop
            if (top != null && !top.isEmpty) {
                val pad = 3f * density
                val side = maxOf(top.width(), top.height()).toFloat()
                val cx = top.exactCenterX()
                val cy = top.exactCenterY()
                val r = (side / 2f) + pad
                cutoutRect = RectF(cx - r, cy - r, cx + r, cy + r)
            }
            return super.onApplyWindowInsets(insets)
        }

        override fun onDraw(canvas: Canvas) {
            val rect = cutoutRect ?: run {
                val r = 16f * density
                val cx = width / 2f
                val cy = 26f * density
                RectF(cx - r, cy - r, cx + r, cy + r)
            }
            canvas.drawOval(rect, trackPaint)
            if (indicatorState != IndicatorState.IDLE) {
                arcPaint.color = when (indicatorState) {
                    IndicatorState.CAMERA -> Color.rgb(0, 230, 118)   // Active camera green
                    IndicatorState.MIC -> Color.rgb(255, 87, 34)      // Active mic orange/red
                    IndicatorState.IN_CALL -> Color.rgb(41, 121, 255) // In-call blue
                    IndicatorState.IDLE -> Color.rgb(52, 199, 89)
                }
                canvas.drawArc(rect, -90f, 360f, false, arcPaint)
                return
            }
            arcPaint.color = when {
                isCharging && watts >= 20.0 -> Color.rgb(0, 230, 255) // Fast charge cyan
                isCharging -> Color.rgb(76, 217, 100) // Charging neon green
                batteryPct <= 15 -> Color.rgb(255, 69, 58) // Critical red
                batteryPct <= 35 -> Color.rgb(255, 179, 0) // Warm amber
                else -> Color.rgb(52, 199, 89) // Healthy green
            }
            val startAngle = if (isCharging) -90f + pulsePhase else -90f
            val sweepAngle = (batteryPct / 100f) * 360f
            canvas.drawArc(rect, startAngle, sweepAngle, false, arcPaint)
        }
    }

    companion object {
        const val KEY_ENABLED = "custom_battery_ring_enabled"
        const val KEY_THICKNESS = "custom_battery_ring_thickness"
        const val KEY_INDICATORS = "custom_camera_ring_indicators"

        fun isEnabled(context: Context): Boolean =
            Settings.Secure.getIntForUser(
                context.contentResolver, KEY_ENABLED, 0, UserHandle.USER_CURRENT
            ) == 1

        fun areIndicatorsEnabled(context: Context): Boolean =
            Settings.Secure.getIntForUser(
                context.contentResolver, KEY_INDICATORS, 1, UserHandle.USER_CURRENT
            ) == 1

        fun sync(context: Context) {
            val intent = Intent(context, BatteryRingService::class.java)
            if (isEnabled(context)) {
                runCatching { context.startService(intent) }
            } else {
                runCatching { context.stopService(intent) }
            }
        }
    }
}

class BatteryRingBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        BatteryRingService.sync(context)
    }
}

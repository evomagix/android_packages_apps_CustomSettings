/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.display

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * StandBy / Nightstand Mode OLED DreamService:
 * Large minimal clock, date, next alarm, live battery/watts, automatic red
 * night-vision tint (22:00–07:00), and subtle pixel drift every minute.
 */
class NightstandDreamService : DreamService() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var root: LinearLayout
    private lateinit var timeView: TextView
    private lateinit var dateView: TextView
    private lateinit var infoView: TextView
    private var batteryPct = 100
    private var chargingWatts = 0.0
    private var driftStep = 0

    private val tickTask = object : Runnable {
        override fun run() {
            refreshUi()
            val delay = 60_000L - (System.currentTimeMillis() % 60_000L)
            handler.postDelayed(this, delay.coerceIn(1000L, 60_000L))
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            if (level >= 0) batteryPct = (level * 100 / scale).coerceIn(0, 100)
            val mv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
            val bm = getSystemService(BatteryManager::class.java)
            val ua = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
            chargingWatts = if (mv > 0 && ua != Int.MIN_VALUE) {
                (abs(ua.toDouble()) * mv.toDouble()) / 1_000_000_000.0
            } else 0.0
            refreshUi()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        timeView = TextView(this).apply {
            textSize = 96f
            typeface = Typeface.create("sans-serif-thin", Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        dateView = TextView(this).apply {
            textSize = 22f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }
        infoView = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 0)
        }
        root.addView(timeView)
        root.addView(dateView)
        root.addView(infoView)
        setContentView(root)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        handler.post(tickTask)
    }

    override fun onDreamingStopped() {
        handler.removeCallbacks(tickTask)
        runCatching { unregisterReceiver(batteryReceiver) }
        super.onDreamingStopped()
    }

    private fun refreshUi() {
        val now = Date()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val nightRed = hour >= 22 || hour < 7
        val primaryColor = if (nightRed) Color.rgb(220, 48, 48) else Color.WHITE
        val secondaryColor = if (nightRed) Color.rgb(165, 38, 38) else Color.argb(190, 255, 255, 255)

        timeView.setTextColor(primaryColor)
        dateView.setTextColor(secondaryColor)
        infoView.setTextColor(secondaryColor)

        timeView.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEEE, d MMM", Locale.getDefault())
            .format(now)
            .replaceFirstChar { it.uppercase(Locale.getDefault()) }

        val alarm = runCatching {
            val next = getSystemService(AlarmManager::class.java)?.nextAlarmClock
            if (next != null) {
                "⏰ " + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(next.triggerTime))
            } else null
        }.getOrNull()

        val wattStr = if (chargingWatts >= 1.0) String.format(Locale.US, " • %.1f W", chargingWatts) else ""
        val batteryStr = "⚡ $batteryPct%$wattStr"
        infoView.text = listOfNotNull(batteryStr, alarm).joinToString("   |   ")

        // Subtle OLED burn-in prevention pixel drift
        driftStep = (driftStep + 1) % 12
        val dx = ((driftStep % 4) - 1.5f) * 8f
        val dy = ((driftStep / 4) - 1f) * 8f
        timeView.translationX = dx
        timeView.translationY = dy
        dateView.translationX = dx
        dateView.translationY = dy
    }
}

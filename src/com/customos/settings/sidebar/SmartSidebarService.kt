/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.sidebar

import android.app.ActivityOptions
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.os.UserHandle
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.customos.settings.R
import kotlin.math.abs

/**
 * Lightweight edge handle overlay that opens a compact floating quick-launcher
 * panel for launching CustomOS utility apps in freeform windowing mode.
 */
class SmartSidebarService : Service() {

    private var windowManager: WindowManager? = null
    private var handleView: View? = null
    private var handleParams: WindowManager.LayoutParams? = null
    private var panelView: View? = null

    private data class SidebarApp(
        val packageName: String,
        val fallbackLabelRes: Int,
    )

    private val sidebarApps = listOf(
        SidebarApp("com.customos.calc", R.string.custom_smart_sidebar_app_calc),
        SidebarApp("com.customos.notes", R.string.custom_smart_sidebar_app_notes),
        SidebarApp("com.customos.files", R.string.custom_smart_sidebar_app_files),
        SidebarApp("com.customos.music", R.string.custom_smart_sidebar_app_music),
    )

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isEnabled(this)) {
            teardown()
            stopSelf()
            return START_NOT_STICKY
        }
        ensureHandle()
        return START_STICKY
    }

    override fun onDestroy() {
        teardown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

    private fun ensureHandle() {
        if (handleView != null) return
        val wm = getSystemService(WindowManager::class.java) ?: return
        windowManager = wm

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        val container = FrameLayout(this).apply {
            setPadding(dp(10f), dp(8f), dp(2f), dp(8f))
            contentDescription = getString(R.string.custom_smart_sidebar_title)
        }
        val pill = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(4f).toFloat()
                setColor(Color.argb(175, 255, 255, 255))
                setStroke(dp(1f), Color.argb(90, 0, 0, 0))
            }
        }
        container.addView(
            pill,
            FrameLayout.LayoutParams(dp(5f), dp(58f), Gravity.END or Gravity.CENTER_VERTICAL)
        )

        val params = WindowManager.LayoutParams(
            dp(18f),
            dp(76f),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 0
            y = 0
            title = "CustomSmartSidebarHandle"
        }

        var downRawX = 0f
        var downRawY = 0f
        var startY = 0
        var draggingVertically = false
        var swipedInward = false

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startY = params.y
                    draggingVertically = false
                    swipedInward = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!draggingVertically && dx < -touchSlop && abs(dx) > abs(dy)) {
                        swipedInward = true
                    } else if (!swipedInward && abs(dy) > touchSlop) {
                        draggingVertically = true
                    }
                    if (draggingVertically) {
                        val maxOffset = resources.displayMetrics.heightPixels / 3
                        params.y = (startY + dy.toInt()).coerceIn(-maxOffset, maxOffset)
                        runCatching { wm.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (swipedInward || !draggingVertically) {
                        togglePanel()
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(container, params)
            handleView = container
            handleParams = params
        }
    }

    private fun togglePanel() {
        if (panelView != null) {
            hidePanel()
        } else {
            showPanel()
        }
    }

    private fun showPanel() {
        val wm = windowManager ?: getSystemService(WindowManager::class.java) ?: return
        if (panelView != null) return

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10f), dp(12f), dp(10f), dp(12f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(22f).toFloat()
                setColor(Color.argb(232, 24, 26, 32))
                setStroke(dp(1f), Color.argb(60, 255, 255, 255))
            }
            elevation = dp(8f).toFloat()
        }

        val pm = packageManager
        sidebarApps.forEachIndexed { index, app ->
            val appInfo = runCatching { pm.getApplicationInfo(app.packageName, 0) }.getOrNull()
            val label = appInfo?.loadLabel(pm)?.toString() ?: getString(app.fallbackLabelRes)
            val iconDrawable = appInfo?.let { runCatching { it.loadIcon(pm) }.getOrNull() }

            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(6f), dp(6f), dp(6f), dp(6f))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    hidePanel()
                    launchInFreeform(app.packageName)
                }
            }

            val iconView = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                if (iconDrawable != null) {
                    setImageDrawable(iconDrawable)
                } else {
                    setImageResource(R.drawable.ic_homepage_custom)
                }
            }
            item.addView(iconView, LinearLayout.LayoutParams(dp(40f), dp(40f)))

            val labelView = TextView(this).apply {
                text = label
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(3f), 0, 0)
            }
            item.addView(
                labelView,
                LinearLayout.LayoutParams(dp(60f), LinearLayout.LayoutParams.WRAP_CONTENT)
            )

            val itemLp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (index > 0) topMargin = dp(4f)
            }
            panel.addView(item, itemLp)
        }

        panel.setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) {
                hidePanel()
                true
            } else {
                false
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(14f)
            y = handleParams?.y ?: 0
            title = "CustomSmartSidebarPanel"
        }

        runCatching {
            wm.addView(panel, params)
            panelView = panel
        }
    }

    private fun hidePanel() {
        val view = panelView ?: return
        panelView = null
        runCatching {
            (windowManager ?: getSystemService(WindowManager::class.java))?.removeViewImmediate(view)
        }
    }

    private fun launchInFreeform(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)

        val launchedFreeform = runCatching {
            val options = ActivityOptions.makeBasic()
            val setWindowingMode = ActivityOptions::class.java.getMethod(
                "setLaunchWindowingMode",
                Int::class.javaPrimitiveType
            )
            setWindowingMode.invoke(options, WINDOWING_MODE_FREEFORM)

            val dm = resources.displayMetrics
            val width = (dm.widthPixels * 0.78f).toInt()
            val height = (dm.heightPixels * 0.56f).toInt()
            val left = (dm.widthPixels - width) / 2
            val top = (dm.heightPixels - height) / 2
            options.setLaunchBounds(Rect(left, top, left + width, top + height))

            startActivity(intent, options.toBundle())
            true
        }.getOrDefault(false)

        if (!launchedFreeform) {
            val fallback = packageManager.getLaunchIntentForPackage(packageName) ?: return
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { startActivity(fallback) }
        }
    }

    private fun teardown() {
        hidePanel()
        val view = handleView ?: return
        handleView = null
        handleParams = null
        runCatching {
            (windowManager ?: getSystemService(WindowManager::class.java))?.removeViewImmediate(view)
        }
    }

    companion object {
        const val KEY_ENABLED = "custom_smart_sidebar_enabled"
        private const val WINDOWING_MODE_FREEFORM = 5

        fun isEnabled(context: Context): Boolean =
            Settings.Secure.getIntForUser(
                context.contentResolver, KEY_ENABLED, 0, UserHandle.USER_CURRENT
            ) == 1

        fun sync(context: Context) {
            val intent = Intent(context, SmartSidebarService::class.java)
            if (isEnabled(context)) {
                runCatching { context.startService(intent) }
            } else {
                runCatching { context.stopService(intent) }
            }
        }
    }
}

class SmartSidebarBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        SmartSidebarService.sync(context)
    }
}

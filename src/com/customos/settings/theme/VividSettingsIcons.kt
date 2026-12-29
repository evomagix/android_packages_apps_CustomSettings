/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.theme

import android.content.Context
import android.content.res.Configuration
import android.os.UserHandle
import android.provider.Settings
import java.util.Locale
import kotlin.math.abs

object VividSettingsIcons {

    const val SETTING_KEY = "custom_settings_vivid_icons"

    const val STYLE_STOCK = 0
    const val STYLE_CIRCLE_VIVID = 1
    const val STYLE_ROUNDED_SQUARE = 2
    const val STYLE_CIRCLE_PASTEL = 3

    private const val COLOR_BLUE = 0xFF1A73E8.toInt()
    private const val COLOR_ORANGE = 0xFFFB8C00.toInt()
    private const val COLOR_MAGENTA = 0xFFE91E63.toInt()
    private const val COLOR_AMBER = 0xFFF9AB00.toInt()
    private const val COLOR_GREEN = 0xFF34A853.toInt()
    private const val COLOR_PURPLE = 0xFF9334E6.toInt()
    private const val COLOR_CYAN = 0xFF00ACC1.toInt()
    private const val COLOR_RED = 0xFFEA4335.toInt()

    private val PALETTE = intArrayOf(
        COLOR_BLUE, COLOR_ORANGE, COLOR_MAGENTA, COLOR_AMBER,
        COLOR_GREEN, COLOR_PURPLE, COLOR_CYAN, COLOR_RED
    )

    @JvmStatic
    fun getStyle(context: Context?): Int {
        if (context == null) return STYLE_STOCK
        val v = Settings.System.getIntForUser(
            context.contentResolver,
            SETTING_KEY,
            STYLE_STOCK,
            UserHandle.USER_CURRENT
        )
        return if (v in STYLE_STOCK..STYLE_CIRCLE_PASTEL) v else STYLE_STOCK
    }

    @JvmStatic
    fun colorForPreference(key: String?, fallbackIndex: Int): Int {
        if (key != null) {
            val k = key.lowercase(Locale.ROOT)
            if (k.contains("network") || k.contains("wifi") || k.contains("bluetooth")
                || k.contains("connected") || k.contains("sim") || k.contains("vpn")
                || k.contains("monet") || k.contains("theme") || k.contains("wallpaper")
            ) return COLOR_BLUE
            if (k.contains("display") || k.contains("bright") || k.contains("lock")
                || k.contains("screen") || k.contains("doze") || k.contains("night")
            ) return COLOR_ORANGE
            if (k.contains("sound") || k.contains("volume") || k.contains("vibrat")
                || k.contains("audio") || k.contains("ring") || k.contains("gesture")
                || k.contains("status") || k.contains("qs") || k.contains("quick")
            ) return COLOR_MAGENTA
            if (k.contains("notif") || k.contains("battery") || k.contains("power")
                || k.contains("charg") || k.contains("zen") || k.contains("mode")
            ) return COLOR_AMBER
            if (k.contains("app") || k.contains("storage") || k.contains("google")
                || k.contains("wellbeing") || k.contains("game") || k.contains("backup")
            ) return COLOR_GREEN
            if (k.contains("security") || k.contains("privacy") || k.contains("account")
                || k.contains("location") || k.contains("password") || k.contains("biometric")
                || k.contains("fingerprint") || k.contains("trust")
            ) return COLOR_PURPLE
            if (k.contains("accessib") || k.contains("system") || k.contains("language")
                || k.contains("date") || k.contains("update") || k.contains("developer")
            ) return COLOR_CYAN
            if (k.contains("safety") || k.contains("emerg") || k.contains("about")
                || k.contains("device_info") || k.contains("misc") || k.contains("reset")
            ) return COLOR_RED
            return PALETTE[abs(k.hashCode()) % PALETTE.size]
        }
        return PALETTE[abs(fallbackIndex) % PALETTE.size]
    }

    @JvmStatic
    fun monetSquareColors(context: Context, key: String?, fallbackIndex: Int): IntArray {
        val dark = (context.resources.configuration.uiMode
            and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val bucket = if (key != null) abs(key.hashCode()) % 3 else abs(fallbackIndex) % 3
        return when (bucket) {
            0 -> if (dark) {
                intArrayOf(
                    context.getColor(android.R.color.system_accent1_700),
                    context.getColor(android.R.color.system_accent1_100)
                )
            } else {
                intArrayOf(
                    context.getColor(android.R.color.system_accent1_100),
                    context.getColor(android.R.color.system_accent1_800)
                )
            }
            1 -> if (dark) {
                intArrayOf(
                    context.getColor(android.R.color.system_accent2_700),
                    context.getColor(android.R.color.system_accent2_100)
                )
            } else {
                intArrayOf(
                    context.getColor(android.R.color.system_accent2_100),
                    context.getColor(android.R.color.system_accent2_800)
                )
            }
            else -> if (dark) {
                intArrayOf(
                    context.getColor(android.R.color.system_accent3_700),
                    context.getColor(android.R.color.system_accent3_100)
                )
            } else {
                intArrayOf(
                    context.getColor(android.R.color.system_accent3_100),
                    context.getColor(android.R.color.system_accent3_800)
                )
            }
        }
    }
}

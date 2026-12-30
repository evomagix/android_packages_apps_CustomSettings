/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.theme

import android.content.Context
import android.os.UserHandle
import android.provider.Settings
import org.json.JSONObject
import kotlin.random.Random

/**
 * "Remix It" harmonic theme randomizer with full 1-tap Undo snapshot.
 */
internal object ThemeRemixHelper {

    data class ThemeSnapshot(
        val monetJson: String?,
        val amoledBlack: Int,
        val qsTileAnim: Int,
        val volumeStyle: String?,
        val screenOffAnim: Int,
    )

    private data class HarmonicPreset(
        val name: String,
        val seedColorHex: String,
        val themeStyle: String,
        val amoled: Boolean,
        val qsAnim: Int,
        val volStyle: String,
        val screenOffAnim: Int,
    )

    private val PRESETS = listOf(
        HarmonicPreset("Cobalt Glass", "2962FF", "EXPRESSIVE", true, 1, "5", 5),
        HarmonicPreset("Emerald Pulse", "00C853", "VIBRANT", true, 2, "2", 6),
        HarmonicPreset("Sunset Ember", "FF6D00", "EXPRESSIVE", false, 3, "4", 8),
        HarmonicPreset("Amethyst Neon", "AA00FF", "RAINBOW", true, 1, "3", 11),
        HarmonicPreset("Nordic Frost", "00B8D4", "TONAL_SPOT", false, 2, "5", 1),
        HarmonicPreset("Crimson OLED", "D50000", "VIBRANT", true, 1, "1", 3),
        HarmonicPreset("Matcha Calm", "689F38", "SPRITZ", false, 0, "0", 2),
        HarmonicPreset("Golden Hour", "FFD600", "FRUIT_SALAD", true, 3, "4", 9),
    )

    fun captureSnapshot(context: Context): ThemeSnapshot {
        val cr = context.contentResolver
        return ThemeSnapshot(
            monetJson = Settings.Secure.getStringForUser(
                cr, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, UserHandle.USER_CURRENT
            ),
            amoledBlack = Settings.Secure.getIntForUser(cr, "custom_monet_amoled_black", 0, UserHandle.USER_CURRENT),
            qsTileAnim = Settings.Secure.getIntForUser(cr, "custom_qs_tile_anim_style", 0, UserHandle.USER_CURRENT),
            volumeStyle = Settings.System.getStringForUser(cr, "custom_volume_styles", UserHandle.USER_CURRENT),
            screenOffAnim = Settings.System.getIntForUser(cr, "screen_off_animation", 0, UserHandle.USER_CURRENT),
        )
    }

    fun applyRandomRemix(context: Context): String {
        val preset = PRESETS[Random.nextInt(PRESETS.size)]
        val cr = context.contentResolver
        val curJson = Settings.Secure.getStringForUser(
            cr, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, UserHandle.USER_CURRENT
        )
        val obj = runCatching { if (!curJson.isNullOrBlank()) JSONObject(curJson) else JSONObject() }
            .getOrDefault(JSONObject())
        obj.put("android.theme.customization.system_palette", preset.seedColorHex)
        obj.put("android.theme.customization.accent_color", preset.seedColorHex)
        obj.put("android.theme.customization.color_source", "preset")
        obj.put("android.theme.customization.theme_style", preset.themeStyle)
        obj.put("_applied_timestamp", System.currentTimeMillis())

        Settings.Secure.putStringForUser(
            cr, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, obj.toString(), UserHandle.USER_CURRENT
        )
        val amoled = if (preset.amoled) 1 else 0
        Settings.Secure.putIntForUser(cr, "custom_monet_amoled_black", amoled, UserHandle.USER_CURRENT)
        Settings.Secure.putIntForUser(cr, "custom_amoled_black", amoled, UserHandle.USER_CURRENT)
        Settings.Secure.putIntForUser(cr, "custom_qs_tile_anim_style", preset.qsAnim, UserHandle.USER_CURRENT)
        Settings.System.putStringForUser(cr, "custom_volume_styles", preset.volStyle, UserHandle.USER_CURRENT)
        Settings.System.putIntForUser(cr, "screen_off_animation", preset.screenOffAnim, UserHandle.USER_CURRENT)
        return preset.name
    }

    fun restoreSnapshot(context: Context, snap: ThemeSnapshot) {
        val cr = context.contentResolver
        if (snap.monetJson != null) {
            Settings.Secure.putStringForUser(
                cr, Settings.Secure.THEME_CUSTOMIZATION_OVERLAY_PACKAGES, snap.monetJson, UserHandle.USER_CURRENT
            )
        }
        Settings.Secure.putIntForUser(cr, "custom_monet_amoled_black", snap.amoledBlack, UserHandle.USER_CURRENT)
        Settings.Secure.putIntForUser(cr, "custom_amoled_black", snap.amoledBlack, UserHandle.USER_CURRENT)
        Settings.Secure.putIntForUser(cr, "custom_qs_tile_anim_style", snap.qsTileAnim, UserHandle.USER_CURRENT)
        if (snap.volumeStyle != null) {
            Settings.System.putStringForUser(cr, "custom_volume_styles", snap.volumeStyle, UserHandle.USER_CURRENT)
        }
        Settings.System.putIntForUser(cr, "screen_off_animation", snap.screenOffAnim, UserHandle.USER_CURRENT)
    }
}

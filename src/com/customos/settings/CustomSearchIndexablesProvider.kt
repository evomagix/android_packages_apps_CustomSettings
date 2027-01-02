/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings

import android.database.Cursor
import android.database.MatrixCursor
import android.provider.SearchIndexablesContract
import android.provider.SearchIndexablesProvider
import com.customos.settings.applock.AppLockSettings
import com.customos.settings.audio.HapticRemixSettings
import com.customos.settings.automation.AppAutomationSettings
import com.customos.settings.automation.SleepModeSettings
import com.customos.settings.autostart.AutostartSettings
import com.customos.settings.display.PerAppRefreshRateSettings
import com.customos.settings.firewall.NetworkFirewallSettings
import com.customos.settings.gamemode.GameModeSettings
import com.customos.settings.network.HotspotClientManagerSettings
import com.customos.settings.network.NetworkSpeedTestSettings
import com.customos.settings.nirvana.NirvanaModeSettings
import com.customos.settings.obscura.ObscuraAppSettings
import com.customos.settings.power.WakelockAlarmBlockerSettings
import com.customos.settings.privacy.ClipboardAutoClearFragment
import com.customos.settings.privacy.HideDevOptionsSettings
import com.customos.settings.privacy.ParentalControlSettings
import com.customos.settings.privacy.WorkProfileSettings
import com.customos.settings.spoof.SpoofingSettings
import com.customos.settings.thermal.ThermalProfilesSettings
import java.util.Locale

/**
 * Exposes CustomOS enhancement categories and dedicated sub-screens to Android's global
 * Settings search index.
 */
class CustomSearchIndexablesProvider : SearchIndexablesProvider() {

    override fun onCreate(): Boolean = true

    override fun queryXmlResources(projection: Array<String>?): Cursor =
        MatrixCursor(SearchIndexablesContract.INDEXABLES_XML_RES_COLUMNS)

    override fun queryNonIndexableKeys(projection: Array<String>?): Cursor =
        MatrixCursor(SearchIndexablesContract.NON_INDEXABLES_KEYS_COLUMNS)

    override fun queryRawData(projection: Array<String>?): Cursor {
        val cursor = MatrixCursor(SearchIndexablesContract.INDEXABLES_RAW_COLUMNS)
        val ctx = context ?: return cursor
        val isEs = Locale.getDefault().language.equals("es", ignoreCase = true)
        val rootTitle = ctx.getString(R.string.custom_enhancements_title)
        val pkgName = ctx.packageName
        val activityClass = CustomSettingsActivity::class.java.name

        fun addEntry(
            key: String,
            title: String,
            summary: String,
            keywords: String,
            action: String = CustomSettingsActivity.ACTION_CUSTOM_ENHANCEMENTS,
            screenTitle: String = rootTitle,
            rank: Int = 1,
        ) {
            val row = arrayOfNulls<Any>(SearchIndexablesContract.INDEXABLES_RAW_COLUMNS.size)
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_RANK] = rank
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_TITLE] = title
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_SUMMARY_ON] = summary
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_SUMMARY_OFF] = summary
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_KEYWORDS] = keywords
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_SCREEN_TITLE] = screenTitle
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_CLASS_NAME] = activityClass
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_ICON_RESID] = R.drawable.ic_homepage_custom
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_INTENT_ACTION] = action
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_INTENT_TARGET_PACKAGE] = pkgName
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_INTENT_TARGET_CLASS] = activityClass
            row[SearchIndexablesContract.COLUMN_INDEX_RAW_KEY] = key
            cursor.addRow(row)
        }

        // Hub root entry
        addEntry(
            key = "customos_hub",
            title = rootTitle,
            summary = if (isEs) "Centro de personalización de CustomOS" else "CustomOS customization hub",
            keywords = "customos, enhancements, customization, personalizacion, tweaks, ajustes",
            rank = 0,
        )

        // All 8 top-level EnhancementCategory sections
        for (cat in EnhancementCategory.entries) {
            addEntry(
                key = "${KEY_CATEGORY_PREFIX}${cat.name}",
                title = if (isEs) cat.labelEs else cat.labelEn,
                summary = if (isEs) cat.descEs else cat.descEn,
                keywords = categoryKeywords(cat),
            )
        }

        // Dedicated sub-screens (direct intent actions or fragment-key routed)
        addEntry(
            key = MonetSettings::class.java.name,
            title = ctx.getString(R.string.monet_engine_title),
            summary = ctx.getString(R.string.monet_engine_summary),
            keywords = "monet, theme, color, chroma, luminance, accent, palette, tema, colores",
            action = CustomSettingsActivity.ACTION_MONET_SETTINGS,
        )
        addEntry(
            key = AppLockSettings::class.java.name,
            title = ctx.getString(R.string.custom_app_lock_title),
            summary = ctx.getString(R.string.custom_app_lock_summary),
            keywords = "applock, lock, biometric, fingerprint, privacy, bloqueo, huella, privacidad",
            action = CustomSettingsActivity.ACTION_APP_LOCK_SETTINGS,
        )
        addEntry(
            key = GameModeSettings::class.java.name,
            title = ctx.getString(R.string.custom_gamemode_title),
            summary = ctx.getString(R.string.custom_gamemode_row_summary),
            keywords = "game, gamemode, gaming, 120hz, performance, juegos, rendimiento",
        )
        addEntry(
            key = NirvanaModeSettings::class.java.name,
            title = ctx.getString(R.string.nirvana_mode_title),
            summary = ctx.getString(R.string.nirvana_mode_summary),
            keywords = "nirvana, focus, digital wellbeing, suspend, concentracion, distracciones",
            action = CustomSettingsActivity.ACTION_NIRVANA_MODE_SETTINGS,
        )
        addEntry(
            key = SleepModeSettings::class.java.name,
            title = ctx.getString(R.string.custom_sleep_mode_title),
            summary = ctx.getString(R.string.custom_sleep_mode_summary),
            keywords = "sleep, night, bedtime, schedule, sueno, nocturno",
            action = CustomSettingsActivity.ACTION_SLEEP_MODE_SETTINGS,
        )
        addEntry(
            key = AppAutomationSettings::class.java.name,
            title = ctx.getString(R.string.custom_app_auto_title),
            summary = ctx.getString(R.string.custom_app_auto_row_summary),
            keywords = "automation, rules, per-app, automatizacion, reglas",
            action = CustomSettingsActivity.ACTION_APP_AUTOMATION_SETTINGS,
        )
        addEntry(
            key = SpoofingSettings::class.java.name,
            title = ctx.getString(R.string.custom_spoofing_title),
            summary = if (isEs) "Play Integrity, TrickyStore, keybox y GameProps" else "Play Integrity, TrickyStore, keybox & GameProps",
            keywords = "spoof, play integrity, pif, keybox, pixel props, banking, suplantacion",
            action = CustomSettingsActivity.ACTION_SPOOFING_SETTINGS,
        )
        addEntry(
            key = ObscuraAppSettings::class.java.name,
            title = ctx.getString(R.string.obscura_title),
            summary = ctx.getString(R.string.obscura_summary),
            keywords = "obscura, privacy, hide, fake data, contacts, location, privacidad",
            action = CustomSettingsActivity.ACTION_OBSCURA_SETTINGS,
        )
        addEntry(
            key = NetworkSpeedTestSettings::class.java.name,
            title = ctx.getString(R.string.custom_speed_test_title),
            summary = if (isEs) "Prueba de velocidad de red integrada" else "Built-in network speed test",
            keywords = "speed test, network, bandwidth, ping, velocidad, red",
            action = CustomSettingsActivity.ACTION_NETWORK_SPEED_TEST,
        )
        addEntry(
            key = ClipboardAutoClearFragment::class.java.name,
            title = ctx.getString(R.string.clipboard_auto_clear_title),
            summary = if (isEs) "Borra el portapapeles automáticamente tras un tiempo" else "Automatically clear clipboard after a timeout",
            keywords = "clipboard, auto clear, privacy, portapapeles",
            action = CustomSettingsActivity.ACTION_CLIPBOARD_AUTO_CLEAR,
        )
        addEntry(
            key = NetworkFirewallSettings::class.java.name,
            title = ctx.getString(R.string.custom_firewall_row_title),
            summary = ctx.getString(R.string.custom_firewall_row_summary),
            keywords = "firewall, network, wifi, mobile data, vpn, cortafuegos, red",
        )
        addEntry(
            key = ThermalProfilesSettings::class.java.name,
            title = ctx.getString(R.string.custom_thermal_row_title),
            summary = ctx.getString(R.string.custom_thermal_row_summary),
            keywords = "thermal, profiles, temperature, performance, termico, perfiles",
        )
        addEntry(
            key = PerAppRefreshRateSettings::class.java.name,
            title = ctx.getString(R.string.custom_per_app_refresh_title),
            summary = if (isEs) "Fija 60 Hz, 120 Hz o Automático para cada app" else "Set 60 Hz, 120 Hz, or Auto refresh rate per app",
            keywords = "refresh rate, hz, 60hz, 120hz, display, tasa de refresco",
        )
        addEntry(
            key = WakelockAlarmBlockerSettings::class.java.name,
            title = ctx.getString(R.string.custom_wakelock_alarm_blocker_title),
            summary = if (isEs) "Bloquea wakelocks parciales y alarmas abusivas" else "Block abusive partial wakelocks and background alarms",
            keywords = "wakelock, alarm, blocker, battery, power, bateria",
        )
        addEntry(
            key = AutostartSettings::class.java.name,
            title = ctx.getString(R.string.custom_autostart_title),
            summary = ctx.getString(R.string.custom_autostart_row_summary),
            keywords = "autostart, boot, startup, inicio automatico",
        )
        addEntry(
            key = HotspotClientManagerSettings::class.java.name,
            title = ctx.getString(R.string.custom_hotspot_clients_title),
            summary = if (isEs) "Gestiona clientes conectados al punto de acceso" else "Manage connected hotspot clients and limits",
            keywords = "hotspot, tethering, wifi, clients, punto de acceso",
        )
        addEntry(
            key = HapticRemixSettings::class.java.name,
            title = ctx.getString(R.string.custom_haptic_remix_title),
            summary = if (isEs) "Personaliza la vibración háptica por aplicación" else "Customize haptic vibration per application",
            keywords = "haptic, vibration, remix, vibracion",
        )
        addEntry(
            key = ParentalControlSettings::class.java.name,
            title = ctx.getString(R.string.custom_parental_control_title),
            summary = if (isEs) "Horarios y cuotas locales de uso de apps" else "Local app usage schedules and quotas",
            keywords = "parental, control, quota, kids, control parental",
        )
        addEntry(
            key = WorkProfileSettings::class.java.name,
            title = ctx.getString(R.string.custom_work_profile_title),
            summary = if (isEs) "Perfil de trabajo y aplicaciones duales" else "Work profile and dual apps",
            keywords = "work profile, dual apps, clone, perfil de trabajo, apps duales",
        )
        addEntry(
            key = HideDevOptionsSettings::class.java.name,
            title = ctx.getString(R.string.custom_hide_dev_options_title),
            summary = ctx.getString(R.string.custom_hide_dev_options_summary),
            keywords = "hide developer options, adb, usb debugging, ocultar desarrollador, depuracion, banking",
        )

        return cursor
    }

    private fun categoryKeywords(cat: EnhancementCategory): String = when (cat) {
        EnhancementCategory.QS ->
            "quick settings, qs, tiles, blur, brightness, dynamic bar, header, panel rapido"
        EnhancementCategory.STATUS_BAR ->
            "status bar, clock, battery, logo, traffic, wifi, signal, lyrics, letras, barra de estado, reloj"
        EnhancementCategory.LOCK ->
            "lockscreen, edge light, pulse, fft, udfps, fingerprint, depth wallpaper, pin, bloqueo"
        EnhancementCategory.LOOK ->
            "theme, monet, fonts, ttf, otf, icons, volume panel, audio, freeflow, elixir, mist, tema"
        EnhancementCategory.NOTIFICATIONS ->
            "notifications, heads up, liquid drop, glass, anti spam, notificaciones"
        EnhancementCategory.GESTURES ->
            "gestures, buttons, three finger, screenshot, torch, pill, quick tap, toque rapido, columbus, shake, agitar, gestos, botones"
        EnhancementCategory.PRIVACY ->
            "privacy, app lock, firewall, usb, sensors, clipboard, spoof, obscura, hide developer options, adb, privacidad"
        EnhancementCategory.SYSTEM ->
            "system, power, battery, game mode, thermal, smart pixels, bypass charging, backup, json, nirvana, sistema"
    }

    companion object {
        const val KEY_CATEGORY_PREFIX = "category_"
    }
}

/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import com.android.settingslib.collapsingtoolbar.CollapsingToolbarBaseActivity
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
import com.customos.settings.nirvana.NirvanaStatsFragment
import com.customos.settings.obscura.ObscuraAppSettings
import com.customos.settings.power.WakelockAlarmBlockerSettings
import com.customos.settings.privacy.ClipboardAccessSettings
import com.customos.settings.privacy.ClipboardAutoClearFragment
import com.customos.settings.privacy.HideDevOptionsSettings
import com.customos.settings.privacy.ParentalControlSettings
import com.customos.settings.privacy.WorkProfileSettings
import com.customos.settings.spoof.SpoofingSettings
import com.customos.settings.thermal.ThermalProfilesSettings

open class CustomSettingsActivity : CollapsingToolbarBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.custom_fragment_host)

        val titleRes = intent.getIntExtra(EXTRA_TITLE_RES, 0)
        if (titleRes != 0) {
            setTitle(titleRes)
        } else {
            val defaultTitle = resolveTitleForIntent(intent)
            if (defaultTitle != 0) setTitle(defaultTitle)
        }

        if (savedInstanceState == null) {
            val fragment = resolveFragment(intent)
            supportFragmentManager.beginTransaction()
                .replace(R.id.custom_fragment_container, fragment)
                .commit()
        }
    }

    override fun onNavigateUp(): Boolean {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
            return true
        }
        if (onBackPressedDispatcher.hasEnabledCallbacks()) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        finishAfterTransition()
        return true
    }

    private fun resolveFragment(intent: Intent?): Fragment {
        val destination = intent?.getStringExtra(EXTRA_DESTINATION)
        if (!destination.isNullOrBlank()) {
            return createFragmentByName(destination)
        }
        val searchKey = intent?.getStringExtra(EXTRA_FRAGMENT_ARG_KEY)
        if (!searchKey.isNullOrBlank()) {
            if (searchKey.startsWith(CustomSearchIndexablesProvider.KEY_CATEGORY_PREFIX)) {
                val categoryName = searchKey.removePrefix(CustomSearchIndexablesProvider.KEY_CATEGORY_PREFIX)
                return CustomEnhancements.newInstance(categoryName)
            }
            if (searchKey.startsWith("com.customos.settings.")) {
                return createFragmentByName(searchKey)
            }
        }
        return when (intent?.action) {
            ACTION_MONET_SETTINGS -> MonetSettings()
            ACTION_NETWORK_SPEED_TEST -> NetworkSpeedTestSettings()
            ACTION_CLIPBOARD_AUTO_CLEAR -> ClipboardAutoClearFragment()
            ACTION_OBSCURA_SETTINGS -> ObscuraAppSettings()
            ACTION_SPOOFING_SETTINGS -> SpoofingSettings()
            ACTION_APP_LOCK_SETTINGS -> AppLockSettings()
            ACTION_SLEEP_MODE_SETTINGS -> SleepModeSettings()
            ACTION_APP_AUTOMATION_SETTINGS -> AppAutomationSettings()
            ACTION_NIRVANA_MODE_SETTINGS -> NirvanaModeSettings()
            else -> CustomEnhancements()
        }
    }

    private fun resolveTitleForIntent(intent: Intent?): Int {
        val searchKey = intent?.getStringExtra(EXTRA_FRAGMENT_ARG_KEY)
        if (!searchKey.isNullOrBlank()) {
            resolveTitleForFragmentName(searchKey)?.let { return it }
        }
        return resolveTitleForAction(intent?.action)
    }

    private fun resolveTitleForFragmentName(name: String): Int? = when (name) {
        MonetSettings::class.java.name -> R.string.monet_engine_title
        ObscuraAppSettings::class.java.name -> R.string.obscura_title
        AppLockSettings::class.java.name -> R.string.custom_app_lock_title
        NetworkFirewallSettings::class.java.name -> R.string.custom_firewall_row_title
        ThermalProfilesSettings::class.java.name -> R.string.custom_thermal_row_title
        AppAutomationSettings::class.java.name -> R.string.custom_app_auto_title
        SleepModeSettings::class.java.name -> R.string.custom_sleep_mode_title
        NetworkSpeedTestSettings::class.java.name -> R.string.custom_speed_test_title
        HotspotClientManagerSettings::class.java.name -> R.string.custom_hotspot_clients_title
        PerAppRefreshRateSettings::class.java.name -> R.string.custom_per_app_refresh_title
        WakelockAlarmBlockerSettings::class.java.name -> R.string.custom_wakelock_alarm_blocker_title
        AutostartSettings::class.java.name -> R.string.custom_autostart_title
        GameModeSettings::class.java.name -> R.string.custom_gamemode_title
        HapticRemixSettings::class.java.name -> R.string.custom_haptic_remix_title
        ClipboardAutoClearFragment::class.java.name -> R.string.clipboard_auto_clear_title
        HideDevOptionsSettings::class.java.name -> R.string.custom_hide_dev_options_title
        ParentalControlSettings::class.java.name -> R.string.custom_parental_control_title
        WorkProfileSettings::class.java.name -> R.string.custom_work_profile_title
        NirvanaModeSettings::class.java.name -> R.string.nirvana_mode_title
        SpoofingSettings::class.java.name -> R.string.custom_spoofing_title
        else -> null
    }

    private fun resolveTitleForAction(action: String?): Int = when (action) {
        ACTION_MONET_SETTINGS -> R.string.monet_engine_title
        ACTION_NETWORK_SPEED_TEST -> R.string.custom_speed_test_title
        ACTION_CLIPBOARD_AUTO_CLEAR -> R.string.clipboard_auto_clear_title
        ACTION_OBSCURA_SETTINGS -> R.string.obscura_title
        ACTION_SPOOFING_SETTINGS -> R.string.custom_spoofing_title
        ACTION_APP_LOCK_SETTINGS -> R.string.custom_app_lock_title
        ACTION_SLEEP_MODE_SETTINGS -> R.string.custom_sleep_mode_title
        ACTION_APP_AUTOMATION_SETTINGS -> R.string.custom_app_auto_title
        ACTION_NIRVANA_MODE_SETTINGS -> R.string.nirvana_mode_title
        else -> R.string.custom_enhancements_title
    }

    private fun createFragmentByName(name: String): Fragment = when (name) {
        CustomEnhancements::class.java.name -> CustomEnhancements()
        MonetSettings::class.java.name -> MonetSettings()
        ObscuraAppSettings::class.java.name -> ObscuraAppSettings()
        AppLockSettings::class.java.name -> AppLockSettings()
        NetworkFirewallSettings::class.java.name -> NetworkFirewallSettings()
        ThermalProfilesSettings::class.java.name -> ThermalProfilesSettings()
        AppAutomationSettings::class.java.name -> AppAutomationSettings()
        SleepModeSettings::class.java.name -> SleepModeSettings()
        NetworkSpeedTestSettings::class.java.name -> NetworkSpeedTestSettings()
        HotspotClientManagerSettings::class.java.name -> HotspotClientManagerSettings()
        PerAppRefreshRateSettings::class.java.name -> PerAppRefreshRateSettings()
        WakelockAlarmBlockerSettings::class.java.name -> WakelockAlarmBlockerSettings()
        AutostartSettings::class.java.name -> AutostartSettings()
        GameModeSettings::class.java.name -> GameModeSettings()
        HapticRemixSettings::class.java.name -> HapticRemixSettings()
        ClipboardAccessSettings::class.java.name -> ClipboardAccessSettings()
        ClipboardAutoClearFragment::class.java.name -> ClipboardAutoClearFragment()
        HideDevOptionsSettings::class.java.name -> HideDevOptionsSettings()
        ParentalControlSettings::class.java.name -> ParentalControlSettings()
        WorkProfileSettings::class.java.name -> WorkProfileSettings()
        NirvanaModeSettings::class.java.name -> NirvanaModeSettings()
        NirvanaStatsFragment::class.java.name -> NirvanaStatsFragment()
        SpoofingSettings::class.java.name -> SpoofingSettings()
        else -> CustomEnhancements()
    }

    companion object {
        const val EXTRA_DESTINATION = "com.customos.settings.EXTRA_DESTINATION"
        const val EXTRA_TITLE_RES = "com.customos.settings.EXTRA_TITLE_RES"
        const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"

        const val ACTION_CUSTOM_ENHANCEMENTS = "org.custom.settings.CUSTOM_ENHANCEMENTS"
        const val ACTION_MONET_SETTINGS = "org.custom.settings.MONET_SETTINGS"
        const val ACTION_NETWORK_SPEED_TEST = "org.custom.settings.NETWORK_SPEED_TEST"
        const val ACTION_CLIPBOARD_AUTO_CLEAR = "org.custom.settings.CLIPBOARD_AUTO_CLEAR"
        const val ACTION_OBSCURA_SETTINGS = "org.custom.settings.OBSCURA_SETTINGS"
        const val ACTION_SPOOFING_SETTINGS = "org.custom.settings.SPOOFING_SETTINGS"
        const val ACTION_APP_LOCK_SETTINGS = "org.custom.settings.APP_LOCK_SETTINGS"
        const val ACTION_SLEEP_MODE_SETTINGS = "org.custom.settings.SLEEP_MODE_SETTINGS"
        const val ACTION_APP_AUTOMATION_SETTINGS = "org.custom.settings.APP_AUTOMATION_SETTINGS"
        const val ACTION_NIRVANA_MODE_SETTINGS = "org.custom.settings.NIRVANA_MODE_SETTINGS"
    }
}

class CustomSubScreenActivity : CustomSettingsActivity()

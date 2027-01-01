/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.battery

import android.database.ContentObserver
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.customos.settings.R

/**
 * Quick Settings tile to toggle Bypass Charging (`custom_bypass_charging`).
 */
class BypassChargingTileService : TileService() {

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshTile()
        }
    }

    private var observerRegistered = false

    override fun onStartListening() {
        super.onStartListening()
        if (!observerRegistered) {
            contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(KEY_BYPASS_CHARGING),
                false,
                observer,
                UserHandle.USER_CURRENT,
            )
            observerRegistered = true
        }
        refreshTile()
    }

    override fun onStopListening() {
        if (observerRegistered) {
            contentResolver.unregisterContentObserver(observer)
            observerRegistered = false
        }
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val cur = isBypassChargingEnabled()
        Settings.Secure.putIntForUser(
            contentResolver,
            KEY_BYPASS_CHARGING,
            if (cur) 0 else 1,
            UserHandle.USER_CURRENT,
        )
        refreshTile()
    }

    private fun isBypassChargingEnabled(): Boolean =
        Settings.Secure.getIntForUser(
            contentResolver,
            KEY_BYPASS_CHARGING,
            0,
            UserHandle.USER_CURRENT,
        ) == 1

    private fun getBatteryLevel(): Int {
        val bm = getSystemService(BatteryManager::class.java) ?: return -1
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val active = isBypassChargingEnabled()
        tile.label = getString(R.string.qs_bypass_charging_label)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (active) {
            val pct = getBatteryLevel()
            if (pct in 0..100) {
                getString(R.string.qs_bypass_charging_subtitle_on, pct)
            } else {
                getString(R.string.qs_bypass_charging_on)
            }
        } else {
            getString(R.string.qs_bypass_charging_off)
        }
        tile.updateTile()
    }

    companion object {
        private const val KEY_BYPASS_CHARGING = "custom_bypass_charging"
    }
}

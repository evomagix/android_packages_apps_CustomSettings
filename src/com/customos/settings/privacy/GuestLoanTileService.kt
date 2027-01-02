/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.privacy

import android.app.NotificationManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.customos.settings.R

/**
 * Quick Settings tile for "Loan / Guest App Pin" mode.
 * Toggles Do Not Disturb (INTERRUPTION_FILTER_ALARMS) to suppress heads-up
 * SMS/OTP notifications while loaning the phone, and records state in
 * Settings.Secure "custom_guest_loan_active".
 */
class GuestLoanTileService : TileService() {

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
                Settings.Secure.getUriFor(KEY_GUEST_LOAN_ACTIVE),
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
        val currentlyActive = isGuestLoanActive()
        val nextActive = !currentlyActive
        val nm = getSystemService(NotificationManager::class.java)

        if (nextActive) {
            val prevFilter = nm?.currentInterruptionFilter
                ?: NotificationManager.INTERRUPTION_FILTER_ALL
            Settings.Secure.putIntForUser(
                contentResolver,
                KEY_PREV_INTERRUPTION_FILTER,
                prevFilter,
                UserHandle.USER_CURRENT,
            )
            runCatching {
                nm?.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            }
            Settings.Secure.putIntForUser(
                contentResolver,
                KEY_GUEST_LOAN_ACTIVE,
                1,
                UserHandle.USER_CURRENT,
            )
        } else {
            val savedFilter = Settings.Secure.getIntForUser(
                contentResolver,
                KEY_PREV_INTERRUPTION_FILTER,
                NotificationManager.INTERRUPTION_FILTER_ALL,
                UserHandle.USER_CURRENT,
            )
            val restoreFilter = if (
                savedFilter == NotificationManager.INTERRUPTION_FILTER_UNKNOWN ||
                savedFilter == NotificationManager.INTERRUPTION_FILTER_ALARMS
            ) {
                NotificationManager.INTERRUPTION_FILTER_ALL
            } else {
                savedFilter
            }
            runCatching {
                nm?.setInterruptionFilter(restoreFilter)
            }
            Settings.Secure.putIntForUser(
                contentResolver,
                KEY_GUEST_LOAN_ACTIVE,
                0,
                UserHandle.USER_CURRENT,
            )
        }
        refreshTile()
    }

    private fun isGuestLoanActive(): Boolean =
        Settings.Secure.getIntForUser(
            contentResolver,
            KEY_GUEST_LOAN_ACTIVE,
            0,
            UserHandle.USER_CURRENT,
        ) == 1

    private fun refreshTile() {
        val tile = qsTile ?: return
        val active = isGuestLoanActive()
        tile.label = getString(R.string.qs_guest_loan_label)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(
            if (active) R.string.qs_guest_loan_on else R.string.qs_guest_loan_off
        )
        tile.updateTile()
    }

    companion object {
        const val KEY_GUEST_LOAN_ACTIVE = "custom_guest_loan_active"
        private const val KEY_PREV_INTERRUPTION_FILTER = "custom_guest_loan_prev_dnd"
    }
}

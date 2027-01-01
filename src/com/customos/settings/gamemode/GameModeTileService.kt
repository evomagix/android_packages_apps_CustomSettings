/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.gamemode

import android.os.UserHandle
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.customos.settings.R

/**
 * Quick Settings tile to toggle CustomOS Game Mode (`custom_game_mode_enabled`).
 */
class GameModeTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val cur = isGameModeEnabled()
        Settings.Secure.putIntForUser(
            contentResolver,
            KEY_GAME_MODE_ENABLED,
            if (cur) 0 else 1,
            UserHandle.USER_CURRENT,
        )
        refreshTile()
    }

    private fun isGameModeEnabled(): Boolean =
        Settings.Secure.getIntForUser(
            contentResolver,
            KEY_GAME_MODE_ENABLED,
            1,
            UserHandle.USER_CURRENT,
        ) == 1

    private fun refreshTile() {
        val tile = qsTile ?: return
        val active = isGameModeEnabled()
        tile.label = getString(R.string.custom_gamemode_title)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (active) {
            getString(R.string.custom_qs_gamemode_on)
        } else {
            getString(R.string.custom_qs_gamemode_off)
        }
        tile.updateTile()
    }

    companion object {
        private const val KEY_GAME_MODE_ENABLED = "custom_game_mode_enabled"
    }
}

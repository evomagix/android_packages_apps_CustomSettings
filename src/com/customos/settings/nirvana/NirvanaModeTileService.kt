/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.nirvana

import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.customos.settings.R
import java.util.concurrent.Executors

/**
 * Quick Settings tile to toggle Nirvana Mode (app suspension focus mode).
 */
class NirvanaModeTileService : TileService() {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        executor.execute {
            val utils = NirvanaModeUtils(this)
            val currentlyActive = utils.isNirvanaModeActive()
            val newState = !currentlyActive
            if (!newState && utils.isScheduleEnabled() && utils.shouldScheduleBeActive()) {
                utils.setScheduleEnabled(false)
                utils.cancelAlarms()
            }
            utils.setNirvanaModeActive(newState)
            mainHandler.post { refreshTile() }
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val utils = NirvanaModeUtils(this)
        val active = utils.isNirvanaModeActive()
        val appCount = utils.getSelectedApps().size
        tile.label = getString(R.string.nirvana_mode_title)
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (active && appCount > 0) {
            getString(R.string.custom_qs_nirvana_active_subtitle, appCount)
        } else {
            null
        }
        tile.updateTile()
    }
}

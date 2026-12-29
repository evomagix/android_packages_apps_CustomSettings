/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent

object CustomSubScreenLauncher {

    fun launch(context: Context, destination: String, titleRes: Int = 0) {
        if (destination.startsWith("com.android.settings.")) {
            val settingsIntent = Intent().apply {
                component = ComponentName("com.android.settings", "com.android.settings.SubSettings")
                putExtra(":settings:show_fragment", destination)
                if (titleRes != 0) {
                    putExtra(":settings:show_fragment_title", context.getString(titleRes))
                }
            }
            runCatching { context.startActivity(settingsIntent) }
            return
        }
        val intent = Intent(context, CustomSubScreenActivity::class.java).apply {
            putExtra(CustomSettingsActivity.EXTRA_DESTINATION, destination)
            if (titleRes != 0) {
                putExtra(CustomSettingsActivity.EXTRA_TITLE_RES, titleRes)
            }
        }
        context.startActivity(intent)
    }
}

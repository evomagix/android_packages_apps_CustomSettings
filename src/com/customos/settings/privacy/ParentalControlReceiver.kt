/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.privacy

import android.app.AlarmManager
import android.app.AppGlobals
import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.SuspendDialogInfo
import android.os.SystemClock
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import java.util.Calendar

class ParentalControlReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == ACTION_ENFORCE_PARENTAL) {
            enforcePolicy(context)
        }
    }

    companion object {
        private const val TAG = "CustomParental"
        const val ACTION_ENFORCE_PARENTAL = "com.customos.settings.action.ENFORCE_PARENTAL"

        const val KEY_ENABLED = "custom_parental_enabled"
        const val KEY_PIN_HASH = "custom_parental_pin_hash"
        const val KEY_BLOCKED_APPS = "custom_parental_blocked_apps"
        const val KEY_DAILY_LIMIT_MIN = "custom_parental_daily_limit_min"
        const val KEY_BEDTIME_ENABLED = "custom_parental_bedtime_enabled"
        const val KEY_BEDTIME_START_H = "custom_parental_bedtime_start_h"
        const val KEY_BEDTIME_END_H = "custom_parental_bedtime_end_h"
        const val KEY_FAMILY_DNS = "custom_parental_family_dns"

        private const val CHECK_INTERVAL_MS = 5 * 60_000L

        fun getBlockedPackages(context: Context): Set<String> {
            val raw = Settings.Secure.getStringForUser(
                context.contentResolver, KEY_BLOCKED_APPS, UserHandle.USER_CURRENT
            ).orEmpty()
            return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }

        fun enforcePolicy(context: Context) {
            val cr = context.contentResolver
            val userId = UserHandle.myUserId()
            val enabled = Settings.Secure.getIntForUser(cr, KEY_ENABLED, 0, UserHandle.USER_CURRENT) == 1
            val pkgs = getBlockedPackages(context)

            if (!enabled) {
                cancelAlarm(context)
                if (pkgs.isNotEmpty()) {
                    setSuspended(context, pkgs.toTypedArray(), false, userId)
                }
                return
            }

            val bedtimeEnabled = Settings.Secure.getIntForUser(cr, KEY_BEDTIME_ENABLED, 0, UserHandle.USER_CURRENT) == 1
            val startH = Settings.Secure.getIntForUser(cr, KEY_BEDTIME_START_H, 22, UserHandle.USER_CURRENT)
            val endH = Settings.Secure.getIntForUser(cr, KEY_BEDTIME_END_H, 7, UserHandle.USER_CURRENT)
            val dailyLimitMin = Settings.Secure.getIntForUser(cr, KEY_DAILY_LIMIT_MIN, 0, UserHandle.USER_CURRENT)

            val inBedtime = bedtimeEnabled && isWithinBedtime(startH, endH)
            val quotaExceeded = dailyLimitMin > 0 && getTodayUsageMinutes(context, pkgs) >= dailyLimitMin

            // Suspend apps immediately when Parental Control is enabled without schedule/quota (always-block)
            // OR when inside bedtime OR daily screen-time quota has been exceeded.
            val shouldSuspend = (!bedtimeEnabled && dailyLimitMin == 0) || inBedtime || quotaExceeded
            if (pkgs.isNotEmpty()) {
                setSuspended(context, pkgs.toTypedArray(), shouldSuspend, userId)
            }

            if (bedtimeEnabled || dailyLimitMin > 0) {
                scheduleNextCheck(context)
            } else {
                cancelAlarm(context)
            }
        }

        private fun isWithinBedtime(startHour: Int, endHour: Int): Boolean {
            val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return if (startHour == endHour) {
                false
            } else if (startHour < endHour) {
                nowHour in startHour until endHour
            } else {
                nowHour >= startHour || nowHour < endHour
            }
        }

        fun getTodayUsageMinutes(context: Context, pkgs: Set<String>): Int {
            if (pkgs.isEmpty()) return 0
            return runCatching {
                val usm = context.getSystemService(UsageStatsManager::class.java) ?: return 0
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    cal.timeInMillis,
                    System.currentTimeMillis()
                ) ?: return 0
                var totalMs = 0L
                for (u in stats) {
                    if (u.packageName in pkgs) {
                        totalMs += u.totalTimeInForeground
                    }
                }
                (totalMs / 60_000L).toInt()
            }.getOrDefault(0)
        }

        private fun setSuspended(context: Context, pkgs: Array<String>, suspend: Boolean, userId: Int) {
            runCatching {
                val dialog = if (suspend) {
                    SuspendDialogInfo.Builder()
                        .setTitle("Control Parental")
                        .setMessage("Esta aplicación está pausada por el Control Parental local.")
                        .build()
                } else {
                    null
                }
                AppGlobals.getPackageManager().setPackagesSuspendedAsUser(
                    pkgs,
                    suspend,
                    null,
                    null,
                    dialog,
                    0,
                    context.opPackageName,
                    userId,
                    userId,
                )
            }.onFailure {
                Log.w(TAG, "Failed updating suspension state", it)
            }
        }

        private fun scheduleNextCheck(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val pi = PendingIntent.getBroadcast(
                context,
                4042,
                Intent(context, ParentalControlReceiver::class.java).setAction(ACTION_ENFORCE_PARENTAL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + CHECK_INTERVAL_MS,
                pi
            )
        }

        private fun cancelAlarm(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val pi = PendingIntent.getBroadcast(
                context,
                4042,
                Intent(context, ParentalControlReceiver::class.java).setAction(ACTION_ENFORCE_PARENTAL),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) am.cancel(pi)
        }
    }
}

/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.power

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.customos.settings.SectionCard
import com.customos.settings.SectionTone
import com.customos.settings.SwitchRow
import java.util.Locale

class WakelockAlarmBlockerSettings : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            SettingsTheme {
                WakelockAlarmBlockerScreen()
            }
        }
    }
}

private fun parsePipeSet(context: Context, key: String): Set<String> =
    Settings.Global.getString(context.contentResolver, key)
        .orEmpty()
        .split("|")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

private fun savePipeSet(context: Context, key: String, items: Set<String>) {
    Settings.Global.putString(context.contentResolver, key, items.sorted().joinToString("|"))
}

@Composable
private fun WakelockAlarmBlockerScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var tab by remember { mutableIntStateOf(0) }
    var wlEnabled by remember {
        mutableStateOf(Settings.Global.getInt(context.contentResolver, "custom_wakelock_blocker_enabled", 0) == 1)
    }
    var alarmEnabled by remember {
        mutableStateOf(Settings.Global.getInt(context.contentResolver, "custom_alarm_blocker_enabled", 0) == 1)
    }
    var blockedWl by remember { mutableStateOf(parsePipeSet(context, "custom_blocked_wakelocks")) }
    var blockedAlarms by remember { mutableStateOf(parsePipeSet(context, "custom_blocked_alarms")) }
    val seenWl = remember(tab) { (parsePipeSet(context, "custom_seen_wakelocks") + blockedWl).sorted() }
    val seenAlarms = remember(tab) { (parsePipeSet(context, "custom_seen_alarms") + blockedAlarms).sorted() }
    var query by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0; query = "" },
                text = { Text("Wakelocks (${blockedWl.size})") }
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1; query = "" },
                text = { Text(if (isEs) "Alarmas (${blockedAlarms.size})" else "Alarms (${blockedAlarms.size})") }
            )
        }

        val isWl = tab == 0
        val masterChecked = if (isWl) wlEnabled else alarmEnabled
        val currentList = if (isWl) seenWl else seenAlarms
        val currentBlocked = if (isWl) blockedWl else blockedAlarms
        val filtered = remember(currentList, query) {
            val q = query.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) currentList else currentList.filter { it.lowercase(Locale.ROOT).contains(q) }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(
                title = if (isWl) {
                    if (isEs) "Bloqueador de Wakelocks" else "Wakelock Blocker"
                } else {
                    if (isEs) "Bloqueador de Alarmas" else "Alarm Blocker"
                },
                icon = if (isWl) Icons.Rounded.Bolt else Icons.Rounded.Alarm,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = if (isWl) Icons.Rounded.Bolt else Icons.Rounded.Alarm,
                    title = if (isWl) {
                        if (isEs) "Activar bloqueo de wakelocks" else "Enable wakelock blocking"
                    } else {
                        if (isEs) "Activar bloqueo de alarmas" else "Enable alarm blocking"
                    },
                    summary = if (isWl) {
                        if (isEs) "Bloquea wakelocks parciales abusivos en reposo (los del sistema están protegidos)"
                        else "Block abusive partial wakelocks in standby (critical system tags stay protected)"
                    } else {
                        if (isEs) "Suprime alarmas en segundo plano seleccionadas (nunca bloquea despertadores)"
                        else "Suppress selected background app alarms (never blocks alarm clocks)"
                    },
                    checked = masterChecked,
                    onCheckedChange = { v ->
                        if (isWl) {
                            wlEnabled = v
                            Settings.Global.putInt(context.contentResolver, "custom_wakelock_blocker_enabled", if (v) 1 else 0)
                        } else {
                            alarmEnabled = v
                            Settings.Global.putInt(context.contentResolver, "custom_alarm_blocker_enabled", if (v) 1 else 0)
                        }
                    }
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(if (isEs) "Filtrar etiquetas detectadas…" else "Filter detected tags…") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            Text(
                text = if (isEs) "Todavía no se han registrado etiquetas en esta sesión; aparecerán aquí conforme las apps las usen."
                else "No tags recorded in this session yet; they will appear here as apps acquire them.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                items(filtered, key = { it }) { tag ->
                    val checked = tag in currentBlocked
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = if (checked) currentBlocked - tag else currentBlocked + tag
                                if (isWl) {
                                    blockedWl = next
                                    savePipeSet(context, "custom_blocked_wakelocks", next)
                                } else {
                                    blockedAlarms = next
                                    savePipeSet(context, "custom_blocked_alarms", next)
                                }
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { c ->
                                val next = if (c) currentBlocked + tag else currentBlocked - tag
                                if (isWl) {
                                    blockedWl = next
                                    savePipeSet(context, "custom_blocked_wakelocks", next)
                                } else {
                                    blockedAlarms = next
                                    savePipeSet(context, "custom_blocked_alarms", next)
                                }
                            }
                        )
                        Text(
                            text = tag,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

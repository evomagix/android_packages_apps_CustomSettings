/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.network

import android.net.MacAddress
import android.net.wifi.SoftApConfiguration
import android.net.wifi.SoftApInfo
import android.net.wifi.WifiClient
import android.net.wifi.WifiManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.customos.settings.SectionCard
import com.customos.settings.SectionDivider
import com.customos.settings.SectionTone
import com.customos.settings.SliderRow
import com.customos.settings.SwitchRow
import java.util.Locale

class HotspotClientManagerSettings : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            SettingsTheme {
                HotspotClientManagerScreen()
            }
        }
    }
}

@Composable
private fun HotspotClientManagerScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    val wifiManager = remember { context.getSystemService(WifiManager::class.java) }

    var softApConfig by remember {
        mutableStateOf(runCatching { wifiManager?.softApConfiguration }.getOrNull())
    }
    var apState by remember {
        mutableIntStateOf(runCatching { wifiManager?.wifiApState ?: WifiManager.WIFI_AP_STATE_DISABLED }
            .getOrDefault(WifiManager.WIFI_AP_STATE_DISABLED))
    }
    var connectedClients by remember { mutableStateOf<List<WifiClient>>(emptyList()) }

    DisposableEffect(wifiManager) {
        if (wifiManager == null) {
            onDispose { }
        } else {
            val perInstance = linkedMapOf<String, List<WifiClient>>()
            val callback = object : WifiManager.SoftApCallback {
                override fun onStateChanged(state: Int, failureReason: Int) {
                    apState = state
                    if (state != WifiManager.WIFI_AP_STATE_ENABLED) {
                        perInstance.clear()
                        connectedClients = emptyList()
                    }
                }

                override fun onConnectedClientsChanged(info: SoftApInfo, clients: List<WifiClient>) {
                    val key = info.apInstanceIdentifier ?: "default"
                    perInstance[key] = clients
                    connectedClients = perInstance.values.flatten().distinctBy { it.macAddress }
                }
            }
            runCatching { wifiManager.registerSoftApCallback(context.mainExecutor, callback) }
            onDispose {
                runCatching { wifiManager.unregisterSoftApCallback(callback) }
            }
        }
    }

    fun updateConfig(transform: (SoftApConfiguration.Builder) -> Unit) {
        val wm = wifiManager ?: return
        val current = softApConfig ?: runCatching { wm.softApConfiguration }.getOrNull() ?: return
        val updated = runCatching {
            SoftApConfiguration.Builder(current).apply(transform).build()
        }.getOrNull() ?: return
        val ok = runCatching { wm.setSoftApConfiguration(updated) }.getOrDefault(false)
        if (ok) {
            softApConfig = updated
        } else {
            Toast.makeText(
                context,
                if (isEs) "No se pudo aplicar la configuración del punto de acceso"
                else "Failed to update hotspot configuration",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val isEnabled = apState == WifiManager.WIFI_AP_STATE_ENABLED
    val hiddenSsid = softApConfig?.isHiddenSsid ?: false
    val maxClients = softApConfig?.maxNumberOfClients ?: 0
    val blockedList = softApConfig?.blockedClientList ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = if (isEs) "Punto de acceso Wi-Fi" else "Wi-Fi Hotspot",
                icon = Icons.Rounded.WifiTethering,
                tone = SectionTone.PRIMARY
            ) {
                Text(
                    text = if (isEnabled) {
                        if (isEs) "Activo • ${connectedClients.size} dispositivos conectados"
                        else "Active • ${connectedClients.size} connected devices"
                    } else {
                        if (isEs) "Punto de acceso apagado (los ajustes se aplican al encenderlo)"
                        else "Hotspot is off (settings apply when turned on)"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = if (isEs) "Ocultar SSID del punto de acceso" else "Hidden SSID",
                    summary = if (isEs) "No difunde el nombre de tu red compartida públicamente"
                    else "Do not broadcast your hotspot network name publicly",
                    checked = hiddenSsid,
                    onCheckedChange = { hidden ->
                        updateConfig { it.setHiddenSsid(hidden) }
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Devices,
                    title = if (isEs) "Máximo de clientes simultáneos" else "Maximum connected clients",
                    value = maxClients.coerceIn(0, 10).toFloat(),
                    valueRange = 0f..10f,
                    step = 1,
                    valueLabel = if (maxClients == 0) {
                        if (isEs) "Auto" else "Auto"
                    } else "$maxClients",
                    onValueChange = { v ->
                        updateConfig { it.setMaxNumberOfClients(v.toInt()) }
                    }
                )
            }
        }

        item {
            SectionCard(
                title = if (isEs) "Clientes conectados (${connectedClients.size})" else "Connected clients (${connectedClients.size})",
                icon = Icons.Rounded.Devices,
                tone = SectionTone.PRIMARY
            ) {
                if (connectedClients.isEmpty()) {
                    Text(
                        text = if (isEs) "No hay dispositivos conectados ahora mismo."
                        else "No devices connected right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    Column {
                        connectedClients.forEachIndexed { idx, client ->
                            val mac = client.macAddress
                            if (idx > 0) SectionDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Devices, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mac.toString().uppercase(Locale.US),
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    client.apInstanceIdentifier?.let { inst ->
                                        Text(
                                            text = inst,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = (blockedList + mac).distinct()
                                        updateConfig { it.setBlockedClientList(next) }
                                    }
                                ) {
                                    Text(if (isEs) "Bloquear" else "Block")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(
                title = if (isEs) "Clientes bloqueados (${blockedList.size})" else "Blocked clients (${blockedList.size})",
                icon = Icons.Rounded.Block,
                tone = SectionTone.PRIMARY
            ) {
                if (blockedList.isEmpty()) {
                    Text(
                        text = if (isEs) "Ningún dispositivo bloqueado."
                        else "No blocked devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    Column {
                        blockedList.forEachIndexed { idx, mac: MacAddress ->
                            if (idx > 0) SectionDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = mac.toString().uppercase(Locale.US),
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        val next = blockedList.filter { it != mac }
                                        updateConfig { it.setBlockedClientList(next) }
                                    }
                                ) {
                                    Text(if (isEs) "Desbloquear" else "Unblock")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

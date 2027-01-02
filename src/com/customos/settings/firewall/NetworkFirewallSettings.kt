/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.customos.settings.firewall

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.NetworkPolicyManager
import android.net.NetworkPolicyManager.POLICY_REJECT_CELLULAR
import android.net.NetworkPolicyManager.POLICY_REJECT_VPN
import android.net.NetworkPolicyManager.POLICY_REJECT_WIFI
import android.os.Bundle
import android.os.UserHandle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.customos.settings.R
import androidx.fragment.app.Fragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class FirewallAppItem(
    val uid: Int,
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val blockWifi: Boolean,
    val blockCell: Boolean,
    val blockVpn: Boolean,
) {
    val hasAnyRestriction: Boolean get() = blockWifi || blockCell || blockVpn
}

class NetworkFirewallSettings : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    NetworkFirewallScreen()
                }
            }
        }
    }
}

private enum class FirewallFilter {
    ALL,
    BLOCKED,
    ACTIVE,
}

@Composable
private fun NetworkFirewallScreen() {
    val context = LocalContext.current
    val policyManager = remember { NetworkPolicyManager.from(context) }
    var apps by remember { mutableStateOf<List<FirewallAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(FirewallFilter.ALL) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadInternetApps(context, policyManager) }
        isLoading = false
    }

    fun togglePolicy(uid: Int, policy: Int, restrict: Boolean) {
        val ok = runCatching {
            if (restrict) policyManager.addUidPolicy(uid, policy)
            else policyManager.removeUidPolicy(uid, policy)
            true
        }.getOrDefault(false)
        if (!ok) return

        apps = apps.map { item ->
            if (item.uid != uid) item else item.copy(
                blockWifi = if (policy == POLICY_REJECT_WIFI) restrict else item.blockWifi,
                blockCell = if (policy == POLICY_REJECT_CELLULAR) restrict else item.blockCell,
                blockVpn = if (policy == POLICY_REJECT_VPN) restrict else item.blockVpn,
            )
        }
    }

    val filtered = remember(apps, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        apps.filter {
            val matchesFilter = when (activeFilter) {
                FirewallFilter.ALL -> true
                FirewallFilter.BLOCKED -> it.hasAnyRestriction
                FirewallFilter.ACTIVE -> !it.hasAnyRestriction
            }
            matchesFilter &&
                (q.isEmpty() || it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q))
        }
    }

    val blockedCount = remember(apps) { apps.count { it.hasAnyRestriction } }
    val activeCount = apps.size - blockedCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.custom_firewall_header_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.custom_firewall_header_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.custom_firewall_blocked_summary,
                            blockedCount,
                            activeCount
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (blockedCount > 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(stringResource(R.string.search_apps)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = activeFilter == FirewallFilter.ALL,
                onClick = { activeFilter = FirewallFilter.ALL },
                label = { Text(stringResource(R.string.custom_firewall_filter_all, apps.size)) }
            )
            FilterChip(
                selected = activeFilter == FirewallFilter.BLOCKED,
                onClick = { activeFilter = FirewallFilter.BLOCKED },
                label = { Text(stringResource(R.string.custom_firewall_filter_blocked, blockedCount)) }
            )
            FilterChip(
                selected = activeFilter == FirewallFilter.ACTIVE,
                onClick = { activeFilter = FirewallFilter.ACTIVE },
                label = { Text(stringResource(R.string.custom_firewall_filter_active, activeCount)) }
            )
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.packageName }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bmp = remember(item.packageName) {
                                runCatching { item.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
                            }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "UID ${item.uid}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            NetToggleChip(
                                icon = Icons.Rounded.Wifi,
                                label = "Wi-Fi",
                                blocked = item.blockWifi,
                                onClick = { togglePolicy(item.uid, POLICY_REJECT_WIFI, !item.blockWifi) }
                            )
                            Spacer(Modifier.width(4.dp))
                            NetToggleChip(
                                icon = Icons.Rounded.CellTower,
                                label = "Datos",
                                blocked = item.blockCell,
                                onClick = { togglePolicy(item.uid, POLICY_REJECT_CELLULAR, !item.blockCell) }
                            )
                            Spacer(Modifier.width(4.dp))
                            NetToggleChip(
                                icon = Icons.Rounded.VpnKey,
                                label = "VPN",
                                blocked = item.blockVpn,
                                onClick = { togglePolicy(item.uid, POLICY_REJECT_VPN, !item.blockVpn) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NetToggleChip(
    icon: ImageVector,
    label: String,
    blocked: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = !blocked,
        onClick = onClick,
        label = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp)
            )
        }
    )
}

private fun loadInternetApps(
    context: Context,
    policyManager: NetworkPolicyManager
): List<FirewallAppItem> {
    val pm = context.packageManager
    val flags = PackageManager.ApplicationInfoFlags.of(0)
    return pm.getInstalledApplications(flags)
        .filter { app ->
            UserHandle.isApp(app.uid) &&
                pm.checkPermission(Manifest.permission.INTERNET, app.packageName) ==
                PackageManager.PERMISSION_GRANTED
        }
        .map { app ->
            val policy = runCatching { policyManager.getUidPolicy(app.uid) }.getOrDefault(0)
            FirewallAppItem(
                uid = app.uid,
                packageName = app.packageName,
                label = app.loadLabel(pm).toString(),
                icon = runCatching { app.loadIcon(pm) }.getOrNull(),
                blockWifi = (policy and POLICY_REJECT_WIFI) != 0,
                blockCell = (policy and POLICY_REJECT_CELLULAR) != 0,
                blockVpn = (policy and POLICY_REJECT_VPN) != 0,
            )
        }
        .sortedWith(compareByDescending<FirewallAppItem> { it.hasAnyRestriction }.thenBy { it.label.lowercase() })
}

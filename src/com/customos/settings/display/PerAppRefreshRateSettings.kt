/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.display

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val KEY_PER_APP_REFRESH_RATE = "custom_per_app_refresh_rate"

class PerAppRefreshRateSettings : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            SettingsTheme {
                PerAppRefreshRateScreen()
            }
        }
    }
}

private data class RefreshRateAppItem(
    val packageName: String,
    val label: String,
)

private fun loadPerAppRates(context: Context): Map<String, Int> {
    val raw = Settings.Secure.getStringForUser(
        context.contentResolver, KEY_PER_APP_REFRESH_RATE, UserHandle.USER_CURRENT
    ).orEmpty()
    val map = linkedMapOf<String, Int>()
    for (entry in raw.split(",")) {
        val eq = entry.indexOf('=')
        if (eq > 0 && eq < entry.length - 1) {
            val pkg = entry.substring(0, eq).trim()
            val hz = entry.substring(eq + 1).trim().toIntOrNull()
            if (pkg.isNotEmpty() && hz != null && hz > 0) {
                map[pkg] = hz
            }
        }
    }
    return map
}

private fun savePerAppRates(context: Context, rates: Map<String, Int>) {
    val serialized = rates.entries
        .filter { it.value > 0 }
        .sortedBy { it.key }
        .joinToString(",") { "${it.key}=${it.value}" }
    Settings.Secure.putStringForUser(
        context.contentResolver, KEY_PER_APP_REFRESH_RATE, serialized, UserHandle.USER_CURRENT
    )
}

@Composable
private fun PerAppRefreshRateScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var apps by remember { mutableStateOf<List<RefreshRateAppItem>>(emptyList()) }
    var rates by remember { mutableStateOf(loadPerAppRates(context)) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
                .map { RefreshRateAppItem(it.packageName, it.loadLabel(pm).toString()) }
                .sortedWith(
                    compareByDescending<RefreshRateAppItem> { (rates[it.packageName] ?: 0) > 0 }
                        .thenBy { it.label.lowercase(Locale.ROOT) }
                )
        }
    }

    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(if (isEs) "Buscar aplicación…" else "Search application…") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val cur = rates[app.packageName] ?: 0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(0 to "Auto", 60 to "60 Hz", 120 to "120 Hz").forEach { (hz, label) ->
                            FilterChip(
                                selected = cur == hz,
                                onClick = {
                                    val next = rates.toMutableMap()
                                    if (hz == 0) next.remove(app.packageName) else next[app.packageName] = hz
                                    rates = next
                                    savePerAppRates(context, next)
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

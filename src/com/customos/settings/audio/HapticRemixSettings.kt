/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.audio

import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.UserHandle
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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

private const val KEY_HAPTIC_REMIX = "custom_haptic_remix_apps"

class HapticRemixSettings : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            SettingsTheme {
                HapticRemixScreen()
            }
        }
    }
}

private data class HapticPatternDef(val id: Int, val labelEs: String, val labelEn: String, val timings: LongArray?)

private val HAPTIC_PATTERNS = listOf(
    HapticPatternDef(0, "Defecto", "Default", null),
    HapticPatternDef(1, "Doble toque", "Double tap", longArrayOf(0, 35, 70, 35)),
    HapticPatternDef(2, "Latido", "Heartbeat", longArrayOf(0, 50, 90, 90, 240, 50, 90, 90)),
    HapticPatternDef(3, "Triple pulso", "Triple pulse", longArrayOf(0, 25, 55, 25, 55, 25)),
    HapticPatternDef(4, "Alerta larga", "Long alert", longArrayOf(0, 220, 120, 140)),
    HapticPatternDef(5, "Morse", "Morse", longArrayOf(0, 40, 60, 40, 60, 130, 80, 40, 60, 40)),
    HapticPatternDef(6, "Micro-tick", "Micro-tick", longArrayOf(0, 18)),
)

private fun loadHapticMap(context: Context): Map<String, Int> {
    val raw = Settings.Secure.getStringForUser(
        context.contentResolver, KEY_HAPTIC_REMIX, UserHandle.USER_CURRENT
    ).orEmpty()
    val map = linkedMapOf<String, Int>()
    for (entry in raw.split(",")) {
        val eq = entry.indexOf('=')
        if (eq > 0 && eq < entry.length - 1) {
            val pkg = entry.substring(0, eq).trim()
            val id = entry.substring(eq + 1).trim().toIntOrNull()
            if (pkg.isNotEmpty() && id != null && id > 0) map[pkg] = id
        }
    }
    return map
}

private fun saveHapticMap(context: Context, map: Map<String, Int>) {
    val serialized = map.entries
        .filter { it.value > 0 }
        .sortedBy { it.key }
        .joinToString(",") { "${it.key}=${it.value}" }
    Settings.Secure.putStringForUser(
        context.contentResolver, KEY_HAPTIC_REMIX, serialized, UserHandle.USER_CURRENT
    )
}

@Composable
private fun HapticRemixScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    val vibrator = remember { context.getSystemService(Vibrator::class.java) }

    var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var patterns by remember { mutableStateOf(loadHapticMap(context)) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
                .map { it.packageName to it.loadLabel(pm).toString() }
                .sortedWith(
                    compareByDescending<Pair<String, String>> { (patterns[it.first] ?: 0) > 0 }
                        .thenBy { it.second.lowercase(Locale.ROOT) }
                )
        }
    }

    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) apps else apps.filter {
            it.second.lowercase(Locale.ROOT).contains(q) || it.first.lowercase(Locale.ROOT).contains(q)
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
            items(filtered, key = { it.first }) { (pkg, label) ->
                val cur = patterns[pkg] ?: 0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HAPTIC_PATTERNS.forEach { def ->
                            FilterChip(
                                selected = cur == def.id,
                                onClick = {
                                    val next = patterns.toMutableMap()
                                    if (def.id == 0) next.remove(pkg) else next[pkg] = def.id
                                    patterns = next
                                    saveHapticMap(context, next)
                                    def.timings?.let { t ->
                                        runCatching {
                                            vibrator?.vibrate(VibrationEffect.createWaveform(t, -1))
                                        }
                                    }
                                },
                                label = { Text(if (isEs) def.labelEs else def.labelEn) }
                            )
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.privacy

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.UserInfo
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.customos.settings.SectionCard
import com.customos.settings.SectionDivider
import com.customos.settings.SectionTone
import com.customos.settings.SwitchRow
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Native Work Profile & Dual Apps manager (inspired by CalyxOS Bellis).
 * Creates an isolated managed profile, toggles quiet mode, and clones existing apps in 1 tap.
 */
class WorkProfileSettings : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            SettingsTheme {
                WorkProfileScreen()
            }
        }
    }
}

private fun findWorkProfile(um: UserManager): UserInfo? =
    runCatching {
        um.getProfiles(UserHandle.myUserId()).firstOrNull { it.isManagedProfile }
    }.getOrNull()

private fun installedInProfile(context: Context, userId: Int): Set<String> =
    runCatching {
        context.packageManager.getInstalledPackagesAsUser(
            PackageManager.PackageInfoFlags.of(0), userId
        ).map { it.packageName }.toSet()
    }.getOrDefault(emptySet())

@Composable
private fun WorkProfileScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    val um = remember { context.getSystemService(UserManager::class.java) }
    val scope = rememberCoroutineScope()

    var refreshTick by remember { mutableIntStateOf(0) }
    var workInfo by remember(refreshTick) { mutableStateOf(um?.let { findWorkProfile(it) }) }
    var workQuiet by remember(workInfo, refreshTick) {
        mutableStateOf(workInfo?.let { um?.isQuietModeEnabled(UserHandle.of(it.id)) } ?: false)
    }
    var clonedPkgs by remember(workInfo, refreshTick) {
        mutableStateOf(workInfo?.let { installedInProfile(context, it.id) } ?: emptySet())
    }
    var userApps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        userApps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                .filter { info ->
                    (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                        pm.getLaunchIntentForPackage(info.packageName) != null
                }
                .map { it.packageName to it.loadLabel(pm).toString() }
                .sortedBy { it.second.lowercase(Locale.ROOT) }
        }
    }

    val filteredApps = remember(userApps, query, clonedPkgs) {
        val q = query.trim().lowercase(Locale.ROOT)
        val base = if (q.isEmpty()) userApps else userApps.filter {
            it.second.lowercase(Locale.ROOT).contains(q) || it.first.lowercase(Locale.ROOT).contains(q)
        }
        base.sortedByDescending { it.first in clonedPkgs }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = if (isEs) "Perfil de Trabajo y Apps Duales" else "Work Profile & Dual Apps",
                icon = Icons.Rounded.Work,
                tone = SectionTone.PRIMARY
            ) {
                val info = workInfo
                if (info == null) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (isEs) "Crea un perfil aislado para duplicar WhatsApp, Telegram u otras apps sin instalar software externo."
                            else "Create an isolated profile to clone WhatsApp, Telegram, or isolate work apps natively.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val created = runCatching {
                                        val u = um?.createProfileForUser(
                                            if (isEs) "Perfil aislado" else "Work Profile",
                                            UserInfo.FLAG_MANAGED_PROFILE,
                                            UserHandle.myUserId()
                                        )
                                        if (u != null) {
                                            runCatching { ActivityManager.getService().startUserInBackground(u.id) }
                                        }
                                        u
                                    }.getOrNull()
                                    withContext(Dispatchers.Main) {
                                        if (created != null) {
                                            refreshTick++
                                            Toast.makeText(
                                                context,
                                                if (isEs) "Perfil creado (usuario ${created.id})" else "Profile created (user ${created.id})",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                if (isEs) "No se pudo crear el perfil de trabajo" else "Could not create work profile",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isEs) "Crear perfil aislado / Apps Duales" else "Create Work / Dual Apps profile")
                        }
                    }
                } else {
                    SwitchRow(
                        icon = Icons.Rounded.PauseCircle,
                        title = if (isEs) "Pausar perfil de trabajo" else "Pause work profile",
                        summary = if (isEs) "Congela todas las apps clonadas y sus notificaciones en un toque"
                        else "Freeze all cloned apps and their notifications in one tap",
                        checked = workQuiet,
                        onCheckedChange = { pause ->
                            workQuiet = pause
                            runCatching { um?.requestQuietModeEnabled(pause, UserHandle.of(info.id)) }
                        }
                    )
                    SectionDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(onClick = { confirmDelete = true }) {
                            Text(if (isEs) "Eliminar perfil" else "Delete profile")
                        }
                    }
                }
            }
        }

        if (workInfo != null) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(if (isEs) "Buscar app para clonar…" else "Search app to clone…") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filteredApps, key = { it.first }) { (pkg, label) ->
                val inWork = pkg in clonedPkgs
                val wid = workInfo!!.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (inWork) {
                                if (isEs) "Clonada en perfil de trabajo" else "Cloned in work profile"
                            } else pkg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!inWork) {
                        OutlinedButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    val ok = runCatching {
                                        context.packageManager.installExistingPackageAsUser(pkg, wid)
                                        true
                                    }.getOrDefault(false)
                                    withContext(Dispatchers.Main) {
                                        if (ok) {
                                            refreshTick++
                                            Toast.makeText(
                                                context,
                                                if (isEs) "$label clonada" else "$label cloned",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        ) {
                            Text(if (isEs) "Clonar" else "Clone")
                        }
                    } else {
                        TextButton(
                            onClick = {
                                scope.launch(Dispatchers.IO) {
                                    runCatching {
                                        context.packageManager.deletePackageAsUser(pkg, null, 0, wid)
                                    }
                                    withContext(Dispatchers.Main) { refreshTick++ }
                                }
                            }
                        ) {
                            Text(if (isEs) "Quitar" else "Remove")
                        }
                    }
                }
                HorizontalDivider()
            }
        }
    }

    if (confirmDelete && workInfo != null) {
        val wid = workInfo!!.id
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isEs) "Eliminar perfil aislado" else "Delete work profile") },
            text = {
                Text(
                    if (isEs) "Se borrarán todas las apps clonadas y sus datos dentro de este perfil. Tus apps principales no se ven afectadas."
                    else "All cloned apps and their data inside this profile will be erased. Your main profile apps are unaffected."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch(Dispatchers.IO) {
                        runCatching { um?.removeUser(wid) }
                        withContext(Dispatchers.Main) { refreshTick++ }
                    }
                }) {
                    Text(if (isEs) "Eliminar" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(if (isEs) "Cancelar" else "Cancel")
                }
            }
        )
    }
}

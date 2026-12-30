/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.privacy

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import com.customos.settings.SectionCard
import com.customos.settings.SectionDivider
import com.customos.settings.SectionTone
import com.customos.settings.SegmentedRow
import com.customos.settings.SliderRow
import com.customos.settings.SwitchRow
import com.customos.settings.getSecureBool
import com.customos.settings.getSecureInt
import com.customos.settings.putSecureBool
import com.customos.settings.putSecureInt
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ParentalControlSettings : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            SettingsTheme {
                ParentalControlScreen()
            }
        }
    }
}

private fun hashPin(pin: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(("customos_parental:$pin").toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
}

private data class SimpleAppEntry(
    val packageName: String,
    val label: String,
)

@Composable
private fun ParentalControlScreen() {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var savedHash by remember {
        mutableStateOf(
            Settings.Secure.getStringForUser(
                context.contentResolver, ParentalControlReceiver.KEY_PIN_HASH, UserHandle.USER_CURRENT
            ).orEmpty()
        )
    }
    var unlocked by remember(savedHash) { mutableStateOf(savedHash.isEmpty()) }
    var pinInput by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }

    if (!unlocked) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isEs) "Control Parental protegido" else "Parental Control locked",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isEs) "Introduce el PIN de tutor para modificar las restricciones."
                else "Enter the guardian PIN to modify restrictions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                label = { Text("PIN") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    if (hashPin(pinInput) == savedHash) {
                        unlocked = true
                        pinInput = ""
                    } else {
                        Toast.makeText(
                            context,
                            if (isEs) "PIN incorrecto" else "Incorrect PIN",
                            Toast.LENGTH_SHORT
                        ).show()
                        pinInput = ""
                    }
                },
                enabled = pinInput.length >= 4,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isEs) "Desbloquear" else "Unlock")
            }
        }
        return
    }

    var enabled by remember { mutableStateOf(getSecureBool(context, ParentalControlReceiver.KEY_ENABLED, false)) }
    var blockedApps by remember { mutableStateOf(ParentalControlReceiver.getBlockedPackages(context)) }
    var dailyLimitMin by remember { mutableIntStateOf(getSecureInt(context, ParentalControlReceiver.KEY_DAILY_LIMIT_MIN, 0)) }
    var bedtimeEnabled by remember { mutableStateOf(getSecureBool(context, ParentalControlReceiver.KEY_BEDTIME_ENABLED, false)) }
    var bedtimeStart by remember { mutableIntStateOf(getSecureInt(context, ParentalControlReceiver.KEY_BEDTIME_START_H, 22)) }
    var bedtimeEnd by remember { mutableIntStateOf(getSecureInt(context, ParentalControlReceiver.KEY_BEDTIME_END_H, 7)) }
    var familyDns by remember { mutableIntStateOf(getSecureInt(context, ParentalControlReceiver.KEY_FAMILY_DNS, 0)) }
    var showAppPicker by remember { mutableStateOf(false) }

    val usedToday = remember(blockedApps, enabled) {
        ParentalControlReceiver.getTodayUsageMinutes(context, blockedApps)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard(
                title = if (isEs) "Control Parental local (sin Google)" else "Local Parental Control (no Google)",
                icon = Icons.Rounded.Shield,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = if (isEs) "Activar Control Parental" else "Enable Parental Control",
                    summary = if (isEs) "Suspende apps restringidas según horario, límite diario o de forma permanente"
                    else "Suspend restricted apps permanently, at bedtime, or after daily quota",
                    checked = enabled,
                    onCheckedChange = { v ->
                        enabled = v
                        putSecureBool(context, ParentalControlReceiver.KEY_ENABLED, v)
                        ParentalControlReceiver.enforcePolicy(context)
                    }
                )
                SectionDivider()
                OutlinedButton(
                    onClick = { showPinDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (savedHash.isEmpty()) {
                            if (isEs) "Configurar PIN de tutor" else "Set guardian PIN"
                        } else {
                            if (isEs) "Cambiar o quitar PIN de tutor" else "Change or clear guardian PIN"
                        }
                    )
                }
            }
        }

        item {
            SectionCard(
                title = if (isEs) "Apps restringidas (${blockedApps.size})" else "Restricted apps (${blockedApps.size})",
                icon = Icons.Rounded.Security,
                tone = SectionTone.PRIMARY
            ) {
                Text(
                    text = if (isEs) "Uso acumulado hoy en apps vigiladas: $usedToday min"
                    else "Today's usage across watched apps: $usedToday min",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showAppPicker = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEs) "Elegir aplicaciones restringidas" else "Choose restricted applications")
                }
            }
        }

        item {
            SectionCard(
                title = if (isEs) "Límites de tiempo y descanso" else "Screen time & bedtime",
                icon = Icons.Rounded.Schedule,
                tone = SectionTone.PRIMARY
            ) {
                SliderRow(
                    icon = Icons.Rounded.Schedule,
                    title = if (isEs) "Límite diario de uso" else "Daily usage quota",
                    value = dailyLimitMin.toFloat(),
                    valueRange = 0f..240f,
                    step = 15,
                    valueLabel = if (dailyLimitMin == 0) {
                        if (isEs) "Bloqueo inmediato" else "Always block"
                    } else "$dailyLimitMin min",
                    onValueChange = { v ->
                        dailyLimitMin = v.toInt()
                        putSecureInt(context, ParentalControlReceiver.KEY_DAILY_LIMIT_MIN, dailyLimitMin)
                        ParentalControlReceiver.enforcePolicy(context)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Schedule,
                    title = if (isEs) "Horario de descanso (noche)" else "Bedtime lock window",
                    summary = if (isEs) "Bloquea las apps seleccionadas entre las $bedtimeStart:00 y las $bedtimeEnd:00"
                    else "Suspend selected apps from $bedtimeStart:00 to $bedtimeEnd:00",
                    checked = bedtimeEnabled,
                    onCheckedChange = { v ->
                        bedtimeEnabled = v
                        putSecureBool(context, ParentalControlReceiver.KEY_BEDTIME_ENABLED, v)
                        ParentalControlReceiver.enforcePolicy(context)
                    }
                )
                if (bedtimeEnabled) {
                    SectionDivider()
                    SliderRow(
                        icon = Icons.Rounded.Schedule,
                        title = if (isEs) "Hora de inicio" else "Start hour",
                        value = bedtimeStart.toFloat(),
                        valueRange = 0f..23f,
                        step = 1,
                        valueLabel = "%02d:00".format(bedtimeStart),
                        onValueChange = { v ->
                            bedtimeStart = v.toInt()
                            putSecureInt(context, ParentalControlReceiver.KEY_BEDTIME_START_H, bedtimeStart)
                            ParentalControlReceiver.enforcePolicy(context)
                        }
                    )
                    SectionDivider()
                    SliderRow(
                        icon = Icons.Rounded.Schedule,
                        title = if (isEs) "Hora de fin" else "End hour",
                        value = bedtimeEnd.toFloat(),
                        valueRange = 0f..23f,
                        step = 1,
                        valueLabel = "%02d:00".format(bedtimeEnd),
                        onValueChange = { v ->
                            bedtimeEnd = v.toInt()
                            putSecureInt(context, ParentalControlReceiver.KEY_BEDTIME_END_H, bedtimeEnd)
                            ParentalControlReceiver.enforcePolicy(context)
                        }
                    )
                }
            }
        }

        item {
            SectionCard(
                title = if (isEs) "Filtro web familiar (DNS privado)" else "Family web filter (Private DNS)",
                icon = Icons.Rounded.Shield,
                tone = SectionTone.PRIMARY
            ) {
                SegmentedRow(
                    icon = Icons.Rounded.Shield,
                    title = if (isEs) "Proveedor de filtro web" else "Web filter provider",
                    options = listOf(
                        if (isEs) "Off" else "Off",
                        "AdGuard",
                        "Cloudflare"
                    ),
                    selectedIndex = familyDns.coerceIn(0, 2),
                    onSelect = { idx ->
                        familyDns = idx
                        putSecureInt(context, ParentalControlReceiver.KEY_FAMILY_DNS, idx)
                        applyFamilyDns(context, idx)
                    }
                )
            }
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (isEs) "PIN de tutor (4–8 dígitos)" else "Guardian PIN (4–8 digits)") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    placeholder = { Text(if (isEs) "Vacío para quitar PIN" else "Leave empty to clear PIN") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val h = if (newPin.length >= 4) hashPin(newPin) else ""
                        savedHash = h
                        Settings.Secure.putStringForUser(
                            context.contentResolver, ParentalControlReceiver.KEY_PIN_HASH, h, UserHandle.USER_CURRENT
                        )
                        showPinDialog = false
                    }
                ) {
                    Text(if (isEs) "Guardar" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text(if (isEs) "Cancelar" else "Cancel")
                }
            }
        )
    }

    if (showAppPicker) {
        ParentalAppPickerDialog(
            initialSelected = blockedApps,
            isEs = isEs,
            onDismiss = { showAppPicker = false },
            onSave = { nextSet ->
                val removed = blockedApps - nextSet
                blockedApps = nextSet
                Settings.Secure.putStringForUser(
                    context.contentResolver,
                    ParentalControlReceiver.KEY_BLOCKED_APPS,
                    nextSet.sorted().joinToString(","),
                    UserHandle.USER_CURRENT
                )
                if (removed.isNotEmpty()) {
                    // Unsuspend apps removed from restriction list
                    runCatching {
                        android.app.AppGlobals.getPackageManager().setPackagesSuspendedAsUser(
                            removed.toTypedArray(), false, null, null, null, 0,
                            context.opPackageName, UserHandle.myUserId(), UserHandle.myUserId()
                        )
                    }
                }
                ParentalControlReceiver.enforcePolicy(context)
                showAppPicker = false
            }
        )
    }
}

private fun applyFamilyDns(context: Context, mode: Int) {
    val cr = context.contentResolver
    when (mode) {
        1 -> {
            Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "hostname")
            Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_SPECIFIER, "family.adguard-dns.com")
        }
        2 -> {
            Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "hostname")
            Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_SPECIFIER, "family.cloudflare-dns.com")
        }
        else -> {
            Settings.Global.putString(cr, Settings.Global.PRIVATE_DNS_MODE, "opportunistic")
        }
    }
}

@Composable
private fun ParentalAppPickerDialog(
    initialSelected: Set<String>,
    isEs: Boolean,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<SimpleAppEntry>>(emptyList()) }
    var selected by remember { mutableStateOf(initialSelected) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                .filter { info ->
                    (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                        info.packageName != context.packageName &&
                        pm.getLaunchIntentForPackage(info.packageName) != null
                }
                .map { SimpleAppEntry(it.packageName, it.loadLabel(pm).toString()) }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        }
    }

    val filtered = remember(apps, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase(Locale.ROOT).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEs) "Apps restringidas" else "Restricted apps") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(if (isEs) "Buscar app…" else "Search app…") },
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = app.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - app.packageName else selected + app.packageName
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { c ->
                                    selected = if (c) selected + app.packageName else selected - app.packageName
                                }
                            )
                            Text(
                                text = app.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(selected) }) {
                Text(if (isEs) "Guardar" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEs) "Cancelar" else "Cancel")
            }
        }
    )
}

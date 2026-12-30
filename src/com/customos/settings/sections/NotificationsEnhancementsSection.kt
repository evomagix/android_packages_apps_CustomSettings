/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings

import lineageos.providers.LineageSettings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.customos.settings.R
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val NOTIFICATIONS_KEYWORDS_0 = arrayOf(
    "notif", "notificaciones", "headsup", "flotante", "compact", "boring", "opacidad", "alpha",
                "transparencia", "kill", "cerrar", "spam", "cooldown", "musica", "duck", "flip", "dnd", "molestar", "toast",
                "gota", "liquid", "drop", "animacion", "splash", "glossy"
)

internal fun LazyListScope.notificationsEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.NOTIFICATIONS, NOTIFICATIONS_KEYWORDS_0)
    if (!showCard0) return
    item(key = "section_notifications") {
        NotificationsEnhancementsSectionContent(
            showCard0 = showCard0,
        )
    }
}

@Composable
private fun NotificationsEnhancementsSectionContent(
    showCard0: Boolean,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var notifAlphaShade by remember { mutableIntStateOf(getSecureInt(context, "custom_notif_row_alpha", 100).coerceIn(30, 100)) }
    var notifAlphaLock by remember { mutableIntStateOf(getSecureInt(context, "custom_notif_row_alpha_lockscreen", 100).coerceIn(30, 100)) }
    var notifKillApp by remember { mutableStateOf(getSecureBool(context, "custom_notif_guts_kill_app", false)) }
    var compactHeadsUp by remember { mutableStateOf(getSecureBool(context, "custom_compact_heads_up", false)) }
    var liquidDropHun by remember { mutableStateOf(getSecureBool(context, "mist_heads_up_drop_enabled", false)) }
    var liquidDropStyle by remember { mutableIntStateOf(getSecureInt(context, "mist_heads_up_drop_style", 0).coerceIn(0, 2)) }
    var liquidDropOrigin by remember { mutableIntStateOf(getSecureInt(context, "mist_heads_up_drop_origin", 0).coerceIn(0, 5)) }
    var liquidDropSpeed by remember { mutableIntStateOf(getSecureInt(context, "mist_heads_up_drop_speed", 75).coerceIn(25, 200)) }
    var liquidDropExit by remember { mutableStateOf(getSecureBool(context, "mist_heads_up_drop_exit", true)) }
    var lessBoringHeadsUp by remember { mutableStateOf(getSecureBool(context, "custom_less_boring_heads_up", false)) }
    var notifSoundVibScreenOn by remember { mutableStateOf(getSecureBool(context, "custom_notif_sound_vib_screen_on", true)) }
    var flipToDnd by remember { mutableStateOf(getSecureBool(context, "custom_flip_to_dnd", false)) }
    var notifCooldownSec by remember { mutableIntStateOf(getSecureInt(context, "custom_notif_sound_cooldown_sec", 0)) }
    var noMediaDucking by remember {
        mutableStateOf(
            LineageSettings.Global.getInt(context.contentResolver, LineageSettings.Global.ZEN_DISABLE_DUCKING_DURING_MEDIA_PLAYBACK, 0) == 1
        )
    }
    var notifRowTranslucency by remember { mutableStateOf(getSecureBool(context, "notification_row_transparency", true)) }
    var toastAppIcon by remember { mutableStateOf(getSecureBool(context, "custom_toast_app_icon", true)) }
    var headsUpCooldownSec by remember { mutableIntStateOf(getSecureInt(context, "custom_headsup_cooldown_sec", 0)) }
    var headsUpTimeoutSec by remember { mutableIntStateOf(getSecureInt(context, "custom_headsup_timeout_sec", 0)) }
    var headsUpStoplist by remember {
        mutableStateOf(
            android.provider.Settings.Secure.getStringForUser(
                context.contentResolver, "custom_headsup_stoplist", android.os.UserHandle.USER_CURRENT
            ).orEmpty().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
    }
    var showStoplistDialog by remember { mutableStateOf(false) }
    var headsUpBlockLandscape by remember { mutableStateOf(getSecureBool(context, "custom_headsup_block_landscape", false)) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Notificaciones flotantes (Heads-Up)" else "Heads-Up notifications",
                icon = Icons.Rounded.DynamicFeed,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isEs) "Animación gota líquida (Heads-Up)" else "Liquid drop Heads-Up animation",
                    summary = if (isEs) "Despliega las notificaciones flotantes como una gota líquida desde la parte superior"
                    else "Reveal heads-up notifications with a fluid liquid drop animation",
                    checked = liquidDropHun,
                    onCheckedChange = {
                        liquidDropHun = it
                        putSecureBool(context, "mist_heads_up_drop_enabled", it)
                    }
                )
                AnimatedVisibility(
                    visible = liquidDropHun,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SegmentedRow(
                            icon = Icons.Rounded.Palette,
                            title = if (isEs) "Estilo de gota" else "Drop style",
                            options = if (isEs) listOf("Clásico", "Brillo", "Blur") else listOf("Classic", "Glossy", "Blur"),
                            selectedIndex = liquidDropStyle,
                            onSelect = { idx ->
                                liquidDropStyle = idx
                                putSecureInt(context, "mist_heads_up_drop_style", idx)
                            }
                        )
                        SectionDivider()
                        val originMap = listOf(0, 1, 4, 3, 5)
                        val originIdx = originMap.indexOf(liquidDropOrigin).coerceAtLeast(0)
                        SegmentedRow(
                            icon = Icons.Rounded.Tune,
                            title = if (isEs) "Origen de la gota" else "Drop origin",
                            options = if (isEs) listOf("Auto", "Cámara", "Centro", "Izq.", "Der.")
                            else listOf("Auto", "Cutout", "Center", "Left", "Right"),
                            selectedIndex = originIdx,
                            onSelect = { idx ->
                                val v = originMap[idx]
                                liquidDropOrigin = v
                                putSecureInt(context, "mist_heads_up_drop_origin", v)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Speed,
                            title = if (isEs) "Velocidad de gota" else "Drop speed",
                            value = liquidDropSpeed.toFloat(),
                            valueRange = 25f..200f,
                            step = 5,
                            valueLabel = "$liquidDropSpeed%",
                            onValueChange = {
                                val v = ((it / 5f).toInt() * 5).coerceIn(25, 200)
                                liquidDropSpeed = v
                                putSecureInt(context, "mist_heads_up_drop_speed", v)
                            }
                        )
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.DynamicFeed,
                            title = if (isEs) "Animación de salida en gota" else "Liquid drop exit animation",
                            summary = if (isEs) "Recoge la notificación flotante de vuelta hacia el origen al desaparecer"
                            else "Retract heads-up notifications back into the origin on dismiss",
                            checked = liquidDropExit,
                            onCheckedChange = {
                                liquidDropExit = it
                                putSecureBool(context, "mist_heads_up_drop_exit", it)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_compact_headsup_title),
                    summary = stringResource(R.string.custom_compact_headsup_summary),
                    checked = compactHeadsUp,
                    onCheckedChange = {
                        compactHeadsUp = it
                        putSecureBool(context, "custom_compact_heads_up", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.DynamicFeed,
                    title = stringResource(R.string.custom_less_boring_headsup_title),
                    summary = stringResource(R.string.custom_less_boring_headsup_summary),
                    checked = lessBoringHeadsUp,
                    onCheckedChange = {
                        lessBoringHeadsUp = it
                        putSecureBool(context, "custom_less_boring_heads_up", it)
                    }
                )
                SectionDivider()
                val headsUpCooldownOptions = listOf(0, 10, 30, 60)
                val headsUpCooldownIndex = headsUpCooldownOptions.indexOf(headsUpCooldownSec).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.DynamicFeed,
                    title = stringResource(R.string.custom_headsup_cooldown_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "10 s",
                        "30 s",
                        "60 s",
                    ),
                    selectedIndex = headsUpCooldownIndex,
                    onSelect = { idx ->
                        val sec = headsUpCooldownOptions[idx]
                        headsUpCooldownSec = sec
                        putSecureInt(context, "custom_headsup_cooldown_sec", sec)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_headsup_landscape_title),
                    summary = stringResource(R.string.custom_headsup_landscape_summary),
                    checked = headsUpBlockLandscape,
                    onCheckedChange = {
                        headsUpBlockLandscape = it
                        putSecureBool(context, "custom_headsup_block_landscape", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Speed,
                    title = if (isEs) "Duración de notificaciones flotantes" else "Heads-Up display duration",
                    value = headsUpTimeoutSec.toFloat(),
                    valueRange = 0f..10f,
                    step = 1,
                    valueLabel = if (headsUpTimeoutSec < 2) "Auto" else "${headsUpTimeoutSec} s",
                    onValueChange = {
                        val v = it.toInt()
                        headsUpTimeoutSec = if (v == 1) 2 else v
                        putSecureInt(context, "custom_headsup_timeout_sec", headsUpTimeoutSec)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = if (isEs) "Lista negra de Heads-Up (${headsUpStoplist.size})"
                    else "Heads-Up app blacklist (${headsUpStoplist.size})",
                    summary = if (isEs) "Oculta banners flotantes por app sin silenciar notificaciones"
                    else "Hide peeking banners per app without muting notifications",
                    onClick = { showStoplistDialog = true }
                )
            }

            SectionCard(
                title = if (isEs) "Transparencia y apariencia" else "Transparency & appearance",
                icon = Icons.Rounded.BlurOn,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_notif_translucency_title),
                    summary = stringResource(R.string.custom_notif_translucency_summary),
                    checked = notifRowTranslucency,
                    onCheckedChange = {
                        notifRowTranslucency = it
                        putSecureBool(context, "notification_row_transparency", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_notif_alpha_shade_title),
                    value = notifAlphaShade.toFloat(),
                    valueRange = 30f..100f,
                    step = 5,
                    valueLabel = "${notifAlphaShade}%",
                    onValueChange = {
                        val v = ((it / 5f).toInt() * 5).coerceIn(30, 100)
                        notifAlphaShade = v
                        putSecureInt(context, "custom_notif_row_alpha", v)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.BlurOn,
                    title = stringResource(R.string.custom_notif_alpha_lock_title),
                    value = notifAlphaLock.toFloat(),
                    valueRange = 30f..100f,
                    step = 5,
                    valueLabel = "${notifAlphaLock}%",
                    onValueChange = {
                        val v = ((it / 5f).toInt() * 5).coerceIn(30, 100)
                        notifAlphaLock = v
                        putSecureInt(context, "custom_notif_row_alpha_lockscreen", v)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.custom_toast_app_icon_title),
                    summary = stringResource(R.string.custom_toast_app_icon_summary),
                    checked = toastAppIcon,
                    onCheckedChange = {
                        toastAppIcon = it
                        putSecureBool(context, "custom_toast_app_icon", it)
                    }
                )
            }

            SectionCard(
                title = if (isEs) "Sonido, silencio y acciones" else "Sound, DND & actions",
                icon = Icons.Rounded.VolumeUp,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_notif_screen_on_title),
                    summary = stringResource(R.string.custom_notif_screen_on_summary),
                    checked = notifSoundVibScreenOn,
                    onCheckedChange = {
                        notifSoundVibScreenOn = it
                        putSecureBool(context, "custom_notif_sound_vib_screen_on", it)
                    }
                )
                SectionDivider()
                val notifCooldownOptions = listOf(0, 10, 30, 60)
                val notifCooldownIdx = notifCooldownOptions.indexOf(notifCooldownSec).let { if (it >= 0) it else 0 }
                SegmentedRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = stringResource(R.string.custom_notif_cooldown_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "10 s",
                        "30 s",
                        "60 s",
                    ),
                    selectedIndex = notifCooldownIdx,
                    onSelect = { idx ->
                        val sec = notifCooldownOptions[idx]
                        notifCooldownSec = sec
                        putSecureInt(context, "custom_notif_sound_cooldown_sec", sec)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = stringResource(R.string.custom_no_media_ducking_title),
                    summary = stringResource(R.string.custom_no_media_ducking_summary),
                    checked = noMediaDucking,
                    onCheckedChange = {
                        noMediaDucking = it
                        LineageSettings.Global.putInt(
                            context.contentResolver,
                            LineageSettings.Global.ZEN_DISABLE_DUCKING_DURING_MEDIA_PLAYBACK,
                            if (it) 1 else 0
                        )
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    title = stringResource(R.string.custom_flip_to_dnd_title),
                    summary = stringResource(R.string.custom_flip_to_dnd_summary),
                    checked = flipToDnd,
                    onCheckedChange = {
                        flipToDnd = it
                        putSecureBool(context, "custom_flip_to_dnd", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_notif_kill_app_title),
                    summary = stringResource(R.string.custom_notif_kill_app_summary),
                    checked = notifKillApp,
                    onCheckedChange = {
                        notifKillApp = it
                        putSecureBool(context, "custom_notif_guts_kill_app", it)
                    }
                )
            }
        }
    }

    if (showStoplistDialog) {
        var allApps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
        var selected by remember { mutableStateOf(headsUpStoplist) }
        var query by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            allApps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                pm.getInstalledApplications(android.content.pm.PackageManager.ApplicationInfoFlags.of(0))
                    .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
                    .map { it.packageName to it.loadLabel(pm).toString() }
                    .sortedBy { it.second.lowercase(Locale.ROOT) }
            }
        }
        val filtered = remember(allApps, query) {
            val q = query.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) allApps else allApps.filter {
                it.second.lowercase(Locale.ROOT).contains(q) || it.first.lowercase(Locale.ROOT).contains(q)
            }
        }
        AlertDialog(
            onDismissRequest = { showStoplistDialog = false },
            title = { Text(if (isEs) "Sin Heads-Up en estas apps" else "Suppress Heads-Up for apps") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(if (isEs) "Buscar app…" else "Search app…") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(filtered, key = { it.first }) { (pkg, label) ->
                            val checked = pkg in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (checked) selected - pkg else selected + pkg
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c ->
                                        selected = if (c) selected + pkg else selected - pkg
                                    }
                                )
                                Text(
                                    text = label,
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
                TextButton(onClick = {
                    headsUpStoplist = selected
                    android.provider.Settings.Secure.putStringForUser(
                        context.contentResolver,
                        "custom_headsup_stoplist",
                        selected.sorted().joinToString(","),
                        android.os.UserHandle.USER_CURRENT
                    )
                    showStoplistDialog = false
                }) {
                    Text(if (isEs) "Guardar" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStoplistDialog = false }) {
                    Text(if (isEs) "Cancelar" else "Cancel")
                }
            }
        )
    }
}

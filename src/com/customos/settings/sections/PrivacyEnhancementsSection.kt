/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings

import android.hardware.SensorPrivacyManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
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

private val PRIVACY_KEYWORDS_0 = arrayOf(
    "privacy", "privacidad", "obscura", "parental",
                "applock", "bloqueo", "firewall", "seguridad", "security",
                "tracker", "rastreador", "appwatch", "spoof", "pif", "trickystore", "keybox", "gameprops", "voltage",
                "dev", "developer", "desarrollador", "adb", "depuracion", "ocultar", "hide"
)
private val PRIVACY_KEYWORDS_1 = arrayOf(
    "privacy", "privacidad", "sensor", "usb", "clipboard", "portapapeles", "power", "bloqueo", "secure", "captura", "paste", "pegado", "reboot", "reinicio", "bfu"
)

internal fun LazyListScope.privacyEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val showCard0 = shouldShowSection(EnhancementCategory.PRIVACY, PRIVACY_KEYWORDS_0)
    val showCard1 = shouldShowSection(EnhancementCategory.PRIVACY, PRIVACY_KEYWORDS_1)
    if (!showCard0 && !showCard1) return
    item(key = "section_privacy") {
        PrivacyEnhancementsSectionContent(
            showCard0 = showCard0,
            showCard1 = showCard1,
            onLaunchSubSetting = onLaunchSubSetting,
        )
    }
}

@Composable
private fun PrivacyEnhancementsSectionContent(
    showCard0: Boolean,
    showCard1: Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var showClipboardOverlay by remember { mutableStateOf(getSecureBool(context, "custom_show_clipboard_overlay", true)) }
    var clipboardAutoClearMs by remember {
        mutableIntStateOf(
            if (getSecureBool(context, Settings.Secure.CLIPBOARD_AUTO_CLEAR_ENABLED, true)) {
                Settings.Secure.getLongForUser(
                    context.contentResolver,
                    Settings.Secure.CLIPBOARD_AUTO_CLEAR_TIMEOUT,
                    3_600_000L,
                    android.os.UserHandle.USER_CURRENT
                ).toInt()
            } else {
                0
            }
        )
    }
    val sensorPrivacy = remember { context.getSystemService(SensorPrivacyManager::class.java) }
    var allSensorsOff by remember { mutableStateOf(sensorPrivacy?.isAllSensorPrivacyEnabled ?: false) }
    var usbBlockLocked by remember { mutableStateOf(getSecureBool(context, "custom_usb_block_locked", false)) }
    var autoRebootHours by remember { mutableIntStateOf(getSecureInt(context, "custom_auto_reboot_hours", 0)) }
    var lockBlockPower by remember { mutableStateOf(getSecureBool(context, "custom_lockscreen_block_power", false)) }
    var disableSecureWin by remember { mutableStateOf(getSecureBool(context, "disable_secure_windows", false)) }
    var noStorageRestrict by remember { mutableStateOf(getSecureBool(context, "custom_no_storage_restrict", false)) }
    var hideScreenCapture by remember {
        mutableStateOf(Settings.Global.getInt(context.contentResolver, "hide_screen_capture_status", 0) == 1)
    }
    var overrideMockLocation by remember {
        mutableStateOf(android.os.SystemProperties.getBoolean("persist.sys.override_mock_location", false))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showCard0) {
            SectionCard(
                title = if (isEs) "Control y bloqueo de apps" else "App protection & control",
                icon = Icons.Rounded.Lock,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.obscura_title),
                    summary = stringResource(R.string.obscura_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.obscura.ObscuraAppSettings", R.string.obscura_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.custom_app_lock_title),
                    summary = stringResource(R.string.custom_app_lock_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.applock.AppLockSettings", R.string.custom_app_lock_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_firewall_row_title),
                    summary = stringResource(R.string.custom_firewall_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.firewall.NetworkFirewallSettings", R.string.custom_firewall_row_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_tracker_shield_title),
                    summary = if (isEs) "Detecta y bloquea rastreadores DNS/SDK y audita cambios en apps (AppWatch)"
                    else "Detect and block DNS/SDK trackers and monitor app changes (AppWatch)",
                    onClick = {
                        onLaunchSubSetting("com.android.settings.tracker.PrivacyHomeSettings", R.string.custom_tracker_shield_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_spoofing_title),
                    summary = if (isEs) "Gestiona pif.json, keybox.xml (KeyMint v4+), Google Fotos y GameProps"
                    else "Manage pif.json, keybox.xml (KeyMint v4+), Google Photos, and GameProps",
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.spoof.SpoofingSettings", R.string.custom_spoofing_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.custom_parental_control_title),
                    summary = if (isEs) "Bloqueo de apps, límite diario, horario nocturno y DNS familiar con PIN"
                    else "App blocking, daily limits, bedtime schedule, and family DNS with PIN",
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.privacy.ParentalControlSettings", R.string.custom_parental_control_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_work_profile_title),
                    summary = if (isEs) "Crea un perfil aislado, pausa notificaciones y clona apps (Apps Duales)"
                    else "Create an isolated work profile, pause in 1 tap, and clone dual apps",
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.privacy.WorkProfileSettings", R.string.custom_work_profile_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = stringResource(R.string.custom_hide_dev_options_title),
                    summary = stringResource(R.string.custom_hide_dev_options_summary),
                    onClick = {
                        onLaunchSubSetting(
                            "com.customos.settings.privacy.HideDevOptionsSettings",
                            R.string.custom_hide_dev_options_title
                        )
                    }
                )
            }
        }
        if (showCard1) {
            SectionCard(
                title = if (isEs) "Dispositivo, sensores y pantalla" else "Device, sensors & screen",
                icon = Icons.Rounded.Shield,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_disable_secure_windows_title),
                    summary = stringResource(R.string.custom_disable_secure_windows_summary),
                    checked = disableSecureWin,
                    onCheckedChange = {
                        disableSecureWin = it
                        putSecureBool(context, "disable_secure_windows", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = if (isEs) "Sin restricción en Android/data y obb" else "No storage restriction (Android/data & obb)",
                    summary = if (isEs) "Permite que los exploradores de archivos accedan a Android/data y Android/obb"
                    else "Allow file managers to open Android/data and Android/obb directories",
                    checked = noStorageRestrict,
                    onCheckedChange = {
                        noStorageRestrict = it
                        putSecureBool(context, "custom_no_storage_restrict", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = if (isEs) "Ocultar detección de capturas y grabación" else "Hide screen capture & recording status",
                    summary = if (isEs) "Impide que bancos y apps sepan cuándo haces captura o grabas pantalla"
                    else "Prevent apps from detecting screenshots or screen recording via callbacks",
                    checked = hideScreenCapture,
                    onCheckedChange = {
                        hideScreenCapture = it
                        Settings.Global.putInt(context.contentResolver, "hide_screen_capture_status", if (it) 1 else 0)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = if (isEs) "Ocultar ubicación simulada (Mock Location)" else "Override mock location detection",
                    summary = if (isEs) "Oculta isMock() para que las apps no bloqueen ubicaciones simuladas"
                    else "Hide mock provider flag from apps checking Location.isMock()",
                    checked = overrideMockLocation,
                    onCheckedChange = {
                        overrideMockLocation = it
                        runCatching {
                            android.os.SystemProperties.set("persist.sys.override_mock_location", if (it) "true" else "false")
                        }
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_sensor_off_title),
                    summary = stringResource(R.string.custom_sensor_off_summary),
                    checked = allSensorsOff,
                    onCheckedChange = {
                        allSensorsOff = it
                        sensorPrivacy?.setAllSensorPrivacy(it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_usb_lock_title),
                    summary = stringResource(R.string.custom_usb_lock_summary),
                    checked = usbBlockLocked,
                    onCheckedChange = {
                        usbBlockLocked = it
                        putSecureBool(context, "custom_usb_block_locked", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = stringResource(R.string.custom_power_lock_title),
                    summary = stringResource(R.string.custom_power_lock_summary),
                    checked = lockBlockPower,
                    onCheckedChange = {
                        lockBlockPower = it
                        putSecureBool(context, "custom_lockscreen_block_power", it)
                    }
                )
                SectionDivider()
                val rebootOpts = listOf(0, 6, 12, 24, 72)
                val rebootIdx = rebootOpts.indices.minByOrNull { kotlin.math.abs(rebootOpts[it] - autoRebootHours) } ?: 0
                SegmentedRow(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.custom_auto_reboot_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "6 h",
                        "12 h",
                        "24 h",
                        "72 h",
                    ),
                    selectedIndex = rebootIdx,
                    onSelect = { idx ->
                        val h = rebootOpts[idx]
                        autoRebootHours = h
                        putSecureInt(context, "custom_auto_reboot_hours", h)
                    }
                )
            }

            SectionCard(
                title = if (isEs) "Portapapeles" else "Clipboard",
                icon = Icons.Rounded.Tune,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_secure_paste_title),
                    summary = if (isEs) "Controla qué apps pueden leer el portapapeles sin pulsar Pegar"
                    else "Control which apps can read clipboard content without an explicit Paste",
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.privacy.ClipboardAccessSettings", R.string.custom_secure_paste_title)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_show_clipboard_overlay_title),
                    summary = stringResource(R.string.custom_show_clipboard_overlay_summary),
                    checked = showClipboardOverlay,
                    onCheckedChange = {
                        showClipboardOverlay = it
                        putSecureBool(context, "custom_show_clipboard_overlay", it)
                    }
                )
                SectionDivider()
                val clipClearOptionsMs = listOf(0, 60_000, 300_000, 3_600_000)
                val clipClearIndex = clipClearOptionsMs.indices.minByOrNull {
                    kotlin.math.abs(clipClearOptionsMs[it] - clipboardAutoClearMs)
                } ?: 0
                SegmentedRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.custom_clipboard_auto_clear_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "1 min",
                        "5 min",
                        "1 h",
                    ),
                    selectedIndex = clipClearIndex,
                    onSelect = { idx ->
                        val ms = clipClearOptionsMs[idx]
                        clipboardAutoClearMs = ms
                        putSecureBool(context, Settings.Secure.CLIPBOARD_AUTO_CLEAR_ENABLED, ms > 0)
                        if (ms > 0) {
                            Settings.Secure.putLongForUser(
                                context.contentResolver,
                                Settings.Secure.CLIPBOARD_AUTO_CLEAR_TIMEOUT,
                                ms.toLong(),
                                android.os.UserHandle.USER_CURRENT
                            )
                        }
                        // Ensure legacy secondary timer stays disabled so only ClipboardService runs
                        putSecureInt(context, "custom_clipboard_auto_clear_sec", 0)
                    }
                )
            }
        }
    }
}

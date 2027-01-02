/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.UserHandle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import lineageos.providers.LineageSettings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.customos.settings.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import androidx.compose.foundation.lazy.LazyListScope

private val SYSTEM_GAMING_KEYWORDS = arrayOf(
    "system", "sistema", "game", "gamemode", "gamespace", "juegos",
    "thermal", "termico", "optimiz", "dexopt", "zram", "cache", "engine", "motor", "mantenimiento"
)
private val SYSTEM_BATTERY_KEYWORDS = arrayOf(
    "system", "sistema", "battery", "bateria", "power", "energia", "60hz", "120hz", "refresh",
    "wakelock", "alarm", "smart pixels", "oled", "bypass", "charging", "carga", "lte", "doze", "wake"
)
private val SYSTEM_AUTOMATION_KEYWORDS = arrayOf(
    "system", "sistema", "automation", "automatizacion", "autostart", "nirvana", "focus",
    "concentracion", "voltage", "sleep", "sueno", "nocturno", "mahout", "workflow", "flujo",
    "n8n", "tasker", "ia", "ai", "mcp"
)
private val SYSTEM_ANIMATIONS_KEYWORDS = arrayOf(
    "system", "sistema", "anim", "velocidad", "scale", "crt", "apagado", "screen", "reboot",
    "reinicio", "recovery", "ime", "keyboard", "teclado", "hdr", "brightness", "brillo",
    "stabilization", "estabilizacion", "battery ring", "anillo", "screenshot", "captura", "clipboard"
)
private val SYSTEM_CALLS_KEYWORDS = arrayOf(
    "system", "sistema", "call", "llamada", "flash", "vibrar", "vibrate",
    "bluetooth", "wifi", "hotspot", "timeout", "conectividad"
)
private val SYSTEM_BACKUP_KEYWORDS = arrayOf(
    "system", "sistema", "backup", "copia", "json", "export", "import", "restaurar", "restore",
    "blueos", "appdatabackup", "swift", "monet", "mist", "nirvana", "theme"
)

internal fun LazyListScope.systemEnhancementsSection(
    shouldShowSection: (EnhancementCategory, Array<out String>) -> Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val showGaming = shouldShowSection(EnhancementCategory.SYSTEM, SYSTEM_GAMING_KEYWORDS)
    val showBattery = shouldShowSection(EnhancementCategory.SYSTEM, SYSTEM_BATTERY_KEYWORDS)
    val showAutomation = shouldShowSection(EnhancementCategory.SYSTEM, SYSTEM_AUTOMATION_KEYWORDS)
    val showAnimations = shouldShowSection(EnhancementCategory.SYSTEM, SYSTEM_ANIMATIONS_KEYWORDS)
    val showCalls = shouldShowSection(EnhancementCategory.SYSTEM, SYSTEM_CALLS_KEYWORDS)
    val showBackup = shouldShowSection(EnhancementCategory.SYSTEM, SYSTEM_BACKUP_KEYWORDS)
    if (!showGaming && !showBattery && !showAutomation && !showAnimations && !showCalls && !showBackup) return
    item(key = "section_system") {
        SystemEnhancementsSectionContent(
            showGaming = showGaming,
            showBattery = showBattery,
            showAutomation = showAutomation,
            showAnimations = showAnimations,
            showCalls = showCalls,
            showBackup = showBackup,
            onLaunchSubSetting = onLaunchSubSetting,
        )
    }
}

@Composable
private fun SystemEnhancementsSectionContent(
    showGaming: Boolean,
    showBattery: Boolean,
    showAutomation: Boolean,
    showAnimations: Boolean,
    showCalls: Boolean,
    showBackup: Boolean,
    onLaunchSubSetting: (String, Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var activeDialog by remember { mutableStateOf(ActiveDialog.NONE) }
    var backupBusy by remember { mutableStateOf(false) }
    var restoredCountPrompt by remember { mutableStateOf<Int?>(null) }
    var flashCallMode by remember { mutableIntStateOf(getSecureInt(context, "custom_flash_on_call_mode", 0).coerceIn(0, 3)) }
    var flashCallIgnoreDnd by remember { mutableStateOf(getSecureBool(context, "custom_flash_on_call_ignore_dnd", false)) }
    var flashCallRate by remember { mutableIntStateOf(getSecureInt(context, "custom_flash_on_call_rate", 2).coerceIn(1, 5)) }
    var wakeOnPlug by remember {
        mutableStateOf(
            LineageSettings.Global.getInt(context.contentResolver, LineageSettings.Global.WAKE_WHEN_PLUGGED_OR_UNPLUGGED, 1) == 1
        )
    }
    var batterySaver60Hz by remember { mutableStateOf(getSystemBool(context, "low_power_refresh_rate", true)) }
    var smartPixelsEnabled by remember { mutableStateOf(getSecureBool(context, "custom_smart_pixels_enabled", false)) }
    var smartPixelsOnPowerSave by remember { mutableStateOf(getSecureBool(context, "custom_smart_pixels_on_power_save", false)) }
    var smartPixelsPattern by remember { mutableIntStateOf(getSecureInt(context, "custom_smart_pixels_pattern", 25)) }
    var hdrBrightnessEnabled by remember {
        mutableStateOf(
            Settings.Secure.getIntForUser(
                context.contentResolver, Settings.Secure.HDR_BRIGHTNESS_ENABLED, 1,
                android.os.UserHandle.USER_CURRENT
            ) != 0
        )
    }
    var hdrBoostPct by remember {
        mutableIntStateOf(
            (Settings.Secure.getFloatForUser(
                context.contentResolver, Settings.Secure.HDR_BRIGHTNESS_BOOST_LEVEL, 1.0f,
                android.os.UserHandle.USER_CURRENT
            ) * 100f).toInt().coerceIn(0, 100)
        )
    }
    var hideImeSpace by remember { mutableStateOf(getSecureBool(context, "custom_hide_ime_space", false)) }
    var screenStabilization by remember { mutableStateOf(getSecureBool(context, "custom_screen_stabilization", false)) }
    var screenStabStrength by remember { mutableIntStateOf(getSecureInt(context, "custom_screen_stabilization_strength", 2).coerceIn(1, 3)) }
    var batteryRingEnabled by remember { mutableStateOf(getSecureBool(context, "custom_battery_ring_enabled", false)) }
    var batteryRingThickness by remember { mutableIntStateOf(getSecureInt(context, "custom_battery_ring_thickness", 3).coerceIn(2, 7)) }
    var cameraRingIndicators by remember {
        mutableStateOf(
            getSecureBool(context, com.customos.settings.display.BatteryRingService.KEY_INDICATORS, true)
        )
    }
    var screenshotHideStatus by remember { mutableStateOf(getSecureBool(context, "custom_screenshot_hide_statusbar", false)) }
    var screenshotCopyClip by remember { mutableStateOf(getSecureBool(context, "custom_screenshot_copy_clipboard", false)) }
    var screenshotClipOnly by remember { mutableStateOf(getSecureBool(context, "custom_screenshot_clipboard_only", false)) }
    var bypassCharging by remember { mutableStateOf(getSecureBool(context, "custom_bypass_charging", false)) }
    var bypassChargingGame by remember { mutableStateOf(getSecureBool(context, "custom_bypass_charging_game", false)) }
    var forceLteCaSim0 by remember {
        mutableStateOf(Settings.Global.getInt(context.contentResolver, "force_lte_ca_0", 0) == 1)
    }
    var forceLteCaSim1 by remember {
        mutableStateOf(Settings.Global.getInt(context.contentResolver, "force_lte_ca_1", 0) == 1)
    }
    var advancedReboot by remember { mutableStateOf(getLineageSecureBool(context, LineageSettings.Secure.ADVANCED_REBOOT, false)) }
    var screenOffAnim by remember { mutableIntStateOf(getSystemInt(context, "screen_off_animation", 0).coerceIn(0, 16)) }
    var incallVibConnect by remember { mutableStateOf(getSecureBool(context, "custom_incall_vibrate_connect", true)) }
    var incallVibDisconnect by remember { mutableStateOf(getSecureBool(context, "custom_incall_vibrate_disconnect", true)) }
    var aggressiveDoze by remember { mutableStateOf(getSecureBool(context, "custom_aggressive_doze", false)) }
    var btTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_bt_off_timeout_min", 0)) }
    var wifiTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_wifi_off_timeout_min", 0)) }
    var hotspotTimeout by remember { mutableIntStateOf(getSecureInt(context, "custom_hotspot_off_timeout_min", 0)) }
    var animScale by remember {
        mutableStateOf(
            Settings.Global.getFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, 1.0f)
        )
    }
    val screenOffAnimEntries = remember(isEs) {
        if (isEs) arrayOf(
            "Predeterminada", "CRT", "Escala", "Agujero negro", "Cortina cine", "Portal OLED",
            "Iris", "Desaturar", "Fuego (Burn)", "Partículas", "Cristales (Shatter)",
            "Neón", "Semitono", "Flash", "Térmico", "Página (Peel)", "Onda (Ripple)"
        )
        else arrayOf(
            "Default", "CRT", "Scale", "Blackhole", "Cinema shutter", "OLED portal",
            "Iris", "Desaturate", "Burn", "Particle", "Shatter",
            "Neon", "Halftone", "Flash", "Thermal", "Peel", "Ripple"
        )
    }
    val screenOffAnimValues = remember {
        arrayOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15", "16")
    }
    val screenOffAnimSummary = screenOffAnimEntries.getOrElse(screenOffAnim) { screenOffAnimEntries[0] }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null && !backupBusy) {
            backupBusy = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { CustomSettingsBackup.exportToUri(context, uri) }
                }
                backupBusy = false
                val msg = res.fold(
                    onSuccess = { n ->
                        if (isEs) "Copia exportada ($n ajustes)" else "Backup exported ($n settings)"
                    },
                    onFailure = {
                        if (isEs) "Error al exportar copia" else "Failed to export backup"
                    }
                )
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null && !backupBusy) {
            backupBusy = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { CustomSettingsBackup.importFromUri(context, uri) }
                }
                backupBusy = false
                res.fold(
                    onSuccess = { n ->
                        if (n > 0) {
                            restoredCountPrompt = n
                        } else {
                            Toast.makeText(
                                context,
                                if (isEs) "No se encontraron ajustes para restaurar"
                                else "No matching settings found to restore",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onFailure = {
                        Toast.makeText(
                            context,
                            if (isEs) "Error al restaurar copia" else "Failed to restore backup",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (showGaming) {
            SectionCard(
                title = if (isEs) "Juegos y rendimiento" else "Gaming & performance",
                icon = Icons.Rounded.SportsEsports,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.SportsEsports,
                    title = stringResource(R.string.custom_gamemode_title),
                    summary = stringResource(R.string.custom_gamemode_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.gamemode.GameModeSettings", R.string.custom_gamemode_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.SportsEsports,
                    title = "GameSpace",
                    summary = if (isEs) "Panel flotante de juegos, Danmaku y bloqueo de tasa de refresco (Hz)"
                    else "Floating game dashboard, Danmaku notifications & refresh rate lock",
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "io.chaldeaprjkt.gamespace",
                                        "io.chaldeaprjkt.gamespace.settings.SettingsActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_thermal_row_title),
                    summary = stringResource(R.string.custom_thermal_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.thermal.ThermalProfilesSettings", R.string.custom_thermal_row_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_optimization_engine_title),
                    summary = stringResource(R.string.custom_optimization_engine_summary),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "com.lunaris.optimizer",
                                        "com.lunaris.optimizer.MainActivity"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                )
            }
        }

        if (showBattery) {
            SectionCard(
                title = if (isEs) "Batería y energía" else "Battery & power",
                icon = Icons.Rounded.BatteryChargingFull,
                tone = SectionTone.PRIMARY
            ) {
                SwitchRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.battery_saver_refresh_rate_title),
                    summary = stringResource(R.string.battery_saver_refresh_rate_summary),
                    checked = batterySaver60Hz,
                    onCheckedChange = {
                        batterySaver60Hz = it
                        putSystemBool(context, "low_power_refresh_rate", it)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_per_app_refresh_title),
                    summary = if (isEs) "Fija 60 Hz, 120 Hz o Automático para cada aplicación"
                    else "Set 60 Hz, 120 Hz, or Auto refresh rate per application",
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.display.PerAppRefreshRateSettings", R.string.custom_per_app_refresh_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_wakelock_alarm_blocker_title),
                    summary = if (isEs) "Bloquea wakelocks parciales y alarmas abusivas en segundo plano"
                    else "Block abusive partial wakelocks and background app alarms",
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.power.WakelockAlarmBlockerSettings", R.string.custom_wakelock_alarm_blocker_title)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_smart_pixels_title),
                    summary = if (isEs) "Apaga píxeles OLED con desplazamiento anti-quemado para ahorrar batería"
                    else "Turn off OLED pixels with anti-burn-in shifting to save battery",
                    checked = smartPixelsEnabled,
                    onCheckedChange = {
                        smartPixelsEnabled = it
                        putSecureBool(context, "custom_smart_pixels_enabled", it)
                        com.customos.settings.display.SmartPixelsService.sync(context)
                    }
                )
                if (smartPixelsEnabled || smartPixelsOnPowerSave) {
                    val spOpts = listOf(12, 25, 50)
                    val spIdx = spOpts.indexOf(smartPixelsPattern).coerceAtLeast(0)
                    SegmentedRow(
                        icon = Icons.Rounded.Tune,
                        title = if (isEs) "Píxeles apagados" else "Pixels turned off",
                        options = listOf("12%", "25%", "50%"),
                        selectedIndex = spIdx,
                        onSelect = { idx ->
                            smartPixelsPattern = spOpts[idx]
                            putSecureInt(context, "custom_smart_pixels_pattern", smartPixelsPattern)
                            com.customos.settings.display.SmartPixelsService.sync(context)
                        }
                    )
                }
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = if (isEs) "Activar Smart Pixels en Ahorro de batería" else "Enable Smart Pixels on Battery Saver",
                    summary = if (isEs) "Se enciende solo al activar el ahorro de batería"
                    else "Automatically activate when Battery Saver turns on",
                    checked = smartPixelsOnPowerSave,
                    onCheckedChange = {
                        smartPixelsOnPowerSave = it
                        putSecureBool(context, "custom_smart_pixels_on_power_save", it)
                        com.customos.settings.display.SmartPixelsService.sync(context)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = if (isEs) "Carga directa (Bypass Charging)" else "Bypass Charging",
                    summary = if (isEs) "Alimenta el teléfono directo desde el cargador congelando la batería en su nivel actual (0 calor / 0 desgaste)"
                    else "Power the device directly from the charger while holding the battery at its current level",
                    checked = bypassCharging,
                    onCheckedChange = {
                        bypassCharging = it
                        putSecureBool(context, "custom_bypass_charging", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.SportsEsports,
                    title = if (isEs) "Bypass automático en Modo Juego" else "Auto Bypass Charging in Game Mode",
                    summary = if (isEs) "Activa carga directa automáticamente al jugar enchufado y vuelve a cargar al salir"
                    else "Automatically enable bypass charging while playing games plugged in",
                    checked = bypassChargingGame,
                    onCheckedChange = {
                        bypassChargingGame = it
                        putSecureBool(context, "custom_bypass_charging_game", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = if (isEs) "Forzar LTE Carrier Aggregation (SIM 1)" else "Force LTE Carrier Aggregation (SIM 1)",
                    summary = if (isEs) "Fuerza la agregación de bandas 4G+/LTE+ en la ranura SIM 1"
                    else "Force LTE+ / 4G+ carrier aggregation override on SIM slot 1",
                    checked = forceLteCaSim0,
                    onCheckedChange = {
                        forceLteCaSim0 = it
                        Settings.Global.putInt(context.contentResolver, "force_lte_ca_0", if (it) 1 else 0)
                        Settings.Global.putInt(context.contentResolver, "force_lte_ca", if (it || forceLteCaSim1) 1 else 0)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = if (isEs) "Forzar LTE Carrier Aggregation (SIM 2)" else "Force LTE Carrier Aggregation (SIM 2)",
                    summary = if (isEs) "Fuerza la agregación de bandas 4G+/LTE+ en la ranura SIM 2 / eSIM"
                    else "Force LTE+ / 4G+ carrier aggregation override on SIM slot 2 / eSIM",
                    checked = forceLteCaSim1,
                    onCheckedChange = {
                        forceLteCaSim1 = it
                        Settings.Global.putInt(context.contentResolver, "force_lte_ca_1", if (it) 1 else 0)
                        Settings.Global.putInt(context.contentResolver, "force_lte_ca", if (forceLteCaSim0 || it) 1 else 0)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_doze_title),
                    summary = stringResource(R.string.custom_doze_summary),
                    checked = aggressiveDoze,
                    onCheckedChange = {
                        aggressiveDoze = it
                        putSecureBool(context, "custom_aggressive_doze", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = stringResource(R.string.custom_wake_on_plug_title),
                    summary = stringResource(R.string.custom_wake_on_plug_summary),
                    checked = wakeOnPlug,
                    onCheckedChange = {
                        wakeOnPlug = it
                        LineageSettings.Global.putInt(
                            context.contentResolver,
                            LineageSettings.Global.WAKE_WHEN_PLUGGED_OR_UNPLUGGED,
                            if (it) 1 else 0
                        )
                    }
                )
            }
        }

        if (showAutomation) {
            SectionCard(
                title = if (isEs) "Apps y automatización" else "Apps & automation",
                icon = Icons.Rounded.Refresh,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.custom_app_auto_row_title),
                    summary = stringResource(R.string.custom_app_auto_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.automation.AppAutomationSettings", R.string.custom_app_auto_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_autostart_row_title),
                    summary = stringResource(R.string.custom_autostart_row_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.autostart.AutostartSettings", R.string.custom_autostart_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.nirvana_mode_title),
                    summary = stringResource(R.string.nirvana_mode_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.nirvana.NirvanaModeSettings", R.string.nirvana_mode_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_sleep_mode_title),
                    summary = stringResource(R.string.custom_sleep_mode_summary),
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.automation.SleepModeSettings", R.string.custom_sleep_mode_title)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Mahout (Automatización visual IA)" else "Mahout (AI Workflow Automation)",
                    summary = if (isEs) "Flujos tipo n8n/Tasker con nodos locales, Gemini Nano, RAG y MCP"
                    else "Visual n8n/Tasker DAG workflows with local nodes, Gemini Nano, RAG & MCP",
                    onClick = {
                        val direct = Intent().apply {
                            setClassName("com.mob8n", "com.mob8n.MainActivity")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val launched = runCatching { context.startActivity(direct) }.isSuccess
                        if (!launched) {
                            val launch = context.packageManager.getLaunchIntentForPackage("com.mob8n")
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(launch) }
                            } else {
                                Toast.makeText(
                                    context,
                                    if (isEs) "Mahout no está instalado" else "Mahout is not installed",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }
        }

        if (showAnimations) {
            SectionCard(
                title = if (isEs) "Animaciones y sistema" else "Animations & system",
                icon = Icons.Rounded.Speed,
                tone = SectionTone.PRIMARY
            ) {
                val animScales = listOf(0f, 0.5f, 0.75f, 1.0f)
                val animScaleIdx = animScales.indices.minByOrNull { kotlin.math.abs(animScales[it] - animScale) } ?: 3
                SegmentedRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_anim_scale_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        "0.5x",
                        "0.75x",
                        "1.0x",
                    ),
                    selectedIndex = animScaleIdx,
                    onSelect = { idx ->
                        val v = animScales[idx]
                        animScale = v
                        Settings.Global.putFloat(context.contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, v)
                        Settings.Global.putFloat(context.contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, v)
                        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, v)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = if (isEs) "Animación de apagado de pantalla" else "Screen-off animation",
                    summary = screenOffAnimSummary,
                    onClick = { activeDialog = ActiveDialog.SCREEN_OFF_ANIM }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = stringResource(R.string.custom_advanced_reboot_title),
                    summary = stringResource(R.string.custom_advanced_reboot_summary),
                    checked = advancedReboot,
                    onCheckedChange = {
                        advancedReboot = it
                        putLineageSecureBool(context, LineageSettings.Secure.ADVANCED_REBOOT, it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Ocultar franja vacía bajo el teclado (IME)" else "Hide empty space below keyboard (IME)",
                    summary = if (isEs) "Elimina la barra inferior vacía al usar navegación por gestos"
                    else "Remove the empty navigation bar area under the keyboard in gesture mode",
                    checked = hideImeSpace,
                    onCheckedChange = {
                        hideImeSpace = it
                        putSecureBool(context, "custom_hide_ime_space", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Bolt,
                    title = if (isEs) "Brillo HDR automático" else "HDR brightness boost",
                    summary = if (isEs) "Desactívalo para evitar picos cegadores en fotos y vídeos HDR"
                    else "Turn off to avoid blinding brightness spikes in HDR photos and videos",
                    checked = hdrBrightnessEnabled,
                    onCheckedChange = {
                        hdrBrightnessEnabled = it
                        Settings.Secure.putIntForUser(
                            context.contentResolver, Settings.Secure.HDR_BRIGHTNESS_ENABLED,
                            if (it) 1 else 0, android.os.UserHandle.USER_CURRENT
                        )
                    }
                )
                if (hdrBrightnessEnabled) {
                    SliderRow(
                        icon = Icons.Rounded.Tune,
                        title = if (isEs) "Intensidad del brillo HDR" else "HDR brightness intensity",
                        value = hdrBoostPct.toFloat(),
                        valueRange = 0f..100f,
                        step = 10,
                        valueLabel = "$hdrBoostPct%",
                        onValueChange = { v ->
                            hdrBoostPct = v.toInt()
                            Settings.Secure.putFloatForUser(
                                context.contentResolver, Settings.Secure.HDR_BRIGHTNESS_BOOST_LEVEL,
                                hdrBoostPct / 100f, android.os.UserHandle.USER_CURRENT
                            )
                        }
                    )
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.custom_screen_stabilization_title),
                    summary = if (isEs) "Micro-estabiliza la pantalla con el giroscopio al leer andando o en transporte (tiene tile QS)"
                    else "Micro-stabilize the display using the gyroscope while walking or in transit (QS tile available)",
                    checked = screenStabilization,
                    onCheckedChange = {
                        screenStabilization = it
                        putSecureBool(context, "custom_screen_stabilization", it)
                    }
                )
                if (screenStabilization) {
                    SegmentedRow(
                        icon = Icons.Rounded.Tune,
                        title = if (isEs) "Fuerza de estabilización" else "Stabilization strength",
                        options = if (isEs) listOf("Suave", "Media", "Alta") else listOf("Low", "Medium", "High"),
                        selectedIndex = (screenStabStrength - 1).coerceIn(0, 2),
                        onSelect = { idx ->
                            screenStabStrength = idx + 1
                            putSecureInt(context, "custom_screen_stabilization_strength", screenStabStrength)
                        }
                    )
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.BatteryChargingFull,
                    title = if (isEs) "Anillo de batería en cámara frontal" else "Punch-hole battery ring",
                    summary = if (isEs) "Aro neón alrededor del recorte de cámara con animación de carga rápida"
                    else "Neon ring around the front camera cutout with live fast-charge pulse",
                    checked = batteryRingEnabled,
                    onCheckedChange = {
                        batteryRingEnabled = it
                        putSecureBool(context, "custom_battery_ring_enabled", it)
                        com.customos.settings.display.BatteryRingService.sync(context)
                    }
                )
                if (batteryRingEnabled) {
                    SliderRow(
                        icon = Icons.Rounded.Tune,
                        title = if (isEs) "Grosor del anillo" else "Ring thickness",
                        value = batteryRingThickness.toFloat(),
                        valueRange = 2f..7f,
                        step = 1,
                        valueLabel = "${batteryRingThickness} dp",
                        onValueChange = { v ->
                            batteryRingThickness = v.toInt()
                            putSecureInt(context, "custom_battery_ring_thickness", batteryRingThickness)
                            com.customos.settings.display.BatteryRingService.sync(context)
                        }
                    )
                    SectionDivider()
                    SwitchRow(
                        icon = Icons.Rounded.Tune,
                        title = stringResource(R.string.custom_camera_ring_indicators_title),
                        summary = stringResource(R.string.custom_camera_ring_indicators_summary),
                        checked = cameraRingIndicators,
                        onCheckedChange = {
                            cameraRingIndicators = it
                            putSecureBool(
                                context,
                                com.customos.settings.display.BatteryRingService.KEY_INDICATORS,
                                it
                            )
                            com.customos.settings.display.BatteryRingService.sync(context)
                        }
                    )
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Ocultar barra de estado en capturas" else "Hide status bar in screenshots",
                    summary = if (isEs) "Recorta automáticamente la barra superior para capturas limpias"
                    else "Automatically crop the top status bar for clean screenshots",
                    checked = screenshotHideStatus,
                    onCheckedChange = {
                        screenshotHideStatus = it
                        putSecureBool(context, "custom_screenshot_hide_statusbar", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Copiar capturas al portapapeles" else "Auto-copy screenshots to clipboard",
                    summary = if (isEs) "Deja la captura lista para pegar al instante en cualquier chat"
                    else "Put screenshots directly into the clipboard for instant pasting",
                    checked = screenshotCopyClip,
                    onCheckedChange = {
                        screenshotCopyClip = it
                        putSecureBool(context, "custom_screenshot_copy_clipboard", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Solo portapapeles (no llenar galería)" else "Clipboard-only screenshots",
                    summary = if (isEs) "Copia al portapapeles y elimina el archivo temporal tras 60 s"
                    else "Copy to clipboard and auto-clean temporary file after 60 s",
                    checked = screenshotClipOnly,
                    onCheckedChange = {
                        screenshotClipOnly = it
                        putSecureBool(context, "custom_screenshot_clipboard_only", it)
                    }
                )
            }
        }

        if (showCalls) {
            SectionCard(
                title = if (isEs) "Llamadas y conectividad" else "Calls & connectivity",
                icon = Icons.Rounded.Wifi,
                tone = SectionTone.PRIMARY
            ) {
                SegmentedRow(
                    icon = Icons.Rounded.Bolt,
                    title = stringResource(R.string.custom_flash_call_title),
                    options = listOf(
                        stringResource(R.string.custom_udfps_ring_off),
                        stringResource(R.string.custom_flash_call_ringer),
                        stringResource(R.string.custom_flash_call_silent),
                        stringResource(R.string.custom_flash_call_always),
                    ),
                    selectedIndex = flashCallMode,
                    onSelect = { idx ->
                        flashCallMode = idx
                        putSecureInt(context, "custom_flash_on_call_mode", idx)
                    }
                )
                AnimatedVisibility(
                    visible = flashCallMode != 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        SectionDivider()
                        SwitchRow(
                            icon = Icons.Rounded.Shield,
                            title = stringResource(R.string.custom_flash_call_ignore_dnd_title),
                            summary = stringResource(R.string.custom_flash_call_ignore_dnd_summary),
                            checked = flashCallIgnoreDnd,
                            onCheckedChange = {
                                flashCallIgnoreDnd = it
                                putSecureBool(context, "custom_flash_on_call_ignore_dnd", it)
                            }
                        )
                        SectionDivider()
                        SliderRow(
                            icon = Icons.Rounded.Speed,
                            title = stringResource(R.string.custom_flash_call_rate_title),
                            value = flashCallRate.toFloat(),
                            valueRange = 1f..5f,
                            step = 1,
                            valueLabel = "$flashCallRate Hz",
                            onValueChange = {
                                val v = it.toInt().coerceIn(1, 5)
                                flashCallRate = v
                                putSecureInt(context, "custom_flash_on_call_rate", v)
                            }
                        )
                    }
                }
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_incall_vibrate_connect_title),
                    summary = stringResource(R.string.custom_incall_vibrate_connect_summary),
                    checked = incallVibConnect,
                    onCheckedChange = {
                        incallVibConnect = it
                        putSecureBool(context, "custom_incall_vibrate_connect", it)
                    }
                )
                SectionDivider()
                SwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = stringResource(R.string.custom_incall_vibrate_disconnect_title),
                    summary = stringResource(R.string.custom_incall_vibrate_disconnect_summary),
                    checked = incallVibDisconnect,
                    onCheckedChange = {
                        incallVibDisconnect = it
                        putSecureBool(context, "custom_incall_vibrate_disconnect", it)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.custom_bt_timeout_title),
                    value = btTimeout.toFloat(),
                    valueRange = 0f..30f,
                    step = 5,
                    valueLabel = if (btTimeout == 0) stringResource(R.string.custom_never) else "$btTimeout min",
                    onValueChange = {
                        btTimeout = it.toInt()
                        putSecureInt(context, "custom_bt_off_timeout_min", btTimeout)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.custom_wifi_timeout_title),
                    value = wifiTimeout.toFloat(),
                    valueRange = 0f..30f,
                    step = 5,
                    valueLabel = if (wifiTimeout == 0) stringResource(R.string.custom_never) else "$wifiTimeout min",
                    onValueChange = {
                        wifiTimeout = it.toInt()
                        putSecureInt(context, "custom_wifi_off_timeout_min", wifiTimeout)
                    }
                )
                SectionDivider()
                SliderRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.custom_hotspot_timeout_title),
                    value = hotspotTimeout.toFloat(),
                    valueRange = 0f..30f,
                    step = 5,
                    valueLabel = if (hotspotTimeout == 0) stringResource(R.string.custom_never) else "$hotspotTimeout min",
                    onValueChange = {
                        hotspotTimeout = it.toInt()
                        putSecureInt(context, "custom_hotspot_off_timeout_min", hotspotTimeout)
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Wifi,
                    title = stringResource(R.string.custom_hotspot_clients_title),
                    summary = if (isEs) "Ver dispositivos conectados, ocultar SSID, fijar límite y bloquear clientes"
                    else "View connected devices, hide SSID, limit clients, and block MACs",
                    onClick = {
                        onLaunchSubSetting("com.customos.settings.network.HotspotClientManagerSettings", R.string.custom_hotspot_clients_title)
                    }
                )
            }
        }

        if (showBackup) {
            SectionCard(
                title = if (isEs) "Copia de seguridad (Apps y JSON)" else "Backup & restore (Apps & JSON)",
                icon = Icons.Rounded.Refresh,
                tone = SectionTone.PRIMARY
            ) {
                NavigationRow(
                    icon = Icons.Rounded.Refresh,
                    title = if (isEs) "Copia de apps y datos (AppDataBackup)" else "App & Data Backup (Swift Backup)",
                    summary = if (isEs) "Respalda y restaura apps, datos privados, llamadas, SMS y Wi-Fi sin root"
                    else "Back up and restore apps, private data, call logs, SMS & Wi-Fi without root",
                    onClick = {
                        runCatching {
                            val launch = context.packageManager.getLaunchIntentForPackage("com.android.appdatabackup")
                                ?: Intent(Intent.ACTION_MAIN).apply {
                                    component = ComponentName(
                                        "com.android.appdatabackup",
                                        "com.android.appdatabackup.AppDataBackupActivity"
                                    )
                                }
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(launch)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                if (isEs) "AppDataBackup no disponible" else "AppDataBackup unavailable",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Refresh,
                    title = if (isEs) "Exportar ajustes de CustomOS" else "Export CustomOS settings",
                    summary = if (isEs) "Guarda tus ajustes personalizados en un archivo JSON portátil"
                    else "Save your custom preferences to a portable JSON file",
                    onClick = { exportBackupLauncher.launch("customos_settings.json") }
                )
                SectionDivider()
                NavigationRow(
                    icon = Icons.Rounded.Tune,
                    title = if (isEs) "Importar ajustes de CustomOS" else "Import CustomOS settings",
                    summary = if (isEs) "Restaura ajustes guardados previamente desde un archivo JSON"
                    else "Restore previously saved preferences from a JSON file",
                    onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                )
            }
        }
    }
    when (activeDialog) {
        ActiveDialog.SCREEN_OFF_ANIM -> {
            SingleChoiceListDialog(
                title = if (isEs) "Animación de apagado de pantalla" else "Screen-off animation",
                entries = screenOffAnimEntries,
                values = screenOffAnimValues,
                selectedValue = screenOffAnim.toString(),
                onSelect = {
                    val v = (it.toIntOrNull() ?: 0).coerceIn(0, 16)
                    screenOffAnim = v
                    putSystemInt(context, "screen_off_animation", v)
                    activeDialog = ActiveDialog.NONE
                },
                onDismiss = { activeDialog = ActiveDialog.NONE }
            )
        }
        else -> Unit
    }
    restoredCountPrompt?.let { restoredCount ->
        AlertDialog(
            onDismissRequest = { restoredCountPrompt = null },
            title = { Text(stringResource(R.string.custom_backup_restore_done_title)) },
            text = { Text(stringResource(R.string.custom_backup_restore_done_message, restoredCount)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        restoredCountPrompt = null
                        Toast.makeText(context, R.string.custom_restart_systemui_toast, Toast.LENGTH_SHORT).show()
                        context.sendBroadcastAsUser(
                            Intent("org.custom.action.RESTART_SYSTEMUI").setPackage("com.android.systemui"),
                            UserHandle.SYSTEM
                        )
                    }
                ) {
                    Text(stringResource(R.string.custom_backup_restart_systemui))
                }
            },
            dismissButton = {
                TextButton(onClick = { restoredCountPrompt = null }) {
                    Text(stringResource(R.string.custom_backup_restart_later))
                }
            }
        )
    }
}

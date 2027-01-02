/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.Settings
import com.customos.settings.theme.ElixirPastelPalette
import com.customos.settings.theme.VividSettingsIcons
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.customos.settings.R
import androidx.fragment.app.Fragment
import com.android.settingslib.spa.framework.theme.SettingsTheme
import java.text.Normalizer
import java.util.Locale

private val COMBINING_DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")

private fun normalizeForSearch(text: String): String {
    val decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD)
    return COMBINING_DIACRITICS.replace(decomposed, "").lowercase(Locale.ROOT)
}

private data class SearchToolEntry(
    val titleRes: Int,
    val destination: String,
    val icon: ImageVector,
    val keywords: String,
)

private val SEARCH_TOOL_ENTRIES = listOf(
    SearchToolEntry(
        R.string.monet_engine_title,
        "com.customos.settings.MonetSettings",
        Icons.Rounded.Palette,
        "monet theme color chroma luminance accent palette tema colores",
    ),
    SearchToolEntry(
        R.string.custom_app_lock_title,
        "com.customos.settings.applock.AppLockSettings",
        Icons.Rounded.Lock,
        "app lock applock biometric fingerprint privacy bloqueo huella",
    ),
    SearchToolEntry(
        R.string.custom_gamemode_title,
        "com.customos.settings.gamemode.GameModeSettings",
        Icons.Rounded.SportsEsports,
        "game mode gamemode gaming 120hz performance juegos rendimiento",
    ),
    SearchToolEntry(
        R.string.nirvana_mode_title,
        "com.customos.settings.nirvana.NirvanaModeSettings",
        Icons.Rounded.Shield,
        "nirvana focus suspend distractions concentracion",
    ),
    SearchToolEntry(
        R.string.custom_sleep_mode_title,
        "com.customos.settings.automation.SleepModeSettings",
        Icons.Rounded.Tune,
        "sleep mode bedtime night schedule sueno nocturno",
    ),
    SearchToolEntry(
        R.string.custom_spoofing_title,
        "com.customos.settings.spoof.SpoofingSettings",
        Icons.Rounded.Shield,
        "spoof play integrity pif keybox trickystore gameprops banking",
    ),
    SearchToolEntry(
        R.string.obscura_title,
        "com.customos.settings.obscura.ObscuraAppSettings",
        Icons.Rounded.Shield,
        "obscura hide apps sandbox privacy spoof",
    ),
    SearchToolEntry(
        R.string.custom_firewall_row_title,
        "com.customos.settings.firewall.NetworkFirewallSettings",
        Icons.Rounded.Shield,
        "firewall network wifi mobile data vpn cortafuegos red",
    ),
    SearchToolEntry(
        R.string.custom_thermal_row_title,
        "com.customos.settings.thermal.ThermalProfilesSettings",
        Icons.Rounded.Tune,
        "thermal profiles temperature performance termico perfiles",
    ),
    SearchToolEntry(
        R.string.custom_per_app_refresh_title,
        "com.customos.settings.display.PerAppRefreshRateSettings",
        Icons.Rounded.Speed,
        "refresh rate hz 60hz 120hz display tasa refresco",
    ),
    SearchToolEntry(
        R.string.custom_wakelock_alarm_blocker_title,
        "com.customos.settings.power.WakelockAlarmBlockerSettings",
        Icons.Rounded.Tune,
        "wakelock alarm blocker battery power bateria",
    ),
    SearchToolEntry(
        R.string.custom_app_auto_title,
        "com.customos.settings.automation.AppAutomationSettings",
        Icons.Rounded.Refresh,
        "automation rules per app automatizacion reglas",
    ),
    SearchToolEntry(
        R.string.custom_autostart_title,
        "com.customos.settings.autostart.AutostartSettings",
        Icons.Rounded.Tune,
        "autostart boot startup inicio automatico",
    ),
    SearchToolEntry(
        R.string.custom_hotspot_clients_title,
        "com.customos.settings.network.HotspotClientManagerSettings",
        Icons.Rounded.Wifi,
        "hotspot tethering wifi clients punto acceso",
    ),
    SearchToolEntry(
        R.string.custom_speed_test_title,
        "com.customos.settings.network.NetworkSpeedTestSettings",
        Icons.Rounded.Speed,
        "speed test network bandwidth ping velocidad red",
    ),
    SearchToolEntry(
        R.string.custom_haptic_remix_title,
        "com.customos.settings.audio.HapticRemixSettings",
        Icons.Rounded.Vibration,
        "haptic vibration remix vibracion",
    ),
    SearchToolEntry(
        R.string.clipboard_auto_clear_title,
        "com.customos.settings.privacy.ClipboardAutoClearFragment",
        Icons.Rounded.Shield,
        "clipboard auto clear privacy portapapeles",
    ),
    SearchToolEntry(
        R.string.custom_parental_control_title,
        "com.customos.settings.privacy.ParentalControlSettings",
        Icons.Rounded.Shield,
        "parental control quota schedule kids control parental",
    ),
    SearchToolEntry(
        R.string.custom_work_profile_title,
        "com.customos.settings.privacy.WorkProfileSettings",
        Icons.Rounded.Shield,
        "work profile dual apps clone perfil trabajo apps duales",
    ),
    SearchToolEntry(
        R.string.custom_hide_dev_options_title,
        "com.customos.settings.privacy.HideDevOptionsSettings",
        Icons.Rounded.Shield,
        "hide developer options adb usb debugging ocultar desarrollador depuracion banking",
    ),
)

class CustomEnhancements : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val initialCategory = arguments?.getString(ARG_INITIAL_CATEGORY)?.let { name ->
            runCatching { EnhancementCategory.valueOf(name) }.getOrNull()
        }
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SettingsTheme {
                    CustomEnhancementsScreen(
                        initialCategory = initialCategory,
                        onTitleChange = { title ->
                            activity?.title = title
                        },
                        onLaunchSubSetting = { dest, titleRes ->
                            CustomSubScreenLauncher.launch(requireContext(), dest, titleRes)
                        },
                        onLaunchLineagePart = { partKey ->
                            launchLineagePart(requireContext(), partKey)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (arguments?.getString(ARG_INITIAL_CATEGORY).isNullOrBlank()) {
            requireActivity().setTitle(R.string.custom_enhancements_title)
        }
    }

    private fun launchLineagePart(context: Context, key: String) {
        val intent = Intent("org.lineageos.lineageparts.parts.$key").apply {
            component = ComponentName(
                "org.lineageos.lineageparts",
                "org.lineageos.lineageparts.PartsActivity"
            )
            putExtra(":settings:fragment_args_key", key)
        }
        runCatching { context.startActivity(intent) }
    }

    companion object {
        private const val ARG_INITIAL_CATEGORY = "initial_category"

        fun newInstance(categoryName: String): CustomEnhancements =
            CustomEnhancements().apply {
                arguments = Bundle().apply {
                    putString(ARG_INITIAL_CATEGORY, categoryName)
                }
            }
    }
}


@Composable
private fun CustomEnhancementsScreen(
    initialCategory: EnhancementCategory?,
    onTitleChange: (CharSequence) -> Unit,
    onLaunchSubSetting: (String, Int) -> Unit,
    onLaunchLineagePart: (String) -> Unit
) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }
    val rootTitle = stringResource(R.string.custom_enhancements_title)

    var selectedCategory by remember(initialCategory) { mutableStateOf<EnhancementCategory?>(initialCategory) }
    LaunchedEffect(selectedCategory, isEs, rootTitle) {
        val cat = selectedCategory
        onTitleChange(if (cat == null) rootTitle else if (isEs) cat.labelEs else cat.labelEn)
    }
    var searchQuery by remember { mutableStateOf("") }
    var freeFlowSearchExpanded by remember { mutableStateOf(false) }
    var customEnhancementsStyle by remember {
        mutableIntStateOf(
            getSystemInt(context, "custom_enhancements_style", 1).coerceIn(0, 1)
        )
    }
    var settingsIconStyle by remember {
        mutableIntStateOf(VividSettingsIcons.getStyle(context))
    }
    var pastelWarm by remember {
        mutableStateOf(ElixirPastelPalette.isWarmPastelEnabled(context))
    }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                settingsIconStyle = VividSettingsIcons.getStyle(context)
                pastelWarm = ElixirPastelPalette.isWarmPastelEnabled(context)
            }
        }
        val cr = context.contentResolver
        runCatching {
            cr.registerContentObserver(
                Settings.System.getUriFor(VividSettingsIcons.SETTING_KEY),
                false,
                observer
            )
            cr.registerContentObserver(
                Settings.System.getUriFor(ElixirPastelPalette.SETTING_PASTEL_WARM),
                false,
                observer
            )
        }
        onDispose {
            runCatching { cr.unregisterContentObserver(observer) }
        }
    }
    val normalizedQuery = remember(searchQuery) { normalizeForSearch(searchQuery) }
    val queryTokens = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) emptyList()
        else normalizedQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }
    }
    val isDashboardHome = selectedCategory == null && normalizedQuery.isEmpty()
    val isFreeFlowHub = customEnhancementsStyle == 1
    BackHandler(enabled = selectedCategory != null || searchQuery.isNotEmpty() || freeFlowSearchExpanded) {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        } else if (freeFlowSearchExpanded) {
            freeFlowSearchExpanded = false
        } else {
            selectedCategory = null
        }
    }
    val matchingTools = remember(queryTokens, context) {
        if (queryTokens.isEmpty()) emptyList()
        else SEARCH_TOOL_ENTRIES.filter { entry ->
            val haystack = normalizeForSearch(
                "${context.getString(entry.titleRes)} ${entry.keywords}"
            )
            queryTokens.all { token -> haystack.contains(token) }
        }
    }
    fun matchesKeywords(cat: EnhancementCategory, keywords: Array<out String>): Boolean {
        if (queryTokens.isEmpty()) return false
        val haystack = buildString {
            append(normalizeForSearch(cat.labelEn))
            append(' ')
            append(normalizeForSearch(cat.labelEs))
            append(' ')
            append(normalizeForSearch(cat.descEn))
            append(' ')
            append(normalizeForSearch(cat.descEs))
            for (kw in keywords) {
                append(' ')
                append(normalizeForSearch(kw))
            }
        }
        return queryTokens.all { token -> haystack.contains(token) }
    }

    val nestedScrollConnection = rememberNestedScrollInteropConnection()
    CompositionLocalProvider(
        LocalSettingsIconStyle provides settingsIconStyle,
        LocalPastelWarm provides pastelWarm,
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isDashboardHome && !isFreeFlowHub) {
            item {
                val heroBrush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                    )
                )
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroBrush)
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CustomOS",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isEs) "Centro de personalización"
                                    else "Customization hub",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    Toast.makeText(context, R.string.custom_restart_systemui_toast, Toast.LENGTH_SHORT).show()
                                    context.sendBroadcastAsUser(
                                        Intent("org.custom.action.RESTART_SYSTEMUI").setPackage("com.android.systemui"),
                                        UserHandle.SYSTEM
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SystemUI",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuickShortcutChip(
                                icon = Icons.Rounded.Palette,
                                label = "Monet",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.customos.settings.MonetSettings", R.string.monet_engine_title)
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.Lock,
                                label = if (isEs) "App Lock" else "App Lock",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.customos.settings.applock.AppLockSettings", R.string.custom_app_lock_title)
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.SportsEsports,
                                label = if (isEs) "Juegos" else "Games",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onLaunchSubSetting("com.customos.settings.gamemode.GameModeSettings", R.string.custom_gamemode_title)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (isDashboardHome && isFreeFlowHub) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = {
                                Toast.makeText(context, R.string.custom_restart_systemui_toast, Toast.LENGTH_SHORT).show()
                                context.sendBroadcastAsUser(
                                    Intent("org.custom.action.RESTART_SYSTEMUI").setPackage("com.android.systemui"),
                                    UserHandle.SYSTEM
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SystemUI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    freeFlowSearchExpanded = !freeFlowSearchExpanded
                                    if (!freeFlowSearchExpanded) {
                                        searchQuery = ""
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = if (freeFlowSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.ff_search_settings),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = freeFlowSearchExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = if (isEs) "Buscar en CustomOS (reloj, Pulse, gestos, blur…)"
                                    else "Search CustomOS (clock, Pulse, gestures, blur…)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                FreeFlowHeroCard()
            }
        }

        if (!isDashboardHome || !isFreeFlowHub) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (selectedCategory != null && normalizedQuery.isEmpty()) {
                        val activeCat = selectedCategory!!
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { selectedCategory = null }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEs) activeCat.labelEs else activeCat.labelEn,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEs) activeCat.descEs else activeCat.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = if (isEs) "Buscar en CustomOS (reloj, Pulse, gestos, blur…)"
                                else "Search CustomOS (clock, Pulse, gestures, blur…)",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedCategory != null && normalizedQuery.isEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(EnhancementCategory.entries) { cat ->
                                val selected = selectedCategory == cat
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategory = cat },
                                    label = {
                                        Text(
                                            text = if (isEs) cat.labelEs else cat.labelEn,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isDashboardHome && !isFreeFlowHub) {
            val rows = EnhancementCategory.entries.chunked(2)
            rows.forEach { pair ->
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { cat ->
                            BentoCategoryCard(
                                category = cat,
                                isEs = isEs,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedCategory = cat }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (isDashboardHome && isFreeFlowHub) {
            item {
                val monetTitle = stringResource(R.string.monet_engine_title)
                val monetSummary = stringResource(R.string.monet_engine_summary)
                val openCat: (EnhancementCategory) -> Unit = { cat ->
                    freeFlowSearchExpanded = false
                    selectedCategory = cat
                }
                val groups = listOf(
                    listOf(
                        FreeFlowListItem(
                            title = monetTitle,
                            subtitle = monetSummary,
                            icon = Icons.Rounded.ColorLens,
                            circleColor = Color(0xFF1A73E8),
                            onClick = {
                                onLaunchSubSetting(
                                    "com.customos.settings.MonetSettings",
                                    R.string.monet_engine_title
                                )
                            }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.LOOK.labelEs else EnhancementCategory.LOOK.labelEn,
                            subtitle = if (isEs) EnhancementCategory.LOOK.descEs else EnhancementCategory.LOOK.descEn,
                            icon = EnhancementCategory.LOOK.icon,
                            circleColor = Color(0xFF1A73E8),
                            onClick = { openCat(EnhancementCategory.LOOK) }
                        )
                    ),
                    listOf(
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.LOCK.labelEs else EnhancementCategory.LOCK.labelEn,
                            subtitle = if (isEs) EnhancementCategory.LOCK.descEs else EnhancementCategory.LOCK.descEn,
                            icon = EnhancementCategory.LOCK.icon,
                            circleColor = Color(0xFFF57C00),
                            onClick = { openCat(EnhancementCategory.LOCK) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.STATUS_BAR.labelEs else EnhancementCategory.STATUS_BAR.labelEn,
                            subtitle = if (isEs) EnhancementCategory.STATUS_BAR.descEs else EnhancementCategory.STATUS_BAR.descEn,
                            icon = EnhancementCategory.STATUS_BAR.icon,
                            circleColor = Color(0xFFE91E63),
                            onClick = { openCat(EnhancementCategory.STATUS_BAR) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.QS.labelEs else EnhancementCategory.QS.labelEn,
                            subtitle = if (isEs) EnhancementCategory.QS.descEs else EnhancementCategory.QS.descEn,
                            icon = EnhancementCategory.QS.icon,
                            circleColor = Color(0xFFD81B60),
                            onClick = { openCat(EnhancementCategory.QS) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.NOTIFICATIONS.labelEs else EnhancementCategory.NOTIFICATIONS.labelEn,
                            subtitle = if (isEs) EnhancementCategory.NOTIFICATIONS.descEs else EnhancementCategory.NOTIFICATIONS.descEn,
                            icon = EnhancementCategory.NOTIFICATIONS.icon,
                            circleColor = Color(0xFFD99A00),
                            onClick = { openCat(EnhancementCategory.NOTIFICATIONS) }
                        )
                    ),
                    listOf(
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.GESTURES.labelEs else EnhancementCategory.GESTURES.labelEn,
                            subtitle = if (isEs) EnhancementCategory.GESTURES.descEs else EnhancementCategory.GESTURES.descEn,
                            icon = EnhancementCategory.GESTURES.icon,
                            circleColor = Color(0xFF7E57C2),
                            onClick = { openCat(EnhancementCategory.GESTURES) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.PRIVACY.labelEs else EnhancementCategory.PRIVACY.labelEn,
                            subtitle = if (isEs) EnhancementCategory.PRIVACY.descEs else EnhancementCategory.PRIVACY.descEn,
                            icon = EnhancementCategory.PRIVACY.icon,
                            circleColor = Color(0xFF2E8B57),
                            onClick = { openCat(EnhancementCategory.PRIVACY) }
                        ),
                        FreeFlowListItem(
                            title = if (isEs) EnhancementCategory.SYSTEM.labelEs else EnhancementCategory.SYSTEM.labelEn,
                            subtitle = if (isEs) EnhancementCategory.SYSTEM.descEs else EnhancementCategory.SYSTEM.descEn,
                            icon = EnhancementCategory.SYSTEM.icon,
                            circleColor = Color(0xFFE53935),
                            onClick = { openCat(EnhancementCategory.SYSTEM) }
                        )
                    )
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    groups.forEach { group ->
                        FreeFlowGroupedSection(items = group)
                    }
                }
            }
        }


        var anySearchMatch = matchingTools.isNotEmpty()
        fun shouldShowSection(cat: EnhancementCategory, vararg keywords: String): Boolean {
            if (normalizedQuery.isNotEmpty()) {
                val matched = matchesKeywords(cat, keywords)
                if (matched) anySearchMatch = true
                return matched
            }
            return selectedCategory == cat
        }

        if (normalizedQuery.isNotEmpty() && matchingTools.isNotEmpty()) {
            item(key = "search_matching_tools") {
                SectionCard(
                    title = stringResource(R.string.custom_search_quick_results),
                    icon = Icons.Rounded.Search,
                    tone = SectionTone.PRIMARY
                ) {
                    matchingTools.forEachIndexed { idx, tool ->
                        if (idx > 0) SectionDivider()
                        NavigationRow(
                            icon = tool.icon,
                            title = stringResource(tool.titleRes),
                            summary = "",
                            onClick = { onLaunchSubSetting(tool.destination, tool.titleRes) }
                        )
                    }
                }
            }
        }

        qsEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        statusBarEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        lookEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchSubSetting = onLaunchSubSetting,
            onLaunchLineagePart = onLaunchLineagePart,
            customEnhancementsStyle = customEnhancementsStyle,
            onEnhancementsStyleChange = { customEnhancementsStyle = it },
        )
        lockscreenEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        privacyEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchSubSetting = onLaunchSubSetting,
        )
        gesturesEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchLineagePart = onLaunchLineagePart,
        )
        notificationsEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
        )
        systemEnhancementsSection(
            shouldShowSection = { cat, kw -> shouldShowSection(cat, *kw) },
            onLaunchSubSetting = onLaunchSubSetting,
        )

        if (normalizedQuery.isNotEmpty() && !anySearchMatch) {
            item(key = "search_empty_state") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.custom_search_no_results),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.custom_search_no_results_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FilledTonalButton(
                            onClick = { searchQuery = "" },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(text = stringResource(R.string.custom_search_clear))
                        }
                    }
                }
            }
        }

        if (isDashboardHome) {
        item {
            SectionCard(
                title = stringResource(R.string.custom_about_category),
                icon = Icons.Rounded.AutoAwesome,
                tone = SectionTone.PRIMARY
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.custom_credits_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.custom_credits_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
    }
    }
}

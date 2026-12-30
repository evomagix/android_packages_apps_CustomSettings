/*
 * SPDX-FileCopyrightText: 2026 CustomOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.customos.settings.obscura

import android.content.Context
import android.os.Environment
import android.provider.ContactsContract
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val KEY_CONTACT_SCOPES = "obscura_contact_scopes"
private const val KEY_STORAGE_SCOPES = "obscura_storage_scopes"

internal data class ContactEntry(
    val id: String,
    val displayName: String,
)

internal data class ContactScopeState(
    val enabled: Boolean = false,
    val ids: Set<String> = emptySet(),
    val names: Set<String> = emptySet(),
)

internal data class StorageScopeState(
    val enabled: Boolean = false,
    val folders: Set<String> = emptySet(),
)

internal object ObscuraScopesStore {

    fun loadContactScope(context: Context, packageName: String): ContactScopeState {
        val raw = Settings.Global.getString(context.contentResolver, KEY_CONTACT_SCOPES) ?: return ContactScopeState()
        return runCatching {
            val root = JSONObject(raw)
            val obj = root.optJSONObject(packageName) ?: return ContactScopeState()
            val ids = mutableSetOf<String>()
            val idsArr = obj.optJSONArray("ids")
            if (idsArr != null) {
                for (i in 0 until idsArr.length()) {
                    idsArr.optString(i).takeIf { it.isNotBlank() }?.let { ids.add(it) }
                }
            }
            val names = mutableSetOf<String>()
            val namesArr = obj.optJSONArray("names")
            if (namesArr != null) {
                for (i in 0 until namesArr.length()) {
                    namesArr.optString(i).takeIf { it.isNotBlank() }?.let { names.add(it) }
                }
            }
            ContactScopeState(obj.optBoolean("enabled", false), ids, names)
        }.getOrDefault(ContactScopeState())
    }

    fun saveContactScope(context: Context, packageName: String, state: ContactScopeState) {
        val raw = Settings.Global.getString(context.contentResolver, KEY_CONTACT_SCOPES)
        val root = runCatching { if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject() }
            .getOrDefault(JSONObject())
        if (!state.enabled && state.ids.isEmpty() && state.names.isEmpty()) {
            root.remove(packageName)
        } else {
            val obj = JSONObject().apply {
                put("enabled", state.enabled)
                put("ids", JSONArray(state.ids.toList().sorted()))
                put("names", JSONArray(state.names.toList().sorted()))
            }
            root.put(packageName, obj)
        }
        Settings.Global.putString(context.contentResolver, KEY_CONTACT_SCOPES, root.toString())
    }

    fun loadStorageScope(context: Context, packageName: String): StorageScopeState {
        val raw = Settings.Global.getString(context.contentResolver, KEY_STORAGE_SCOPES) ?: return StorageScopeState()
        return runCatching {
            val root = JSONObject(raw)
            val obj = root.optJSONObject(packageName) ?: return StorageScopeState()
            val folders = mutableSetOf<String>()
            val arr = obj.optJSONArray("folders")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { folders.add(it) }
                }
            }
            StorageScopeState(obj.optBoolean("enabled", false), folders)
        }.getOrDefault(StorageScopeState())
    }

    fun saveStorageScope(context: Context, packageName: String, state: StorageScopeState) {
        val raw = Settings.Global.getString(context.contentResolver, KEY_STORAGE_SCOPES)
        val root = runCatching { if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject() }
            .getOrDefault(JSONObject())
        if (!state.enabled && state.folders.isEmpty()) {
            root.remove(packageName)
        } else {
            val obj = JSONObject().apply {
                put("enabled", state.enabled)
                put("folders", JSONArray(state.folders.toList().sorted()))
            }
            root.put(packageName, obj)
        }
        Settings.Global.putString(context.contentResolver, KEY_STORAGE_SCOPES, root.toString())
    }

    fun queryDeviceContacts(context: Context): List<ContactEntry> {
        val list = mutableListOf<ContactEntry>()
        runCatching {
            context.contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                null,
                null,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY + " ASC"
            )?.use { c ->
                val idxId = c.getColumnIndex(ContactsContract.Contacts._ID)
                val idxName = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                while (c.moveToNext()) {
                    val id = if (idxId >= 0) c.getString(idxId) else null
                    val name = if (idxName >= 0) c.getString(idxName) else null
                    if (!id.isNullOrBlank() && !name.isNullOrBlank()) {
                        list.add(ContactEntry(id, name.trim()))
                    }
                }
            }
        }
        return list
    }

    fun listStorageFolders(): List<String> {
        val defaults = linkedSetOf(
            "DCIM/Camera",
            "DCIM/Screenshots",
            "Pictures",
            "Pictures/Screenshots",
            "Download",
            "Documents",
            "Movies",
            "Music",
            "Podcasts",
            "Recordings",
        )
        runCatching {
            val root = Environment.getExternalStorageDirectory()
            root?.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") && it.name != "Android" }
                ?.sortedBy { it.name.lowercase(Locale.ROOT) }
                ?.forEach { dir ->
                    defaults.add(dir.name)
                    dir.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }
                        ?.take(12)
                        ?.forEach { sub -> defaults.add("${dir.name}/${sub.name}") }
                }
        }
        return defaults.sortedBy { it.lowercase(Locale.ROOT) }
    }
}

@Composable
internal fun ObscuraContactStorageScopesCard(packageName: String) {
    val context = LocalContext.current
    val isEs = remember { Locale.getDefault().language.equals("es", ignoreCase = true) }

    var contactState by remember(packageName) {
        mutableStateOf(ObscuraScopesStore.loadContactScope(context, packageName))
    }
    var storageState by remember(packageName) {
        mutableStateOf(ObscuraScopesStore.loadStorageScope(context, packageName))
    }
    var showContactsDialog by remember { mutableStateOf(false) }
    var showFoldersDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (isEs) "Contact Scopes y Storage Scopes" else "Contact Scopes & Storage Scopes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (isEs) "Filtra qué contactos o carpetas ve esta app sin revocar sus permisos."
            else "Choose exact contacts or folders visible to this app without revoking permissions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Contacts,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEs) "Contact Scopes (Agenda filtrada)" else "Contact Scopes",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (!contactState.enabled) {
                        if (isEs) "Desactivado (acceso normal según permisos)" else "Off (standard permission behavior)"
                    } else if (contactState.ids.isEmpty()) {
                        if (isEs) "Activo: la app verá la agenda vacía (0 contactos)" else "Active: app sees empty contacts (0 allowed)"
                    } else {
                        if (isEs) "Activo: ${contactState.ids.size} contactos permitidos" else "Active: ${contactState.ids.size} contacts allowed"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = contactState.enabled,
                onCheckedChange = { enabled ->
                    val next = contactState.copy(enabled = enabled)
                    contactState = next
                    ObscuraScopesStore.saveContactScope(context, packageName, next)
                }
            )
        }

        AnimatedVisibility(visible = contactState.enabled) {
            OutlinedButton(
                onClick = { showContactsDialog = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isEs) "Elegir contactos permitidos (${contactState.ids.size})"
                    else "Select allowed contacts (${contactState.ids.size})"
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEs) "Storage Scopes (Carpetas permitidas)" else "Storage Scopes",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = if (!storageState.enabled) {
                        if (isEs) "Desactivado (acceso normal según permisos)" else "Off (standard permission behavior)"
                    } else if (storageState.folders.isEmpty()) {
                        if (isEs) "Activo: la app verá la galería/medios vacíos (0 carpetas)" else "Active: app sees empty media store (0 folders)"
                    } else {
                        if (isEs) "Activo: ${storageState.folders.size} carpetas permitidas" else "Active: ${storageState.folders.size} folders allowed"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = storageState.enabled,
                onCheckedChange = { enabled ->
                    val next = storageState.copy(enabled = enabled)
                    storageState = next
                    ObscuraScopesStore.saveStorageScope(context, packageName, next)
                }
            )
        }

        AnimatedVisibility(visible = storageState.enabled) {
            OutlinedButton(
                onClick = { showFoldersDialog = true },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (isEs) "Elegir carpetas permitidas (${storageState.folders.size})"
                    else "Select allowed folders (${storageState.folders.size})"
                )
            }
        }
    }

    if (showContactsDialog) {
        ContactScopePickerDialog(
            initialIds = contactState.ids,
            isEs = isEs,
            onDismiss = { showContactsDialog = false },
            onSave = { selected ->
                val next = ContactScopeState(
                    enabled = true,
                    ids = selected.map { it.id }.toSet(),
                    names = selected.map { it.displayName }.toSet(),
                )
                contactState = next
                ObscuraScopesStore.saveContactScope(context, packageName, next)
                showContactsDialog = false
            }
        )
    }

    if (showFoldersDialog) {
        StorageScopePickerDialog(
            initialFolders = storageState.folders,
            isEs = isEs,
            onDismiss = { showFoldersDialog = false },
            onSave = { selectedFolders ->
                val next = StorageScopeState(enabled = true, folders = selectedFolders)
                storageState = next
                ObscuraScopesStore.saveStorageScope(context, packageName, next)
                showFoldersDialog = false
            }
        )
    }
}

@Composable
private fun ContactScopePickerDialog(
    initialIds: Set<String>,
    isEs: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<ContactEntry>) -> Unit,
) {
    val context = LocalContext.current
    var allContacts by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }
    var selectedIds by remember { mutableStateOf(initialIds) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        allContacts = withContext(Dispatchers.IO) { ObscuraScopesStore.queryDeviceContacts(context) }
    }

    val filtered = remember(allContacts, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) allContacts else allContacts.filter { it.displayName.lowercase(Locale.ROOT).contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEs) "Contactos visibles para la app" else "Contacts visible to app") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(if (isEs) "Buscar contacto…" else "Search contact…") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = if (isEs) "Sin contactos encontrados (si no marcas ninguno, la app verá la lista vacía)."
                        else "No contacts found (leaving empty makes the app see 0 contacts).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtered, key = { it.id }) { contact ->
                            val checked = contact.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - contact.id else selectedIds + contact.id
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { c ->
                                        selectedIds = if (c) selectedIds + contact.id else selectedIds - contact.id
                                    }
                                )
                                Text(
                                    text = contact.displayName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(allContacts.filter { it.id in selectedIds }) }) {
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

@Composable
private fun StorageScopePickerDialog(
    initialFolders: Set<String>,
    isEs: Boolean,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
) {
    var folders by remember { mutableStateOf<List<String>>(emptyList()) }
    var selected by remember { mutableStateOf(initialFolders) }
    var customFolder by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        folders = withContext(Dispatchers.IO) { ObscuraScopesStore.listStorageFolders() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEs) "Carpetas visibles para la app" else "Folders visible to app") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customFolder,
                        onValueChange = { customFolder = it },
                        singleLine = true,
                        placeholder = { Text("Ej: Pictures/Compartir") },
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val clean = customFolder.trim().trim('/')
                            if (clean.isNotEmpty()) {
                                selected = selected + clean
                                if (clean !in folders) folders = listOf(clean) + folders
                                customFolder = ""
                            }
                        }
                    ) {
                        Text(if (isEs) "Añadir" else "Add")
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(folders, key = { it }) { folder ->
                        val checked = folder in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - folder else selected + folder
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { c ->
                                    selected = if (c) selected + folder else selected - folder
                                }
                            )
                            Text(
                                text = folder,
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

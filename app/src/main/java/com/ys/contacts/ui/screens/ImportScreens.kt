package com.ys.contacts.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ys.contacts.ysApp
import com.ys.contacts.data.AccountKey
import com.ys.contacts.data.ContactSummary
import com.ys.contacts.data.ImportResult
import com.ys.contacts.data.SimContact
import com.ys.contacts.data.SimRepository
import com.ys.contacts.data.VCardCodec
import com.ys.contacts.data.VCardEntry
import com.ys.contacts.ui.components.ContactAvatar
import com.ys.contacts.ui.components.EmptyState
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsHairline
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsPrimaryButton
import com.ys.contacts.ui.components.YsSecondaryButton
import com.ys.contacts.ui.components.YsTopBar
import com.ys.contacts.ui.theme.LocalYsColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImportVCardScreen(
    initialText: String?,
    initialUris: List<Uri>,
    account: AccountKey,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val repository = context.ysApp.repository
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var rawText by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf<List<VCardEntry>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ImportResult?>(null) }
    var sourceLabel by remember { mutableStateOf("Shared text") }

    LaunchedEffect(initialText, initialUris) {
        loading = true
        error = null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                if (!initialText.isNullOrBlank()) {
                    rawText = initialText
                    sourceLabel = "Shared vCard text"
                } else {
                    val parts = ArrayList<String>()
                    val names = ArrayList<String>()
                    for (uri in initialUris) {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        if (bytes != null) {
                            parts += bytes.toString(Charsets.UTF_8)
                            names += uri.lastPathSegment?.substringAfterLast('/') ?: "file.vcf"
                        }
                    }
                    rawText = parts.joinToString("\n")
                    sourceLabel = when (names.size) {
                        0 -> "vCard file"
                        1 -> names[0]
                        else -> "${names.size} files"
                    }
                }
                if (rawText.isBlank()) error = "That file was empty or could not be read."
                else {
                    entries = VCardCodec.decode(rawText)
                    if (entries.isEmpty()) error = "No vCard entries were found in that file."
                }
            }.onFailure { error = it.message ?: "Could not read that file." }
        }
        loaded
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(c.page)) {
        YsTopBar(title = "Import vCard", onBack = onBack)
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
            }
            result != null -> {
                val r = result!!
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    YsCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                        Icon(YsIcons.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(40.dp).align(Alignment.CenterHorizontally))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (r.imported > 0) "Imported ${r.imported} ${if (r.imported == 1) "contact" else "contacts"}" else "Nothing was imported",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = buildString {
                                append("Saved to ${account.label()}.")
                                if (r.skipped > 0) append(" ${r.skipped} empty entries skipped.")
                                if (r.failed > 0) append(" ${r.failed} could not be saved.")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkMuted,
                        )
                        if (r.error != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(r.error, style = MaterialTheme.typography.bodySmall, color = c.danger)
                        }
                        Spacer(Modifier.height(18.dp))
                        YsPrimaryButton(text = "Done", onClick = onDone, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            error != null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Could not import",
                    subtitle = error ?: "Unknown error",
                    icon = YsIcons.Alert,
                    action = { YsSecondaryButton("Back", onBack) },
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                ) {
                    item(key = "summary") {
                        YsCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(YsIcons.Import, contentDescription = null, tint = c.accent, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = "${entries.size} ${if (entries.size == 1) "contact" else "contacts"} found",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.ink,
                                    )
                                    Text(sourceLabel, style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Destination: ${account.label()}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                }
                            }
                        }
                    }
                    items(entries.size, key = { it }) { index ->
                        val e = entries[index]
                        val sub = (e.phones.firstOrNull()?.number ?: e.emails.firstOrNull()?.address ?: e.organizations.firstOrNull()?.company).orEmpty()
                        YsCard(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ContactAvatar(name = e.displayName.ifBlank { "?" }, photoUri = null, size = 42.dp, seed = e.displayName + index)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = e.displayName.ifBlank { "Unnamed contact" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (sub.isNotBlank()) {
                                        Text(sub, style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.page)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    YsPrimaryButton(
                        text = if (importing) "Importing…" else "Import ${entries.size} ${if (entries.size == 1) "contact" else "contacts"}",
                        enabled = !importing && entries.isNotEmpty(),
                        onClick = {
                            importing = true
                            scope.launch {
                                val res = runCatching { repository.importEntries(entries, account) }.getOrElse {
                                    ImportResult(0, 0, entries.size, error = it.message ?: "Import failed")
                                }
                                importing = false
                                result = res
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun SimImportScreen(
    account: AccountKey,
    onBack: () -> Unit,
    onImported: () -> Unit,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val repository = context.ysApp.repository
    val scope = rememberCoroutineScope()
    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        )
    }
    var loading by remember { mutableStateOf(true) }
    var contacts by remember { mutableStateOf<List<SimContact>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var importing by remember { mutableStateOf(false) }
    var loadedOnce by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun keyOf(s: SimContact) = "${s.subscriptionId}:${s.recordNumber}:${s.name}:${s.number}"

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        loadedOnce = false
    }

    LaunchedEffect(permissionGranted, loadedOnce) {
        if (loadedOnce) return@LaunchedEffect
        loading = true
        val res = runCatching {
            val existing = repository.allPhoneDigits()
            SimRepository.loadContacts(context).map { s ->
                val digits = SimRepository.normalizePhone(s.number)
                val exists = digits.isNotEmpty() && existing.any { it == digits || (digits.length >= 7 && (it.endsWith(digits) || digits.endsWith(it))) }
                s.copy(alreadyExists = exists)
            }
        }
        res.onSuccess {
            contacts = it
            error = null
            selected = emptySet()
        }.onFailure {
            error = it.message
        }
        loading = false
        loadedOnce = true
    }

    Column(modifier = Modifier.fillMaxSize().background(c.page)) {
        YsTopBar(title = "Import from SIM", onBack = onBack)
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
            }
            contacts.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No SIM contacts found",
                    subtitle = if (!permissionGranted) {
                        "Allow phone access so YS-Contacts can read the SIM address book on this device."
                    } else {
                        "This SIM has no stored numbers, or the device does not expose its SIM phone book. " + (error ?: "")
                    },
                    icon = YsIcons.Sim,
                    action = if (!permissionGranted) {
                        {
                            YsPrimaryButton(
                                text = "Allow phone access",
                                onClick = { permissionLauncher.launch(Manifest.permission.READ_PHONE_STATE) },
                            )
                        }
                    } else {
                        { YsSecondaryButton("Try again", onClick = { loadedOnce = false }) }
                    },
                )
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${contacts.size} on ${if (contacts.map { it.simLabel }.distinct().size > 1) "SIM cards" else contacts.first().simLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.inkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (selected.size == contacts.size) "Clear all" else "Select all",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.accent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                selected = if (selected.size == contacts.size) emptySet() else contacts.map { keyOf(it) }.toSet()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                ) {
                    items(contacts, key = { keyOf(it) }) { s ->
                        val k = keyOf(s)
                        val on = k in selected
                        YsCard(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = if (on) c.accentSoft else c.card,
                            onClick = { selected = if (on) selected - k else selected + k },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(24.dp).clip(CircleShape).background(if (on) c.accent else c.well),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (on) Icon(YsIcons.Check, contentDescription = "Selected", tint = c.onAccent, modifier = Modifier.size(15.dp))
                                }
                                Spacer(Modifier.width(13.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = s.name.ifBlank { s.number.ifBlank { "Unnamed" } },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = s.number + if (s.alreadyExists) " · Already in contacts" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (s.alreadyExists) c.accent else c.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    YsPrimaryButton(
                        text = when {
                            importing -> "Importing…"
                            selected.isEmpty() -> "Select contacts to import"
                            else -> "Import ${selected.size} ${if (selected.size == 1) "contact" else "contacts"}"
                        },
                        enabled = !importing && selected.isNotEmpty(),
                        onClick = {
                            importing = true
                            val picked = contacts.filter { keyOf(it) in selected }
                            scope.launch {
                                val res = runCatching { SimRepository.importContacts(repository, picked, account) }.getOrNull()
                                importing = false
                                if (res != null && res.imported > 0) {
                                    Toast.makeText(context, "Imported ${res.imported} ${if (res.imported == 1) "contact" else "contacts"}", Toast.LENGTH_SHORT).show()
                                    onImported()
                                } else {
                                    Toast.makeText(context, res?.error ?: "Could not import from SIM", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun ShowOrCreateScreen(
    value: String,
    isEmail: Boolean,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    onCreate: () -> Unit,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val repository = context.ysApp.repository
    var checking by remember { mutableStateOf(true) }
    var match by remember { mutableStateOf<ContactSummary?>(null) }

    LaunchedEffect(value, isEmail) {
        val clean = value.trim()
        var id: Long? = runCatching { repository.findContactIdByText(clean) }.getOrNull()
        if (id == null && !isEmail) {
            val digits = clean.filter { it.isDigit() }
            if (digits.isNotEmpty()) {
                val book = runCatching { repository.loadAddressBook(com.ys.contacts.data.AppSettings()) }.getOrNull()
                match = book?.contacts?.firstOrNull { ct ->
                    val p = ct.phone.orEmpty().filter { ch -> ch.isDigit() }
                    p.isNotEmpty() && (p == digits || (digits.length >= 7 && (p.endsWith(digits) || digits.endsWith(p))))
                }
                if (match == null) {
                    val ids = runCatching { repository.search(clean) }.getOrDefault(emptyList())
                    id = ids.firstOrNull()
                }
            }
        }
        checking = false
        val found = match
        if (found != null) onOpen(found.id) else if (id != null) onOpen(id) else onCreate()
    }

    Box(modifier = Modifier.fillMaxSize().background(c.page), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
    }
}

package com.ys.contacts.ui.screens

import android.content.ContentUris
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ys.contacts.core.ContactActions
import com.ys.contacts.ysApp
import com.ys.contacts.core.PickerMode
import com.ys.contacts.data.AddressBook
import com.ys.contacts.data.ContactDetail
import com.ys.contacts.data.ContactSummary
import com.ys.contacts.data.PhotoUtils
import com.ys.contacts.ui.components.ContactAvatar
import com.ys.contacts.ui.components.EmptyState
import com.ys.contacts.ui.components.SheetAction
import com.ys.contacts.ui.components.YsActionSheet
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsSearchField
import com.ys.contacts.ui.components.YsTopBar
import com.ys.contacts.ui.theme.LocalYsColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Picker used both by external PICK / GET_CONTENT / JOIN_CONTACT intents and
 * by the app's own flows. Contact-ish modes return a Contacts URI; data modes
 * (phone, email, postal) let the user choose the exact row and return that
 * data row's URI, which is what the platform provider expects.
 */
@Composable
fun PickerScreen(
    mode: PickerMode,
    arg: String?,
    book: AddressBook?,
    onPickUri: (Uri) -> Unit,
    onFinished: () -> Unit,
    onCancel: () -> Unit,
    pinShortcutDirectly: Boolean = true,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val repository = context.ysApp.repository
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var detailFor by remember { mutableStateOf<ContactSummary?>(null) }
    var detail by remember { mutableStateOf<ContactDetail?>(null) }
    var detailLoading by remember { mutableStateOf(false) }
    var attachTarget by remember { mutableStateOf<Long?>(null) }
    var busy by remember { mutableStateOf(false) }

    val title = when (mode) {
        PickerMode.Contact, PickerMode.Shortcut, PickerMode.DialShortcut, PickerMode.MessageShortcut -> "Choose contact"
        PickerMode.Phone -> "Choose phone number"
        PickerMode.Email -> "Choose email address"
        PickerMode.Postal -> "Choose address"
        PickerMode.Group -> "Choose label"
        PickerMode.Join -> "Join with contact"
        PickerMode.AttachPhoto -> "Attach photo to contact"
    }

    LaunchedEffect(detailFor) {
        val target = detailFor
        if (target == null) {
            detail = null
            detailLoading = false
        } else {
            detailLoading = true
            detail = runCatching { repository.loadContact(target.id) }.getOrNull()
            detailLoading = false
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = attachTarget
        if (uri != null && target != null) {
            scope.launch {
                busy = true
                val bytes = withContext(Dispatchers.IO) { PhotoUtils.prepareFromUri(context, uri) }
                val ok = if (bytes != null) repository.setPhoto(target, bytes) else false
                busy = false
                Toast.makeText(context, if (ok) "Photo updated" else "Could not update photo", Toast.LENGTH_SHORT).show()
                onFinished()
            }
        }
    }

    fun launchPhotoFor(id: Long) {
        attachTarget = id
        runCatching {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            Toast.makeText(context, "No photo picker available", Toast.LENGTH_SHORT).show()
        }
    }

    val incomingImageUri = if (mode == PickerMode.AttachPhoto) {
        arg?.takeIf { it.startsWith("content://") || it.startsWith("file://") }
    } else null

    fun joinWith(contact: ContactSummary) {
        val other = arg?.toLongOrNull()
        if (mode == PickerMode.Phone || mode == PickerMode.Email || mode == PickerMode.Postal) {
            detailFor = contact
        } else if (mode == PickerMode.Join && other != null && other != contact.id) {
            scope.launch {
                busy = true
                val ok = runCatching { repository.joinContacts(other, contact.id) }.getOrDefault(false)
                busy = false
                Toast.makeText(context, if (ok) "Contacts joined" else "Could not join contacts", Toast.LENGTH_SHORT).show()
                onFinished()
            }
        } else if (mode == PickerMode.Join) {
            onPickUri(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id))
        } else if (mode == PickerMode.Shortcut && !pinShortcutDirectly) {
            onPickUri(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id))
        } else if (mode == PickerMode.Shortcut) {
            scope.launch {
                val d = runCatching { repository.loadContact(contact.id) }.getOrNull()
                if (d != null) {
                    val ok = ContactActions.pinShortcut(context, d)
                    Toast.makeText(
                        context,
                        if (ok) "Shortcut requested" else "This launcher does not support pinned shortcuts",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                onFinished()
            }
        } else if (mode == PickerMode.AttachPhoto && incomingImageUri != null) {
            scope.launch {
                busy = true
                val bytes = withContext(Dispatchers.IO) { PhotoUtils.prepareFromUri(context, Uri.parse(incomingImageUri)) }
                val ok = if (bytes != null) repository.setPhoto(contact.id, bytes) else false
                busy = false
                Toast.makeText(context, if (ok) "Photo updated" else "Could not update photo", Toast.LENGTH_SHORT).show()
                onFinished()
            }
        } else if (mode == PickerMode.AttachPhoto) {
            launchPhotoFor(contact.id)
        } else {
            onPickUri(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id))
        }
    }

    LaunchedEffect(mode, arg) {
        if (mode == PickerMode.AttachPhoto && arg != null && incomingImageUri == null) {
            arg.toLongOrNull()?.let { launchPhotoFor(it) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(c.page)) {
        YsTopBar(title = title, onBack = onCancel)
        if (mode != PickerMode.Group) {
            YsSearchField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = "Search contacts",
            )
        }

        val contacts = remember(book, mode, query) {
            val all = book?.contacts.orEmpty()
            val base = when (mode) {
                PickerMode.Phone -> all.filter { it.hasPhone }
                PickerMode.Email -> all.filter { it.email != null }
                else -> all
            }
            val q = query.trim()
            if (q.isEmpty()) base else base.filter {
                it.displayName.contains(q, true) || it.phone?.contains(q) == true || it.email?.contains(q, true) == true
            }
        }

        if (busy) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
            }
        } else if (mode == PickerMode.Group) {
            val groups = book?.groups.orEmpty()
            if (groups.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState("No labels yet", "Create a label first, then pick it here.", YsIcons.Label)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                ) {
                    items(groups, key = { it.id }) { g ->
                        YsCard(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            onClick = { onPickUri(ContentUris.withAppendedId(ContactsContract.Groups.CONTENT_URI, g.id)) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(42.dp).background(c.accentSoft, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(YsIcons.Label, contentDescription = null, tint = c.accent, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(g.title, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${g.memberCount} ${if (g.memberCount == 1) "person" else "people"} · ${g.account.label()}", style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        } else if (book == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
            }
        } else if (contacts.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = if (query.isBlank()) "No contacts to choose from" else "No matches",
                    subtitle = if (query.isBlank()) "Add a contact first, then try again." else "Try a different name or number.",
                    icon = YsIcons.Person,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            ) {
                items(contacts, key = { it.id }) { contact ->
                    val isSelf = mode == PickerMode.Join && arg?.toLongOrNull() == contact.id
                    YsCard(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        onClick = { if (!isSelf) joinWith(contact) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ContactAvatar(contact.displayName, contact.photoUri, 46.dp, seed = contact.id.toString())
                            Spacer(Modifier.width(13.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = contact.displayName + if (isSelf) " (this contact)" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSelf) c.inkFaint else c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = when (mode) {
                                    PickerMode.Phone -> contact.phone
                                    PickerMode.Email -> contact.email
                                    else -> contact.phone ?: contact.email ?: contact.company
                                }
                                Text(
                                    text = sub ?: "No phone number",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(YsIcons.ChevronRight, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    val target = detailFor
    if (target != null && mode != PickerMode.AttachPhoto) {
        if (detailLoading || detail == null) {
            // Wait for the sheet's options to load.
        } else {
            val d = detail!!
            val actions = when (mode) {
                PickerMode.Phone -> d.phones.filter { it.number.isNotBlank() }.map { p ->
                    SheetAction(p.number, YsIcons.Phone) {
                        val uri = if (p.dataId > 0) ContentUris.withAppendedId(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, p.dataId)
                        else ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, d.id)
                        onPickUri(uri)
                    }
                }
                PickerMode.Email -> d.emails.filter { it.address.isNotBlank() }.map { e ->
                    SheetAction(e.address, YsIcons.Envelope) {
                        val uri = if (e.dataId > 0) ContentUris.withAppendedId(ContactsContract.CommonDataKinds.Email.CONTENT_URI, e.dataId)
                        else ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, d.id)
                        onPickUri(uri)
                    }
                }
                PickerMode.Postal -> d.addresses.filter { it.oneLine().isNotBlank() }.map { a ->
                    SheetAction(a.oneLine(), YsIcons.Location) {
                        val uri = if (a.dataId > 0) ContentUris.withAppendedId(ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_URI, a.dataId)
                        else ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, d.id)
                        onPickUri(uri)
                    }
                }
                else -> emptyList()
            }
            if (actions.isEmpty()) {
                LaunchedEffect(d.id) {
                    detailFor = null
                    onPickUri(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, d.id))
                }
            } else {
                YsActionSheet(
                    title = d.displayName,
                    subtitle = when (mode) {
                        PickerMode.Phone -> "Pick a phone number"
                        PickerMode.Email -> "Pick an email address"
                        else -> "Pick an address"
                    },
                    actions = actions,
                    onDismiss = { detailFor = null },
                )
            }
        }
    }
}

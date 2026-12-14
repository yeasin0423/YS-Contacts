@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.ys.contacts.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ys.contacts.data.AccountKey
import com.ys.contacts.data.AddressField
import com.ys.contacts.data.ContactDetail
import com.ys.contacts.data.ContactDraft
import com.ys.contacts.data.EmailField
import com.ys.contacts.data.EventField
import com.ys.contacts.data.FieldKind
import com.ys.contacts.data.FieldLabels
import com.ys.contacts.data.fromContext
import com.ys.contacts.data.GroupInfo
import com.ys.contacts.data.ImField
import com.ys.contacts.data.NameField
import com.ys.contacts.data.NicknameField
import com.ys.contacts.data.NoteField
import com.ys.contacts.data.OrganizationField
import com.ys.contacts.data.PhoneField
import com.ys.contacts.data.PhotoUtils
import com.ys.contacts.data.RelationField
import com.ys.contacts.data.SaveOutcome
import com.ys.contacts.data.SipField
import com.ys.contacts.data.WebsiteField
import com.ys.contacts.core.InsertExtras
import com.ys.contacts.ui.components.ContactAvatar
import com.ys.contacts.ui.components.EmptyState
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsChip
import com.ys.contacts.ui.components.YsIconButton
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsPrimaryButton
import com.ys.contacts.ui.components.YsSectionHeader
import com.ys.contacts.ui.components.YsSelectField
import com.ys.contacts.ui.components.YsSheet
import com.ys.contacts.ui.components.YsTextField
import com.ys.contacts.ui.components.YsTopBar
import com.ys.contacts.ui.theme.LocalYsColors
import com.ys.contacts.ysApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class EditorSeed(
    val name: NameField,
    val phones: List<PhoneField>,
    val emails: List<EmailField>,
    val organizations: List<OrganizationField>,
    val addresses: List<AddressField>,
    val events: List<EventField>,
    val websites: List<WebsiteField>,
    val ims: List<ImField>,
    val notes: List<NoteField>,
    val relations: List<RelationField>,
    val sips: List<SipField>,
    val nicknames: List<NicknameField>,
)

private fun buildSeed(detail: ContactDetail?, rawId: Long?, extras: InsertExtras?): EditorSeed {
    if (detail != null && rawId != null) {
        val mine = detail.fields.filter { it.rawContactId == rawId }
        return EditorSeed(
            name = mine.filterIsInstance<NameField>().firstOrNull() ?: NameField(rawContactId = rawId),
            phones = mine.filterIsInstance<PhoneField>(),
            emails = mine.filterIsInstance<EmailField>(),
            organizations = mine.filterIsInstance<OrganizationField>(),
            addresses = mine.filterIsInstance<AddressField>(),
            events = mine.filterIsInstance<EventField>(),
            websites = mine.filterIsInstance<WebsiteField>(),
            ims = mine.filterIsInstance<ImField>(),
            notes = mine.filterIsInstance<NoteField>(),
            relations = mine.filterIsInstance<RelationField>(),
            sips = mine.filterIsInstance<SipField>(),
            nicknames = mine.filterIsInstance<NicknameField>(),
        )
    }
    val ex = extras
    val full = ex?.name?.trim().orEmpty()
    val parts = full.split(" ", limit = 2)
    return EditorSeed(
        name = NameField(
            given = parts.getOrNull(0).orEmpty(),
            family = parts.getOrNull(1).orEmpty(),
        ),
        phones = if (!ex?.phone.isNullOrBlank()) listOf(PhoneField(number = ex?.phone.orEmpty())) else emptyList(),
        emails = if (!ex?.email.isNullOrBlank()) listOf(EmailField(address = ex?.email.orEmpty())) else emptyList(),
        organizations = if (!ex?.company.isNullOrBlank() || !ex?.jobTitle.isNullOrBlank()) {
            listOf(OrganizationField(company = ex?.company.orEmpty(), title = ex?.jobTitle.orEmpty()))
        } else emptyList(),
        addresses = if (!ex?.address.isNullOrBlank()) listOf(AddressField(street = ex?.address.orEmpty())) else emptyList(),
        events = emptyList(),
        websites = if (!ex?.website.isNullOrBlank()) listOf(WebsiteField(url = ex?.website.orEmpty())) else emptyList(),
        ims = emptyList(),
        notes = if (!ex?.note.isNullOrBlank()) listOf(NoteField(note = ex?.note.orEmpty())) else emptyList(),
        relations = emptyList(),
        sips = emptyList(),
        nicknames = emptyList(),
    )
}

@Composable
fun ContactEditorScreen(
    contactId: Long?,
    rawContactId: Long?,
    extras: InsertExtras?,
    detail: ContactDetail?,
    loading: Boolean,
    groups: List<GroupInfo>,
    defaultAccount: AccountKey,
    phoneticDefault: Boolean,
    onBack: () -> Unit,
    onSaved: (SaveOutcome) -> Unit,
    repository: com.ys.contacts.data.ContactsRepository? = null,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEdit = contactId != null
    val editableRaws = detail?.writableRawContacts.orEmpty()
    val initialRaw = remember(detail?.id, rawContactId) {
        editableRaws.firstOrNull { it.id == rawContactId }?.id ?: editableRaws.firstOrNull()?.id
    }
    var selectedRawId by remember(detail?.id) { mutableStateOf(initialRaw) }
    var selectedAccount by remember(detail?.id) {
        mutableStateOf(
            editableRaws.firstOrNull { it.id == initialRaw }?.account
                ?: if (isEdit) editableRaws.firstOrNull()?.account ?: defaultAccount else defaultAccount
        )
    }
    val seed = remember(detail?.id, selectedRawId, extras) { buildSeed(detail, selectedRawId, extras) }
    var name by remember(seed) { mutableStateOf(seed.name) }
    var phones by remember(seed) { mutableStateOf(seed.phones) }
    var emails by remember(seed) { mutableStateOf(seed.emails) }
    var organizations by remember(seed) { mutableStateOf(seed.organizations) }
    var addresses by remember(seed) { mutableStateOf(seed.addresses) }
    var events by remember(seed) { mutableStateOf(seed.events) }
    var websites by remember(seed) { mutableStateOf(seed.websites) }
    var ims by remember(seed) { mutableStateOf(seed.ims) }
    var notes by remember(seed) { mutableStateOf(seed.notes) }
    var relations by remember(seed) { mutableStateOf(seed.relations) }
    var sips by remember(seed) { mutableStateOf(seed.sips) }
    var nicknames by remember(seed) { mutableStateOf(seed.nicknames) }
    var groupIds by remember(detail?.id) { mutableStateOf(detail?.groupIds.orEmpty()) }
    var showPhonetic by remember(seed) {
        mutableStateOf(
            phoneticDefault || seed.name.phoneticGiven.isNotBlank() ||
                seed.name.phoneticMiddle.isNotBlank() || seed.name.phoneticFamily.isNotBlank()
        )
    }

    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var photoChanged by remember { mutableStateOf(false) }
    var photoRemoved by remember { mutableStateOf(false) }
    var photoPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var showPhotoSheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var captureUri by remember { mutableStateOf<Uri?>(null) }

    fun applyPhoto(uri: Uri) {
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { PhotoUtils.prepareFromUri(context, uri) }
            if (bytes != null) {
                photoBytes = bytes
                photoChanged = true
                photoRemoved = false
                photoPreview = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
            } else {
                Toast.makeText(context, "Could not read that image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) applyPhoto(uri)
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = captureUri
        if (ok && uri != null) applyPhoto(uri)
    }

    val existingPhoto = detail?.photoUri?.takeIf { !photoChanged && !photoRemoved }
    val displayName = name.fullName().ifBlank { "New contact" }
    val shownPhoto = photoPreview != null || existingPhoto != null

    fun save() {
        error = null
        val draft = ContactDraft(
            rawContactId = selectedRawId,
            account = selectedAccount,
            name = name.takeUnless { it.isEmpty },
            phones = phones,
            emails = emails,
            organizations = organizations,
            addresses = addresses,
            events = events,
            websites = websites,
            ims = ims,
            notes = notes,
            relations = relations,
            sips = sips,
            nicknames = nicknames,
            groupIds = groupIds,
            photoBytes = photoBytes,
            photoChanged = photoChanged,
            photoRemoved = photoRemoved,
        )
        if (draft.isEmpty) {
            error = "Add a name, phone number or email before saving."
            return
        }
        if (isEdit && selectedRawId == null) {
            error = "This contact is read-only. There is no editable profile to save to."
            return
        }
        saving = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val repo = repository ?: context.ysApp.repository
                runCatching { repo.saveContact(contactId, draft, detail) }
            }
            saving = false
            result.onSuccess { onSaved(it) }
                .onFailure { error = it.message ?: "Could not save this contact." }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(c.page)) {
        if (isEdit && detail == null && loading) {
            Column(Modifier.fillMaxSize()) {
                YsTopBar(title = "Edit contact", onBack = onBack)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
                }
            }
            return@Box
        }
        if (isEdit && detail == null) {
            Column(Modifier.fillMaxSize()) {
                YsTopBar(title = "Edit contact", onBack = onBack)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState("Contact not found", "It may have been deleted before the editor opened.", YsIcons.Person)
                }
            }
            return@Box
        }
        if (isEdit && editableRaws.isEmpty()) {
            Column(Modifier.fillMaxSize()) {
                YsTopBar(title = "Edit contact", onBack = onBack)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        "This contact is read-only",
                        "It belongs to an account this app cannot write to. You can still view, call, email and share it.",
                        YsIcons.Lock,
                    )
                }
            }
            return@Box
        }

        Column(modifier = Modifier.fillMaxSize()) {
            YsTopBar(
                title = if (isEdit) "Edit contact" else "New contact",
                onBack = onBack,
                actions = {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = !saving, onClick = { save() })
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = if (saving) "Saving…" else "Save",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (saving) c.inkFaint else c.accent,
                        )
                    }
                },
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(bottom = 36.dp)) {
                    if (error != null) {
                        YsCard(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            color = c.danger.copy(alpha = if (c.isDark) 0.18f else 0.10f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(YsIcons.Alert, contentDescription = null, tint = c.danger, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(error.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = c.danger, modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Account and photo header.
                    YsCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Box {
                                ContactAvatar(
                                    name = displayName,
                                    photoUri = existingPhoto,
                                    photoOverride = photoPreview,
                                    size = 96.dp,
                                    seed = contactId?.toString() ?: "new",
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c.accent)
                                        .clickable { showPhotoSheet = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(YsIcons.Camera, contentDescription = "Change photo", tint = c.onAccent, modifier = Modifier.size(17.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                YsChip(
                                    text = if (shownPhoto) "Change photo" else "Add photo",
                                    leadingIcon = YsIcons.Image,
                                    onClick = { showPhotoSheet = true },
                                )
                                if (shownPhoto) {
                                    YsChip(
                                        text = "Remove",
                                        leadingIcon = YsIcons.Trash,
                                        onClick = {
                                            photoBytes = null
                                            photoChanged = true
                                            photoRemoved = true
                                            photoPreview = null
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    YsSelectField(
                        label = if (isEdit) "Editing profile" else "Save to account",
                        value = selectedAccount.label(),
                        leadingIcon = YsIcons.Account,
                        onClick = { showAccountSheet = true },
                    )
                    if (isEdit) {
                        Text(
                            text = if (detail?.rawContacts.orEmpty().size > 1) {
                                "Only this linked profile is edited. Other linked profiles stay as they are."
                            } else {
                                "Changes are written to the account above."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted,
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                        )
                    }

                    // Name.
                    YsSectionHeader("Name")
                    YsCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            YsTextField("First name", name.given, { name = name.copy(given = it) }, placeholder = "Given name")
                            YsTextField("Last name", name.family, { name = name.copy(family = it) }, placeholder = "Family name")
                            YsTextField("Middle name", name.middle, { name = name.copy(middle = it) })
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                YsTextField("Prefix", name.prefix, { name = name.copy(prefix = it) }, modifier = Modifier.weight(1f), placeholder = "Mr, Dr…")
                                YsTextField("Suffix", name.suffix, { name = name.copy(suffix = it) }, modifier = Modifier.weight(1f), placeholder = "Jr, PhD…")
                            }
                            Text(
                                text = if (showPhonetic) "Hide phonetic name" else "Add phonetic name",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.accent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showPhonetic = !showPhonetic }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                            )
                            if (showPhonetic) {
                                YsTextField("Phonetic first name", name.phoneticGiven, { name = name.copy(phoneticGiven = it) })
                                YsTextField("Phonetic last name", name.phoneticFamily, { name = name.copy(phoneticFamily = it) })
                                YsTextField("Phonetic middle name", name.phoneticMiddle, { name = name.copy(phoneticMiddle = it) })
                            }
                        }
                    }

                    // Phone.
                    if (phones.isNotEmpty()) {
                        YsSectionHeader("Phone", actionLabel = "Add", onAction = { phones = phones + PhoneField(type = android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE) })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            phones.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Phone, onRemove = { phones = phones.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Number", field.number, { v -> phones = phones.toMutableList().also { it[index] = field.copy(number = v) } }, keyboardType = KeyboardType.Phone, placeholder = "+880 1711…")
                                    TypePickerField(FieldKind.Phone, field.type, field.label, onType = { newType -> phones = phones.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> phones = phones.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Email.
                    if (emails.isNotEmpty()) {
                        YsSectionHeader("Email", actionLabel = "Add", onAction = { emails = emails + EmailField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            emails.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Email, onRemove = { emails = emails.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Email address", field.address, { v -> emails = emails.toMutableList().also { it[index] = field.copy(address = v) } }, keyboardType = KeyboardType.Email, placeholder = "name@example.com")
                                    TypePickerField(FieldKind.Email, field.type, field.label, onType = { newType -> emails = emails.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> emails = emails.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Company.
                    if (organizations.isNotEmpty()) {
                        YsSectionHeader("Company", actionLabel = "Add", onAction = { organizations = organizations + OrganizationField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            organizations.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Organization, onRemove = { organizations = organizations.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Company", field.company, { v -> organizations = organizations.toMutableList().also { it[index] = field.copy(company = v) } }, placeholder = "Company name")
                                    YsTextField("Job title", field.title, { v -> organizations = organizations.toMutableList().also { it[index] = field.copy(title = v) } }, placeholder = "Role or title")
                                    YsTextField("Department", field.department, { v -> organizations = organizations.toMutableList().also { it[index] = field.copy(department = v) } })
                                    TypePickerField(FieldKind.Organization, field.type, field.label, onType = { newType -> organizations = organizations.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> organizations = organizations.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Address.
                    if (addresses.isNotEmpty()) {
                        YsSectionHeader("Address", actionLabel = "Add", onAction = { addresses = addresses + AddressField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            addresses.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Address, onRemove = { addresses = addresses.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Street", field.street, { v -> addresses = addresses.toMutableList().also { it[index] = field.copy(street = v) } })
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        YsTextField("City", field.city, { v -> addresses = addresses.toMutableList().also { it[index] = field.copy(city = v) } }, modifier = Modifier.weight(1f))
                                        YsTextField("State / region", field.region, { v -> addresses = addresses.toMutableList().also { it[index] = field.copy(region = v) } }, modifier = Modifier.weight(1f))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        YsTextField("Postcode", field.postcode, { v -> addresses = addresses.toMutableList().also { it[index] = field.copy(postcode = v) } }, modifier = Modifier.weight(1f))
                                        YsTextField("Country", field.country, { v -> addresses = addresses.toMutableList().also { it[index] = field.copy(country = v) } }, modifier = Modifier.weight(1f))
                                    }
                                    TypePickerField(FieldKind.Address, field.type, field.label, onType = { newType -> addresses = addresses.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> addresses = addresses.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Events.
                    if (events.isNotEmpty()) {
                        YsSectionHeader("Dates", actionLabel = "Add", onAction = { events = events + EventField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            events.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Event, onRemove = { events = events.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Date", field.startDate, { v -> events = events.toMutableList().also { it[index] = field.copy(startDate = v) } }, placeholder = "YYYY-MM-DD or --MM-DD")
                                    Text("Use --MM-DD for a birthday without a year.", style = MaterialTheme.typography.bodySmall, color = c.inkFaint)
                                    TypePickerField(FieldKind.Event, field.type, field.label, onType = { newType -> events = events.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> events = events.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Websites.
                    if (websites.isNotEmpty()) {
                        YsSectionHeader("Websites", actionLabel = "Add", onAction = { websites = websites + WebsiteField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            websites.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Website, onRemove = { websites = websites.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Website", field.url, { v -> websites = websites.toMutableList().also { it[index] = field.copy(url = v) } }, keyboardType = KeyboardType.Uri, placeholder = "example.com")
                                    TypePickerField(FieldKind.Website, field.type, field.label, onType = { newType -> websites = websites.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> websites = websites.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // IM.
                    if (ims.isNotEmpty()) {
                        YsSectionHeader("Instant message", actionLabel = "Add", onAction = { ims = ims + ImField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ims.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Im, onRemove = { ims = ims.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Handle", field.handle, { v -> ims = ims.toMutableList().also { it[index] = field.copy(handle = v) } })
                                    ProtocolPickerField(field.protocol, field.customProtocol, onProtocol = { newProtocol -> ims = ims.toMutableList().also { list -> list[index] = field.copy(protocol = newProtocol) } }, onCustom = { newCustom -> ims = ims.toMutableList().also { list -> list[index] = field.copy(customProtocol = newCustom) } })
                                    TypePickerField(FieldKind.Im, field.type, field.label, onType = { newType -> ims = ims.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> ims = ims.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Notes.
                    if (notes.isNotEmpty()) {
                        YsSectionHeader("Notes", actionLabel = "Add", onAction = { notes = notes + NoteField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            notes.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Note, onRemove = { notes = notes.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Note", field.note, { v -> notes = notes.toMutableList().also { it[index] = field.copy(note = v) } }, singleLine = false, maxLines = 5, placeholder = "Anything worth remembering")
                                }
                            }
                        }
                    }

                    // Relations.
                    if (relations.isNotEmpty()) {
                        YsSectionHeader("Relationships", actionLabel = "Add", onAction = { relations = relations + RelationField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            relations.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Relation, onRemove = { relations = relations.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Name", field.name, { v -> relations = relations.toMutableList().also { it[index] = field.copy(name = v) } }, placeholder = "Who they are to you")
                                    TypePickerField(FieldKind.Relation, field.type, field.label, onType = { newType -> relations = relations.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> relations = relations.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // SIP.
                    if (sips.isNotEmpty()) {
                        YsSectionHeader("SIP", actionLabel = "Add", onAction = { sips = sips + SipField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sips.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Sip, onRemove = { sips = sips.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("SIP address", field.address, { v -> sips = sips.toMutableList().also { it[index] = field.copy(address = v) } }, placeholder = "name@sip.example")
                                    TypePickerField(FieldKind.Sip, field.type, field.label, onType = { newType -> sips = sips.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> sips = sips.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Nicknames.
                    if (nicknames.isNotEmpty()) {
                        YsSectionHeader("Nicknames", actionLabel = "Add", onAction = { nicknames = nicknames + NicknameField() })
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            nicknames.forEachIndexed { index, field ->
                                EditorItemCard(index, FieldKind.Nickname, onRemove = { nicknames = nicknames.filterIndexed { i, _ -> i != index } }) {
                                    YsTextField("Nickname", field.name, { v -> nicknames = nicknames.toMutableList().also { it[index] = field.copy(name = v) } })
                                    TypePickerField(FieldKind.Nickname, field.type, field.label, onType = { newType -> nicknames = nicknames.toMutableList().also { list -> list[index] = field.copy(type = newType) } }, onLabel = { newLabel -> nicknames = nicknames.toMutableList().also { list -> list[index] = field.copy(label = newLabel) } })
                                }
                            }
                        }
                    }

                    // Labels.
                    YsSectionHeader("Labels")
                    YsCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                        val relevant = groups.filter { it.account.stableKey == selectedAccount.stableKey || it.id in groupIds }
                        if (relevant.isEmpty()) {
                            Text(
                                "No labels in this account yet. Create one from the Labels tab, then add this contact to it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted,
                            )
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (g in relevant) {
                                    val on = g.id in groupIds
                                    YsChip(
                                        text = g.title,
                                        selected = on,
                                        leadingIcon = YsIcons.Label,
                                        onClick = { groupIds = if (on) groupIds - g.id else groupIds + g.id },
                                    )
                                }
                            }
                        }
                    }

                    // Add any field.
                    YsSectionHeader("Add field")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AddFieldChip("Phone") { phones = phones + PhoneField() }
                        AddFieldChip("Email") { emails = emails + EmailField() }
                        AddFieldChip("Company") { organizations = organizations + OrganizationField() }
                        AddFieldChip("Address") { addresses = addresses + AddressField() }
                        AddFieldChip("Date") { events = events + EventField() }
                        AddFieldChip("Website") { websites = websites + WebsiteField() }
                        AddFieldChip("Instant message") { ims = ims + ImField() }
                        AddFieldChip("Note") { notes = notes + NoteField() }
                        AddFieldChip("Relationship") { relations = relations + RelationField() }
                        AddFieldChip("SIP") { sips = sips + SipField() }
                        AddFieldChip("Nickname") { nicknames = nicknames + NicknameField() }
                    }

                    Spacer(Modifier.height(24.dp))
                    YsPrimaryButton(
                        text = if (isEdit) "Save changes" else "Save contact",
                        onClick = { save() },
                        enabled = !saving,
                        icon = YsIcons.Check,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showPhotoSheet) {
        YsSheet(onDismiss = { showPhotoSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 24.dp)) {
                Text("Contact photo", style = MaterialTheme.typography.headlineMedium, color = c.ink)
                Spacer(Modifier.height(12.dp))
                PhotoSheetRow("Choose from gallery", YsIcons.Image) {
                    showPhotoSheet = false
                    runCatching { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                }
                PhotoSheetRow("Take a photo", YsIcons.Camera) {
                    showPhotoSheet = false
                    runCatching {
                        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                        val file = File(dir, "capture-${System.currentTimeMillis()}.jpg").apply { createNewFile() }
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                        captureUri = uri
                        takePhoto.launch(uri)
                    }.onFailure { Toast.makeText(context, "No camera app available", Toast.LENGTH_SHORT).show() }
                }
                if (shownPhoto) {
                    PhotoSheetRow("Remove photo", YsIcons.Trash, destructive = true) {
                        showPhotoSheet = false
                        photoBytes = null
                        photoChanged = true
                        photoRemoved = true
                        photoPreview = null
                    }
                }
            }
        }
    }

    if (showAccountSheet) {
        val contextAccounts = remember {
            AccountKey.fromContext(context).filterNot { it.type.orEmpty().contains("sim", ignoreCase = true) }
        }
        YsSheet(onDismiss = { showAccountSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 24.dp)) {
                Text(if (isEdit) "Editing profile" else "Save to account", style = MaterialTheme.typography.headlineMedium, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (isEdit) "Pick which linked profile to edit. Its account is shown beside it." else "New contacts are saved to the account you pick. Device keeps them only on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted,
                )
                Spacer(Modifier.height(14.dp))
                if (isEdit) {
                    editableRaws.forEachIndexed { index, raw ->
                        val sel = raw.id == selectedRawId
                        AccountRow(raw.account.label() + if (editableRaws.count { it.account.stableKey == raw.account.stableKey } > 1) " · Profile ${index + 1}" else "", sel) {
                            selectedRawId = raw.id
                            selectedAccount = raw.account
                            showAccountSheet = false
                        }
                    }
                } else {
                    for (a in contextAccounts) {
                        AccountRow(a.label(), a.stableKey == selectedAccount.stableKey) {
                            selectedAccount = a
                            showAccountSheet = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddFieldChip(label: String, onClick: () -> Unit) {
    val c = LocalYsColors.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(c.card)
            .clickable(interactionSource = null, indication = ripple(bounded = false), onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(YsIcons.Plus, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = c.ink)
    }
}

@Composable
private fun PhotoSheetRow(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, destructive: Boolean = false, onClick: () -> Unit) {
    val c = LocalYsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = null, indication = ripple(), onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (destructive) c.danger else c.inkMuted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = if (destructive) c.danger else c.ink)
    }
}

@Composable
private fun AccountRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalYsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) c.accentSoft else c.well)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(YsIcons.Account, contentDescription = null, tint = if (selected) c.accent else c.inkMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (selected) Icon(YsIcons.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun EditorItemCard(
    index: Int,
    kind: FieldKind,
    onRemove: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalYsColors.current
    YsCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${kind.title} ${index + 1}",
                style = MaterialTheme.typography.labelMedium,
                color = c.inkMuted,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            YsIconButton(YsIcons.Close, onRemove, contentDescription = "Remove ${kind.title}", tint = c.inkFaint, size = 34.dp, iconSize = 17.dp)
        }
        Column(modifier = Modifier.padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
        }
    }
}

@Composable
private fun TypePickerField(
    kind: FieldKind,
    type: Int,
    label: String,
    onType: (Int) -> Unit,
    onLabel: (String) -> Unit,
) {
    val context = LocalContext.current
    val c = LocalYsColors.current
    var open by remember { mutableStateOf(false) }
    val options = remember(kind) { FieldLabels.typeOptions(kind) }
    val custom = type == 0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        YsSelectField(
            label = "Type",
            value = FieldLabels.typeLabel(kind, type, label, context).ifBlank { options.firstOrNull()?.label.orEmpty() },
            onClick = { open = true },
        )
        if (custom) {
            YsTextField("Custom label", label, onLabel, placeholder = "e.g. Studio, Assistant…")
        }
    }
    if (open) {
        YsSheet(onDismiss = { open = false }) {
            Column(modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 22.dp)) {
                Text("${kind.title} type", style = MaterialTheme.typography.headlineMedium, color = c.ink)
                Spacer(Modifier.height(12.dp))
                for (opt in options) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onType(opt.value); open = false }
                            .padding(horizontal = 10.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(opt.label, style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.weight(1f))
                        if (opt.value == type) Icon(YsIcons.Check, contentDescription = "Selected", tint = c.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProtocolPickerField(
    protocol: Int,
    customProtocol: String,
    onProtocol: (Int) -> Unit,
    onCustom: (String) -> Unit,
) {
    val c = LocalYsColors.current
    var open by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        YsSelectField(
            label = "Service",
            value = FieldLabels.protocolLabel(protocol, customProtocol),
            onClick = { open = true },
        )
        if (protocol == android.provider.ContactsContract.CommonDataKinds.Im.PROTOCOL_CUSTOM) {
            YsTextField("Custom service", customProtocol, onCustom, placeholder = "Service name")
        }
    }
    if (open) {
        YsSheet(onDismiss = { open = false }) {
            Column(modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 22.dp)) {
                Text("Instant message service", style = MaterialTheme.typography.headlineMedium, color = c.ink)
                Spacer(Modifier.height(12.dp))
                for (opt in FieldLabels.protocols) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onProtocol(opt.value); open = false }
                            .padding(horizontal = 10.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(opt.label, style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.weight(1f))
                        if (opt.value == protocol) Icon(YsIcons.Check, contentDescription = "Selected", tint = c.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

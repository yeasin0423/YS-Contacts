package com.ys.contacts.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ys.contacts.core.ContactActions
import com.ys.contacts.data.AddressField
import com.ys.contacts.data.ContactDetail
import com.ys.contacts.data.ContactMerge
import com.ys.contacts.data.EmailField
import com.ys.contacts.data.EventField
import com.ys.contacts.data.FieldKind
import com.ys.contacts.data.FieldLabels
import com.ys.contacts.data.GroupInfo
import com.ys.contacts.data.ImField
import com.ys.contacts.data.MergedValue
import com.ys.contacts.data.PhoneField
import com.ys.contacts.data.RawContactInfo
import com.ys.contacts.data.RelationField
import com.ys.contacts.data.WebsiteField
import com.ys.contacts.ui.rememberCallAction
import com.ys.contacts.ui.components.ContactAvatar
import com.ys.contacts.ui.components.EmptyState
import com.ys.contacts.ui.components.SheetAction
import com.ys.contacts.ui.components.YsActionSheet
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsChip
import com.ys.contacts.ui.components.YsConfirmDialog
import com.ys.contacts.ui.components.YsHairline
import com.ys.contacts.ui.components.YsIconButton
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsOverflowButton
import com.ys.contacts.ui.components.YsSheet
import com.ys.contacts.ui.components.YsTopBar
import com.ys.contacts.ui.theme.LocalYsColors
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ContactDetailScreen(
    detail: ContactDetail?,
    loading: Boolean,
    groups: List<GroupInfo>,
    isWide: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleStar: () -> Unit,
    onJoin: () -> Unit,
    onUnlink: (Long) -> Unit,
    onSetRingtone: (String?) -> Unit,
    onToggleVoicemail: () -> Unit,
    onExportTo: (Uri) -> Unit,
    onShare: () -> Unit,
    onRefreshNeeded: () -> Unit,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val call = rememberCallAction()
    var confirmDelete by remember { mutableStateOf(false) }
    var showLinked by remember { mutableStateOf(false) }
    var showRingtone by remember { mutableStateOf(false) }

    val ringtoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            onSetRingtone(if (uri == null || uri == defaultUri) null else uri.toString())
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-vcard")) { uri ->
        if (uri != null) onExportTo(uri)
    }

    Box(modifier = Modifier.fillMaxSize().background(c.page)) {
        if (detail == null) {
            Column(modifier = Modifier.fillMaxSize()) {
                YsTopBar(title = "Contact", onBack = if (isWide) null else onBack)
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (loading) {
                        CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
                    } else {
                        EmptyState(
                            title = "Contact not found",
                            subtitle = "It may have been deleted or merged into another contact.",
                            icon = YsIcons.Person,
                        )
                    }
                }
            }
            return@Box
        }

        Column(modifier = Modifier.fillMaxSize()) {
            YsTopBar(
                title = "Contact",
                onBack = if (isWide) null else onBack,
                actions = {
                    YsIconButton(
                        icon = if (detail.starred) YsIcons.StarFilled else YsIcons.Star,
                        onClick = onToggleStar,
                        contentDescription = if (detail.starred) "Remove from favorites" else "Add to favorites",
                        tint = if (detail.starred) c.accent else c.ink,
                    )
                    YsIconButton(
                        icon = YsIcons.Edit,
                        onClick = onEdit,
                        contentDescription = "Edit contact",
                        enabled = detail.writableRawContacts.isNotEmpty(),
                    )
                    YsOverflowButton(
                        actions = listOf(
                            SheetAction("Share contact", YsIcons.Share, onClick = onShare),
                            SheetAction("Export as vCard", YsIcons.Export, onClick = {
                                val safe = detail.displayName.ifBlank { "contact" }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                                exportLauncher.launch("$safe.vcf")
                            }),
                            SheetAction("Join with another contact", YsIcons.Link, onClick = onJoin),
                            SheetAction(
                                "Linked contacts (${detail.rawContacts.size})",
                                YsIcons.Account,
                                enabled = detail.rawContacts.size > 1,
                                onClick = { showLinked = true },
                            ),
                            SheetAction("Create shortcut", YsIcons.Shortcut, onClick = {
                                val ok = ContactActions.pinShortcut(context, detail)
                                Toast.makeText(context, if (ok) "Shortcut requested" else "This launcher does not support pinned shortcuts", Toast.LENGTH_SHORT).show()
                            }),
                            SheetAction("Set ringtone", YsIcons.Ringtone, onClick = {
                                val existing = detail.customRingtone?.let { Uri.parse(it) }
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Ringtone for ${detail.displayName}")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
                                }
                                runCatching { ringtoneLauncher.launch(intent) }
                            }),
                            SheetAction(
                                if (detail.sendToVoicemail) "Stop sending calls to voicemail" else "Send calls to voicemail",
                                YsIcons.Voicemail,
                                onClick = onToggleVoicemail,
                            ),
                            SheetAction("Delete contact", YsIcons.Trash, destructive = true, onClick = { confirmDelete = true }),
                        ),
                    )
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
                    Spacer(Modifier.height(4.dp))
                    DetailHeader(
                        detail = detail,
                        groups = groups,
                        onCall = { detail.primaryPhone?.number?.let { call(it) } },
                        onMessage = { detail.primaryPhone?.number?.let { ContactActions.message(context, listOf(it)) } },
                        onEmail = { detail.primaryEmail?.address?.let { ContactActions.email(context, listOf(it)) } },
                        onShare = onShare,
                    )

                    val phones = remember(detail) { ContactMerge.phones(detail) }
                    if (phones.isNotEmpty()) {
                        InfoCard("Phone", YsIcons.Phone) {
                            phones.forEachIndexed { i, p ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Phone,
                                    primary = p.value,
                                    secondary = fieldSubtitle(FieldKind.Phone, p, context),
                                    onClick = { call(p.value) },
                                    onCopy = { copyText(context, "Phone number", p.value) },
                                )
                            }
                        }
                    }
                    val emails = remember(detail) { ContactMerge.emails(detail) }
                    if (emails.isNotEmpty()) {
                        InfoCard("Email", YsIcons.At) {
                            emails.forEachIndexed { i, e ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.At,
                                    primary = e.value,
                                    secondary = fieldSubtitle(FieldKind.Email, e, context),
                                    onClick = { ContactActions.email(context, listOf(e.value)) },
                                    onCopy = { copyText(context, "Email", e.value) },
                                )
                            }
                        }
                    }
                    if (detail.organizations.isNotEmpty()) {
                        InfoCard("Work", YsIcons.Building) {
                            detail.organizations.forEachIndexed { i, o ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp)) {
                                    if (o.title.isNotBlank()) {
                                        Text(o.title, style = MaterialTheme.typography.titleMedium, color = c.ink)
                                    }
                                    if (o.company.isNotBlank()) {
                                        Text(
                                            o.company,
                                            style = if (o.title.isNotBlank()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                                            color = if (o.title.isNotBlank()) c.inkMuted else c.ink,
                                        )
                                    }
                                    if (o.department.isNotBlank()) {
                                        Text(o.department, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                    }
                                }
                            }
                        }
                    }
                    if (detail.addresses.isNotEmpty()) {
                        InfoCard("Address", YsIcons.Location) {
                            detail.addresses.forEachIndexed { i, a ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Location,
                                    primary = a.oneLine(),
                                    secondary = FieldLabels.typeLabel(FieldKind.Address, a.type, a.label, context),
                                    onClick = { ContactActions.map(context, a.oneLine()) },
                                    onCopy = { copyText(context, "Address", a.oneLine()) },
                                )
                            }
                        }
                    }
                    if (detail.events.isNotEmpty()) {
                        InfoCard("Dates", YsIcons.Calendar) {
                            detail.events.forEachIndexed { i, ev ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                val type = FieldLabels.typeLabel(FieldKind.Event, ev.type, ev.label, context)
                                FieldRow(
                                    icon = if (ev.type == android.provider.ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY) YsIcons.Gift else YsIcons.Calendar,
                                    primary = formatEventDate(ev.startDate),
                                    secondary = type,
                                    onClick = { ContactActions.addEvent(context, "$type: ${detail.displayName}", ev.startDate) },
                                    onCopy = { copyText(context, type, ev.startDate) },
                                )
                            }
                        }
                    }
                    if (detail.websites.isNotEmpty()) {
                        InfoCard("Websites", YsIcons.Globe) {
                            detail.websites.forEachIndexed { i, w ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Globe,
                                    primary = w.url,
                                    secondary = FieldLabels.typeLabel(FieldKind.Website, w.type, w.label, context),
                                    onClick = { ContactActions.web(context, w.url) },
                                    onCopy = { copyText(context, "Website", w.url) },
                                )
                            }
                        }
                    }
                    if (detail.ims.isNotEmpty()) {
                        InfoCard("Instant message", YsIcons.Message) {
                            detail.ims.forEachIndexed { i, im ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Message,
                                    primary = im.handle,
                                    secondary = FieldLabels.protocolLabel(im.protocol, im.customProtocol) + " · " +
                                        FieldLabels.typeLabel(FieldKind.Im, im.type, im.label, context),
                                    onCopy = { copyText(context, "Instant message", im.handle) },
                                )
                            }
                        }
                    }
                    if (detail.sips.isNotEmpty()) {
                        InfoCard("SIP", YsIcons.Phone) {
                            detail.sips.forEachIndexed { i, s ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Phone,
                                    primary = s.address,
                                    secondary = FieldLabels.typeLabel(FieldKind.Sip, s.type, s.label, context),
                                    onCopy = { copyText(context, "SIP address", s.address) },
                                )
                            }
                        }
                    }
                    if (detail.relations.isNotEmpty()) {
                        InfoCard("Relationships", YsIcons.Person) {
                            detail.relations.forEachIndexed { i, r ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Person,
                                    primary = r.name,
                                    secondary = FieldLabels.typeLabel(FieldKind.Relation, r.type, r.label, context),
                                    onCopy = { copyText(context, "Relationship", r.name) },
                                )
                            }
                        }
                    }
                    if (detail.nicknames.isNotEmpty()) {
                        InfoCard("Nickname", YsIcons.Emoji) {
                            detail.nicknames.forEachIndexed { i, n ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Emoji,
                                    primary = n.name,
                                    secondary = FieldLabels.typeLabel(FieldKind.Nickname, n.type, n.label, context),
                                    onCopy = { copyText(context, "Nickname", n.name) },
                                )
                            }
                        }
                    }
                    if (detail.notes.isNotEmpty()) {
                        InfoCard("Notes", YsIcons.Note) {
                            detail.notes.forEachIndexed { i, n ->
                                if (i > 0) YsHairline(startInset = 52.dp)
                                FieldRow(
                                    icon = YsIcons.Note,
                                    primary = n.note,
                                    secondary = null,
                                    singleLine = false,
                                    onCopy = { copyText(context, "Note", n.note) },
                                )
                            }
                        }
                    }
                    if (detail.groupIds.isNotEmpty()) {
                        InfoCard("Labels", YsIcons.Label) {
                            val titles = detail.groupIds.mapNotNull { gid -> groups.firstOrNull { it.id == gid }?.title }
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                if (titles.isEmpty()) {
                                    Text("Label membership is set, but the labels are not visible in this account filter.", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        titles.take(4).forEach { t -> YsChip(text = t, leadingIcon = YsIcons.Label) }
                                    }
                                    if (titles.size > 4) {
                                        Text("+${titles.size - 4} more", style = MaterialTheme.typography.labelSmall, color = c.inkMuted, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                                    }
                                }
                            }
                        }
                    }

                    InfoCard("Linked accounts", YsIcons.Account) {
                        // One row per account: WhatsApp often leaves several raw
                        // contacts behind for the same person, and listing each
                        // as its own "Whatsapp · WhatsApp" row just repeats it.
                        val accountGroups = remember(detail) {
                            detail.rawContacts.groupBy { it.account.stableKey }.values.toList()
                        }
                        accountGroups.forEachIndexed { i, raws ->
                            if (i > 0) YsHairline(startInset = 52.dp)
                            val account = raws.first().account
                            val editable = raws.count { !it.isReadOnly }
                            val profileSummary = when {
                                raws.size == 1 -> if (raws.first().isReadOnly) "Read-only profile" else "Editable profile"
                                editable == 0 -> "${raws.size} read-only profiles"
                                editable == raws.size -> "${raws.size} editable profiles"
                                else -> "${raws.size} profiles"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(YsIcons.Account, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(21.dp))
                                Spacer(Modifier.width(13.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(account.label(), style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        profileSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.inkMuted,
                                    )
                                }
                            }
                        }
                        if (detail.rawContacts.isEmpty()) {
                            Text("No account profile is attached to this contact.", style = MaterialTheme.typography.bodySmall, color = c.inkMuted, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
                        }
                        YsHairline(startInset = 52.dp)
                        DetailActionRow(
                            icon = YsIcons.Link,
                            title = "Join with another contact",
                            subtitle = "Link a duplicate profile into this contact",
                            onClick = onJoin,
                        )
                        if (detail.rawContacts.size > 1) {
                            YsHairline(startInset = 52.dp)
                            DetailActionRow(
                                icon = YsIcons.Unlink,
                                title = "Linked contacts",
                                subtitle = "${detail.rawContacts.size} profiles are linked",
                                onClick = { showLinked = true },
                            )
                        }
                    }

                    if (detail.sendToVoicemail || detail.customRingtone != null) {
                        InfoCard("Calling", YsIcons.Phone) {
                            if (detail.sendToVoicemail) {
                                FieldRow(icon = YsIcons.Voicemail, primary = "Calls go straight to voicemail", secondary = "Enabled for this contact")
                            }
                            if (detail.customRingtone != null) {
                                FieldRow(icon = YsIcons.Ringtone, primary = "Custom ringtone", secondary = "Set for this contact")
                            }
                        }
                    }
                }
            }
        }
    }

    val info = detail ?: return
    if (confirmDelete) {
        YsConfirmDialog(
            title = "Delete ${info.displayName}?",
            message = "This removes the contact and all of its linked profiles from the address book on this phone.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (showLinked) {
        YsSheet(onDismiss = { showLinked = false }) {
            Column(modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 24.dp)) {
                Text("Linked contacts", style = MaterialTheme.typography.headlineMedium, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "These profiles are shown as one contact. Unlinking keeps the profile as its own contact.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted,
                )
                Spacer(Modifier.height(14.dp))
                for (raw in info.rawContacts) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContactAvatar(name = info.displayName, photoUri = info.photoUri, size = 40.dp, seed = raw.id.toString())
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(raw.account.label(), style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text(if (raw.isReadOnly) "Read-only profile" else "Editable profile", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                        }
                        if (info.rawContacts.size > 1) {
                            Text(
                                "Unlink",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.accent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showLinked = false; onUnlink(raw.id) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                    YsHairline(startInset = 0.dp)
                }
            }
        }
    }
}

@Composable
private fun DetailHeader(
    detail: ContactDetail,
    groups: List<GroupInfo>,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onEmail: () -> Unit,
    onShare: () -> Unit,
) {
    val c = LocalYsColors.current
    YsCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ContactAvatar(
                name = detail.displayName,
                photoUri = detail.photoUri,
                size = 104.dp,
                seed = detail.id.toString(),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = detail.displayName,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 25.sp),
                color = c.ink,
                textAlign = TextAlign.Center,
            )
            val sub = detail.companyLine
            if (!sub.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(sub, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted, textAlign = TextAlign.Center)
            }
            detail.nicknames.firstOrNull { it.name.isNotBlank() }?.let { nick ->
                Spacer(Modifier.height(2.dp))
                Text("“${nick.name}”", style = MaterialTheme.typography.bodySmall, color = c.inkMuted, textAlign = TextAlign.Center)
            }
            val labelTitles = detail.groupIds.mapNotNull { gid -> groups.firstOrNull { it.id == gid }?.title }
            if (labelTitles.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.Center) {
                    labelTitles.take(3).forEach { t -> YsChip(text = t, leadingDot = c.accent) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                if (detail.primaryPhone != null) {
                    QuickAction(YsIcons.Phone, "Call", onCall)
                    QuickAction(YsIcons.Message, "Message", onMessage)
                }
                if (detail.primaryEmail != null) {
                    QuickAction(YsIcons.At, "Email", onEmail)
                }
                QuickAction(YsIcons.Share, "Share", onShare)
            }
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalYsColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = null, indication = ripple(bounded = false), onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(c.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = c.accent, modifier = Modifier.size(23.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.ink)
    }
}

/** "Mobile · Device, WhatsApp": the type label followed by every account carrying the value. */
private fun fieldSubtitle(kind: FieldKind, field: MergedValue, context: Context): String {
    val type = FieldLabels.typeLabel(kind, field.type, field.label, context)
    val provider = field.providers.joinToString(", ")
    return when {
        provider.isEmpty() -> type
        type.isBlank() -> provider
        else -> "$type · $provider"
    }
}

@Composable
private fun InfoCard(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    val c = LocalYsColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Row(
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
        }
        YsCard(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun FieldRow(
    icon: ImageVector,
    primary: String,
    secondary: String?,
    onClick: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
    singleLine: Boolean = true,
) {
    val c = LocalYsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = null, indication = ripple(), onClick = onClick)
                else Modifier
            )
            .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 2.dp)) {
            Text(
                text = primary,
                style = MaterialTheme.typography.titleMedium,
                color = c.ink,
                maxLines = if (singleLine) 1 else 8,
                overflow = TextOverflow.Ellipsis,
            )
            if (!secondary.isNullOrBlank()) {
                Text(secondary, style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onCopy != null) {
            YsIconButton(
                icon = YsIcons.Copy,
                onClick = onCopy,
                contentDescription = "Copy",
                tint = c.inkFaint,
                size = 38.dp,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun DetailActionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = LocalYsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = null, indication = ripple(), onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.accent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = c.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }
        Icon(YsIcons.ChevronRight, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun DetailPlaceholder(modifier: Modifier = Modifier) {
    val c = LocalYsColors.current
    Box(modifier = modifier.background(c.page), contentAlignment = Alignment.Center) {
        EmptyState(
            title = "Choose a contact",
            subtitle = "Select someone from the list to see their numbers, email and labels here.",
            icon = YsIcons.Contact,
        )
    }
}

fun copyText(context: Context, label: String, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }
}

fun formatEventDate(raw: String): String {
    val s = raw.trim()
    return runCatching {
        when {
            s.startsWith("--") && s.length >= 7 -> {
                val md = MonthDay.parse(s.substring(0, 7), DateTimeFormatter.ofPattern("--MM-dd"))
                md.format(DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()))
            }
            s.length >= 10 -> {
                val date = LocalDate.parse(s.substring(0, 10))
                date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.getDefault()))
            }
            else -> s
        }
    }.getOrDefault(s)
}

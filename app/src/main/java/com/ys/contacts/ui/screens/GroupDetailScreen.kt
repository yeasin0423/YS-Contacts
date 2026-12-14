package com.ys.contacts.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ys.contacts.data.ContactSummary
import com.ys.contacts.data.GroupInfo
import com.ys.contacts.ui.components.ContactAvatar
import com.ys.contacts.ui.components.EmptyState
import com.ys.contacts.ui.components.SheetAction
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsConfirmDialog
import com.ys.contacts.ui.components.YsIconButton
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsOverflowButton
import com.ys.contacts.ui.components.YsPrimaryButton
import com.ys.contacts.ui.components.YsSheet
import com.ys.contacts.ui.components.YsTextField
import com.ys.contacts.ui.components.YsTopBar
import com.ys.contacts.ui.theme.LocalYsColors

@Composable
fun GroupDetailScreen(
    group: GroupInfo?,
    members: List<ContactSummary>,
    candidates: List<ContactSummary>,
    onBack: () -> Unit,
    onOpenContact: (ContactSummary) -> Unit,
    onAddMembers: (List<Long>) -> Unit,
    onRemoveMember: (Long) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onRefresh: () -> Unit,
) {
    val c = LocalYsColors.current
    var showAdd by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (group == null) {
        Column(modifier = Modifier.fillMaxSize().background(c.page)) {
            YsTopBar(title = "Label", onBack = onBack)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Label not found",
                    subtitle = "It may have been removed from this account.",
                    icon = YsIcons.Label,
                    action = { YsPrimaryButton("Refresh", onRefresh) },
                )
            }
        }
        return
    }

    val readOnly = group.isReadOnly
    Column(modifier = Modifier.fillMaxSize().background(c.page)) {
        YsTopBar(
            title = "Label",
            onBack = onBack,
            actions = {
                if (!readOnly) {
                    YsOverflowButton(
                        actions = listOf(
                            SheetAction("Rename label", YsIcons.Edit, onClick = { showRename = true }),
                            SheetAction("Delete label", YsIcons.Trash, destructive = true, onClick = { confirmDelete = true }),
                        ),
                    )
                }
            },
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
        ) {
            item(key = "header") {
                YsCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(20.dp)).background(c.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(YsIcons.Label, contentDescription = null, tint = c.accent, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = c.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${group.memberCount} ${if (group.memberCount == 1) "person" else "people"} · ${group.account.label()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted,
                            )
                            if (readOnly) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "This label is managed by its account and can only be viewed here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkFaint,
                                )
                            }
                        }
                    }
                    if (!readOnly) {
                        Spacer(Modifier.height(16.dp))
                        YsPrimaryButton(
                            text = "Add people",
                            icon = YsIcons.Plus,
                            onClick = { showAdd = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (members.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        title = "No people in this label yet",
                        subtitle = if (readOnly) "Its members are managed by the account." else "Add contacts to group them under ${group.title}.",
                        icon = YsIcons.Group,
                    )
                }
            } else {
                items(members, key = { it.id }) { contact ->
                    YsCard(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        onClick = { onOpenContact(contact) },
                        contentPadding = PaddingValues(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ContactAvatar(
                                name = contact.displayName,
                                photoUri = contact.photoUri,
                                size = 46.dp,
                                seed = contact.id.toString(),
                            )
                            Spacer(Modifier.width(13.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = contact.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = contact.phone ?: contact.email ?: contact.company ?: "No phone number"
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!readOnly) {
                                YsIconButton(
                                    icon = YsIcons.Close,
                                    onClick = { onRemoveMember(contact.id) },
                                    contentDescription = "Remove ${contact.displayName} from label",
                                    tint = c.inkMuted,
                                    size = 40.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddMembersSheet(
            groupTitle = group.title,
            candidates = candidates,
            onDismiss = { showAdd = false },
            onConfirm = { ids ->
                showAdd = false
                onAddMembers(ids)
            },
        )
    }
    if (showRename) {
        RenameLabelSheet(
            current = group.title,
            onDismiss = { showRename = false },
            onConfirm = { title ->
                showRename = false
                onRename(title)
            },
        )
    }
    if (confirmDelete) {
        YsConfirmDialog(
            title = "Delete label?",
            message = "\"${group.title}\" will be removed. The contacts in it are not deleted.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun AddMembersSheet(
    groupTitle: String,
    candidates: List<ContactSummary>,
    onDismiss: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
) {
    val c = LocalYsColors.current
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val shown = remember(candidates, query) {
        val q = query.trim()
        if (q.isEmpty()) candidates else candidates.filter {
            it.displayName.contains(q, true) || it.phone?.contains(q) == true || it.email?.contains(q, true) == true
        }
    }
    YsSheet(onDismiss = onDismiss) {
        Text(
            text = "Add to $groupTitle",
            style = MaterialTheme.typography.headlineSmall,
            color = c.ink,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
        )
        com.ys.contacts.ui.components.YsSearchField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            placeholder = "Search contacts",
        )
        if (candidates.isEmpty()) {
            EmptyState(
                title = "Everyone is already here",
                subtitle = "All of your contacts are already in this label.",
                icon = YsIcons.Group,
            )
        } else if (shown.isEmpty()) {
            EmptyState(title = "No matches", subtitle = "Try another name or number.", icon = YsIcons.Search)
        } else {
            shown.forEach { contact ->
                val on = contact.id in picked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(interactionSource = null, indication = androidx.compose.material3.ripple()) {
                            picked = if (on) picked - contact.id else picked + contact.id
                        }
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContactAvatar(contact.displayName, contact.photoUri, 42.dp, seed = contact.id.toString())
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(contact.displayName, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(contact.phone ?: contact.email ?: contact.company ?: "No phone number", style = MaterialTheme.typography.bodySmall, color = c.inkMuted, maxLines = 1)
                    }
                    Box(
                        modifier = Modifier.size(24.dp).clip(CircleShape).background(if (on) c.accent else c.well),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (on) Icon(YsIcons.Check, contentDescription = "Selected", tint = c.onAccent, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            YsPrimaryButton(
                text = if (picked.isEmpty()) "Add" else "Add ${picked.size}",
                enabled = picked.isNotEmpty(),
                onClick = { onConfirm(picked.toList()) },
            )
        }
    }
}

@Composable
private fun RenameLabelSheet(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val c = LocalYsColors.current
    var text by remember { mutableStateOf(current) }
    YsSheet(onDismiss = onDismiss) {
        Text(
            text = "Rename label",
            style = MaterialTheme.typography.headlineSmall,
            color = c.ink,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 14.dp),
        )
        YsTextField(
            label = "Label name",
            value = text,
            onValueChange = { text = it },
            placeholder = "e.g. Work, Family",
            modifier = Modifier.padding(horizontal = 22.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            YsPrimaryButton(
                text = "Save",
                enabled = text.trim().isNotEmpty() && text.trim() != current,
                onClick = { onConfirm(text.trim()) },
            )
        }
    }
}

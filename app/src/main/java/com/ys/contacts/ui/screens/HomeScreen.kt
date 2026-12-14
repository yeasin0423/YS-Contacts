package com.ys.contacts.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ys.contacts.core.ContactActions
import com.ys.contacts.data.AccountKey
import com.ys.contacts.data.AddressBook
import com.ys.contacts.data.AppSettings
import com.ys.contacts.data.ContactSummary
import com.ys.contacts.data.GroupInfo
import com.ys.contacts.data.fromContext
import com.ys.contacts.ui.rememberCallAction
import com.ys.contacts.ui.components.ContactAvatar
import com.ys.contacts.ui.components.ComposeFab
import com.ys.contacts.ui.components.EmptyState
import com.ys.contacts.ui.components.SheetAction
import com.ys.contacts.ui.components.YsActionSheet
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsConfirmDialog
import com.ys.contacts.ui.components.YsHairline
import com.ys.contacts.ui.components.YsIconButton
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsOverflowButton
import com.ys.contacts.ui.components.YsPrimaryButton
import com.ys.contacts.ui.components.YsScreenTitle
import com.ys.contacts.ui.components.YsSheet
import com.ys.contacts.ui.components.YsTextField
import com.ys.contacts.ui.theme.LocalYsColors
import java.util.Locale

enum class HomeTab(val label: String, val title: String, val icon: ImageVector) {
    Contacts("Contacts", "Contacts", YsIcons.Contact),
    Favorites("Favorites", "Favorites", YsIcons.Star),
    Groups("Labels", "Labels", YsIcons.Label),
}

@Composable
fun HomeScreen(
    book: AddressBook?,
    settings: AppSettings?,
    tab: HomeTab,
    isWide: Boolean,
    loading: Boolean,
    error: String?,
    onTabChange: (HomeTab) -> Unit,
    onOpenContact: (ContactSummary) -> Unit,
    onAddContact: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onOpenGroup: (GroupInfo) -> Unit,
    onCreateGroup: (String, AccountKey) -> Unit,
    onSimImport: () -> Unit,
    onImportVCard: () -> Unit,
    onExportAll: (Boolean) -> Unit,
    onShareAll: (Boolean) -> Unit,
    onBulkDelete: (List<Long>) -> Unit,
    onBulkStar: (List<Long>, Boolean) -> Unit,
    onBulkAddToGroup: (List<Long>, Long) -> Unit,
    onShareContacts: (List<Long>) -> Unit,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var deleteIds by remember { mutableStateOf<List<Long>?>(null) }
    var labelIds by remember { mutableStateOf<List<Long>?>(null) }
    var showCreateGroup by remember { mutableStateOf(false) }

    LaunchedEffect(tab) {
        selecting = false
        selected = emptySet()
    }
    val present = remember(book, tab) {
        when (tab) {
            HomeTab.Contacts -> book?.contacts.orEmpty().mapTo(HashSet()) { it.id }
            HomeTab.Favorites -> (book?.favorites.orEmpty() + book?.frequent.orEmpty()).mapTo(HashSet()) { it.id }
            HomeTab.Groups -> emptySet()
        }
    }
    val selectedIds: Set<Long> = remember(selected, present) { selected.filter { it in present }.toSet() }
    val activeSelected = selectedIds.isNotEmpty()
    BackHandler(enabled = selecting) {
        selecting = false
        selected = emptySet()
    }

    fun toggle(id: Long) {
        selected = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun begin(id: Long) {
        selecting = true
        selected = setOf(id)
    }

    fun clearSelection() {
        selecting = false
        selected = emptySet()
    }

    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize().background(c.page).navigationBarsPadding()) {
        Row(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            if (isWide) {
                HomeRail(tab = tab, onTabChange = onTabChange, onSettings = onSettings)
            }
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (selecting) {
                    SelectionBar(
                        count = selectedIds.size,
                        onClose = { clearSelection() },
                        onShare = { onShareContacts(selectedIds.toList()) },
                        onDelete = { deleteIds = selectedIds.toList() },
                        onLabel = { labelIds = selectedIds.toList() },
                        onSelectAll = { selected = present },
                        onSendMessage = {
                            val numbers = book?.contacts.orEmpty().filter { it.id in selectedIds }.mapNotNull { it.phone }
                            ContactActions.message(context, numbers)
                        },
                        onSendEmail = {
                            val emails = book?.contacts.orEmpty().filter { it.id in selectedIds }.mapNotNull { it.email }
                            ContactActions.email(context, emails)
                        },
                        onStar = { star ->
                            onBulkStar(selectedIds.toList(), star)
                            clearSelection()
                        },
                    )
                } else {
                    Header(
                        tab = tab,
                        count = when (tab) {
                            HomeTab.Contacts -> book?.contacts?.size
                            HomeTab.Favorites -> book?.favorites?.size
                            HomeTab.Groups -> book?.groups?.size
                        },
                        onSearch = onSearch,
                        onSelect = { selecting = true; selected = emptySet() },
                        onSimImport = onSimImport,
                        onImportVCard = onImportVCard,
                        onExportAll = { onExportAll(tab == HomeTab.Favorites) },
                        onShareAll = { onShareAll(tab == HomeTab.Favorites) },
                        onSettings = onSettings,
                        onCreateGroup = { showCreateGroup = true },
                    )
                }

                if (error != null && book == null && !loading) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = "Could not read contacts",
                            subtitle = error,
                            icon = YsIcons.Alert,
                            action = { YsPrimaryButton("Try again", onRefresh) },
                        )
                    }
                } else if (book == null) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
                    }
                } else {
                    when (tab) {
                        HomeTab.Contacts -> ContactsTab(
                            contacts = book.contacts,
                            selecting = selecting,
                            selected = selectedIds,
                            onOpen = { if (selecting) toggle(it.id) else onOpenContact(it) },
                            onLong = { if (selecting) toggle(it.id) else begin(it.id) },
                            onSearch = onSearch,
                            onAdd = onAddContact,
                            modifier = Modifier.weight(1f),
                        )
                        HomeTab.Favorites -> FavoritesTab(
                            favorites = book.favorites,
                            frequent = book.frequent,
                            selecting = selecting,
                            selected = selectedIds,
                            onOpen = { if (selecting) toggle(it.id) else onOpenContact(it) },
                            onLong = { if (selecting) toggle(it.id) else begin(it.id) },
                            onSearch = onSearch,
                            modifier = Modifier.weight(1f),
                        )
                        HomeTab.Groups -> GroupsTab(
                            groups = book.groups,
                            onCreate = { showCreateGroup = true },
                            onOpen = onOpenGroup,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (!isWide) {
                    HomeBottomBar(tab = tab, onTabChange = { onTabChange(it); clearSelection() })
                }
            }
        }

        if (!selecting && tab != HomeTab.Groups) {
            ComposeFab(
                onClick = onAddContact,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = if (isWide) 22.dp else 78.dp),
            )
        }
        if (!selecting && tab == HomeTab.Groups) {
            ComposeFab(
                onClick = { showCreateGroup = true },
                icon = YsIcons.Plus,
                contentDescription = "New label",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = if (isWide) 22.dp else 78.dp),
            )
        }
    }

    deleteIds?.let { ids ->
        YsConfirmDialog(
            title = if (ids.size == 1) "Delete contact?" else "Delete ${ids.size} contacts?",
            message = "This removes the contact from the address book on this phone. Linked profiles are deleted too.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                deleteIds = null
                clearSelection()
                onBulkDelete(ids)
            },
            onDismiss = { deleteIds = null },
        )
    }

    labelIds?.let { ids ->
        val groups = book?.groups.orEmpty()
        YsActionSheet(
            title = "Add to label",
            subtitle = if (ids.size == 1) "1 contact" else "${ids.size} contacts",
            actions = if (groups.isEmpty()) listOf(
                SheetAction("No labels yet — create one from the Labels tab", YsIcons.Label, enabled = false) {}
            ) else groups.map { g ->
                SheetAction(g.title, YsIcons.Label) {
                    onBulkAddToGroup(ids, g.id)
                    clearSelection()
                }
            },
            onDismiss = { labelIds = null },
        )
    }

    if (showCreateGroup) {
        CreateGroupSheet(
            defaultAccount = AccountKey.parse(settings?.defaultAccount) ?: AccountKey.Local,
            onDismiss = { showCreateGroup = false },
            onCreate = { title, account ->
                showCreateGroup = false
                onCreateGroup(title, account)
            },
        )
    }
}

@Composable
private fun Header(
    tab: HomeTab,
    count: Int?,
    onSearch: () -> Unit,
    onSelect: () -> Unit,
    onSimImport: () -> Unit,
    onImportVCard: () -> Unit,
    onExportAll: () -> Unit,
    onShareAll: () -> Unit,
    onSettings: () -> Unit,
    onCreateGroup: () -> Unit,
) {
    val c = LocalYsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            YsScreenTitle(tab.title)
            if (count != null) {
                Text(
                    text = when (tab) {
                        HomeTab.Contacts -> if (count == 1) "1 contact" else "$count contacts"
                        HomeTab.Favorites -> if (count == 1) "1 favorite" else "$count favorites"
                        HomeTab.Groups -> if (count == 1) "1 label" else "$count labels"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkMuted,
                )
            }
        }
        if (tab != HomeTab.Groups) {
            YsIconButton(icon = YsIcons.Search, onClick = onSearch, contentDescription = "Search contacts")
        }
        YsOverflowButton(
            actions = buildList {
                if (tab != HomeTab.Groups) {
                    add(SheetAction("Select contacts", YsIcons.SelectAll, onClick = onSelect))
                    add(SheetAction("Import from SIM", YsIcons.Sim, onClick = onSimImport))
                    add(SheetAction("Import vCard", YsIcons.Import, onClick = onImportVCard))
                    add(SheetAction("Export contacts", YsIcons.Export, onClick = onExportAll))
                    add(
                        SheetAction(
                            if (tab == HomeTab.Favorites) "Share favorite contacts" else "Share all contacts",
                            YsIcons.Share,
                            onClick = onShareAll,
                        )
                    )
                } else {
                    add(SheetAction("New label", YsIcons.Plus, onClick = onCreateGroup))
                    add(SheetAction("Import from SIM", YsIcons.Sim, onClick = onSimImport))
                    add(SheetAction("Import vCard", YsIcons.Import, onClick = onImportVCard))
                }
                add(SheetAction("Settings", YsIcons.Settings, onClick = onSettings))
            },
        )
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onLabel: () -> Unit,
    onSelectAll: () -> Unit,
    onSendMessage: () -> Unit,
    onSendEmail: () -> Unit,
    onStar: (Boolean) -> Unit,
) {
    val c = LocalYsColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(start = 6.dp, end = 6.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YsIconButton(YsIcons.Close, onClose, contentDescription = "Clear selection")
        Text(
            text = if (count == 0) "Select contacts" else "$count selected",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
            maxLines = 1,
        )
        val enabled = count > 0
        YsIconButton(YsIcons.Share, onShare, contentDescription = "Share", enabled = enabled)
        YsIconButton(YsIcons.Label, onLabel, contentDescription = "Add to label", enabled = enabled)
        YsIconButton(YsIcons.Trash, onDelete, contentDescription = "Delete", tint = if (enabled) c.danger else c.inkFaint, enabled = enabled)
        YsOverflowButton(
            actions = listOf(
                SheetAction("Send message", YsIcons.Message, enabled = enabled, onClick = onSendMessage),
                SheetAction("Send email", YsIcons.Envelope, enabled = enabled, onClick = onSendEmail),
                SheetAction("Add to favorites", YsIcons.Star, enabled = enabled, onClick = { onStar(true) }),
                SheetAction("Remove from favorites", YsIcons.StarFilled, enabled = enabled, onClick = { onStar(false) }),
                SheetAction("Select all", YsIcons.SelectAll, onClick = onSelectAll),
            ),
        )
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalYsColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(CircleShape)
            .background(c.well)
            .clickable(interactionSource = null, indication = ripple(bounded = false), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(YsIcons.Search, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        Text("Search contacts", style = MaterialTheme.typography.bodyLarge, color = c.inkFaint)
    }
}

@Composable
private fun ContactsTab(
    contacts: List<ContactSummary>,
    selecting: Boolean,
    selected: Set<Long>,
    onOpen: (ContactSummary) -> Unit,
    onLong: (ContactSummary) -> Unit,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalYsColors.current
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    if (contacts.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            EmptyState(
                title = "No contacts yet",
                subtitle = "Add your first contact, or import them from a vCard or SIM card.",
                icon = YsIcons.Contact,
                action = { YsPrimaryButton("Add contact", onAdd, icon = YsIcons.Plus) },
            )
        }
        return
    }
    val sections = remember(contacts) {
        val out = LinkedHashMap<String, MutableList<ContactSummary>>()
        for (c0 in contacts) {
            val ch = c0.displayName.trim().firstOrNull()
            val letter = if (ch != null && ch.isLetter()) ch.uppercase(Locale.getDefault()) else "#"
            out.getOrPut(letter) { ArrayList() } += c0
        }
        out.toList()
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 108.dp + navBar),
    ) {
        item(key = "search") { SearchPill(onClick = onSearch, modifier = Modifier.padding(horizontal = 0.dp)) }
        for ((letter, rows) in sections) {
            item(key = "header-$letter") {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.accent,
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, top = 14.dp, bottom = 6.dp),
                )
            }
            items(rows, key = { "c-${it.id}" }) { contact ->
                ContactRow(
                    contact = contact,
                    selected = contact.id in selected,
                    selecting = selecting,
                    showQuickActions = false,
                    onClick = { onOpen(contact) },
                    onLongClick = { onLong(contact) },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    favorites: List<ContactSummary>,
    frequent: List<ContactSummary>,
    selecting: Boolean,
    selected: Set<Long>,
    onOpen: (ContactSummary) -> Unit,
    onLong: (ContactSummary) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val call = rememberCallAction()
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val freq = remember(favorites, frequent) {
        val favIds = favorites.mapTo(HashSet()) { it.id }
        frequent.filter { it.id !in favIds }
    }
    if (favorites.isEmpty() && freq.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            EmptyState(
                title = "No favorites yet",
                subtitle = "Star the people you contact most, or call someone frequently, and they will appear here.",
                icon = YsIcons.Star,
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 108.dp + navBar),
    ) {
        item(key = "search") { SearchPill(onClick = onSearch, modifier = Modifier.padding(horizontal = 0.dp)) }
        if (favorites.isNotEmpty()) {
            item(key = "fav-h") {
                Text(
                    "Starred",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.inkMuted,
                    modifier = Modifier.padding(start = 10.dp, top = 16.dp, bottom = 8.dp),
                )
            }
            items(favorites, key = { "f-${it.id}" }) { contact ->
                ContactRow(
                    contact = contact,
                    selected = contact.id in selected,
                    selecting = selecting,
                    showQuickActions = true,
                    onClick = { onOpen(contact) },
                    onLongClick = { onLong(contact) },
                    onCall = { contact.phone?.let { call(it) } },
                    onMessage = { contact.phone?.let { ContactActions.message(context, listOf(it)) } },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
        if (freq.isNotEmpty()) {
            item(key = "freq-h") {
                Text(
                    "Frequently contacted",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.inkMuted,
                    modifier = Modifier.padding(start = 10.dp, top = 18.dp, bottom = 8.dp),
                )
            }
            items(freq, key = { "q-${it.id}" }) { contact ->
                ContactRow(
                    contact = contact,
                    selected = contact.id in selected,
                    selecting = selecting,
                    showQuickActions = true,
                    onClick = { onOpen(contact) },
                    onLongClick = { onLong(contact) },
                    onCall = { contact.phone?.let { call(it) } },
                    onMessage = { contact.phone?.let { ContactActions.message(context, listOf(it)) } },
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
fun ContactRow(
    contact: ContactSummary,
    selected: Boolean,
    selecting: Boolean,
    showQuickActions: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCall: (() -> Unit)? = null,
    onMessage: (() -> Unit)? = null,
) {
    val c = LocalYsColors.current
    YsCard(
        modifier = modifier.fillMaxWidth(),
        color = if (selected) c.accentSoft else c.card,
        shape = RoundedCornerShape(24.dp),
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                ContactAvatar(
                    name = contact.displayName,
                    photoUri = contact.photoUri,
                    size = 52.dp,
                    seed = contact.id.toString(),
                )
                if (selecting && selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(c.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(YsIcons.Check, contentDescription = "Selected", tint = c.onAccent, modifier = Modifier.size(13.dp))
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (contact.starred && !showQuickActions) {
                    Spacer(Modifier.width(6.dp))
                    Icon(YsIcons.StarFilled, contentDescription = "Favorite", tint = c.accent, modifier = Modifier.size(15.dp))
                }
            }
            if (showQuickActions && !selecting && contact.hasPhone) {
                Spacer(Modifier.width(4.dp))
                if (onCall != null) {
                    YsIconButton(
                        icon = YsIcons.Phone,
                        onClick = onCall,
                        contentDescription = "Call ${contact.displayName}",
                        tint = c.accent,
                        background = c.accentSoft,
                        size = 38.dp,
                        iconSize = 18.dp,
                    )
                }
                if (onMessage != null) {
                    Spacer(Modifier.width(6.dp))
                    YsIconButton(
                        icon = YsIcons.Message,
                        onClick = onMessage,
                        contentDescription = "Message ${contact.displayName}",
                        tint = c.accent,
                        background = c.accentSoft,
                        size = 38.dp,
                        iconSize = 18.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupsTab(
    groups: List<GroupInfo>,
    onCreate: () -> Unit,
    onOpen: (GroupInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalYsColors.current
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    if (groups.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            EmptyState(
                title = "No labels yet",
                subtitle = "Create a label to group family, friends or work — then add people from their contact card.",
                icon = YsIcons.Label,
                action = { YsPrimaryButton("New label", onCreate, icon = YsIcons.Plus) },
            )
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 108.dp + navBar),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(groups, key = { "g-${it.id}" }) { group ->
            YsCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpen(group) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(YsIcons.Label, contentDescription = null, tint = c.accent, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${if (group.memberCount == 1) "1 contact" else "${group.memberCount} contacts"} · ${group.account.label()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(YsIcons.ChevronRight, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CreateGroupSheet(
    defaultAccount: AccountKey,
    onDismiss: () -> Unit,
    onCreate: (String, AccountKey) -> Unit,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val accounts = remember {
        AccountKey.fromContext(context).filterNot { it.type.orEmpty().contains("sim", ignoreCase = true) }
    }
    var title by remember { mutableStateOf("") }
    var account by remember { mutableStateOf(accounts.firstOrNull { it.stableKey == defaultAccount.stableKey } ?: accounts.first()) }
    YsSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 22.dp).padding(bottom = 24.dp)) {
            Text("New label", style = MaterialTheme.typography.headlineMedium, color = c.ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "Labels group contacts inside one account. Only contacts saved in that account can be added.",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted,
            )
            Spacer(Modifier.height(18.dp))
            YsTextField(
                label = "Label name",
                value = title,
                onValueChange = { title = it },
                placeholder = "Family, Work, Cricket team…",
                leadingIcon = YsIcons.Label,
            )
            Spacer(Modifier.height(16.dp))
            Text("Account", style = MaterialTheme.typography.labelMedium, color = c.inkMuted, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (a in accounts) {
                    val sel = a.stableKey == account.stableKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) c.accentSoft else c.well)
                            .clickable { account = a }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(YsIcons.Account, contentDescription = null, tint = if (sel) c.accent else c.inkMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(a.label(), style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f))
                        if (sel) Icon(YsIcons.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(19.dp))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            YsPrimaryButton(
                text = "Create label",
                onClick = { onCreate(title.trim(), account) },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HomeBottomBar(tab: HomeTab, onTabChange: (HomeTab) -> Unit) {
    val c = LocalYsColors.current
    Column(modifier = Modifier.fillMaxWidth().background(c.page)) {
        YsHairline(startInset = 0.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (t in HomeTab.entries) {
                val sel = t == tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(interactionSource = null, indication = ripple(bounded = false)) { onTabChange(t) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (sel) c.accentSoft else Color.Transparent)
                            .padding(horizontal = 18.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = if (t == HomeTab.Favorites && sel) YsIcons.StarFilled else t.icon,
                            contentDescription = t.label,
                            tint = if (sel) c.accent else c.inkMuted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = t.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sel) c.accent else c.inkMuted,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeRail(tab: HomeTab, onTabChange: (HomeTab) -> Unit, onSettings: () -> Unit) {
    val c = LocalYsColors.current
    Column(
        modifier = Modifier
            .width(84.dp)
            .fillMaxHeight()
            .background(c.page)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(10.dp))
        for (t in HomeTab.entries) {
            val sel = t == tab
            Column(
                modifier = Modifier
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(interactionSource = null, indication = ripple(bounded = false)) { onTabChange(t) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (sel) c.accentSoft else Color.Transparent)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Icon(
                        imageVector = if (t == HomeTab.Favorites && sel) YsIcons.StarFilled else t.icon,
                        contentDescription = t.label,
                        tint = if (sel) c.accent else c.inkMuted,
                        modifier = Modifier.size(23.dp),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = t.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (sel) c.accent else c.inkMuted,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        YsIconButton(YsIcons.Settings, onSettings, contentDescription = "Settings")
    }
}

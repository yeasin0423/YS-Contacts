package com.ys.contacts.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ys.contacts.MainActivity
import com.ys.contacts.R
import com.ys.contacts.core.ContactActions
import com.ys.contacts.core.InsertExtras
import com.ys.contacts.core.PickerMode
import com.ys.contacts.data.AccountKey
import com.ys.contacts.data.AddressBook
import com.ys.contacts.data.AppSettings
import com.ys.contacts.data.ContactDetail
import com.ys.contacts.data.ThemeMode
import com.ys.contacts.ui.components.ContactAvatar
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsHairline
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsPrimaryButton
import com.ys.contacts.ui.components.YsSecondaryButton
import com.ys.contacts.ui.screens.ContactDetailScreen
import com.ys.contacts.ui.screens.ContactEditorScreen
import com.ys.contacts.ui.screens.GroupDetailScreen
import com.ys.contacts.ui.screens.HomeScreen
import com.ys.contacts.ui.screens.HomeTab
import com.ys.contacts.ui.screens.ImportVCardScreen
import com.ys.contacts.ui.screens.PickerScreen
import com.ys.contacts.ui.screens.SearchScreen
import com.ys.contacts.ui.screens.SettingsScreen
import com.ys.contacts.ui.screens.ShowOrCreateScreen
import com.ys.contacts.ui.screens.SimImportScreen
import com.ys.contacts.ui.theme.LocalYsColors
import com.ys.contacts.ui.theme.YsTheme
import kotlinx.coroutines.launch

private fun granted(context: android.content.Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

@Composable
fun AppRoot(vm: ContactsViewModel, nav: AppNavViewModel) {
    val settingsFlow by vm.settings.collectAsState()
    val settings = settingsFlow ?: AppSettings()
    val dark = when (ThemeMode.from(settings.themeMode)) {
        ThemeMode.System -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    YsTheme(darkTheme = dark, accentIndex = settings.accentIndex, useSystemAccent = settings.useSystemAccent) {
        val context = LocalContext.current
        val activity = context as? MainActivity
        val lifecycleOwner = LocalLifecycleOwner.current
        var hasRead by remember { mutableStateOf(granted(context, Manifest.permission.READ_CONTACTS)) }
        var hasWrite by remember { mutableStateOf(granted(context, Manifest.permission.WRITE_CONTACTS)) }
        var readOnlyMode by remember { mutableStateOf(false) }
        // True between launching the system dialog and receiving its result.
        // The dialog pauses and resumes this activity before the result lands,
        // so the resume re-check must not run in that window or it would read
        // the old (denied) state and flip back to the permission screen.
        var awaitingResult by remember { mutableStateOf(false) }

        SideEffect {
            activity?.window?.let { w ->
                val controller = WindowCompat.getInsetsController(w, w.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME && !awaitingResult) {
                    hasRead = granted(context, Manifest.permission.READ_CONTACTS)
                    hasWrite = granted(context, Manifest.permission.WRITE_CONTACTS)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            awaitingResult = false
            hasRead = result[Manifest.permission.READ_CONTACTS] ?: granted(context, Manifest.permission.READ_CONTACTS)
            hasWrite = result[Manifest.permission.WRITE_CONTACTS] ?: granted(context, Manifest.permission.WRITE_CONTACTS)
        }

        LaunchedEffect(hasRead) {
            if (hasRead) vm.refresh()
        }

        val canUse = hasRead && (hasWrite || readOnlyMode)
        if (!canUse) {
            PermissionScreen(
                hasRead = hasRead,
                hasWrite = hasWrite,
                onRequest = {
                    awaitingResult = true
                    runCatching {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CONTACTS,
                                Manifest.permission.WRITE_CONTACTS,
                                Manifest.permission.GET_ACCOUNTS,
                            )
                        )
                    }.onFailure { awaitingResult = false }
                },
                onReadOnly = { readOnlyMode = true },
                onOpenSettings = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        )
                    }
                },
            )
        } else {
            val book by vm.book.collectAsState()
            AppContent(vm = vm, nav = nav, book = book, settings = settings)
        }
    }
}

@Composable
private fun AppContent(
    vm: ContactsViewModel,
    nav: AppNavViewModel,
    book: AddressBook?,
    settings: AppSettings,
) {
    val c = LocalYsColors.current
    val context = LocalContext.current
    val activity = context as? MainActivity
    val scope = rememberCoroutineScope()
    val cfg = LocalConfiguration.current
    // A phone turned sideways is wide but still a phone. smallestScreenWidthDp
    // stays at the portrait width, so the rail and dual pane are reserved for
    // tablets instead of squeezing a navigation rail into a 400dp-tall window.
    val isWide = cfg.screenWidthDp >= 720 && cfg.smallestScreenWidthDp >= 600
    val top = nav.stack.lastOrNull() ?: Route.Home()

    var detail by remember { mutableStateOf<ContactDetail?>(null) }
    var detailLoading by remember { mutableStateOf(false) }
    var detailRevision by remember { mutableStateOf(0) }
    var pendingExportFavorites by remember { mutableStateOf(false) }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val vcardPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) nav.push(Route.ImportVCard(uris = listOf(uri)))
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-vcard")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    vm.repository.writeVCardToUri(uri, favoritesOnly = pendingExportFavorites)
                }.getOrDefault(false)
                toast(if (ok) "Contacts exported" else "Could not export contacts")
            }
        }
    }

    BackHandler(enabled = nav.stack.size > 1) {
        if (top is Route.Picker && nav.resultRequested) {
            nav.resultRequested = false
            activity?.finishPicker(null)
        } else {
            nav.pop()
        }
    }

    // Resolve routes that only carry a lookup key, raw id, or a photo target.
    LaunchedEffect(top) {
        when (val r = top) {
            is Route.OpenRaw -> {
                val cid = runCatching { vm.repository.findContactIdByRawContact(r.rawContactId) }.getOrNull()
                if (cid != null) nav.replaceTop(Route.Detail(cid))
                else {
                    nav.pop()
                    toast("Contact not found")
                }
            }
            is Route.DetailByLookup -> {
                val cid = runCatching { vm.repository.findContactIdByLookup(r.lookupKey) }.getOrNull()
                if (cid != null) nav.replaceTop(Route.Detail(cid))
                else {
                    nav.pop()
                    toast("Contact not found")
                }
            }
            is Route.Edit -> if (r.contactId == null && r.rawContactId != null) {
                val cid = runCatching { vm.repository.findContactIdByRawContact(r.rawContactId) }.getOrNull()
                nav.replaceTop(if (cid != null) r.copy(contactId = cid) else Route.Edit(extras = r.extras))
            }
            else -> Unit
        }
    }

    LaunchedEffect(top, detailRevision) {
        when (val r = top) {
            is Route.Detail -> {
                if (detail?.id != r.contactId) detail = null
                detailLoading = true
                detail = runCatching { vm.repository.loadContact(r.contactId) }.getOrNull()
                detailLoading = false
            }
            is Route.Edit -> {
                val cid = r.contactId
                if (cid != null) {
                    if (detail?.id != cid) detail = null
                    detailLoading = true
                    detail = runCatching { vm.repository.loadContact(cid) }.getOrNull()
                    detailLoading = false
                } else {
                    detail = null
                    detailLoading = false
                }
            }
            else -> Unit
        }
    }

    val accounts = book?.accounts.orEmpty()
    val defaultAccount = AccountKey.parse(settings.defaultAccount)
        ?.takeIf { acc -> accounts.isEmpty() || accounts.any { it.stableKey == acc.stableKey } }
        ?: accounts.firstOrNull()
        ?: AccountKey.Local

    fun finishPicker(intent: Intent?) {
        if (nav.resultRequested) {
            nav.resultRequested = false
            activity?.finishPicker(intent)
        } else {
            nav.pop()
        }
    }

    val homeContent: @Composable (Boolean) -> Unit = { wideHome ->
        HomeScreen(
            book = book,
            settings = settings,
            tab = (nav.stack.firstOrNull() as? Route.Home)?.tab ?: HomeTab.Contacts,
            isWide = wideHome,
            loading = vm.loading.collectAsState().value,
            error = vm.error.collectAsState().value,
            onTabChange = { nav.setHomeTab(it) },
            onOpenContact = { nav.push(Route.Detail(it.id)) },
            onAddContact = { nav.push(Route.Edit()) },
            onSearch = { nav.push(Route.Search()) },
            onSettings = { nav.push(Route.Settings) },
            onRefresh = { vm.refresh() },
            onOpenGroup = { nav.push(Route.Group(it.id)) },
            onCreateGroup = { title, account ->
                scope.launch {
                    val id = runCatching { vm.repository.createGroup(title, account) }.getOrNull()
                    if (id != null) {
                        vm.refresh()
                        toast("Label created")
                    } else {
                        toast("Could not create label")
                    }
                }
            },
            onSimImport = { nav.push(Route.SimImport) },
            onImportVCard = {
                runCatching { vcardPicker.launch(arrayOf("*/*")) }
                    .onFailure { toast("No file picker available") }
            },
            onExportAll = { favorites ->
                pendingExportFavorites = favorites
                runCatching { exportLauncher.launch(if (favorites) "favorite-contacts.vcf" else "contacts.vcf") }
                    .onFailure { toast("No file picker available") }
            },
            onShareAll = { favorites ->
                scope.launch {
                    val uri = runCatching { vm.repository.writeVCardCache(favoritesOnly = favorites) }.getOrNull()
                    if (uri != null) ContactActions.shareVCard(context, uri) else toast("No contacts to share")
                }
            },
            onBulkDelete = { ids ->
                scope.launch {
                    val n = runCatching { vm.repository.deleteContacts(ids) }.getOrDefault(0)
                    vm.refresh()
                    detailRevision++
                    toast(if (n == 1) "Contact deleted" else "$n contacts deleted")
                }
            },
            onBulkStar = { ids, star ->
                scope.launch {
                    ids.forEach { runCatching { vm.repository.setStarred(it, star) } }
                    vm.refresh()
                    toast(if (star) "Added to favorites" else "Removed from favorites")
                }
            },
            onBulkAddToGroup = { ids, groupId ->
                scope.launch {
                    val n = runCatching { vm.repository.addGroupMembers(groupId, ids) }.getOrDefault(0)
                    vm.refresh()
                    toast(if (n > 0) "Added $n ${if (n == 1) "contact" else "contacts"} to label" else "No contacts added")
                }
            },
            onShareContacts = { ids ->
                scope.launch {
                    val uri = runCatching { vm.repository.writeVCardCache(contactIds = ids) }.getOrNull()
                    if (uri != null) ContactActions.shareVCard(context, uri) else toast("Could not share contacts")
                }
            },
        )
    }

    val routeContent: @Composable (Route) -> Unit = { route ->
        when (route) {
            is Route.Home -> homeContent(isWide)
            is Route.Detail -> {
                val d = detail?.takeIf { it.id == route.contactId }
                ContactDetailScreen(
                    detail = d,
                    loading = detailLoading || d == null,
                    groups = book?.groups.orEmpty(),
                    isWide = false,
                    onBack = { nav.pop() },
                    onEdit = { nav.push(Route.Edit(contactId = route.contactId)) },
                    onDelete = {
                        scope.launch {
                            runCatching { vm.repository.deleteContacts(listOf(route.contactId)) }
                            vm.refresh()
                            detailRevision++
                            nav.pop()
                            toast("Contact deleted")
                        }
                    },
                    onToggleStar = {
                        scope.launch {
                            val now = !(detail?.starred ?: false)
                            runCatching { vm.repository.setStarred(route.contactId, now) }
                            detailRevision++
                            vm.refresh()
                        }
                    },
                    onJoin = { nav.push(Route.Picker(PickerMode.Join, arg = route.contactId.toString())) },
                    onUnlink = { rawId ->
                        scope.launch {
                            val ok = runCatching { vm.repository.unlinkRawContact(route.contactId, rawId) }.getOrDefault(false)
                            detailRevision++
                            vm.refresh()
                            toast(if (ok) "Contact separated" else "Could not separate contact")
                        }
                    },
                    onSetRingtone = { uri ->
                        scope.launch {
                            runCatching { vm.repository.setRingtone(route.contactId, uri) }
                            detailRevision++
                        }
                    },
                    onToggleVoicemail = {
                        scope.launch {
                            val enabled = !(detail?.sendToVoicemail ?: false)
                            runCatching { vm.repository.setSendToVoicemail(route.contactId, enabled) }
                            detailRevision++
                        }
                    },
                    onExportTo = { uri ->
                        scope.launch {
                            val ok = runCatching { vm.repository.writeVCardToUri(uri, contactIds = listOf(route.contactId)) }.getOrDefault(false)
                            toast(if (ok) "vCard saved" else "Could not save vCard")
                        }
                    },
                    onShare = {
                        scope.launch {
                            val uri = runCatching { vm.repository.writeVCardCache(contactIds = listOf(route.contactId)) }.getOrNull()
                            if (uri != null) ContactActions.shareVCard(context, uri) else toast("Could not share contact")
                        }
                    },
                    onRefreshNeeded = {
                        detailRevision++
                        vm.refresh()
                    },
                )
            }
            is Route.Edit -> {
                ContactEditorScreen(
                    contactId = route.contactId,
                    rawContactId = route.rawContactId,
                    extras = route.extras,
                    detail = detail?.takeIf { route.contactId != null && it.id == route.contactId },
                    loading = detailLoading,
                    groups = book?.groups.orEmpty(),
                    defaultAccount = defaultAccount,
                    phoneticDefault = settings.phoneticName,
                    onBack = { nav.pop() },
                    repository = vm.repository,
                    onSaved = { outcome ->
                        vm.refresh()
                        detailRevision++
                        nav.pop()
                        val below = nav.stack.lastOrNull()
                        if (!(below is Route.Detail && below.contactId == outcome.contactId)) {
                            nav.push(Route.Detail(outcome.contactId))
                        }
                        if (outcome.warning != null) toast(outcome.warning)
                    },
                )
            }
            is Route.Search -> SearchScreen(
                initialQuery = route.initialQuery,
                search = { q -> vm.searchContacts(q) },
                onOpen = { nav.push(Route.Detail(it.id)) },
                onAddWithQuery = { q ->
                    val extras = if (q.any { ch -> ch.isDigit() } && q.count { it.isDigit() } >= 5) InsertExtras(phone = q) else InsertExtras(name = q)
                    nav.push(Route.Edit(extras = extras))
                },
                onBack = { nav.pop() },
            )
            Route.Settings -> SettingsScreen(
                settings = settings,
                accounts = accounts,
                onBack = { nav.pop() },
                onTheme = { v -> vm.updateSettings { setThemeMode(v) } },
                onAccent = { idx -> vm.updateSettings { setAccent(idx); setUseSystemAccent(false) } },
                onSystemAccent = { on -> vm.updateSettings { setUseSystemAccent(on) } },
                onSort = { v -> vm.updateSettings { setSortOrder(v) } },
                onDisplay = { v -> vm.updateSettings { setDisplayOrder(v) } },
                onPhonetic = { on -> vm.updateSettings { setPhonetic(on) } },
                onDefaultAccount = { key -> vm.updateSettings { setDefaultAccount(key) } },
            )
            is Route.Group -> {
                val group = book?.groups?.firstOrNull { it.id == route.groupId }
                val memberIds = book?.groupMembers?.get(route.groupId).orEmpty()
                val allContacts = book?.contacts.orEmpty()
                val members = allContacts.filter { it.id in memberIds }
                val candidates = allContacts.filter { it.id !in memberIds }
                GroupDetailScreen(
                    group = group,
                    members = members,
                    candidates = candidates,
                    onBack = { nav.pop() },
                    onOpenContact = { nav.push(Route.Detail(it.id)) },
                    onAddMembers = { ids ->
                        scope.launch {
                            val n = runCatching { vm.repository.addGroupMembers(route.groupId, ids) }.getOrDefault(0)
                            vm.refresh()
                            toast(if (n > 0) "Added $n ${if (n == 1) "person" else "people"}" else "No one was added")
                        }
                    },
                    onRemoveMember = { contactId ->
                        scope.launch {
                            runCatching { vm.repository.removeGroupMembers(route.groupId, listOf(contactId)) }
                            vm.refresh()
                            toast("Removed from label")
                        }
                    },
                    onRename = { title ->
                        scope.launch {
                            val ok = runCatching { vm.repository.renameGroup(route.groupId, title) }.getOrDefault(false)
                            vm.refresh()
                            toast(if (ok) "Label renamed" else "Could not rename label")
                        }
                    },
                    onDelete = {
                        scope.launch {
                            runCatching { vm.repository.deleteGroup(route.groupId) }
                            vm.refresh()
                            nav.pop()
                            toast("Label deleted")
                        }
                    },
                    onRefresh = { vm.refresh() },
                )
            }
            is Route.Picker -> PickerScreen(
                mode = route.mode,
                arg = route.arg,
                book = book,
                onPickUri = { uri ->
                    val result = when (route.mode) {
                        PickerMode.Shortcut, PickerMode.DialShortcut, PickerMode.MessageShortcut -> {
                            Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        else -> Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    finishPicker(result)
                },
                onFinished = {
                    vm.refresh()
                    detailRevision++
                    finishPicker(Intent())
                },
                onCancel = { finishPicker(null) },
                pinShortcutDirectly = !nav.resultRequested,
            )
            is Route.ImportVCard -> ImportVCardScreen(
                initialText = route.text,
                initialUris = route.uris,
                account = defaultAccount,
                onBack = { nav.pop() },
                onDone = {
                    vm.refresh()
                    nav.pop()
                },
            )
            Route.SimImport -> SimImportScreen(
                account = defaultAccount,
                onBack = { nav.pop() },
                onImported = {
                    vm.refresh()
                    nav.pop()
                },
            )
            is Route.ShowOrCreate -> ShowOrCreateScreen(
                value = route.value,
                isEmail = route.isEmail,
                onBack = { nav.pop() },
                onOpen = { id -> nav.replaceTop(Route.Detail(id)) },
                onCreate = {
                    val extras = if (route.isEmail) InsertExtras(email = route.value) else InsertExtras(phone = route.value)
                    nav.replaceTop(Route.Edit(extras = extras))
                },
            )
            is Route.OpenRaw, is Route.DetailByLookup -> {
                Box(Modifier.fillMaxSize().background(c.page), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
                }
            }
        }
    }

    val dual = isWide && (top is Route.Detail || top is Route.Edit)
    Box(modifier = Modifier.fillMaxSize().background(c.page)) {
        if (dual) {
            Row(modifier = Modifier.fillMaxSize().background(c.page)) {
                Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
                    homeContent(false)
                }
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(c.hairline))
                Box(modifier = Modifier.weight(0.58f).fillMaxHeight().background(c.page)) {
                    Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                        routeContent(top)
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (top !is Route.Home) Modifier.navigationBarsPadding() else Modifier),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (top is Route.Home) {
                    Box(Modifier.fillMaxSize()) { routeContent(top) }
                } else {
                    Box(Modifier.widthIn(max = 760.dp).fillMaxSize()) { routeContent(top) }
                }
            }
        }
    }
}

@Composable
private fun PermissionScreen(
    hasRead: Boolean,
    hasWrite: Boolean,
    onRequest: () -> Unit,
    onReadOnly: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val c = LocalYsColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.page)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_app_mark),
            contentDescription = null,
            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(26.dp)),
        )
        Spacer(Modifier.height(18.dp))
        Text("YS-Contacts", style = MaterialTheme.typography.displayMedium, color = c.ink)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Your address book, with a One UI feel.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.inkMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(26.dp))
        YsCard(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            PermissionLine(
                icon = YsIcons.Book,
                title = "Read contacts",
                subtitle = "Show the people already saved on this phone and in your accounts.",
                ok = hasRead,
            )
            Spacer(Modifier.height(14.dp))
            YsHairline(startInset = 0.dp)
            Spacer(Modifier.height(14.dp))
            PermissionLine(
                icon = YsIcons.Edit,
                title = "Edit contacts",
                subtitle = "Add, change, label and delete contacts in the system address book.",
                ok = hasWrite,
            )
        }
        Spacer(Modifier.height(22.dp))
        if (!hasRead) {
            YsPrimaryButton(
                text = "Allow access",
                icon = YsIcons.Shield,
                onClick = onRequest,
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            )
        } else if (!hasWrite) {
            YsPrimaryButton(
                text = "Allow editing",
                icon = YsIcons.Edit,
                onClick = onRequest,
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            YsSecondaryButton(
                text = "Continue read-only",
                onClick = onReadOnly,
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onOpenSettings) {
            Text("Open app settings", color = c.accent, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "YS-Contacts works entirely on this device. It has no internet permission and never uploads your contacts.",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 440.dp),
        )
    }
}

@Composable
private fun PermissionLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ok: Boolean,
) {
    val c = LocalYsColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (ok) c.accentSoft else c.well),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (ok) c.accent else c.inkMuted, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = c.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }
        if (ok) {
            Icon(YsIcons.Check, contentDescription = "Granted", tint = c.accent, modifier = Modifier.size(20.dp))
        }
    }
}

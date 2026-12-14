package com.ys.contacts.ui

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.ys.contacts.ui.screens.ContactDetailScreen
import com.ys.contacts.ui.screens.ContactEditorScreen
import com.ys.contacts.ui.screens.HomeScreen
import com.ys.contacts.ui.screens.HomeTab
import com.ys.contacts.ui.screens.SettingsScreen
import com.ys.contacts.ui.theme.YsTheme
import org.junit.Rule
import org.junit.Test

class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false),
        theme = "android:Theme.Material.Light.NoActionBar",
        showSystemUi = false,
    )

    private val registryOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: androidx.core.app.ActivityOptionsCompat?,
            ) = Unit
        }
    }

    private fun snapshot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        paparazzi.snapshot(name) {
            val lifecycleOwner = object : LifecycleOwner {
                override val lifecycle: Lifecycle = LifecycleRegistry(this).apply {
                    currentState = Lifecycle.State.RESUMED
                }
            }
            val backOwner = object : OnBackPressedDispatcherOwner {
                override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
                override val onBackPressedDispatcher = OnBackPressedDispatcher()
            }
            YsTheme(darkTheme = dark, accentIndex = 0, useSystemAccent = false) {
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides registryOwner,
                    LocalOnBackPressedDispatcherOwner provides backOwner,
                    LocalLifecycleOwner provides lifecycleOwner,
                ) {
                    Box(Modifier.fillMaxSize().background(Color.Transparent)) { content() }
                }
            }
        }
    }

    private fun home(tab: HomeTab, dark: Boolean, name: String) = snapshot(name, dark) {
        HomeScreen(
            book = Fixtures.book,
            settings = Fixtures.settings,
            tab = tab,
            isWide = false,
            loading = false,
            error = null,
            onTabChange = {},
            onOpenContact = {},
            onAddContact = {},
            onSearch = {},
            onSettings = {},
            onRefresh = {},
            onOpenGroup = {},
            onCreateGroup = { _, _ -> },
            onSimImport = {},
            onImportVCard = {},
            onExportAll = {},
            onShareAll = {},
            onBulkDelete = {},
            onBulkStar = { _, _ -> },
            onBulkAddToGroup = { _, _ -> },
            onShareContacts = {},
        )
    }

    @Test fun homeContactsLight() = home(HomeTab.Contacts, false, "01-home-contacts-light")
    @Test fun homeContactsDark() = home(HomeTab.Contacts, true, "02-home-contacts-dark")
    @Test fun homeFavoritesLight() = home(HomeTab.Favorites, false, "03-home-favorites-light")
    @Test fun homeGroupsLight() = home(HomeTab.Groups, false, "04-home-groups-light")

    @Test
    fun detailLight() = snapshot("05-detail-light", false) {
        ContactDetailScreen(
            detail = Fixtures.adaDetail,
            loading = false,
            groups = Fixtures.groups,
            isWide = false,
            onBack = {},
            onEdit = {},
            onDelete = {},
            onToggleStar = {},
            onJoin = {},
            onUnlink = {},
            onSetRingtone = {},
            onToggleVoicemail = {},
            onExportTo = {},
            onShare = {},
            onRefreshNeeded = {},
        )
    }

    @Test
    fun detailDark() = snapshot("06-detail-dark", true) {
        ContactDetailScreen(
            detail = Fixtures.adaDetail,
            loading = false,
            groups = Fixtures.groups,
            isWide = false,
            onBack = {},
            onEdit = {},
            onDelete = {},
            onToggleStar = {},
            onJoin = {},
            onUnlink = {},
            onSetRingtone = {},
            onToggleVoicemail = {},
            onExportTo = {},
            onShare = {},
            onRefreshNeeded = {},
        )
    }

    @Test
    fun detailMergedLight() = snapshot("11-detail-merged-light", false) {
        ContactDetailScreen(
            detail = Fixtures.mergedDetail,
            loading = false,
            groups = Fixtures.groups,
            isWide = false,
            onBack = {},
            onEdit = {},
            onDelete = {},
            onToggleStar = {},
            onJoin = {},
            onUnlink = {},
            onSetRingtone = {},
            onToggleVoicemail = {},
            onExportTo = {},
            onShare = {},
            onRefreshNeeded = {},
        )
    }

    @Test
    fun editorEditLight() = snapshot("07-editor-edit-light", false) {
        ContactEditorScreen(
            contactId = 1L,
            rawContactId = null,
            extras = null,
            detail = Fixtures.adaDetail,
            loading = false,
            groups = Fixtures.groups,
            defaultAccount = Fixtures.device,
            phoneticDefault = false,
            onBack = {},
            onSaved = {},
        )
    }

    @Test
    fun editorNewDark() = snapshot("08-editor-new-dark", true) {
        ContactEditorScreen(
            contactId = null,
            rawContactId = null,
            extras = null,
            detail = null,
            loading = false,
            groups = Fixtures.groups,
            defaultAccount = Fixtures.google,
            phoneticDefault = false,
            onBack = {},
            onSaved = {},
        )
    }

    @Test
    fun settingsLight() = snapshot("09-settings-light", false) {
        SettingsScreen(
            settings = Fixtures.settings,
            accounts = Fixtures.book.accounts,
            onBack = {},
            onTheme = {},
            onAccent = {},
            onSystemAccent = {},
            onSort = {},
            onDisplay = {},
            onPhonetic = {},
            onDefaultAccount = {},
        )
    }

    @Test
    fun settingsDark() = snapshot("10-settings-dark", true) {
        SettingsScreen(
            settings = Fixtures.settings,
            accounts = Fixtures.book.accounts,
            onBack = {},
            onTheme = {},
            onAccent = {},
            onSystemAccent = {},
            onSort = {},
            onDisplay = {},
            onPhonetic = {},
            onDefaultAccount = {},
        )
    }
}

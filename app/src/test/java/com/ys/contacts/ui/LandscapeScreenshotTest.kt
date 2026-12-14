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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.ScreenOrientation
import com.ys.contacts.ui.screens.ContactDetailScreen
import com.ys.contacts.ui.screens.ContactEditorScreen
import com.ys.contacts.ui.screens.HomeScreen
import com.ys.contacts.ui.screens.HomeTab
import com.ys.contacts.ui.theme.LocalYsColors
import com.ys.contacts.ui.theme.YsTheme
import org.junit.Rule
import org.junit.Test

/** Landscape and tablet-width renders: list, dual pane and editor. */
class LandscapeScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(
            orientation = ScreenOrientation.LANDSCAPE,
            softButtons = false,
        ),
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


    private fun snapshot(name: String, content: @Composable () -> Unit) {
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
            YsTheme(darkTheme = false, accentIndex = 0, useSystemAccent = false) {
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

    @Composable
    private fun Home(wide: Boolean) {
        HomeScreen(
            book = Fixtures.book,
            settings = Fixtures.settings,
            tab = HomeTab.Contacts,
            isWide = wide,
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

    @Composable
    private fun Detail() {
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
    fun homeLandscape() = snapshot("20-home-landscape") { Home(false) }

    @Test
    fun homeLandscapeRail() = snapshot("24-home-landscape-rail") { Home(true) }

    @Test
    fun detailLandscape() = snapshot("21-detail-landscape") { Detail() }

    @Test
    fun editorLandscape() = snapshot("22-editor-landscape") {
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
    fun dualPaneLandscape() = snapshot("23-dual-pane-landscape") {
        val c = LocalYsColors.current
        Row(Modifier.fillMaxSize().background(c.page)) {
            Box(Modifier.weight(0.42f).fillMaxHeight()) { Home(false) }
            Box(Modifier.width(1.dp).fillMaxHeight().background(c.hairline))
            Box(Modifier.weight(0.58f).fillMaxHeight().background(c.page)) {
                Box(Modifier.fillMaxSize().navigationBarsPadding()) { Detail() }
            }
        }
    }
}

/** Tablet-width renders using a 1280x800dp device config. */
class TabletScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.NEXUS_10.copy(softButtons = false),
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

    @Test
    fun homeTabletRail() = snapshot("30-tablet-home-rail", false) {
        HomeScreen(
            book = Fixtures.book,
            settings = Fixtures.settings,
            tab = HomeTab.Contacts,
            isWide = true,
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

    @Test
    fun dualPaneTablet() = snapshot("31-tablet-dual-pane", false) {
        val c = LocalYsColors.current
        Row(Modifier.fillMaxSize().background(c.page)) {
            Box(Modifier.weight(0.42f).fillMaxHeight()) {
                HomeScreen(
                    book = Fixtures.book,
                    settings = Fixtures.settings,
                    tab = HomeTab.Contacts,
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
            Box(Modifier.width(1.dp).fillMaxHeight().background(c.hairline))
            Box(Modifier.weight(0.58f).fillMaxHeight().background(c.page)) {
                Box(Modifier.fillMaxSize().navigationBarsPadding()) {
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
            }
        }
    }
}

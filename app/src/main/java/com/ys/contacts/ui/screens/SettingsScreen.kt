package com.ys.contacts.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ys.contacts.BuildConfig
import com.ys.contacts.data.AccountKey
import com.ys.contacts.data.AppSettings
import com.ys.contacts.ui.components.SegmentedPill
import com.ys.contacts.ui.components.SectionLabel
import com.ys.contacts.ui.components.YsActionSheet
import com.ys.contacts.ui.components.YsCard
import com.ys.contacts.ui.components.YsHairline
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsRow
import com.ys.contacts.ui.components.YsSheet
import com.ys.contacts.ui.components.YsSwitchRow
import com.ys.contacts.ui.components.YsTopBar
import com.ys.contacts.ui.theme.AccentSeeds
import com.ys.contacts.ui.theme.LocalYsColors
import com.ys.contacts.ui.components.SheetAction

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    accounts: List<AccountKey>,
    onBack: () -> Unit,
    onTheme: (Int) -> Unit,
    onAccent: (Int) -> Unit,
    onSystemAccent: (Boolean) -> Unit,
    onSort: (Int) -> Unit,
    onDisplay: (Int) -> Unit,
    onPhonetic: (Boolean) -> Unit,
    onDefaultAccount: (String?) -> Unit,
) {
    val c = LocalYsColors.current
    var sheet by remember { mutableStateOf<String?>(null) }
    val defaultKey = settings.defaultAccount

    Box(modifier = Modifier.fillMaxSize().background(c.page), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
            YsTopBar(title = "Settings", onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 36.dp),
            ) {
                SectionLabel("Appearance", Modifier.padding(start = 30.dp, top = 8.dp))
                YsCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
                    Text("Theme", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Spacer(Modifier.height(10.dp))
                    SegmentedPill(
                        items = listOf("System", "Light", "Dark"),
                        selectedIndex = settings.themeMode.coerceIn(0, 2),
                        onSelect = onTheme,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text("Accent colour", style = MaterialTheme.typography.titleMedium, color = c.ink)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (settings.useSystemAccent) "Following your wallpaper colours" else "Using ${AccentSeeds.getOrElse(settings.accentIndex) { AccentSeeds[0] }.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted,
                    )
                    Spacer(Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AccentSeeds.forEachIndexed { index, option ->
                            val chosen = index == settings.accentIndex.coerceIn(0, AccentSeeds.lastIndex)
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (c.isDark) option.dark else option.light)
                                    .then(
                                        if (chosen) Modifier.border(2.dp, c.ink, CircleShape) else Modifier
                                    )
                                    .clickable(interactionSource = null, indication = ripple(bounded = false)) { onAccent(index) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (chosen) {
                                    Icon(YsIcons.Check, contentDescription = option.name, tint = Color.White, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }

                SectionLabel("System colour", Modifier.padding(start = 30.dp, top = 18.dp))
                YsCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    YsSwitchRow(
                        title = "Match system wallpaper",
                        subtitle = "Use Android's Material You accent on Android 12 and newer",
                        checked = settings.useSystemAccent,
                        onCheckedChange = onSystemAccent,
                        leadingIcon = YsIcons.Palette,
                    )
                }

                SectionLabel("Contacts list", Modifier.padding(start = 30.dp, top = 18.dp))
                YsCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text("Sort by", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Spacer(Modifier.height(10.dp))
                        SegmentedPill(
                            items = listOf("First name", "Last name"),
                            selectedIndex = settings.sortOrder.coerceIn(0, 1),
                            onSelect = onSort,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    YsHairline(startInset = 0.dp)
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text("Display name", style = MaterialTheme.typography.titleMedium, color = c.ink)
                        Spacer(Modifier.height(10.dp))
                        SegmentedPill(
                            items = listOf("First name first", "Last name first"),
                            selectedIndex = settings.displayOrder.coerceIn(0, 1),
                            onSelect = onDisplay,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    YsHairline(startInset = 0.dp)
                    YsSwitchRow(
                        title = "Show phonetic names",
                        subtitle = "Include reading hints when editing a contact",
                        checked = settings.phoneticName,
                        onCheckedChange = onPhonetic,
                        leadingIcon = YsIcons.Contact,
                    )
                }

                SectionLabel("Accounts", Modifier.padding(start = 30.dp, top = 18.dp))
                YsCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    YsRow(
                        title = "Default account for new contacts",
                        subtitle = AccountKey.parse(defaultKey)?.label() ?: "Device",
                        leadingIcon = YsIcons.Account,
                        showChevron = true,
                        onClick = { sheet = "default" },
                    )
                }

                SectionLabel("About", Modifier.padding(start = 30.dp, top = 18.dp))
                YsCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "YS-Contacts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = c.ink,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "A standalone address book that reads and writes Android's system Contacts provider. Contacts stay on this device and sync through whichever accounts you have added.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.inkMuted,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "No analytics, no network access, no background sync of its own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.inkFaint,
                    modifier = Modifier.padding(horizontal = 34.dp, vertical = 12.dp),
                )
            }
        }

        if (sheet == "default") {
            YsActionSheet(
                title = "Default account",
                subtitle = "New contacts are saved here unless you pick another account while editing.",
                actions = buildList {
                    add(SheetAction("Device (this phone)", YsIcons.Contact, onClick = { onDefaultAccount(null) }))
                    accounts.filterNot { it.isLocal }.forEach { acc ->
                        add(SheetAction(acc.label(), YsIcons.Account, onClick = { onDefaultAccount(acc.stableKey) }))
                    }
                },
                onDismiss = { sheet = null },
            )
        }
    }
}

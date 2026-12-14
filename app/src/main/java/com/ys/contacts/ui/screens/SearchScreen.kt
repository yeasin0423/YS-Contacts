package com.ys.contacts.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ys.contacts.data.ContactSummary
import com.ys.contacts.ui.components.EmptyState
import com.ys.contacts.ui.components.YsIconButton
import com.ys.contacts.ui.components.YsIcons
import com.ys.contacts.ui.components.YsSearchField
import com.ys.contacts.ui.theme.LocalYsColors
import kotlinx.coroutines.delay

/**
 * Full-screen contact search. Queries the provider through the view model and
 * falls back to the in-memory address book when a provider has no filter table.
 */
@Composable
fun SearchScreen(
    initialQuery: String?,
    search: suspend (String) -> List<ContactSummary>,
    onOpen: (ContactSummary) -> Unit,
    onAddWithQuery: (String) -> Unit,
    onBack: () -> Unit,
) {
    val c = LocalYsColors.current
    var query by remember { mutableStateOf(initialQuery.orEmpty()) }
    var results by remember { mutableStateOf<List<ContactSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }

    LaunchedEffect(query, initialQuery) {
        val q = query.trim()
        if (q.isEmpty()) {
            results = emptyList()
            searched = false
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(140)
        val found = runCatching { search(q) }.getOrDefault(emptyList())
        results = found
        searched = true
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(c.page)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YsIconButton(icon = YsIcons.Back, onClick = onBack, contentDescription = "Back")
            YsSearchField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f).padding(start = 2.dp),
                autoFocus = initialQuery.isNullOrEmpty(),
            )
        }

        when {
            loading && results.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
            }
            searched && results.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No contacts found",
                    subtitle = "Nothing matches \"${query.trim()}\". Check the spelling or add someone new.",
                    icon = YsIcons.Search,
                    action = if (query.isNotBlank()) {
                        {
                            com.ys.contacts.ui.components.YsPrimaryButton(
                                text = "Add \"${query.trim().take(28)}\"",
                                icon = YsIcons.Plus,
                                onClick = { onAddWithQuery(query.trim()) },
                            )
                        }
                    } else null,
                )
            }
            query.isBlank() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Search contacts",
                    subtitle = "Find people by name, phone number, email or company.",
                    icon = YsIcons.Search,
                )
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            ) {
                items(results, key = { it.id }) { contact ->
                    ContactRow(
                        contact = contact,
                        selected = false,
                        selecting = false,
                        showQuickActions = false,
                        onClick = { onOpen(contact) },
                        onLongClick = { onOpen(contact) },
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}

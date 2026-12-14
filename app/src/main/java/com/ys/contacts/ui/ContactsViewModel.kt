package com.ys.contacts.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ys.contacts.YsContactsApp
import com.ys.contacts.core.ContactActions
import com.ys.contacts.data.AddressBook
import com.ys.contacts.data.AppSettings
import com.ys.contacts.data.ContactSummary
import com.ys.contacts.data.ContactsRepository
import com.ys.contacts.data.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class DataPrefs(val sort: Int, val display: Int, val filter: String?)

class ContactsViewModel(app: Application) : AndroidViewModel(app) {
    private val application = app as YsContactsApp
    val repository: ContactsRepository = application.repository
    val settingsRepository: SettingsRepository = application.settings

    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _book = MutableStateFlow<AddressBook?>(null)
    val book: StateFlow<AddressBook?> = _book.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings
                .map { DataPrefs(it.sortOrder, it.displayOrder, it.accountFilter) }
                .distinctUntilChanged()
                .collectLatest { load() }
        }
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    private fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(getApplication(), Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    private suspend fun load() {
        _loading.value = true
        // Whatever failed last time is stale the moment a fresh load starts;
        // leaving it around lets the home screen paint the old error state for
        // a frame before the new result arrives.
        _error.value = null
        val prefs = settings.value ?: AppSettings()
        var attempt = 0
        while (true) {
            val result = runCatching { repository.loadAddressBook(prefs) }
            val loaded = result.getOrNull()
            if (loaded != null) {
                _book.value = loaded
                _error.value = null
                runCatching { ContactActions.syncFavorites(getApplication(), loaded.favorites) }
                break
            }
            val failure = result.exceptionOrNull()
            if (failure is SecurityException) {
                // Two harmless cases, neither of which is worth showing:
                // the first load runs before the permission dialog is even
                // answered, and a just-granted permission takes a beat to
                // reach the contacts provider. Stay quiet when access has not
                // been given yet (the permission gate covers that), and retry
                // briefly while a fresh grant is still landing.
                if (!hasReadPermission()) break
                if (attempt < 5) {
                    attempt++
                    delay(150L * attempt)
                    continue
                }
            }
            _error.value = failure?.message ?: "Could not read contacts."
            break
        }
        _loading.value = false
    }

    suspend fun searchContacts(query: String): List<ContactSummary> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val all = _book.value?.contacts.orEmpty()
        val byId = all.associateBy { it.id }
        val ids = runCatching { repository.search(q) }.getOrDefault(emptyList())
        val fromProvider = ids.mapNotNull { byId[it] }
        if (fromProvider.isNotEmpty()) return fromProvider
        // Fallback for providers whose filter table is incomplete: match the
        // fields the list already carries, case-insensitively.
        val digits = q.filter { it.isDigit() }
        return all.filter { c ->
            c.displayName.contains(q, ignoreCase = true) ||
                c.company?.contains(q, ignoreCase = true) == true ||
                c.email?.contains(q, ignoreCase = true) == true ||
                c.phone?.contains(q, ignoreCase = true) == true ||
                (digits.length >= 3 && c.phone?.filter { it.isDigit() }?.contains(digits) == true)
        }
    }

    fun updateSettings(block: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch {
            runCatching { settingsRepository.block() }
                .onFailure { _error.value = it.message }
        }
    }
}

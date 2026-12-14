package com.ys.contacts.core

import android.net.Uri

enum class PickerMode {
    Contact, Phone, Email, Postal, Group, Join, AttachPhoto, Shortcut, DialShortcut, MessageShortcut,
}

data class InsertExtras(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val company: String = "",
    val jobTitle: String = "",
    val note: String = "",
    val address: String = "",
    val website: String = "",
)

/** What an external intent asked this app to open. Consumed once by AppRoot. */
sealed interface LaunchRequest {
    data class OpenContact(val id: Long? = null, val lookupKey: String? = null, val quick: Boolean = false) : LaunchRequest
    data class EditContact(val contactId: Long? = null, val rawContactId: Long? = null, val extras: InsertExtras? = null) : LaunchRequest
    data class Pick(val mode: PickerMode, val arg: String? = null) : LaunchRequest
    data class ImportVCard(val uris: List<Uri> = emptyList(), val text: String? = null) : LaunchRequest
    data class ViewGroup(val groupId: Long) : LaunchRequest
    data class OpenSearch(val query: String? = null) : LaunchRequest
    data class ShowOrCreate(val value: String, val isEmail: Boolean) : LaunchRequest
    data class Tab(val tab: Int) : LaunchRequest
    data object NewGroup : LaunchRequest
}

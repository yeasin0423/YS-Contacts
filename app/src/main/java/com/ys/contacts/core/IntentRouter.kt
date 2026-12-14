package com.ys.contacts.core

import android.content.Intent
import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Build
import android.provider.ContactsContract
import android.app.SearchManager
import com.ys.contacts.ui.Route
import com.ys.contacts.ui.screens.HomeTab

/**
 * Translates every intent this app accepts into an in-app route. Kept separate
 * from the Activity so both cold launches and onNewIntent go through one path.
 */
object IntentRouter {
    data class Parsed(val route: Route?, val expectsResult: Boolean = false)

    fun parse(intent: Intent): Parsed {
        val action = intent.action ?: return Parsed(null)
        val type = intent.type
        val data = intent.data

        when (action) {
            Intent.ACTION_MAIN -> return Parsed(null)

            "com.android.contacts.action.LIST_DEFAULT",
            "com.android.contacts.action.LIST_CONTACTS",
            "com.android.contacts.action.LIST_ALL_CONTACTS",
            "com.android.contacts.action.LIST_CONTACTS_WITH_PHONES" -> return Parsed(Route.Home(HomeTab.Contacts))

            "com.android.contacts.action.LIST_STARRED",
            "com.android.contacts.action.LIST_FREQUENT",
            "com.android.contacts.action.LIST_STREQUENT" -> return Parsed(Route.Home(HomeTab.Favorites))

            Intent.ACTION_SEARCH,
            "com.android.contacts.action.SEARCH" -> {
                val q = intent.getStringExtra(SearchManager.QUERY)
                    ?: intent.getStringExtra("query")
                    ?: intent.getStringExtra("com.android.contacts.action.SEARCH_QUERY")
                return Parsed(Route.Search(q))
            }

            "com.android.contacts.action.CREATE_SHORTCUT" -> return Parsed(Route.Picker(PickerMode.Shortcut), expectsResult = true)

            Intent.ACTION_CREATE_SHORTCUT -> {
                val mode = when {
                    intent.hasCategory(Intent.CATEGORY_CAR_MODE) -> PickerMode.DialShortcut
                    type != null && type.startsWith("vnd.android.cursor.item/phone") -> PickerMode.DialShortcut
                    type != null && type.startsWith("vnd.android.cursor.item/email") -> PickerMode.MessageShortcut
                    else -> PickerMode.Shortcut
                }
                return Parsed(Route.Picker(mode), expectsResult = true)
            }

            Intent.ACTION_PICK, Intent.ACTION_GET_CONTENT -> {
                return Parsed(Route.Picker(pickerMode(type, data)), expectsResult = true)
            }

            "com.android.contacts.action.JOIN_CONTACT" -> return Parsed(Route.Picker(PickerMode.Join), expectsResult = true)

            "com.android.contacts.action.SHOW_OR_CREATE_CONTACT" -> {
                if (data != null) {
                    val scheme = data.scheme?.lowercase()
                    val value = when (scheme) {
                        "tel" -> data.schemeSpecificPart?.removePrefix("//")?.substringBefore(';')?.trim().orEmpty()
                        "mailto" -> data.schemeSpecificPart?.substringBefore('?')?.trim().orEmpty()
                        else -> data.schemeSpecificPart?.trim().orEmpty()
                    }
                    if (value.isNotEmpty()) return Parsed(Route.ShowOrCreate(value, scheme == "mailto"))
                }
                return Parsed(Route.Home(HomeTab.Contacts))
            }

            "com.android.contacts.action.QUICK_CONTACT",
            "android.provider.action.QUICK_CONTACT" -> {
                return Parsed(contactTargetFromUri(data) ?: Route.Home(HomeTab.Contacts))
            }

            Intent.ACTION_ATTACH_DATA -> {
                if (type?.startsWith("image/") == true && data != null) {
                    return Parsed(Route.Picker(PickerMode.AttachPhoto, arg = data.toString()))
                }
                return Parsed(null)
            }

            Intent.ACTION_VIEW -> {
                if (isVCard(intent, type, data)) {
                    if (data != null) return Parsed(Route.ImportVCard(uris = listOf(data)))
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!text.isNullOrBlank()) return Parsed(Route.ImportVCard(text = text))
                    return Parsed(null)
                }
                val segments = data?.pathSegments.orEmpty()
                if (segments.contains("groups")) {
                    val id = segments.lastOrNull()?.toLongOrNull()
                    if (id != null) return Parsed(Route.Group(id))
                }
                if (segments.contains("raw_contacts")) {
                    val id = segments.lastOrNull()?.toLongOrNull()
                    if (id != null) return Parsed(Route.OpenRaw(id))
                }
                if (segments.contains("contacts") || segments.contains("lookup")) {
                    contactTargetFromUri(data)?.let { return Parsed(it) }
                }
                if (type?.contains("group") == true) {
                    val id = data?.lastPathSegment?.toLongOrNull()
                    if (id != null) return Parsed(Route.Group(id))
                }
                if (type == "vnd.android.cursor.dir/contact" || type == "vnd.android.cursor.dir/person") {
                    return Parsed(Route.Home(HomeTab.Contacts))
                }
                return Parsed(null)
            }

            Intent.ACTION_EDIT -> {
                if (data != null) {
                    val segments = data.pathSegments
                    if (segments.contains("raw_contacts")) {
                        val id = segments.lastOrNull()?.toLongOrNull()
                        if (id != null) return Parsed(Route.Edit(rawContactId = id))
                    }
                    val id = segments.lastOrNull()?.toLongOrNull()
                    if (id != null) return Parsed(Route.Edit(contactId = id))
                }
                return Parsed(Route.Edit(extras = parseInsertExtras(intent)))
            }

            Intent.ACTION_INSERT -> {
                val segments = data?.pathSegments.orEmpty()
                if (segments.contains("groups") || type?.contains("group") == true) return Parsed(Route.Home(HomeTab.Groups))
                return Parsed(Route.Edit(extras = parseInsertExtras(intent)))
            }

            Intent.ACTION_INSERT_OR_EDIT -> return Parsed(Route.Edit(extras = parseInsertExtras(intent)))

            Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> {
                if (isVCard(intent, type, null)) {
                    val uris = readStreamUris(intent)
                    if (uris.isNotEmpty()) return Parsed(Route.ImportVCard(uris = uris))
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (!text.isNullOrBlank()) return Parsed(Route.ImportVCard(text = text))
                }
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (type?.startsWith("text/") == true && text?.contains("BEGIN:VCARD", ignoreCase = true) == true) {
                    return Parsed(Route.ImportVCard(text = text))
                }
                return Parsed(null)
            }

            NfcAdapter.ACTION_NDEF_DISCOVERED -> {
                val text = ndefVCardText(intent)
                if (text != null) return Parsed(Route.ImportVCard(text = text))
                return Parsed(null)
            }
        }
        return Parsed(null)
    }

    private fun isVCard(intent: Intent, type: String?, data: Uri?): Boolean {
        val t = type?.lowercase().orEmpty()
        if (t.contains("vcard") || t == "text/directory") return true
        val name = data?.lastPathSegment?.lowercase().orEmpty()
        if (name.endsWith(".vcf") || name.endsWith(".vcard")) return true
        val extraType = intent.getStringExtra("mimeType")?.lowercase().orEmpty()
        if (extraType.contains("vcard")) return true
        return false
    }

    private fun readStreamUris(intent: Intent): List<Uri> {
        val out = ArrayList<Uri>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let { out += it }
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)?.let { out += it }
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { out += it }
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { out += it }
        }
        return out.distinct()
    }

    private fun ndefVCardText(intent: Intent): String? {
        val messages: Array<NdefMessage>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)?.filterIsInstance<NdefMessage>()?.toTypedArray()
        }
        val record = messages?.firstOrNull()?.records?.firstOrNull() ?: return null
        val payload = record.payload
        if (payload.isEmpty()) return null
        val mime = record.toMimeType()
        val text = runCatching { payload.toString(Charsets.UTF_8) }.getOrNull() ?: return null
        return if (mime?.contains("vcard") == true || text.contains("BEGIN:VCARD", ignoreCase = true)) text else null
    }

    private fun pickerMode(type: String?, data: Uri?): PickerMode {
        val t = type?.lowercase().orEmpty()
        val path = data?.path?.lowercase().orEmpty()
        return when {
            t.contains("group") || path.contains("groups") -> PickerMode.Group
            t.contains("phone") || path.contains("phone") -> PickerMode.Phone
            t.contains("email") || path.contains("email") -> PickerMode.Email
            t.contains("postal") || t.contains("address") || path.contains("postal") -> PickerMode.Postal
            else -> PickerMode.Contact
        }
    }

    private fun contactTargetFromUri(uri: Uri?): Route? {
        if (uri == null) return null
        val segments = uri.pathSegments
        val idx = segments.indexOf("lookup")
        if (idx >= 0 && idx + 1 < segments.size) {
            val key = segments[idx + 1]
            if (key.isNotBlank()) return Route.DetailByLookup(key)
        }
        val id = segments.lastOrNull()?.toLongOrNull()
        if (id != null) return Route.Detail(id)
        return null
    }

    fun parseInsertExtras(intent: Intent): InsertExtras {
        fun s(key: String): String = intent.getStringExtra(key).orEmpty().trim()
        return InsertExtras(
            name = s(ContactsContract.Intents.Insert.NAME),
            phone = s(ContactsContract.Intents.Insert.PHONE),
            email = s(ContactsContract.Intents.Insert.EMAIL),
            company = s(ContactsContract.Intents.Insert.COMPANY),
            jobTitle = s(ContactsContract.Intents.Insert.JOB_TITLE),
            note = s(ContactsContract.Intents.Insert.NOTES),
            address = s(ContactsContract.Intents.Insert.POSTAL),
            website = s("website"),
        )
    }
}

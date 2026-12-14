package com.ys.contacts.data

import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.CommonDataKinds.Im
import android.provider.ContactsContract.CommonDataKinds.Nickname
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.SipAddress
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website

/**
 * An account as the contacts provider names it. The local address book is the
 * triple of nulls; every synced account carries a type, a name and optionally
 * a data set.
 */
data class AccountKey(
    val name: String?,
    val type: String?,
    val dataSet: String? = null,
) {
    val isLocal: Boolean get() = type.isNullOrBlank()

    /** Stable across processes and stored in DataStore. Each part is encoded so pipes in names are safe. */
    val stableKey: String
        get() = listOf(type.orEmpty(), name.orEmpty(), dataSet.orEmpty())
            .joinToString("|") { enc(it) }

    fun typeLabel(): String {
        if (isLocal) return "Device"
        val t = type.orEmpty()
        return when {
            t.contains("google", ignoreCase = true) -> "Google"
            t.contains("whatsapp", ignoreCase = true) -> "WhatsApp"
            t.contains("exchange", ignoreCase = true) -> "Exchange"
            t.contains("outlook", ignoreCase = true) -> "Outlook"
            t.contains("samsung", ignoreCase = true) -> "Samsung"
            t.contains("yahoo", ignoreCase = true) -> "Yahoo"
            t.contains("icloud", ignoreCase = true) -> "iCloud"
            t.contains("sim", ignoreCase = true) -> "SIM"
            t.contains("local", ignoreCase = true) -> "Device"
            else -> t.substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifBlank { "Account" }
        }
    }

    fun label(): String {
        val type = typeLabel()
        val n = name.orEmpty()
        // WhatsApp, Telegram and friends sync under an account named after the
        // app itself; "WhatsApp · WhatsApp" is just noise.
        return when {
            n.isBlank() -> type
            n.equals(type, ignoreCase = true) -> type
            else -> "$type · $n"
        }
    }

    companion object {
        val Local = AccountKey(null, null, null)

        private fun enc(value: String): String =
            java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

        private fun dec(value: String): String =
            runCatching { String(java.util.Base64.getUrlDecoder().decode(value), Charsets.UTF_8) }.getOrDefault(value)

        fun parse(stableKey: String?): AccountKey? {
            if (stableKey == null) return null
            val parts = stableKey.split('|')
            if (parts.size < 2) return null
            return AccountKey(
                type = dec(parts[0]).ifEmpty { null },
                name = dec(parts[1]).ifEmpty { null },
                dataSet = parts.getOrNull(2)?.let { dec(it) }?.ifEmpty { null },
            )
        }
    }
}

data class RawContactInfo(
    val id: Long,
    val contactId: Long,
    val account: AccountKey,
    val isReadOnly: Boolean = false,
)

data class ContactSummary(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val sortKey: String,
    val photoUri: String?,
    val starred: Boolean,
    val hasPhone: Boolean,
    val phone: String? = null,
    val email: String? = null,
    val company: String? = null,
    val accountKeys: Set<String> = emptySet(),
)

data class GroupInfo(
    val id: Long,
    val title: String,
    val account: AccountKey,
    val memberCount: Int,
    val isReadOnly: Boolean = false,
    val systemId: String? = null,
    val notes: String? = null,
)

data class AddressBook(
    val contacts: List<ContactSummary> = emptyList(),
    val favorites: List<ContactSummary> = emptyList(),
    val frequent: List<ContactSummary> = emptyList(),
    val groups: List<GroupInfo> = emptyList(),
    val groupMembers: Map<Long, Set<Long>> = emptyMap(),
    val accounts: List<AccountKey> = emptyList(),
    val accountCounts: Map<String, Int> = emptyMap(),
    val loadedAt: Long = 0L,
)

enum class FieldKind(val mime: String, val title: String) {
    Name(StructuredName.CONTENT_ITEM_TYPE, "Name"),
    Phone(android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE, "Phone"),
    Email(android.provider.ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE, "Email"),
    Organization(android.provider.ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE, "Company"),
    Address(android.provider.ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE, "Address"),
    Event(android.provider.ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE, "Event"),
    Website(android.provider.ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE, "Website"),
    Im(android.provider.ContactsContract.CommonDataKinds.Im.CONTENT_ITEM_TYPE, "Instant message"),
    Note(android.provider.ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE, "Note"),
    Relation(android.provider.ContactsContract.CommonDataKinds.Relation.CONTENT_ITEM_TYPE, "Relationship"),
    Sip(android.provider.ContactsContract.CommonDataKinds.SipAddress.CONTENT_ITEM_TYPE, "SIP"),
    Nickname(android.provider.ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE, "Nickname"),
    GroupMembership(android.provider.ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE, "Label"),
}

/** Every stored row is one of these. Data id 0 means "not saved yet". */
sealed interface ContactField {
    val dataId: Long
    val rawContactId: Long
    val kind: FieldKind
}

data class NameField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val given: String = "",
    val family: String = "",
    val prefix: String = "",
    val middle: String = "",
    val suffix: String = "",
    val phoneticGiven: String = "",
    val phoneticMiddle: String = "",
    val phoneticFamily: String = "",
    override val kind: FieldKind = FieldKind.Name,
) : ContactField {
    val isEmpty: Boolean
        get() = listOf(given, family, prefix, middle, suffix, phoneticGiven, phoneticMiddle, phoneticFamily)
            .all { it.isBlank() }

    fun fullName(firstFirst: Boolean = true): String {
        val first = listOf(prefix, given, middle).filter { it.isNotBlank() }.joinToString(" ")
        val last = listOf(family, suffix).filter { it.isNotBlank() }.joinToString(" ")
        return (if (firstFirst) "$first $last" else "$last $first").trim()
    }
}

data class PhoneField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val number: String = "",
    val type: Int = Phone.TYPE_MOBILE,
    val label: String = "",
    val isPrimary: Boolean = false,
    val isSuperPrimary: Boolean = false,
    override val kind: FieldKind = FieldKind.Phone,
) : ContactField

data class EmailField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val address: String = "",
    val type: Int = Email.TYPE_HOME,
    val label: String = "",
    val isPrimary: Boolean = false,
    val isSuperPrimary: Boolean = false,
    override val kind: FieldKind = FieldKind.Email,
) : ContactField

data class OrganizationField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val company: String = "",
    val title: String = "",
    val department: String = "",
    val type: Int = Organization.TYPE_WORK,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Organization,
) : ContactField

data class AddressField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val street: String = "",
    val city: String = "",
    val region: String = "",
    val postcode: String = "",
    val country: String = "",
    val type: Int = StructuredPostal.TYPE_HOME,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Address,
) : ContactField {
    fun oneLine(): String = listOf(street, city, region, postcode, country)
        .filter { it.isNotBlank() }.joinToString(", ")
}

data class EventField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val startDate: String = "",
    val type: Int = Event.TYPE_BIRTHDAY,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Event,
) : ContactField

data class WebsiteField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val url: String = "",
    val type: Int = Website.TYPE_HOME,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Website,
) : ContactField

data class ImField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val handle: String = "",
    val protocol: Int = Im.PROTOCOL_GOOGLE_TALK,
    val customProtocol: String = "",
    val type: Int = Im.TYPE_HOME,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Im,
) : ContactField

data class NoteField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val note: String = "",
    override val kind: FieldKind = FieldKind.Note,
) : ContactField

data class RelationField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val name: String = "",
    val type: Int = Relation.TYPE_FRIEND,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Relation,
) : ContactField

data class SipField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val address: String = "",
    val type: Int = SipAddress.TYPE_HOME,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Sip,
) : ContactField

data class NicknameField(
    override val dataId: Long = 0L,
    override val rawContactId: Long = 0L,
    val name: String = "",
    val type: Int = Nickname.TYPE_DEFAULT,
    val label: String = "",
    override val kind: FieldKind = FieldKind.Nickname,
) : ContactField

data class ContactDetail(
    val id: Long,
    val lookupKey: String,
    val displayName: String,
    val photoUri: String?,
    val starred: Boolean,
    val sendToVoicemail: Boolean = false,
    val customRingtone: String? = null,
    val rawContacts: List<RawContactInfo> = emptyList(),
    val fields: List<ContactField> = emptyList(),
    /** Every label this contact belongs to, across all linked profiles. */
    val groupIds: Set<Long> = emptySet(),
    /** Membership data-row ids, so unchecking a label removes it from every linked profile. */
    val groupDataByGroup: Map<Long, List<Long>> = emptyMap(),
) {
    val name: NameField? get() = fields.filterIsInstance<NameField>().firstOrNull()
    val phones: List<PhoneField> get() = fields.filterIsInstance<PhoneField>()
    val emails: List<EmailField> get() = fields.filterIsInstance<EmailField>()
    val organizations: List<OrganizationField> get() = fields.filterIsInstance<OrganizationField>()
    val addresses: List<AddressField> get() = fields.filterIsInstance<AddressField>()
    val events: List<EventField> get() = fields.filterIsInstance<EventField>()
    val websites: List<WebsiteField> get() = fields.filterIsInstance<WebsiteField>()
    val ims: List<ImField> get() = fields.filterIsInstance<ImField>()
    val notes: List<NoteField> get() = fields.filterIsInstance<NoteField>()
    val relations: List<RelationField> get() = fields.filterIsInstance<RelationField>()
    val sips: List<SipField> get() = fields.filterIsInstance<SipField>()
    val nicknames: List<NicknameField> get() = fields.filterIsInstance<NicknameField>()

    val writableRawContacts: List<RawContactInfo> get() = rawContacts.filterNot { it.isReadOnly }
    val companyLine: String?
        get() = organizations.firstOrNull { it.company.isNotBlank() || it.title.isNotBlank() }?.let { org ->
            listOf(org.title, org.company).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null }
        }
    val primaryPhone: PhoneField?
        get() = phones.firstOrNull { it.isSuperPrimary } ?: phones.firstOrNull { it.isPrimary } ?: phones.firstOrNull()
    val primaryEmail: EmailField?
        get() = emails.firstOrNull { it.isSuperPrimary } ?: emails.firstOrNull { it.isPrimary } ?: emails.firstOrNull()
}

data class ContactDraft(
    val rawContactId: Long?,
    val account: AccountKey,
    val name: NameField?,
    val phones: List<PhoneField> = emptyList(),
    val emails: List<EmailField> = emptyList(),
    val organizations: List<OrganizationField> = emptyList(),
    val addresses: List<AddressField> = emptyList(),
    val events: List<EventField> = emptyList(),
    val websites: List<WebsiteField> = emptyList(),
    val ims: List<ImField> = emptyList(),
    val notes: List<NoteField> = emptyList(),
    val relations: List<RelationField> = emptyList(),
    val sips: List<SipField> = emptyList(),
    val nicknames: List<NicknameField> = emptyList(),
    val groupIds: Set<Long> = emptySet(),
    val photoBytes: ByteArray? = null,
    val photoChanged: Boolean = false,
    val photoRemoved: Boolean = false,
) {
    val isEmpty: Boolean
        get() = (name == null || name.isEmpty) &&
            phones.none { it.number.isNotBlank() } &&
            emails.none { it.address.isNotBlank() } &&
            organizations.none { it.company.isNotBlank() || it.title.isNotBlank() } &&
            addresses.none { it.oneLine().isNotBlank() } &&
            events.none { it.startDate.isNotBlank() } &&
            websites.none { it.url.isNotBlank() } &&
            ims.none { it.handle.isNotBlank() } &&
            notes.none { it.note.isNotBlank() } &&
            relations.none { it.name.isNotBlank() } &&
            sips.none { it.address.isNotBlank() } &&
            nicknames.none { it.name.isNotBlank() }
}

data class SaveOutcome(
    val contactId: Long,
    val photoSaved: Boolean = true,
    val warning: String? = null,
)

data class ImportResult(
    val imported: Int,
    val skipped: Int,
    val failed: Int,
    val contactIds: List<Long> = emptyList(),
    val error: String? = null,
)

data class SimContact(
    val recordNumber: Int,
    val name: String,
    val number: String,
    val subscriptionId: Int = -1,
    val simLabel: String = "SIM",
    val alreadyExists: Boolean = false,
)

data class VCardEntry(
    val displayName: String,
    val name: NameField?,
    val phones: List<PhoneField> = emptyList(),
    val emails: List<EmailField> = emptyList(),
    val organizations: List<OrganizationField> = emptyList(),
    val addresses: List<AddressField> = emptyList(),
    val events: List<EventField> = emptyList(),
    val websites: List<WebsiteField> = emptyList(),
    val ims: List<ImField> = emptyList(),
    val notes: List<NoteField> = emptyList(),
    val relations: List<RelationField> = emptyList(),
    val nicknames: List<NicknameField> = emptyList(),
    val groupTitles: List<String> = emptyList(),
    val photoBytes: ByteArray? = null,
) {
    fun toDraft(account: AccountKey, groupIds: Set<Long>): ContactDraft = ContactDraft(
        rawContactId = null,
        account = account,
        name = name ?: NameField(given = displayName),
        phones = phones,
        emails = emails,
        organizations = organizations,
        addresses = addresses,
        events = events,
        websites = websites,
        ims = ims,
        notes = notes,
        relations = relations,
        nicknames = nicknames,
        groupIds = groupIds,
        photoBytes = photoBytes,
        photoChanged = photoBytes != null,
        photoRemoved = false,
    )
}

fun AccountKey.Companion.fromContext(context: Context): List<AccountKey> {
    val out = mutableListOf(AccountKey.Local)
    val seen = mutableSetOf(AccountKey.Local.stableKey)
    val accounts = runCatching {
        android.accounts.AccountManager.get(context).getAccounts()
    }.getOrDefault(emptyArray())
    for (a in accounts) {
        val key = AccountKey(a.name, a.type)
        if (seen.add(key.stableKey)) out += key
    }
    return out
}

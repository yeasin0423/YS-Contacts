package com.ys.contacts.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.AggregationExceptions
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.CommonDataKinds.Im
import android.provider.ContactsContract.CommonDataKinds.Nickname
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Photo
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.SipAddress
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups
import android.provider.ContactsContract.RawContacts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * The whole address book, read and written through the platform
 * ContactsContract provider. There is no second database: a contact created in
 * Google Contacts, Samsung Contacts or the dialer is the same row this app
 * shows, and every edit here is an edit every other app sees.
 */
class ContactsRepository(private val context: Context) {
    private val resolver = context.contentResolver

    // ------------------------------------------------------------------ reads

    suspend fun loadAddressBook(settings: AppSettings): AddressBook = withContext(Dispatchers.IO) {
        val rawContacts = loadAllRawContacts()
        val rawById = rawContacts.associateBy { it.id }
        val rawByContact = rawContacts.groupBy { it.contactId }

        val summaries = ArrayList<ContactSummary>()
        val primaryByContact = HashMap<Long, MutableList<RowValue>>()
        val emailsByContact = HashMap<Long, MutableList<RowValue>>()
        val orgsByContact = HashMap<Long, MutableList<RowValue>>()

        val dataProjection = arrayOf(
            Data._ID, Data.RAW_CONTACT_ID, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3,
            Data.IS_PRIMARY, Data.IS_SUPER_PRIMARY,
        )
        resolver.query(
            Data.CONTENT_URI,
            dataProjection,
            "${Data.MIMETYPE} IN (?,?,?)",
            arrayOf(Phone.CONTENT_ITEM_TYPE, Email.CONTENT_ITEM_TYPE, Organization.CONTENT_ITEM_TYPE),
            null,
        )?.use { c ->
            val iRaw = c.getColumnIndex(Data.RAW_CONTACT_ID)
            val iMime = c.getColumnIndex(Data.MIMETYPE)
            val iD1 = c.getColumnIndex(Data.DATA1)
            val iD2 = c.getColumnIndex(Data.DATA2)
            val iD3 = c.getColumnIndex(Data.DATA3)
            val iPrim = c.getColumnIndex(Data.IS_PRIMARY)
            val iSuper = c.getColumnIndex(Data.IS_SUPER_PRIMARY)
            while (c.moveToNext()) {
                val rawId = c.longOr(iRaw, -1L)
                val contactId = rawById[rawId]?.contactId ?: continue
                val row = RowValue(
                    rawId = rawId,
                    data1 = c.stringOr(iD1),
                    data2 = c.stringOr(iD2),
                    data3 = c.stringOr(iD3),
                    primary = c.intOr(iPrim) == 1,
                    superPrimary = c.intOr(iSuper) == 1,
                )
                when (c.stringOr(iMime)) {
                    Phone.CONTENT_ITEM_TYPE -> primaryByContact.getOrPut(contactId) { ArrayList() } += row
                    Email.CONTENT_ITEM_TYPE -> emailsByContact.getOrPut(contactId) { ArrayList() } += row
                    Organization.CONTENT_ITEM_TYPE -> orgsByContact.getOrPut(contactId) { ArrayList() } += row
                }
            }
        }

        val contactProjection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.DISPLAY_NAME_ALTERNATIVE,
            ContactsContract.Contacts.SORT_KEY_PRIMARY,
            ContactsContract.Contacts.SORT_KEY_ALTERNATIVE,
            ContactsContract.Contacts.PHOTO_URI,
            ContactsContract.Contacts.STARRED,
            ContactsContract.Contacts.HAS_PHONE_NUMBER,
        )
        resolver.query(ContactsContract.Contacts.CONTENT_URI, contactProjection, null, null, null)?.use { c ->
            val iId = c.getColumnIndex(ContactsContract.Contacts._ID)
            val iLookup = c.getColumnIndex(ContactsContract.Contacts.LOOKUP_KEY)
            val iNameP = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val iNameA = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_ALTERNATIVE)
            val iSortP = c.getColumnIndex(ContactsContract.Contacts.SORT_KEY_PRIMARY)
            val iSortA = c.getColumnIndex(ContactsContract.Contacts.SORT_KEY_ALTERNATIVE)
            val iPhoto = c.getColumnIndex(ContactsContract.Contacts.PHOTO_URI)
            val iStar = c.getColumnIndex(ContactsContract.Contacts.STARRED)
            val iHasPhone = c.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)
            while (c.moveToNext()) {
                val id = c.longOr(iId, -1L)
                if (id <= 0) continue
                val primaryName = c.stringOr(iNameP)
                val altName = c.stringOr(iNameA)
                val name = (if (settings.displayOrder == 0) primaryName.ifBlank { altName } else altName.ifBlank { primaryName }).trim()
                val phones = primaryByContact[id].orEmpty()
                val emails = emailsByContact[id].orEmpty()
                val orgs = orgsByContact[id].orEmpty()
                val phone = pickPrimary(phones)?.data1?.trim()?.takeIf { it.isNotEmpty() }
                val email = pickPrimary(emails)?.data1?.trim()?.takeIf { it.isNotEmpty() }
                val company = orgs.firstOrNull { it.data1.isNotBlank() }?.data1?.trim()?.takeIf { it.isNotEmpty() }
                val display = name.ifBlank { phone ?: email ?: company ?: "Unknown" }
                val sortKey = (if (settings.sortOrder == 0) c.stringOr(iSortP) else c.stringOr(iSortA))
                    .ifBlank { display }
                val accounts = rawByContact[id].orEmpty().map { it.account.stableKey }.toSet()
                summaries += ContactSummary(
                    id = id,
                    lookupKey = c.stringOr(iLookup),
                    displayName = display,
                    sortKey = sortKey,
                    photoUri = c.stringOr(iPhoto).takeIf { it.isNotBlank() },
                    starred = c.intOr(iStar) == 1,
                    hasPhone = c.intOr(iHasPhone) == 1 || phone != null,
                    phone = phone,
                    email = email,
                    company = company,
                    accountKeys = accounts,
                )
            }
        }

        val sorted = summaries.sortedWith(
            compareBy<ContactSummary> { it.sortKey.lowercase(Locale.getDefault()) }
                .thenBy { it.displayName.lowercase(Locale.getDefault()) }
                .thenBy { it.id }
        )

        val accountCounts = LinkedHashMap<String, Int>()
        for (s in sorted) for (key in s.accountKeys) accountCounts[key] = (accountCounts[key] ?: 0) + 1
        val allAccounts = rawContacts.map { it.account }.distinctBy { it.stableKey }
            .sortedWith(compareBy<AccountKey> { if (it.isLocal) 0 else 1 }.thenBy { it.label().lowercase() })

        // Labels / groups, and who belongs to each.
        val groupsRaw = loadGroupsRaw()
        val memberships = loadMemberships(rawById)
        val groups = groupsRaw.map { g ->
            val account = AccountKey(g.accountName, g.accountType, g.dataSet)
            GroupInfo(
                id = g.id,
                title = g.title,
                account = account,
                memberCount = memberships[g.id].orEmpty().size,
                isReadOnly = g.readOnly,
                systemId = g.systemId,
                notes = g.notes,
            )
        }.sortedWith(compareBy<GroupInfo> { it.title.lowercase() })

        val favorites = sorted.filter { it.starred }
        val frequent = loadFrequent(sorted, rawContacts)

        AddressBook(
            contacts = sorted,
            favorites = favorites,
            frequent = frequent,
            groups = groups,
            groupMembers = memberships,
            accounts = allAccounts,
            accountCounts = accountCounts,
            loadedAt = System.currentTimeMillis(),
        )
    }

    suspend fun search(query: String): List<Long> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val ids = ArrayList<Long>()
        runCatching {
            resolver.query(
                ContactsContract.Contacts.CONTENT_FILTER_URI.buildUpon().appendPath(q).build(),
                arrayOf(ContactsContract.Contacts._ID),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    if (id > 0) ids += id
                }
            }
        }
        ids
    }

    suspend fun allPhoneDigits(): Set<String> = withContext(Dispatchers.IO) {
        val out = HashSet<String>()
        runCatching {
            resolver.query(Phone.CONTENT_URI, arrayOf(Phone.NUMBER), null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val n = SimRepository.normalizePhone(c.getString(0).orEmpty())
                    if (n.isNotEmpty()) out += n
                }
            }
        }
        out
    }

    suspend fun findContactIdByLookup(lookupKey: String): Long? = withContext(Dispatchers.IO) {
        if (lookupKey.isBlank()) return@withContext null
        runCatching {
            resolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                arrayOf(ContactsContract.Contacts._ID),
                "${ContactsContract.Contacts.LOOKUP_KEY}=?",
                arrayOf(lookupKey), null,
            )?.use { if (it.moveToFirst()) it.getLong(0) else null }
        }.getOrNull()
    }

    suspend fun findContactIdByRawContact(rawId: Long): Long? = withContext(Dispatchers.IO) {
        runCatching {
            resolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                arrayOf(ContactsContract.RawContacts.CONTACT_ID),
                "${ContactsContract.RawContacts._ID}=? AND ${ContactsContract.RawContacts.DELETED}=0",
                arrayOf(rawId.toString()), null,
            )?.use { if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null }
        }.getOrNull()
    }

    suspend fun findContactIdByText(text: String): Long? = withContext(Dispatchers.IO) {
        val q = text.trim()
        if (q.isEmpty()) return@withContext null
        runCatching {
            resolver.query(
                ContactsContract.Contacts.CONTENT_FILTER_URI.buildUpon().appendPath(q).build(),
                arrayOf(ContactsContract.Contacts._ID), null, null, null,
            )?.use { if (it.moveToFirst()) it.getLong(0) else null }
        }.getOrNull()
    }

    suspend fun setPhoto(contactId: Long, bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val raw = loadRawContactsForContact(contactId).firstOrNull { !it.isReadOnly } ?: return@withContext false
        val rawIds = loadRawContactsForContact(contactId).map { it.id }
        val ok = runCatching {
            resolver.delete(
                Data.CONTENT_URI,
                "${Data.RAW_CONTACT_ID} IN (${rawIds.joinToString(",") { "?" }}) AND ${Data.MIMETYPE}=?",
                (rawIds.map { it.toString() } + Photo.CONTENT_ITEM_TYPE).toTypedArray(),
            )
            val cv = ContentValues().apply {
                put(Data.RAW_CONTACT_ID, raw.id)
                put(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE)
                put(Photo.PHOTO, bytes)
                put(Data.IS_SUPER_PRIMARY, 1)
            }
            resolver.insert(Data.CONTENT_URI, cv) != null
        }.getOrDefault(false)
        PhotoLoader.invalidate()
        ok
    }

    suspend fun loadContact(contactId: Long): ContactDetail? = withContext(Dispatchers.IO) {
        val rawContacts = loadRawContactsForContact(contactId)
        var detail: ContactDetail? = null
        resolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.LOOKUP_KEY,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.DISPLAY_NAME_ALTERNATIVE,
                ContactsContract.Contacts.PHOTO_URI,
                ContactsContract.Contacts.STARRED,
                ContactsContract.Contacts.SEND_TO_VOICEMAIL,
                ContactsContract.Contacts.CUSTOM_RINGTONE,
            ),
            "${ContactsContract.Contacts._ID}=?",
            arrayOf(contactId.toString()),
            null,
        )?.use { c ->
            if (c.moveToFirst()) {
                val iNameP = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                val iNameA = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_ALTERNATIVE)
                val iPhoto = c.getColumnIndex(ContactsContract.Contacts.PHOTO_URI)
                val iStar = c.getColumnIndex(ContactsContract.Contacts.STARRED)
                val iVm = c.getColumnIndex(ContactsContract.Contacts.SEND_TO_VOICEMAIL)
                val iRing = c.getColumnIndex(ContactsContract.Contacts.CUSTOM_RINGTONE)
                val name = c.stringOr(iNameP).ifBlank { c.stringOr(iNameA) }
                detail = ContactDetail(
                    id = contactId,
                    lookupKey = c.stringOr(c.getColumnIndex(ContactsContract.Contacts.LOOKUP_KEY)),
                    displayName = name.ifBlank { "Unknown" },
                    photoUri = c.stringOr(iPhoto).takeIf { it.isNotBlank() },
                    starred = c.intOr(iStar) == 1,
                    sendToVoicemail = c.intOr(iVm) == 1,
                    customRingtone = c.stringOr(iRing).takeIf { it.isNotBlank() },
                    rawContacts = rawContacts,
                )
            }
        }
        val base = detail ?: return@withContext null
        if (rawContacts.isEmpty()) return@withContext base

        val fields = ArrayList<ContactField>()
        val groupIds = LinkedHashSet<Long>()
        val groupData = HashMap<Long, MutableList<Long>>()
        val placeholders = rawContacts.joinToString(",") { "?" }
        val projection = arrayOf(
            Data._ID, Data.RAW_CONTACT_ID, Data.MIMETYPE,
            Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4, Data.DATA5, Data.DATA6, Data.DATA7,
            Data.DATA8, Data.DATA9, Data.DATA10, Data.DATA11, Data.DATA12, Data.DATA13, Data.DATA14,
            Data.IS_PRIMARY, Data.IS_SUPER_PRIMARY,
        )
        resolver.query(
            Data.CONTENT_URI,
            projection,
            "${Data.RAW_CONTACT_ID} IN ($placeholders)",
            rawContacts.map { it.id.toString() }.toTypedArray(),
            null,
        )?.use { c ->
            val iId = c.getColumnIndex(Data._ID)
            val iRaw = c.getColumnIndex(Data.RAW_CONTACT_ID)
            val iMime = c.getColumnIndex(Data.MIMETYPE)
            fun s(col: String): String = c.stringOr(c.getColumnIndex(col))
            fun i(col: String): Int = c.intOr(c.getColumnIndex(col))
            while (c.moveToNext()) {
                val dataId = c.longOr(iId, -1L)
                val rawId = c.longOr(iRaw, -1L)
                when (c.stringOr(iMime)) {
                    StructuredName.CONTENT_ITEM_TYPE -> fields += NameField(
                        dataId = dataId, rawContactId = rawId,
                        given = s(StructuredName.GIVEN_NAME),
                        family = s(StructuredName.FAMILY_NAME),
                        prefix = s(StructuredName.PREFIX),
                        middle = s(StructuredName.MIDDLE_NAME),
                        suffix = s(StructuredName.SUFFIX),
                        phoneticGiven = s(StructuredName.PHONETIC_GIVEN_NAME),
                        phoneticMiddle = s(StructuredName.PHONETIC_MIDDLE_NAME),
                        phoneticFamily = s(StructuredName.PHONETIC_FAMILY_NAME),
                    )
                    Phone.CONTENT_ITEM_TYPE -> fields += PhoneField(
                        dataId = dataId, rawContactId = rawId,
                        number = s(Phone.NUMBER), type = i(Phone.TYPE), label = s(Phone.LABEL),
                        isPrimary = i(Data.IS_PRIMARY) == 1, isSuperPrimary = i(Data.IS_SUPER_PRIMARY) == 1,
                    )
                    Email.CONTENT_ITEM_TYPE -> fields += EmailField(
                        dataId = dataId, rawContactId = rawId,
                        address = s(Email.ADDRESS), type = i(Email.TYPE), label = s(Email.LABEL),
                        isPrimary = i(Data.IS_PRIMARY) == 1, isSuperPrimary = i(Data.IS_SUPER_PRIMARY) == 1,
                    )
                    Organization.CONTENT_ITEM_TYPE -> fields += OrganizationField(
                        dataId = dataId, rawContactId = rawId,
                        company = s(Organization.COMPANY), title = s(Organization.TITLE),
                        department = s(Organization.DEPARTMENT), type = i(Organization.TYPE), label = s(Organization.LABEL),
                    )
                    StructuredPostal.CONTENT_ITEM_TYPE -> fields += AddressField(
                        dataId = dataId, rawContactId = rawId,
                        street = s(StructuredPostal.STREET), city = s(StructuredPostal.CITY),
                        region = s(StructuredPostal.REGION), postcode = s(StructuredPostal.POSTCODE),
                        country = s(StructuredPostal.COUNTRY), type = i(StructuredPostal.TYPE), label = s(StructuredPostal.LABEL),
                    )
                    Event.CONTENT_ITEM_TYPE -> fields += EventField(
                        dataId = dataId, rawContactId = rawId,
                        startDate = s(Event.START_DATE), type = i(Event.TYPE), label = s(Event.LABEL),
                    )
                    Website.CONTENT_ITEM_TYPE -> fields += WebsiteField(
                        dataId = dataId, rawContactId = rawId,
                        url = s(Website.URL), type = i(Website.TYPE), label = s(Website.LABEL),
                    )
                    Im.CONTENT_ITEM_TYPE -> fields += ImField(
                        dataId = dataId, rawContactId = rawId,
                        handle = s(Im.DATA), protocol = i(Im.PROTOCOL), customProtocol = s(Im.CUSTOM_PROTOCOL),
                        type = i(Im.TYPE), label = s(Im.LABEL),
                    )
                    Note.CONTENT_ITEM_TYPE -> fields += NoteField(
                        dataId = dataId, rawContactId = rawId, note = s(Note.NOTE),
                    )
                    Relation.CONTENT_ITEM_TYPE -> fields += RelationField(
                        dataId = dataId, rawContactId = rawId,
                        name = s(Relation.NAME), type = i(Relation.TYPE), label = s(Relation.LABEL),
                    )
                    SipAddress.CONTENT_ITEM_TYPE -> fields += SipField(
                        dataId = dataId, rawContactId = rawId,
                        address = s(SipAddress.SIP_ADDRESS), type = i(SipAddress.TYPE), label = s(SipAddress.LABEL),
                    )
                    Nickname.CONTENT_ITEM_TYPE -> fields += NicknameField(
                        dataId = dataId, rawContactId = rawId,
                        name = s(Nickname.NAME), type = i(Nickname.TYPE), label = s(Nickname.LABEL),
                    )
                    GroupMembership.CONTENT_ITEM_TYPE -> {
                        val gid = s(GroupMembership.GROUP_ROW_ID).toLongOrNull() ?: continue
                        groupIds += gid
                        groupData.getOrPut(gid) { ArrayList() } += dataId
                    }
                }
            }
        }
        base.copy(fields = fields, groupIds = groupIds, groupDataByGroup = groupData)
    }

    suspend fun loadRawContactsForContact(contactId: Long): List<RawContactInfo> = withContext(Dispatchers.IO) {
        queryRawContacts("${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0", arrayOf(contactId.toString()))
    }

    // ----------------------------------------------------------------- writes

    suspend fun saveContact(contactId: Long?, draft: ContactDraft, initial: ContactDetail?): SaveOutcome = withContext(Dispatchers.IO) {
        if (draft.isEmpty) throw IllegalArgumentException("Add a name, phone number or email first.")

        var rawId: Long
        val isNew = contactId == null
        if (isNew) {
            val cv = ContentValues().apply {
                put(RawContacts.ACCOUNT_NAME, draft.account.name)
                put(RawContacts.ACCOUNT_TYPE, draft.account.type)
                if (draft.account.dataSet != null) put(RawContacts.DATA_SET, draft.account.dataSet)
            }
            val uri = resolver.insert(RawContacts.CONTENT_URI, cv)
                ?: throw IllegalStateException("The contacts provider refused the new account entry.")
            rawId = ContentUris.parseId(uri)
        } else {
            val chosen = draft.rawContactId ?: initial?.writableRawContacts?.firstOrNull()?.id
                ?: throw IllegalStateException("This contact is read-only. Pick another account to edit it.")
            rawId = chosen
        }

        val initialFields = initial?.fields?.filter { it.rawContactId == rawId }.orEmpty()
        val initialName = initialFields.filterIsInstance<NameField>().firstOrNull()

        // Name: one StructuredName row per raw contact.
        val name = draft.name
        if (name == null || name.isEmpty) {
            if (initialName != null) deleteData(initialName.dataId)
        } else {
            val cv = nameValues(name)
            if (name.dataId > 0) {
                resolver.update(dataUri(name.dataId), cv, null, null)
            } else {
                cv.put(Data.RAW_CONTACT_ID, rawId)
                cv.put(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                resolver.insert(Data.CONTENT_URI, cv)
            }
        }

        saveList(draft.phones, initialFields.filterIsInstance<PhoneField>(), rawId, { it.number.isNotBlank() }) { f, cv ->
            cv.put(Phone.NUMBER, f.number.trim())
            cv.put(Phone.TYPE, f.type)
            cv.put(Phone.LABEL, f.label.trim().takeIf { f.type == Phone.TYPE_CUSTOM })
        }
        saveList(draft.emails, initialFields.filterIsInstance<EmailField>(), rawId, { it.address.isNotBlank() }) { f, cv ->
            cv.put(Email.ADDRESS, f.address.trim())
            cv.put(Email.TYPE, f.type)
            cv.put(Email.LABEL, f.label.trim().takeIf { f.type == Email.TYPE_CUSTOM })
        }
        saveList(draft.organizations, initialFields.filterIsInstance<OrganizationField>(), rawId, { it.company.isNotBlank() || it.title.isNotBlank() || it.department.isNotBlank() }) { f, cv ->
            cv.put(Organization.COMPANY, f.company.trim())
            cv.put(Organization.TITLE, f.title.trim())
            cv.put(Organization.DEPARTMENT, f.department.trim())
            cv.put(Organization.TYPE, f.type)
            cv.put(Organization.LABEL, f.label.trim().takeIf { f.type == Organization.TYPE_CUSTOM })
        }
        saveList(draft.addresses, initialFields.filterIsInstance<AddressField>(), rawId, { it.oneLine().isNotBlank() }) { f, cv ->
            cv.put(StructuredPostal.STREET, f.street.trim())
            cv.put(StructuredPostal.CITY, f.city.trim())
            cv.put(StructuredPostal.REGION, f.region.trim())
            cv.put(StructuredPostal.POSTCODE, f.postcode.trim())
            cv.put(StructuredPostal.COUNTRY, f.country.trim())
            cv.put(StructuredPostal.TYPE, f.type)
            cv.put(StructuredPostal.LABEL, f.label.trim().takeIf { f.type == StructuredPostal.TYPE_CUSTOM })
        }
        saveList(draft.events, initialFields.filterIsInstance<EventField>(), rawId, { it.startDate.isNotBlank() }) { f, cv ->
            cv.put(Event.START_DATE, f.startDate.trim())
            cv.put(Event.TYPE, f.type)
            cv.put(Event.LABEL, f.label.trim().takeIf { f.type == Event.TYPE_CUSTOM })
        }
        saveList(draft.websites, initialFields.filterIsInstance<WebsiteField>(), rawId, { it.url.isNotBlank() }) { f, cv ->
            cv.put(Website.URL, f.url.trim())
            cv.put(Website.TYPE, f.type)
            cv.put(Website.LABEL, f.label.trim().takeIf { f.type == Website.TYPE_CUSTOM })
        }
        saveList(draft.ims, initialFields.filterIsInstance<ImField>(), rawId, { it.handle.isNotBlank() }) { f, cv ->
            cv.put(Im.DATA, f.handle.trim())
            cv.put(Im.PROTOCOL, f.protocol)
            cv.put(Im.CUSTOM_PROTOCOL, f.customProtocol.trim().takeIf { f.protocol == Im.PROTOCOL_CUSTOM })
            cv.put(Im.TYPE, f.type)
            cv.put(Im.LABEL, f.label.trim().takeIf { f.type == Im.TYPE_CUSTOM })
        }
        saveList(draft.notes, initialFields.filterIsInstance<NoteField>(), rawId, { it.note.isNotBlank() }) { f, cv ->
            cv.put(Note.NOTE, f.note.trim())
        }
        saveList(draft.relations, initialFields.filterIsInstance<RelationField>(), rawId, { it.name.isNotBlank() }) { f, cv ->
            cv.put(Relation.NAME, f.name.trim())
            cv.put(Relation.TYPE, f.type)
            cv.put(Relation.LABEL, f.label.trim().takeIf { f.type == Relation.TYPE_CUSTOM })
        }
        saveList(draft.sips, initialFields.filterIsInstance<SipField>(), rawId, { it.address.isNotBlank() }) { f, cv ->
            cv.put(SipAddress.SIP_ADDRESS, f.address.trim())
            cv.put(SipAddress.TYPE, f.type)
            cv.put(SipAddress.LABEL, f.label.trim().takeIf { f.type == SipAddress.TYPE_CUSTOM })
        }
        saveList(draft.nicknames, initialFields.filterIsInstance<NicknameField>(), rawId, { it.name.isNotBlank() }) { f, cv ->
            cv.put(Nickname.NAME, f.name.trim())
            cv.put(Nickname.TYPE, f.type)
            cv.put(Nickname.LABEL, f.label.trim().takeIf { f.type == Nickname.TYPE_CUSTOM })
        }

        // Labels: contact-level. Removing a label removes it from every linked
        // profile; adding one writes to the profile being edited.
        val initialGroups = initial?.groupIds.orEmpty()
        val initialGroupData = initial?.groupDataByGroup.orEmpty()
        for (gid in initialGroups - draft.groupIds) {
            initialGroupData[gid].orEmpty().forEach { deleteData(it) }
        }
        for (gid in draft.groupIds - initialGroups) {
            if (!hasMembership(rawId, gid)) {
                val cv = ContentValues().apply {
                    put(Data.RAW_CONTACT_ID, rawId)
                    put(Data.MIMETYPE, GroupMembership.CONTENT_ITEM_TYPE)
                    put(GroupMembership.GROUP_ROW_ID, gid)
                }
                runCatching { resolver.insert(Data.CONTENT_URI, cv) }
            }
        }

        // Photo: one photo for the aggregate, stored on the edited profile.
        var photoSaved = true
        var warning: String? = null
        if (draft.photoChanged) {
            val rawIds = if (isNew) listOf(rawId) else initial?.rawContacts.orEmpty().map { it.id }.ifEmpty { listOf(rawId) }
            runCatching {
                resolver.delete(
                    Data.CONTENT_URI,
                    "${Data.RAW_CONTACT_ID} IN (${rawIds.joinToString(",") { "?" }}) AND ${Data.MIMETYPE}=?",
                    (rawIds.map { it.toString() } + Photo.CONTENT_ITEM_TYPE).toTypedArray(),
                )
            }
            if (!draft.photoRemoved && draft.photoBytes != null) {
                val cv = ContentValues().apply {
                    put(Data.RAW_CONTACT_ID, rawId)
                    put(Data.MIMETYPE, Photo.CONTENT_ITEM_TYPE)
                    put(Photo.PHOTO, draft.photoBytes)
                    put(Data.IS_SUPER_PRIMARY, 1)
                }
                val ok = runCatching { resolver.insert(Data.CONTENT_URI, cv) != null }.getOrDefault(false)
                if (!ok) {
                    photoSaved = false
                    warning = "The contact was saved, but this account refused the photo."
                }
            }
        }

        PhotoLoader.invalidate()
        val resultId = if (isNew) contactIdForRaw(rawId) ?: rawId else contactId ?: rawId
        SaveOutcome(resultId, photoSaved, warning)
    }

    private fun nameValues(name: NameField): ContentValues = ContentValues().apply {
        put(StructuredName.GIVEN_NAME, name.given.trim().takeIf { it.isNotEmpty() })
        put(StructuredName.FAMILY_NAME, name.family.trim().takeIf { it.isNotEmpty() })
        put(StructuredName.PREFIX, name.prefix.trim().takeIf { it.isNotEmpty() })
        put(StructuredName.MIDDLE_NAME, name.middle.trim().takeIf { it.isNotEmpty() })
        put(StructuredName.SUFFIX, name.suffix.trim().takeIf { it.isNotEmpty() })
        put(StructuredName.PHONETIC_GIVEN_NAME, name.phoneticGiven.trim().takeIf { it.isNotEmpty() })
        put(StructuredName.PHONETIC_MIDDLE_NAME, name.phoneticMiddle.trim().takeIf { it.isNotEmpty() })
        put(StructuredName.PHONETIC_FAMILY_NAME, name.phoneticFamily.trim().takeIf { it.isNotEmpty() })
    }

    private fun <T : ContactField> saveList(
        current: List<T>,
        initial: List<T>,
        rawId: Long,
        meaningful: (T) -> Boolean,
        build: (T, ContentValues) -> Unit,
    ) {
        val keptIds = current.filter(meaningful).mapNotNull { it.dataId.takeIf { id -> id > 0 } }.toSet()
        for (old in initial) {
            if (old.dataId > 0 && old.dataId !in keptIds) deleteData(old.dataId)
        }
        for (f in current) {
            if (!meaningful(f)) continue
            val cv = ContentValues()
            build(f, cv)
            if (f.dataId > 0) {
                resolver.update(dataUri(f.dataId), cv, null, null)
            } else {
                cv.put(Data.RAW_CONTACT_ID, rawId)
                cv.put(Data.MIMETYPE, f.kind.mime)
                resolver.insert(Data.CONTENT_URI, cv)
            }
        }
    }

    private fun deleteData(dataId: Long) {
        runCatching { resolver.delete(dataUri(dataId), null, null) }
    }

    private fun dataUri(dataId: Long): Uri = ContentUris.withAppendedId(Data.CONTENT_URI, dataId)

    private fun hasMembership(rawId: Long, groupId: Long): Boolean {
        return runCatching {
            resolver.query(
                Data.CONTENT_URI,
                arrayOf(Data._ID),
                "${Data.RAW_CONTACT_ID}=? AND ${Data.MIMETYPE}=? AND ${GroupMembership.GROUP_ROW_ID}=?",
                arrayOf(rawId.toString(), GroupMembership.CONTENT_ITEM_TYPE, groupId.toString()),
                null,
            )?.use { it.moveToFirst() } == true
        }.getOrDefault(false)
    }

    suspend fun deleteContacts(ids: Collection<Long>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        for (id in ids.distinct()) {
            val ok = runCatching {
                resolver.delete(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), null, null)
            }.getOrNull() ?: 0
            if (ok == 0) {
                runCatching {
                    resolver.delete(RawContacts.CONTENT_URI, "${RawContacts.CONTACT_ID}=?", arrayOf(id.toString()))
                }.getOrNull() ?: 0
            }
            if (ok > 0) deleted++
        }
        PhotoLoader.invalidate()
        deleted
    }

    suspend fun setStarred(contactId: Long, starred: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val cv = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
            resolver.update(
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), cv, null, null,
            ) > 0
        }.getOrDefault(false)
    }

    suspend fun setSendToVoicemail(contactId: Long, enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val cv = ContentValues().apply { put(ContactsContract.Contacts.SEND_TO_VOICEMAIL, if (enabled) 1 else 0) }
            resolver.update(
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), cv, null, null,
            ) > 0
        }.getOrDefault(false)
    }

    suspend fun setRingtone(contactId: Long, uri: String?): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val cv = ContentValues().apply {
                if (uri == null) putNull(ContactsContract.Contacts.CUSTOM_RINGTONE)
                else put(ContactsContract.Contacts.CUSTOM_RINGTONE, uri)
            }
            resolver.update(
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId), cv, null, null,
            ) > 0
        }.getOrDefault(false)
    }

    // ----------------------------------------------------------------- groups

    suspend fun createGroup(title: String, account: AccountKey): Long? = withContext(Dispatchers.IO) {
        runCatching {
            val cv = ContentValues().apply {
                put(Groups.TITLE, title.trim())
                put(Groups.ACCOUNT_NAME, account.name)
                put(Groups.ACCOUNT_TYPE, account.type)
                if (account.dataSet != null) put(Groups.DATA_SET, account.dataSet)
                put(Groups.GROUP_VISIBLE, 1)
                put(Groups.SHOULD_SYNC, 1)
            }
            resolver.insert(Groups.CONTENT_URI, cv)?.let { ContentUris.parseId(it) }
        }.getOrNull()
    }

    suspend fun renameGroup(groupId: Long, title: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val cv = ContentValues().apply { put(Groups.TITLE, title.trim()) }
            resolver.update(ContentUris.withAppendedId(Groups.CONTENT_URI, groupId), cv, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun deleteGroup(groupId: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            resolver.delete(
                Data.CONTENT_URI,
                "${Data.MIMETYPE}=? AND ${GroupMembership.GROUP_ROW_ID}=?",
                arrayOf(GroupMembership.CONTENT_ITEM_TYPE, groupId.toString()),
            )
            resolver.delete(ContentUris.withAppendedId(Groups.CONTENT_URI, groupId), null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun addGroupMembers(groupId: Long, contactIds: Collection<Long>): Int = withContext(Dispatchers.IO) {
        val group = loadGroup(groupId) ?: return@withContext 0
        var added = 0
        for (cid in contactIds.distinct()) {
            val raw = loadRawContactsForContact(cid).firstOrNull { it.account.stableKey == group.account.stableKey && !it.isReadOnly }
                ?: continue
            if (!hasMembership(raw.id, groupId)) {
                val cv = ContentValues().apply {
                    put(Data.RAW_CONTACT_ID, raw.id)
                    put(Data.MIMETYPE, GroupMembership.CONTENT_ITEM_TYPE)
                    put(GroupMembership.GROUP_ROW_ID, groupId)
                }
                if (runCatching { resolver.insert(Data.CONTENT_URI, cv) != null }.getOrDefault(false)) added++
            }
        }
        added
    }

    suspend fun removeGroupMembers(groupId: Long, contactIds: Collection<Long>): Int = withContext(Dispatchers.IO) {
        var removed = 0
        for (cid in contactIds.distinct()) {
            val rawIds = loadRawContactsForContact(cid).map { it.id }
            if (rawIds.isEmpty()) continue
            val n = runCatching {
                resolver.delete(
                    Data.CONTENT_URI,
                    "${Data.RAW_CONTACT_ID} IN (${rawIds.joinToString(",") { "?" }}) AND ${Data.MIMETYPE}=? AND ${GroupMembership.GROUP_ROW_ID}=?",
                    (rawIds.map { it.toString() } + GroupMembership.CONTENT_ITEM_TYPE + groupId.toString()).toTypedArray(),
                )
            }.getOrDefault(0)
            if (n > 0) removed++
        }
        removed
    }

    private fun loadGroup(groupId: Long): GroupInfo? = loadGroupsRaw().firstOrNull { it.id == groupId }?.let { g ->
        GroupInfo(
            id = g.id, title = g.title, account = AccountKey(g.accountName, g.accountType, g.dataSet),
            memberCount = 0, isReadOnly = g.readOnly, systemId = g.systemId, notes = g.notes,
        )
    }

    // ------------------------------------------------------------- aggregation

    suspend fun joinContacts(contactA: Long, contactB: Long): Boolean = withContext(Dispatchers.IO) {
        if (contactA == contactB) return@withContext false
        val rawA = loadRawContactsForContact(contactA).map { it.id }
        val rawB = loadRawContactsForContact(contactB).map { it.id }
        if (rawA.isEmpty() || rawB.isEmpty()) return@withContext false
        var ok = false
        for (a in rawA) for (b in rawB) {
            val cv = ContentValues().apply {
                put(AggregationExceptions.RAW_CONTACT_ID1, a)
                put(AggregationExceptions.RAW_CONTACT_ID2, b)
                put(AggregationExceptions.TYPE, AggregationExceptions.TYPE_KEEP_TOGETHER)
            }
            if (runCatching { resolver.insert(AggregationExceptions.CONTENT_URI, cv) != null }.getOrDefault(false)) ok = true
        }
        PhotoLoader.invalidate()
        ok
    }

    suspend fun unlinkRawContact(contactId: Long, rawContactId: Long): Boolean = withContext(Dispatchers.IO) {
        val all = loadRawContactsForContact(contactId).map { it.id }
        val others = all.filter { it != rawContactId }
        if (others.isEmpty()) return@withContext false
        var ok = false
        for (other in others) {
            val cv = ContentValues().apply {
                put(AggregationExceptions.RAW_CONTACT_ID1, rawContactId)
                put(AggregationExceptions.RAW_CONTACT_ID2, other)
                put(AggregationExceptions.TYPE, AggregationExceptions.TYPE_KEEP_SEPARATE)
            }
            if (runCatching { resolver.insert(AggregationExceptions.CONTENT_URI, cv) != null }.getOrDefault(false)) ok = true
        }
        PhotoLoader.invalidate()
        ok
    }

    // ------------------------------------------------------------- vCard / files

    suspend fun exportVCardText(contactIds: Collection<Long>? = null, favoritesOnly: Boolean = false): String = withContext(Dispatchers.IO) {
        val ids: List<Long> = when {
            contactIds != null -> contactIds.toList()
            favoritesOnly -> loadAddressBook(AppSettings()).favorites.map { it.id }
            else -> {
                val out = ArrayList<Long>()
                resolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    arrayOf(ContactsContract.Contacts._ID), null, null, null,
                )?.use { c -> while (c.moveToNext()) out += c.getLong(0) }
                out
            }
        }
        val groups = loadGroupsRaw().associate { it.id to it.title }
        buildString {
            for (id in ids.distinct()) {
                val detail = loadContact(id) ?: continue
                val photo = detail.photoUri?.let { uri ->
                    runCatching {
                        resolver.openInputStream(Uri.parse(uri))?.use { input ->
                            input.readBytes().takeIf { it.size in 1..(3 * 1024 * 1024) }
                        }
                    }.getOrNull()
                }
                append(VCardCodec.encode(detail, groups, photo))
                if (!endsWith("\r\n")) append("\r\n")
            }
        }
    }

    suspend fun importVCardText(text: String, account: AccountKey): ImportResult = withContext(Dispatchers.IO) {
        val entries = VCardCodec.decode(text)
        importEntries(entries, account)
    }

    suspend fun importEntries(entries: List<VCardEntry>, account: AccountKey): ImportResult = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext ImportResult(0, 0, 0, error = "No vCard entries found in that file.")
        val groups = loadGroupsRaw()
        var imported = 0
        var skipped = 0
        var failed = 0
        val ids = ArrayList<Long>()
        var lastError: String? = null
        for (entry in entries) {
            val draft = runCatching {
                val gids = entry.groupTitles.mapNotNull { title ->
                    groups.firstOrNull { it.title.equals(title, ignoreCase = true) }?.id
                }.toSet()
                entry.toDraft(account, gids)
            }.getOrNull()
            if (draft == null || draft.isEmpty) {
                skipped++
                continue
            }
            val outcome = runCatching { saveContact(null, draft, null) }
            val saved = outcome.getOrNull()
            if (saved != null) {
                imported++
                ids += saved.contactId
            } else {
                failed++
                lastError = outcome.exceptionOrNull()?.message
            }
        }
        PhotoLoader.invalidate()
        ImportResult(imported, skipped, failed, ids, lastError)
    }

    suspend fun writeVCardToUri(uri: Uri, contactIds: Collection<Long>? = null, favoritesOnly: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = exportVCardText(contactIds, favoritesOnly)
                resolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                true
            }.getOrDefault(false)
        }

    suspend fun writeVCardCache(contactIds: Collection<Long>? = null, favoritesOnly: Boolean = false): Uri? =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = exportVCardText(contactIds, favoritesOnly)
                if (text.isBlank()) return@runCatching null
                val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                val file = File(dir, "contacts-${System.currentTimeMillis()}.vcf")
                file.writeText(text, Charsets.UTF_8)
                androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            }.getOrNull()
        }

    // ---------------------------------------------------------------- internals

    private data class RowValue(
        val rawId: Long,
        val data1: String,
        val data2: String,
        val data3: String,
        val primary: Boolean,
        val superPrimary: Boolean,
    )

    private fun pickPrimary(rows: List<RowValue>): RowValue? =
        rows.firstOrNull { it.superPrimary } ?: rows.firstOrNull { it.primary } ?: rows.firstOrNull()

    private fun loadAllRawContacts(): List<RawContactInfo> = queryRawContacts("${RawContacts.DELETED}=0", null)

    private fun queryRawContacts(selection: String, args: Array<String>?): List<RawContactInfo> {
        val out = ArrayList<RawContactInfo>()
        val base = arrayOf(
            RawContacts._ID, RawContacts.CONTACT_ID, RawContacts.ACCOUNT_NAME,
            RawContacts.ACCOUNT_TYPE, RawContacts.DATA_SET,
        )
        fun read(projection: Array<String>, hasReadOnly: Boolean) {
            resolver.query(RawContacts.CONTENT_URI, projection, selection, args, "${RawContacts._ID} ASC")?.use { c ->
                val iId = c.getColumnIndex(RawContacts._ID)
                val iCid = c.getColumnIndex(RawContacts.CONTACT_ID)
                val iName = c.getColumnIndex(RawContacts.ACCOUNT_NAME)
                val iType = c.getColumnIndex(RawContacts.ACCOUNT_TYPE)
                val iSet = c.getColumnIndex(RawContacts.DATA_SET)
                val iRo = if (hasReadOnly) c.getColumnIndex("raw_contact_is_read_only") else -1
                while (c.moveToNext()) {
                    val type = c.stringOr(iType).takeIf { it.isNotBlank() }
                    val account = AccountKey(c.stringOr(iName).takeIf { it.isNotBlank() }, type, c.stringOr(iSet).takeIf { it.isNotBlank() })
                    val ro = (if (iRo >= 0) c.intOr(iRo) == 1 else false) || looksReadOnly(account)
                    out += RawContactInfo(
                        id = c.longOr(iId, -1L),
                        contactId = c.longOr(iCid, -1L),
                        account = account,
                        isReadOnly = ro,
                    )
                }
            }
        }
        val ok = runCatching { read(base + "raw_contact_is_read_only", true) }.isSuccess
        if (!ok) {
            out.clear()
            runCatching { read(base, false) }
        }
        return out
    }

    private fun looksReadOnly(account: AccountKey): Boolean {
        val t = account.type.orEmpty().lowercase()
        return t.contains("sim") || t == "com.android.contacts.sim" || t == "com.android.contacts.sim2"
    }

    private data class GroupRow(
        val id: Long, val title: String, val accountName: String?, val accountType: String?,
        val dataSet: String?, val readOnly: Boolean, val systemId: String?, val notes: String?,
    )

    private fun loadGroupsRaw(): List<GroupRow> {
        val out = ArrayList<GroupRow>()
        val selection = "${Groups.DELETED}=0 AND ${Groups.AUTO_ADD}=0 AND ${Groups.FAVORITES}=0"
        val full = arrayOf(
            Groups._ID, Groups.TITLE, Groups.ACCOUNT_NAME, Groups.ACCOUNT_TYPE, Groups.DATA_SET,
            Groups.GROUP_IS_READ_ONLY, Groups.SYSTEM_ID, Groups.NOTES,
        )
        val fallback = arrayOf(Groups._ID, Groups.TITLE, Groups.ACCOUNT_NAME, Groups.ACCOUNT_TYPE, Groups.DATA_SET)
        fun read(projection: Array<String>, rich: Boolean) {
            resolver.query(Groups.CONTENT_URI, projection, selection, null, "${Groups.TITLE} COLLATE LOCALIZED ASC")?.use { c ->
                val iId = c.getColumnIndex(Groups._ID)
                val iTitle = c.getColumnIndex(Groups.TITLE)
                val iName = c.getColumnIndex(Groups.ACCOUNT_NAME)
                val iType = c.getColumnIndex(Groups.ACCOUNT_TYPE)
                val iSet = c.getColumnIndex(Groups.DATA_SET)
                val iRo = if (rich) c.getColumnIndex(Groups.GROUP_IS_READ_ONLY) else -1
                val iSys = if (rich) c.getColumnIndex(Groups.SYSTEM_ID) else -1
                val iNotes = if (rich) c.getColumnIndex(Groups.NOTES) else -1
                while (c.moveToNext()) {
                    val title = c.stringOr(iTitle).trim()
                    if (title.isEmpty()) continue
                    out += GroupRow(
                        id = c.longOr(iId, -1L),
                        title = title,
                        accountName = c.stringOr(iName).takeIf { it.isNotBlank() },
                        accountType = c.stringOr(iType).takeIf { it.isNotBlank() },
                        dataSet = c.stringOr(iSet).takeIf { it.isNotBlank() },
                        readOnly = if (iRo >= 0) c.intOr(iRo) == 1 else false,
                        systemId = if (iSys >= 0) c.stringOr(iSys).takeIf { it.isNotBlank() } else null,
                        notes = if (iNotes >= 0) c.stringOr(iNotes).takeIf { it.isNotBlank() } else null,
                    )
                }
            }
        }
        val ok = runCatching { read(full, true) }.isSuccess
        if (!ok) {
            out.clear()
            runCatching { read(fallback, false) }
        }
        return out.distinctBy { it.id }
    }

    private fun loadMemberships(rawById: Map<Long, RawContactInfo>): Map<Long, Set<Long>> {
        val out = HashMap<Long, MutableSet<Long>>()
        runCatching {
            resolver.query(
                Data.CONTENT_URI,
                arrayOf(Data.RAW_CONTACT_ID, GroupMembership.GROUP_ROW_ID),
                "${Data.MIMETYPE}=?",
                arrayOf(GroupMembership.CONTENT_ITEM_TYPE),
                null,
            )?.use { c ->
                val iRaw = c.getColumnIndex(Data.RAW_CONTACT_ID)
                val iGroup = c.getColumnIndex(GroupMembership.GROUP_ROW_ID)
                while (c.moveToNext()) {
                    val raw = c.longOr(iRaw, -1L)
                    val contact = rawById[raw]?.contactId ?: continue
                    val gid = c.stringOr(iGroup).toLongOrNull() ?: continue
                    out.getOrPut(gid) { LinkedHashSet() } += contact
                }
            }
        }
        return out
    }

    private fun loadFrequent(visible: List<ContactSummary>, allRaw: List<RawContactInfo>): List<ContactSummary> {
        val byId = visible.associateBy { it.id }
        val scores = LinkedHashMap<Long, Int>()
        runCatching {
            resolver.query(
                ContactsContract.Contacts.CONTENT_STREQUENT_URI,
                arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.TIMES_CONTACTED),
                null, null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val times = c.getInt(1)
                    if (times > 0 && id in byId) scores[id] = times
                }
            }
        }
        return scores.entries.sortedByDescending { it.value }.take(24).mapNotNull { byId[it.key] }
    }

    private fun contactIdForRaw(rawId: Long): Long? {
        return runCatching {
            resolver.query(
                RawContacts.CONTENT_URI, arrayOf(RawContacts.CONTACT_ID),
                "${RawContacts._ID}=?", arrayOf(rawId.toString()), null,
            )?.use { if (it.moveToFirst()) it.getLong(0) else null }
        }.getOrNull()
    }

    // ------------------------------------------------------------------ cursor

    private fun Cursor.stringOr(index: Int): String {
        if (index < 0) return ""
        return runCatching { if (isNull(index)) "" else getString(index) ?: "" }.getOrDefault("")
    }

    private fun Cursor.longOr(index: Int, fallback: Long = 0L): Long {
        if (index < 0) return fallback
        return runCatching { if (isNull(index)) fallback else getLong(index) }.getOrDefault(fallback)
    }

    private fun Cursor.intOr(index: Int, fallback: Int = 0): Int {
        if (index < 0) return fallback
        return runCatching { if (isNull(index)) fallback else getInt(index) }.getOrDefault(fallback)
    }
}

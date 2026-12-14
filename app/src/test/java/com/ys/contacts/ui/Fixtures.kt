package com.ys.contacts.ui

import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import com.ys.contacts.data.AccountKey
import com.ys.contacts.data.AddressBook
import com.ys.contacts.data.AddressField
import com.ys.contacts.data.AppSettings
import com.ys.contacts.data.ContactDetail
import com.ys.contacts.data.ContactSummary
import com.ys.contacts.data.EmailField
import com.ys.contacts.data.EventField
import com.ys.contacts.data.GroupInfo
import com.ys.contacts.data.NameField
import com.ys.contacts.data.NoteField
import com.ys.contacts.data.OrganizationField
import com.ys.contacts.data.PhoneField
import com.ys.contacts.data.RawContactInfo
import com.ys.contacts.data.RelationField
import com.ys.contacts.data.WebsiteField

object Fixtures {
    val device = AccountKey.Local
    val google = AccountKey("ada@gmail.com", "com.google")
    val exchange = AccountKey("ada@acme.example", "com.android.exchange")
    val whatsapp = AccountKey("WhatsApp", "com.whatsapp")

    private fun c(
        id: Long,
        name: String,
        phone: String?,
        email: String?,
        company: String?,
        starred: Boolean = false,
        accounts: Set<String> = setOf(device.stableKey),
    ) = ContactSummary(
        id = id,
        lookupKey = "lookup-$id",
        displayName = name,
        sortKey = name.lowercase(),
        photoUri = null,
        starred = starred,
        hasPhone = phone != null,
        phone = phone,
        email = email,
        company = company,
        accountKeys = accounts,
    )

    val contacts = listOf(
        c(1, "Ada Lovelace", "+44 20 7946 0958", "ada@example.org", "Analytical Engine Ltd", starred = true, accounts = setOf(device.stableKey, google.stableKey)),
        c(2, "Alan Turing", "+44 20 7946 0321", "alan@bletchley.example", "Bletchley Park", starred = true, accounts = setOf(google.stableKey)),
        c(3, "Grace Hopper", "+1 555 0142", "grace@navy.example", "US Navy", accounts = setOf(exchange.stableKey)),
        c(4, "Katherine Johnson", "+1 555 0177", "katherine@nasa.example", "NASA", starred = true),
        c(5, "Linus Torvalds", "+358 9 1234567", "linus@kernel.example", "Linux Foundation"),
        c(6, "Margaret Hamilton", "+1 555 0188", "margaret@mit.example", "MIT Instrumentation Lab", starred = true),
        c(7, "Tim Berners-Lee", "+44 1234 567890", "tim@w3.example", "W3C", accounts = setOf(google.stableKey)),
        c(8, "Radia Perlman", "+1 555 0199", "radia@network.example", "Dell EMC"),
        c(9, "Donald Knuth", null, "knuth@stanford.example", "Stanford University"),
        c(10, "Barbara Liskov", "+1 555 0110", "liskov@mit.example", "MIT", starred = true),
    )

    val favorites = contacts.filter { it.starred }
    val frequent = listOf(contacts[1], contacts[3], contacts[0])

    val groups = listOf(
        GroupInfo(100, "Work", device, 3),
        GroupInfo(101, "Friends", google, 2),
        GroupInfo(102, "Family", device, 0),
        GroupInfo(103, "Starred", exchange, 1, isReadOnly = true, systemId = "Starred"),
    )

    val book = AddressBook(
        contacts = contacts,
        favorites = favorites,
        frequent = frequent,
        groups = groups,
        groupMembers = mapOf(
            100L to setOf(1L, 3L, 5L),
            101L to setOf(2L, 7L),
            103L to setOf(3L),
        ),
        accounts = listOf(device, google, exchange),
        accountCounts = mapOf(
            device.stableKey to 7,
            google.stableKey to 4,
            exchange.stableKey to 1,
        ),
        loadedAt = 1L,
    )

    val settings = AppSettings(themeMode = 1, useSystemAccent = false, accentIndex = 0)

    val adaDetail = ContactDetail(
        id = 1,
        lookupKey = "lookup-1",
        displayName = "Ada Lovelace",
        photoUri = null,
        starred = true,
        sendToVoicemail = false,
        customRingtone = null,
        rawContacts = listOf(
            RawContactInfo(11, 1, device),
            RawContactInfo(12, 1, google),
        ),
        fields = listOf(
            NameField(rawContactId = 11, given = "Ada", family = "Lovelace"),
            PhoneField(dataId = 101, rawContactId = 11, number = "+44 20 7946 0958", type = Phone.TYPE_MOBILE, isPrimary = true, isSuperPrimary = true),
            PhoneField(dataId = 102, rawContactId = 11, number = "+44 20 7946 0000", type = Phone.TYPE_WORK),
            EmailField(dataId = 201, rawContactId = 11, address = "ada@example.org", type = Email.TYPE_WORK, isPrimary = true),
            EmailField(dataId = 202, rawContactId = 12, address = "ada@gmail.com", type = Email.TYPE_HOME),
            OrganizationField(dataId = 301, rawContactId = 11, company = "Analytical Engine Ltd", title = "Mathematician", department = "Research", type = orgType()),
            AddressField(dataId = 401, rawContactId = 11, street = "12 St James's Square", city = "London", region = "Greater London", postcode = "SW1Y 4LB", country = "United Kingdom", type = StructuredPostal.TYPE_WORK),
            EventField(dataId = 501, rawContactId = 11, startDate = "--12-10", type = Event.TYPE_BIRTHDAY),
            EventField(dataId = 502, rawContactId = 11, startDate = "1843-07-01", type = Event.TYPE_ANNIVERSARY),
            WebsiteField(dataId = 601, rawContactId = 11, url = "https://example.org/ada", type = Website.TYPE_WORK),
            NoteField(dataId = 701, rawContactId = 11, note = "Wrote the first published computer program."),
            RelationField(dataId = 801, rawContactId = 11, name = "Charles Babbage", type = Relation.TYPE_FRIEND),
        ),
        groupIds = setOf(100L, 101L),
        groupDataByGroup = mapOf(100L to listOf(9001L), 101L to listOf(9002L)),
    )

    /** Device + two WhatsApp profiles carrying the same two numbers, as WhatsApp leaves them. */
    val mergedDetail = ContactDetail(
        id = 2,
        lookupKey = "lookup-2",
        displayName = "Shuvo",
        photoUri = null,
        starred = false,
        rawContacts = listOf(
            RawContactInfo(21, 2, device),
            RawContactInfo(22, 2, whatsapp),
            RawContactInfo(23, 2, whatsapp),
        ),
        fields = listOf(
            NameField(rawContactId = 21, given = "Shuvo"),
            PhoneField(dataId = 1001, rawContactId = 21, number = "018-562-84271", type = Phone.TYPE_MOBILE, isPrimary = true, isSuperPrimary = true),
            PhoneField(dataId = 1002, rawContactId = 21, number = "013-163-04374", type = Phone.TYPE_MOBILE),
            PhoneField(dataId = 1011, rawContactId = 22, number = "+880 1856-284271", type = Phone.TYPE_OTHER),
            PhoneField(dataId = 1012, rawContactId = 22, number = "+880 1316-304374", type = Phone.TYPE_OTHER),
            PhoneField(dataId = 1021, rawContactId = 23, number = "+880 1856-284271", type = Phone.TYPE_OTHER),
            PhoneField(dataId = 1022, rawContactId = 23, number = "+880 1316-304374", type = Phone.TYPE_OTHER),
        ),
    )

    private fun orgType(): Int = android.provider.ContactsContract.CommonDataKinds.Organization.TYPE_WORK
}

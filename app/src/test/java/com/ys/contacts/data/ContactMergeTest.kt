package com.ys.contacts.data

import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactMergeTest {
    private val device = AccountKey.Local
    private val whatsapp = AccountKey("WhatsApp", "com.whatsapp")
    private val google = AccountKey("ada@gmail.com", "com.google")

    private fun detail(
        rawContacts: List<RawContactInfo>,
        fields: List<ContactField>,
    ) = ContactDetail(
        id = 1,
        lookupKey = "k",
        displayName = "Shuvo",
        photoUri = null,
        starred = false,
        rawContacts = rawContacts,
        fields = fields,
    )

    @Test
    fun sameNumberStoredInLinkedProfilesCollapsesToOnEntry() {
        val d = detail(
            rawContacts = listOf(
                RawContactInfo(1, 1, device),
                RawContactInfo(2, 1, whatsapp),
                RawContactInfo(3, 1, whatsapp),
            ),
            fields = listOf(
                PhoneField(dataId = 11, rawContactId = 1, number = "018-562-84271", type = Phone.TYPE_MOBILE, isPrimary = true, isSuperPrimary = true),
                PhoneField(dataId = 12, rawContactId = 1, number = "013-163-04374", type = Phone.TYPE_MOBILE),
                PhoneField(dataId = 21, rawContactId = 2, number = "+880 1856-284271", type = Phone.TYPE_OTHER),
                PhoneField(dataId = 31, rawContactId = 3, number = "+880 1316-304374", type = Phone.TYPE_OTHER),
            ),
        )
        val merged = ContactMerge.phones(d)
        assertEquals(2, merged.size)
        // Primary number first, local spelling kept, provider listed once each.
        assertEquals("018-562-84271", merged[0].value)
        assertEquals(listOf("Device", "WhatsApp"), merged[0].providers)
        assertEquals("013-163-04374", merged[1].value)
        assertEquals(listOf("Device", "WhatsApp"), merged[1].providers)
    }

    @Test
    fun collapsingKeepsBestTypeLabelAndPrimaryFlags() {
        val d = detail(
            rawContacts = listOf(RawContactInfo(1, 1, device), RawContactInfo(2, 1, google)),
            fields = listOf(
                PhoneField(dataId = 11, rawContactId = 1, number = "+44 20 7946 0958", type = Phone.TYPE_OTHER),
                PhoneField(dataId = 21, rawContactId = 2, number = "+442079460958", type = Phone.TYPE_MOBILE, isSuperPrimary = true),
            ),
        )
        val merged = ContactMerge.phones(d)
        assertEquals(1, merged.size)
        assertEquals(Phone.TYPE_MOBILE, merged[0].type)
        assertTrue(merged[0].isSuperPrimary)
        assertTrue(merged[0].isPrimary)
        assertEquals(listOf("Google", "Device"), merged[0].providers)
    }

    @Test
    fun differentNumbersAreNotCollapsed() {
        assertFalse(ContactMerge.samePhone("+880 1856-284271", "+880 1316-304374"))
        assertTrue(ContactMerge.samePhone("018-562-84271", "+880 1856-284271"))
        assertTrue(ContactMerge.samePhone("01856284271", "01856284271"))
        assertFalse(ContactMerge.samePhone("911", "112"))
    }

    @Test
    fun emailsCollapseCaseInsensitivelyWithProviders() {
        val d = detail(
            rawContacts = listOf(RawContactInfo(1, 1, device), RawContactInfo(2, 1, google)),
            fields = listOf(
                EmailField(dataId = 11, rawContactId = 1, address = "Ada@Example.org", type = Email.TYPE_WORK, isPrimary = true),
                EmailField(dataId = 21, rawContactId = 2, address = "ada@example.org", type = Email.TYPE_WORK),
                EmailField(dataId = 22, rawContactId = 2, address = "ada@gmail.com", type = Email.TYPE_HOME),
            ),
        )
        val merged = ContactMerge.emails(d)
        assertEquals(2, merged.size)
        assertEquals("Ada@Example.org", merged[0].value)
        assertEquals(listOf("Device", "Google"), merged[0].providers)
        assertEquals(listOf("Google"), merged[1].providers)
    }
}

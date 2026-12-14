package com.ys.contacts.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModelLogicTest {
    @Test
    fun accountKeyRoundTripsThroughStableKey() {
        val keys = listOf(
            AccountKey.Local,
            AccountKey("me@gmail.com", "com.google"),
            AccountKey("work", "com.android.exchange", "corp"),
            AccountKey("name|with|pipes", "com.example.type", "set"),
        )
        for (key in keys) {
            val parsed = AccountKey.parse(key.stableKey)
            assertEquals(key, parsed)
        }
        assertNull(AccountKey.parse(null))
        assertNull(AccountKey.parse("no-separator"))
    }

    @Test
    fun accountLabelsAreHumanReadable() {
        assertEquals("Device", AccountKey.Local.label())
        assertEquals("Google · me@gmail.com", AccountKey("me@gmail.com", "com.google").label())
        assertEquals("Exchange · work", AccountKey("work", "com.android.exchange").label())
        assertEquals("Google", AccountKey(null, "com.google").typeLabel())
        assertEquals("WhatsApp", AccountKey("WhatsApp", "com.whatsapp").typeLabel())
        assertEquals("WhatsApp", AccountKey("WhatsApp", "com.whatsapp").label())
    }

    @Test
    fun nameOrderingHonoursPreference() {
        val name = NameField(prefix = "Dr.", given = "Ada", middle = "A.", family = "Lovelace", suffix = "PhD")
        assertEquals("Dr. Ada A. Lovelace PhD", name.fullName(firstFirst = true))
        assertEquals("Lovelace PhD Dr. Ada A.", name.fullName(firstFirst = false))
        assertEquals("", NameField().fullName())
        assertEquals(true, NameField().isEmpty)
        assertEquals(false, NameField(given = "Ada").isEmpty)
    }

    @Test
    fun phoneNormalisationKeepsDigitsOnly() {
        assertEquals("8801711234567", SimRepository.normalizePhone("+880 1711-234567"))
        assertEquals("", SimRepository.normalizePhone("not a number"))
    }

    @Test
    fun protocolLabelsMapKnownAndCustom() {
        assertEquals("Skype", FieldLabels.protocolLabel(android.provider.ContactsContract.CommonDataKinds.Im.PROTOCOL_SKYPE))
        assertEquals("Matrix", FieldLabels.protocolLabel(android.provider.ContactsContract.CommonDataKinds.Im.PROTOCOL_CUSTOM, "Matrix"))
        assertEquals("Custom", FieldLabels.protocolLabel(android.provider.ContactsContract.CommonDataKinds.Im.PROTOCOL_CUSTOM, ""))
    }

    @Test
    fun draftEmptinessChecksAllFieldKinds() {
        val empty = ContactDraft(null, AccountKey.Local, name = null)
        assertEquals(true, empty.isEmpty)
        assertEquals(false, empty.copy(phones = listOf(PhoneField(number = "123"))).isEmpty)
        assertEquals(false, empty.copy(nicknames = listOf(NicknameField(name = "Ace"))).isEmpty)
        assertEquals(false, empty.copy(name = NameField(given = "Ada")).isEmpty)
        // Blank rows alone do not make a contact saveable.
        assertEquals(true, empty.copy(phones = listOf(PhoneField(number = "   "))).isEmpty)
    }
}

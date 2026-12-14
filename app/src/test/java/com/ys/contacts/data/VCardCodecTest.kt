package com.ys.contacts.data

import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Im
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class VCardCodecTest {

    private fun sampleDetail(): ContactDetail = ContactDetail(
        id = 7,
        lookupKey = "0r7-abc",
        displayName = "Ada Lovelace",
        photoUri = null,
        starred = true,
        rawContacts = listOf(RawContactInfo(1, 7, AccountKey.Local)),
        fields = listOf(
            NameField(given = "Ada", family = "Lovelace", prefix = "Countess", middle = "Augusta", suffix = "Jr."),
            PhoneField(number = "+44 20 7946 0958", type = Phone.TYPE_MOBILE, isPrimary = true),
            PhoneField(number = "+44 20 7946 0000", type = Phone.TYPE_WORK),
            EmailField(address = "ada@example.org", type = Email.TYPE_WORK, isPrimary = true),
            OrganizationField(company = "Analytical Engine Ltd", title = "Mathematician", department = "Research"),
            AddressField(street = "12 St James's Square", city = "London", region = "Greater London", postcode = "SW1Y 4LB", country = "United Kingdom", type = StructuredPostal.TYPE_WORK),
            EventField(startDate = "--12-10", type = Event.TYPE_BIRTHDAY),
            EventField(startDate = "1843-07-01", type = Event.TYPE_ANNIVERSARY),
            WebsiteField(url = "https://example.org/ada?x=1&y=2", type = Website.TYPE_WORK),
            ImField(handle = "ada@jabber.example", protocol = Im.PROTOCOL_JABBER, type = Im.TYPE_WORK),
            NoteField(note = "Line one\nLine two; with, punctuation\\ and slash"),
            RelationField(name = "Charles Babbage", type = Relation.TYPE_FRIEND),
            NicknameField(name = "Enchantress of Numbers"),
        ),
        groupIds = setOf(10L, 11L),
    )

    @Test
    fun roundTripKeepsEveryField() {
        val detail = sampleDetail()
        val photo = byteArrayOf(1, 2, 3, 4, 5, 127, -1, -128)
        val text = VCardCodec.encode(detail, mapOf(10L to "Work", 11L to "Friends"), photo)
        assertTrue(text.startsWith("BEGIN:VCARD\r\nVERSION:3.0\r\n"))
        assertTrue(text.contains("\r\nEND:VCARD\r\n"))

        val entries = VCardCodec.decode(text)
        assertEquals(1, entries.size)
        val e = entries.single()
        assertEquals("Ada Lovelace", e.displayName)
        assertEquals("Ada", e.name?.given)
        assertEquals("Lovelace", e.name?.family)
        assertEquals("Countess", e.name?.prefix)
        assertEquals("Augusta", e.name?.middle)
        assertEquals("Jr.", e.name?.suffix)
        assertEquals(listOf("+44 20 7946 0958", "+44 20 7946 0000"), e.phones.map { it.number })
        assertEquals(Phone.TYPE_MOBILE, e.phones[0].type)
        assertTrue(e.phones[0].isPrimary)
        assertEquals("ada@example.org", e.emails.single().address)
        assertEquals(Email.TYPE_WORK, e.emails.single().type)
        assertEquals("Analytical Engine Ltd", e.organizations.single().company)
        assertEquals("Mathematician", e.organizations.single().title)
        assertEquals("Research", e.organizations.single().department)
        val adr = e.addresses.single()
        assertEquals("12 St James's Square", adr.street)
        assertEquals("London", adr.city)
        assertEquals("Greater London", adr.region)
        assertEquals("SW1Y 4LB", adr.postcode)
        assertEquals("United Kingdom", adr.country)
        assertEquals(StructuredPostal.TYPE_WORK, adr.type)
        assertEquals("--12-10", e.events.first { it.type == Event.TYPE_BIRTHDAY }.startDate)
        assertEquals("1843-07-01", e.events.first { it.type == Event.TYPE_ANNIVERSARY }.startDate)
        assertEquals("https://example.org/ada?x=1&y=2", e.websites.single().url)
        assertEquals("ada@jabber.example", e.ims.single().handle)
        assertEquals(Im.PROTOCOL_JABBER, e.ims.single().protocol)
        assertEquals("Line one\nLine two; with, punctuation\\ and slash", e.notes.single().note)
        assertEquals("Charles Babbage", e.relations.single().name)
        assertEquals(Relation.TYPE_FRIEND, e.relations.single().type)
        assertEquals("Enchantress of Numbers", e.nicknames.single().name)
        assertEquals(setOf("Work", "Friends"), e.groupTitles.toSet())
        assertArrayEquals(photo, e.photoBytes)
    }

    @Test
    fun decodesV21QuotedPrintableFoldedCard() {
        val vcard = buildString {
            append("BEGIN:VCARD\r\n")
            append("VERSION:2.1\r\n")
            append("N;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:=D0=9F=D1=83=D1=88=D0=BA=D0=B8=D0=BD;=D0=90=D0=BB=D0=B5=D0=BA=D1=81=D0=B0=D0=BD=D0=B4\r\n")
            append(" =D1=80\r\n")
            append("FN;CHARSET=UTF-8;ENCODING=QUOTED-PRINTABLE:=D0=90=D0=BB=D0=B5=D0=BA=D1=81=D0=B0=D0=BD=D0=B4=D1=80 =D0=9F=D1=83=D1=88=D0=BA=D0=B8=D0=BD\r\n")
            append("TEL;CELL;PREF:+7 495 123-45-67\r\n")
            append("EMAIL;INTERNET:pushkin@example.ru\r\n")
            append("NOTE;QUOTED-PRINTABLE:line one=0D=0Aline two with =\r\n")
            append(" continuation\r\n")
            append("PHOTO;ENCODING=BASE64;JPEG:\r\n")
            append(" /9j/4AAQSkZJRg==\r\n")
            append("END:VCARD\r\n")
        }
        val entries = VCardCodec.decode(vcard)
        assertEquals(1, entries.size)
        val e = entries.single()
        assertEquals("Александр Пушкин", e.displayName)
        assertEquals("Александр", e.name?.given)
        assertEquals("Пушкин", e.name?.family)
        assertEquals("+7 495 123-45-67", e.phones.single().number)
        assertEquals(Phone.TYPE_MOBILE, e.phones.single().type)
        assertTrue(e.phones.single().isPrimary)
        assertEquals("line one\nline two with continuation", e.notes.single().note)
        assertNotNull(e.photoBytes)
        assertEquals(10, e.photoBytes!!.size)
    }

    @Test
    fun decodesV30WithPhotoAndDates() {
        val photo = byteArrayOf(9, 8, 7, 6)
        val b64 = Base64.getEncoder().encodeToString(photo)
        val vcard = """
            BEGIN:VCARD
            VERSION:3.0
            N:Doe;Jane;;;
            FN:Jane Doe
            BDAY:1990-05-17
            TEL;TYPE=WORK,VOICE:+1 555 0100
            TEL;TYPE=HOME:+1 555 0101
            EMAIL;TYPE=HOME,INTERNET:jane@example.com
            ADR;TYPE=HOME:;;42 Main St;Springfield;IL;62701;USA
            ORG:Acme Corp;Engineering
            TITLE:Lead Engineer
            CATEGORIES:Friends,Work
            X-ANDROID-CUSTOM:vnd.android.cursor.item/relation;Bob;3;
            PHOTO;ENCODING=b;TYPE=JPEG:$b64
            END:VCARD
        """.trimIndent().replace("\n", "\r\n")
        val e = VCardCodec.decode(vcard).single()
        assertEquals("Jane Doe", e.displayName)
        assertEquals("1990-05-17", e.events.single().startDate)
        assertEquals(2, e.phones.size)
        assertEquals(Phone.TYPE_WORK, e.phones[0].type)
        assertEquals(Phone.TYPE_HOME, e.phones[1].type)
        assertEquals("42 Main St", e.addresses.single().street)
        assertEquals("Springfield", e.addresses.single().city)
        assertEquals("Acme Corp", e.organizations.single().company)
        assertEquals("Engineering", e.organizations.single().department)
        assertEquals("Lead Engineer", e.organizations.single().title)
        assertEquals(listOf("Friends", "Work"), e.groupTitles)
        assertEquals("Bob", e.relations.single().name)
        assertArrayEquals(photo, e.photoBytes)
    }

    @Test
    fun multipleCardsAndGarbageAreHandled() {
        val text = "garbage\nBEGIN:VCARD\nVERSION:3.0\nFN:First Person\nEND:VCARD\n" +
            "BEGIN:VCARD\nVERSION:3.0\nN:Only;Last\nEND:VCARD\nEND:VCARD\n"
        val entries = VCardCodec.decode(text)
        assertEquals(2, entries.size)
        assertEquals("First Person", entries[0].displayName)
        assertEquals("Last Only", entries[1].displayName)
        assertEquals("Last", entries[1].name?.given)
        assertEquals("Only", entries[1].name?.family)
    }

    @Test
    fun longNotesFoldAtSeventyFiveOctets() {
        val detail = ContactDetail(
            id = 1,
            lookupKey = "x",
            displayName = "Fold Test",
            photoUri = null,
            starred = false,
            fields = listOf(NoteField(note = "x".repeat(300))),
        )
        val encoded = VCardCodec.encode(detail)
        val lines = encoded.split("\r\n")
        val bodyLines = lines.filter { it.startsWith("NOTE:") || it.startsWith(" ") }
        assertTrue(bodyLines.size > 1)
        for (l in lines) assertTrue("Line too long: ${l.length}", l.length <= 75)
        val decoded = VCardCodec.decode(encoded).single()
        assertEquals("x".repeat(300), decoded.notes.single().note)
    }

    @Test
    fun escapedCommasAndSemicolonsSurvive() {
        val detail = ContactDetail(
            id = 2,
            lookupKey = "y",
            displayName = "Smith, John; Jr.",
            photoUri = null,
            starred = false,
            fields = listOf(
                NameField(given = "John; Jr.", family = "Smith, Sr."),
                OrganizationField(company = "A, B; C"),
                AddressField(street = "1;2,3"),
            ),
        )
        val e = VCardCodec.decode(VCardCodec.encode(detail)).single()
        assertEquals("Smith, John; Jr.", e.displayName)
        assertEquals("John; Jr.", e.name?.given)
        assertEquals("Smith, Sr.", e.name?.family)
        assertEquals("A, B; C", e.organizations.single().company)
        assertEquals("1;2,3", e.addresses.single().street)
    }


    @Test
    fun deduplicatesNumbersAcrossLinkedRawContacts() {
        val local = RawContactInfo(1, 7, AccountKey.Local)
        val whatsapp = RawContactInfo(2, 7, AccountKey("+8801711234567", "com.whatsapp"))
        val detail = ContactDetail(
            id = 7,
            lookupKey = "linked",
            displayName = "Abu Bakar",
            photoUri = null,
            starred = false,
            rawContacts = listOf(local, whatsapp),
            fields = listOf(
                NameField(rawContactId = 1, given = "Abu", family = "Bakar"),
                NameField(rawContactId = 2, given = "Abu", family = "Bakar"),
                PhoneField(rawContactId = 1, number = "01711234567", type = Phone.TYPE_MOBILE, isPrimary = true),
                PhoneField(rawContactId = 2, number = "+8801711234567", type = Phone.TYPE_MOBILE, isSuperPrimary = true),
                PhoneField(rawContactId = 1, number = "+880 1711-234567", type = Phone.TYPE_WORK),
                EmailField(rawContactId = 1, address = "Abu@Example.com", type = Email.TYPE_WORK),
                EmailField(rawContactId = 2, address = "abu@example.com", type = Email.TYPE_HOME, isPrimary = true),
                OrganizationField(rawContactId = 1, company = "Acme Ltd", title = "Engineer"),
                OrganizationField(rawContactId = 2, company = "Acme Ltd"),
                NoteField(rawContactId = 1, note = "Same note"),
                NoteField(rawContactId = 2, note = "Same  note"),
                RelationField(rawContactId = 1, name = "Rahim", type = Relation.TYPE_FRIEND),
                RelationField(rawContactId = 2, name = "Rahim", type = Relation.TYPE_FRIEND),
            ),
        )
        val text = VCardCodec.encode(detail)
        assertEquals(1, Regex("(?m)^TEL[;:]").findAll(text).count())
        assertEquals(1, Regex("(?m)^EMAIL[;:]").findAll(text).count())
        assertEquals(1, Regex("(?m)^ORG:").findAll(text).count())
        assertEquals(1, Regex("(?m)^NOTE:").findAll(text).count())
        assertEquals(1, Regex("(?m)^X-ANDROID-CUSTOM:").findAll(text).count())
        // The super-primary row wins the duplicate-number tie.
        assertTrue(text.contains("TEL;TYPE=CELL,PREF:+8801711234567"))
        val e = VCardCodec.decode(text).single()
        assertEquals(1, e.phones.size)
        assertEquals("+8801711234567", e.phones.single().number)
        assertEquals(1, e.emails.size)
        assertEquals("abu@example.com", e.emails.single().address)
        assertEquals("Acme Ltd", e.organizations.single().company)
        assertEquals("Engineer", e.organizations.single().title)
        assertEquals("Rahim", e.relations.single().name)
    }

    @Test
    fun decodesVCard4UriValuesDataPhotoAndPhoneticNames() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3)
        val b64 = Base64.getEncoder().encodeToString(png)
        val vcard = """
            BEGIN:VCARD
            VERSION:4.0
            N:Yamada;Taro;;;
            FN:Taro Yamada
            X-PHONETIC-FIRST-NAME:タロウ
            X-PHONETIC-LAST-NAME:ヤマダ
            NICKNAME:Taro,Taro
            TEL;TYPE=cell;VALUE=uri:tel:+81 90 1234 5678
            TEL;TYPE=cell:+819012345678
            EMAIL;TYPE=work:mailto:taro@example.jp
            PHOTO:data:image/png;base64,$b64
            END:VCARD
        """.trimIndent().replace("\n", "\r\n")
        val e = VCardCodec.decode(vcard).single()
        assertEquals("Taro Yamada", e.displayName)
        assertEquals("タロウ", e.name?.phoneticGiven)
        assertEquals("ヤマダ", e.name?.phoneticFamily)
        assertEquals(1, e.phones.size)
        assertEquals("+81 90 1234 5678", e.phones.single().number)
        assertEquals(1, e.emails.size)
        assertEquals("taro@example.jp", e.emails.single().address)
        assertEquals(1, e.nicknames.size)
        assertEquals("Taro", e.nicknames.single().name)
        assertArrayEquals(png, e.photoBytes)
    }

    @Test
    fun aospSampleCardsDecode() {
        val v21 = "BEGIN:VCARD\r\nN:test\r\nEND:VCARD"
        val e21 = VCardCodec.decode(v21).single()
        assertEquals("test", e21.name?.family)
        assertEquals("test", e21.displayName)

        val v30 = "BEGIN:VCARD\r\nVERSION:3.0\r\nFN:And Roid\r\nN:And;Roid;;;\r\n" +
            "ORG:Open;Handset; Alliance\r\nSORT-STRING:android\r\n" +
            "TEL;TYPE=PREF;TYPE=VOICE:0300000000\r\nCLASS:PUBLIC\r\n" +
            "X-GNO:0\r\nX-GN:group0\r\nX-REDUCTION:0\r\nREV:20081031T065854Z\r\nEND:VCARD"
        val e30 = VCardCodec.decode(v30).single()
        assertEquals("And Roid", e30.displayName)
        assertEquals("Roid", e30.name?.given)
        assertEquals("And", e30.name?.family)
        assertEquals("Open", e30.organizations.single().company)
        assertEquals("0300000000", e30.phones.single().number)
        assertTrue(e30.phones.single().isPrimary)
    }

    @Test
    fun emptyOrInvalidTextReturnsNoEntries() {
        assertTrue(VCardCodec.decode("").isEmpty())
        assertTrue(VCardCodec.decode("not a vcard at all").isEmpty())
        assertTrue(VCardCodec.decode("BEGIN:VCARD\nVERSION:3.0\nFN:Never Closed\n").isEmpty())
    }
}

package com.ys.contacts.data

import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Im
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.Base64
import java.util.Locale

/**
 * vCard 2.1 / 3.0 reader and writer. It covers the properties ContactsContract
 * can store: structured name, phones, emails, addresses, organisation, events,
 * websites, IM, notes, relations, categories and photo.
 *
 * The codec is deliberately plain Kotlin so it can be unit-tested on the JVM
 * without an Android runtime.
 */
object VCardCodec {
    private const val CRLF = "\r\n"

    // ------------------------------------------------------------------ write

    fun encode(detail: ContactDetail, groupTitles: Map<Long, String> = emptyMap(), photoBytes: ByteArray? = null): String {
        val sb = StringBuilder()
        fun line(value: String) {
            sb.append(fold(value)).append(CRLF)
        }
        val name = detail.fields.filterIsInstance<NameField>().firstOrNull { !it.isEmpty } ?: detail.name
        // A linked contact often stores the same number/email in several raw
        // contacts (Device + WhatsApp + Google). AOSP exports one aggregated
        // vCard per contact, so collapse duplicate rows before writing.
        val phones = dedupeByKey(
            detail.phones.filter { it.number.isNotBlank() },
            { phoneKey(it.number) },
            { priority(it.isSuperPrimary, it.isPrimary) },
        )
        val emails = dedupeByKey(
            detail.emails.filter { it.address.isNotBlank() },
            { it.address.trim().lowercase(Locale.ROOT) },
            { priority(it.isSuperPrimary, it.isPrimary) },
        )
        val organizations = mergeOrganizations(detail.organizations)
        val addresses = dedupeByKey(
            detail.addresses.filter { it.oneLine().isNotBlank() },
            { addressKey(it) },
        )
        val events = dedupeByKey(
            detail.events.filter { it.startDate.isNotBlank() },
            { "${it.type}|${it.startDate.trim().lowercase(Locale.ROOT)}" },
        )
        val websites = dedupeByKey(
            detail.websites.filter { it.url.isNotBlank() },
            { it.url.trim().trimEnd('/').lowercase(Locale.ROOT) },
        )
        val ims = dedupeByKey(
            detail.ims.filter { it.handle.isNotBlank() },
            { "${it.protocol}|${it.customProtocol.trim().lowercase(Locale.ROOT)}|${it.handle.trim().lowercase(Locale.ROOT)}" },
        )
        val notes = dedupeByKey(
            detail.notes.filter { it.note.isNotBlank() },
            { it.note.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT) },
        )
        val relations = dedupeByKey(
            detail.relations.filter { it.name.isNotBlank() },
            { "${it.type}|${it.name.trim().lowercase(Locale.ROOT)}" },
        )
        val nicknames = detail.nicknames.map { it.name.trim() }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }

        line("BEGIN:VCARD")
        line("VERSION:3.0")
        if (name != null) {
            line(
                "N:" + listOf(name.family, name.given, name.middle, name.prefix, name.suffix)
                    .joinToString(";") { escape(it) }
            )
        }
        line("FN:" + escape(detail.displayName.ifBlank { name?.fullName().orEmpty() }))
        if (name != null) {
            if (name.phoneticGiven.isNotBlank()) line("X-PHONETIC-FIRST-NAME:" + escape(name.phoneticGiven))
            if (name.phoneticMiddle.isNotBlank()) line("X-PHONETIC-MIDDLE-NAME:" + escape(name.phoneticMiddle))
            if (name.phoneticFamily.isNotBlank()) line("X-PHONETIC-LAST-NAME:" + escape(name.phoneticFamily))
        }
        if (nicknames.isNotEmpty()) line("NICKNAME:" + nicknames.joinToString(",") { escape(it) })
        if (photoBytes != null && photoBytes.isNotEmpty()) {
            val b64 = Base64.getEncoder().encodeToString(photoBytes)
            line("PHOTO;ENCODING=b;TYPE=${imageType(photoBytes)}:" + b64)
        }
        for (org in organizations) {
            if (org.company.isNotBlank() || org.department.isNotBlank()) {
                line("ORG:" + listOf(org.company, org.department).joinToString(";") { escape(it) })
            }
            if (org.title.isNotBlank()) line("TITLE:" + escape(org.title))
        }
        for (p in phones) {
            val types = buildList {
                add(
                    when (p.type) {
                        Phone.TYPE_MOBILE -> "CELL"
                        Phone.TYPE_HOME -> "HOME"
                        Phone.TYPE_WORK -> "WORK"
                        Phone.TYPE_FAX_HOME, Phone.TYPE_FAX_WORK -> "FAX"
                        Phone.TYPE_PAGER -> "PAGER"
                        else -> "VOICE"
                    }
                )
                if (p.isPrimary || p.isSuperPrimary) add("PREF")
            }.joinToString(",")
            line("TEL;TYPE=$types:" + escape(p.number))
        }
        for (e in emails) {
            val type = when (e.type) {
                Email.TYPE_HOME -> "HOME"
                Email.TYPE_WORK -> "WORK"
                Email.TYPE_MOBILE -> "CELL"
                else -> "INTERNET"
            }
            line("EMAIL;TYPE=INTERNET,$type:" + escape(e.address))
        }
        for (a in addresses) {
            val type = when (a.type) {
                StructuredPostal.TYPE_HOME -> "HOME"
                StructuredPostal.TYPE_WORK -> "WORK"
                else -> "OTHER"
            }
            line(
                "ADR;TYPE=$type:;;" + listOf(a.street, a.city, a.region, a.postcode, a.country)
                    .joinToString(";") { escape(it) }
            )
        }
        for (ev in events) {
            when (ev.type) {
                Event.TYPE_BIRTHDAY -> line("BDAY:" + ev.startDate.trim())
                Event.TYPE_ANNIVERSARY -> line("ANNIVERSARY:" + ev.startDate.trim())
                else -> line("X-YS-EVENT;TYPE=${ev.type};LABEL=${escapeParam(ev.label)}:" + escape(ev.startDate.trim()))
            }
        }
        for (w in websites) {
            val type = when (w.type) {
                Website.TYPE_HOME -> "HOME"
                Website.TYPE_WORK -> "WORK"
                else -> "OTHER"
            }
            line("URL;TYPE=$type:" + escape(w.url))
        }
        for (im in ims) {
            line("IMPP;X-SERVICE-TYPE=${escapeParam(FieldLabels.protocolLabel(im.protocol, im.customProtocol))}:" + escape(im.handle))
        }
        for (n in notes) line("NOTE:" + escape(n.note))
        for (r in relations) {
            // AOSP reads relations back from X-ANDROID-CUSTOM.
            val relName = r.name.replace(";", " ").replace("\n", " ").replace("\r", " ").trim()
            line("X-ANDROID-CUSTOM:vnd.android.cursor.item/relation;$relName;${r.type};${escapeParam(r.label)}")
        }
        val categories = detail.groupIds.mapNotNull { groupTitles[it]?.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
        if (categories.isNotEmpty()) line("CATEGORIES:" + categories.joinToString(",") { escape(it) })
        line("END:VCARD")
        return sb.toString()
    }

    private fun priority(superPrimary: Boolean, primary: Boolean): Int =
        (if (superPrimary) 4 else 0) + (if (primary) 2 else 0) + 1

    private fun phoneKey(number: String): String {
        var digits = number.filter { it.isDigit() }.trimStart('0')
        if (digits.isEmpty()) return number.trim().lowercase(Locale.ROOT)
        // Collapse local and E.164 spellings of the same subscriber number:
        // +8801711234567, 8801711234567 and 01711234567 all key on 1711234567.
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    private fun addressKey(a: AddressField): String =
        listOf(a.street, a.city, a.region, a.postcode, a.country)
            .joinToString("|") { it.trim().lowercase(Locale.ROOT) }

    private fun imageType(bytes: ByteArray): String = when {
        bytes.size >= 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte() -> "JPEG"
        bytes.size >= 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() -> "PNG"
        bytes.size >= 12 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte() -> "WEBP"
        else -> "JPEG"
    }

    private fun <T> dedupeByKey(items: List<T>, key: (T) -> String, rank: (T) -> Int = { 0 }): List<T> {
        val order = ArrayList<String>()
        val byKey = HashMap<String, T>()
        for (item in items) {
            val k = key(item)
            if (k.isBlank()) continue
            val existing = byKey[k]
            if (existing == null) {
                order += k
                byKey[k] = item
            } else if (rank(item) > rank(existing)) {
                byKey[k] = item
            }
        }
        return order.mapNotNull { byKey[it] }
    }

    private fun mergeOrganizations(items: List<OrganizationField>): List<OrganizationField> {
        val out = LinkedHashMap<String, OrganizationField>()
        for (o in items) {
            if (o.company.isBlank() && o.title.isBlank() && o.department.isBlank()) continue
            val key = (o.company.trim().ifBlank { o.title.trim() }).lowercase(Locale.ROOT)
            val prev = out[key]
            out[key] = if (prev == null) o else prev.copy(
                company = prev.company.ifBlank { o.company },
                title = prev.title.ifBlank { o.title },
                department = prev.department.ifBlank { o.department },
                label = prev.label.ifBlank { o.label },
            )
        }
        return out.values.toList()
    }

    private fun fold(line: String): String {
        if (line.length <= 75) return line
        val sb = StringBuilder()
        var i = 0
        var first = true
        while (i < line.length) {
            val room = if (first) 75 else 74
            val end = minOf(line.length, i + room)
            if (!first) sb.append(CRLF).append(' ')
            sb.append(line, i, end)
            i = end
            first = false
        }
        return sb.toString()
    }

    private fun escape(value: String): String = buildString {
        for (ch in value.replace("\r\n", "\n").replace('\r', '\n')) {
            when (ch) {
                '\\' -> append("\\\\")
                ';' -> append("\\;")
                ',' -> append("\\,")
                '\n' -> append("\\n")
                else -> append(ch)
            }
        }
    }

    private fun escapeParam(value: String): String = value.replace(";", " ").replace(":", " ").replace(",", " ")

    private fun relationVCardType(type: Int, label: String): String = when (type) {
        Relation.TYPE_ASSISTANT -> "assistant"
        Relation.TYPE_BROTHER -> "brother"
        Relation.TYPE_CHILD -> "child"
        Relation.TYPE_DOMESTIC_PARTNER -> "domestic-partner"
        Relation.TYPE_FATHER -> "father"
        Relation.TYPE_FRIEND -> "friend"
        Relation.TYPE_MANAGER -> "manager"
        Relation.TYPE_MOTHER -> "mother"
        Relation.TYPE_PARENT -> "parent"
        Relation.TYPE_PARTNER -> "partner"
        Relation.TYPE_REFERRED_BY -> "referred-by"
        Relation.TYPE_RELATIVE -> "relative"
        Relation.TYPE_SISTER -> "sister"
        Relation.TYPE_SPOUSE -> "spouse"
        else -> label.ifBlank { "other" }.lowercase().replace(" ", "-")
    }

    // ------------------------------------------------------------------- read

    fun decode(text: String): List<VCardEntry> {
        val entries = ArrayList<VCardEntry>()
        var current: VCardBuilder? = null
        for (line in unfold(text)) {
            if (line.isBlank()) continue
            val colon = findUnquoted(line, ':')
            if (colon <= 0) continue
            val header = line.substring(0, colon)
            val rawValue = line.substring(colon + 1)
            val parts = splitUnquoted(header, ';')
            val rawName = parts.firstOrNull().orEmpty().trim()
            val name = rawName.substringAfterLast('.').uppercase(Locale.ROOT)
            val params = parseParams(parts.drop(1))
            when (name) {
                "BEGIN" -> if (rawValue.trim().equals("VCARD", ignoreCase = true)) current = VCardBuilder()
                "END" -> {
                    val b = current
                    if (b != null && rawValue.trim().equals("VCARD", ignoreCase = true)) {
                        entries += b.build()
                        current = null
                    }
                }
                else -> current?.accept(name, params, rawValue)
            }
        }
        return entries
    }

    /** Unfolds RFC folding and quoted-printable soft line breaks. */
    private fun unfold(text: String): List<String> {
        val raw = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = ArrayList<String>(raw.size)
        var i = 0
        while (i < raw.size) {
            var line = raw[i]
            i++
            if (line.contains("QUOTED-PRINTABLE", ignoreCase = true)) {
                // vCard 2.1 wraps long quoted-printable values with a trailing
                // '=' and continues on the next physical line.
                while (line.endsWith("=") && i < raw.size) {
                    line = line.dropLast(1)
                    var next = raw[i]
                    i++
                    if (next.startsWith(" ") || next.startsWith("\t")) next = next.substring(1)
                    line += next
                    while (i < raw.size && (raw[i].startsWith(" ") || raw[i].startsWith("\t"))) {
                        line += raw[i].substring(1)
                        i++
                    }
                }
            }
            // Ordinary RFC 2426 folding: continuation lines start with whitespace.
            while (i < raw.size && (raw[i].startsWith(" ") || raw[i].startsWith("\t"))) {
                line += raw[i].substring(1)
                i++
            }
            out += line
        }
        return out
    }

    private fun findUnquoted(s: String, ch: Char): Int {
        var quoted = false
        for (i in s.indices) {
            val c = s[i]
            if (c == '"') quoted = !quoted
            else if (c == ch && !quoted) return i
        }
        return -1
    }

    private fun splitUnquoted(s: String, separator: Char): List<String> {
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var quoted = false
        for (c in s) {
            when {
                c == '"' -> { quoted = !quoted; cur.append(c) }
                c == separator && !quoted -> { out += cur.toString(); cur.clear() }
                else -> cur.append(c)
            }
        }
        out += cur.toString()
        return out
    }

    private fun parseParams(tokens: List<String>): Map<String, List<String>> {
        val out = HashMap<String, MutableList<String>>()
        for (token in tokens) {
            val t = token.trim()
            if (t.isEmpty()) continue
            val eq = t.indexOf('=')
            if (eq < 0) {
                out.getOrPut("TYPE") { ArrayList() } += unquote(t)
            } else {
                val key = t.substring(0, eq).trim().uppercase(Locale.ROOT)
                val values = splitUnquoted(t.substring(eq + 1), ',').map { unquote(it.trim()) }
                out.getOrPut(key) { ArrayList() }.addAll(values)
            }
        }
        return out
    }

    private fun unquote(s: String): String =
        if (s.length >= 2 && s.startsWith("\"") && s.endsWith("\"")) s.substring(1, s.length - 1) else s

    private fun param(params: Map<String, List<String>>, key: String): String? =
        params[key]?.firstOrNull()?.takeIf { it.isNotBlank() }

    private fun paramTypes(params: Map<String, List<String>>): List<String> =
        params["TYPE"].orEmpty().flatMap { it.split(',') }.map { it.trim().uppercase(Locale.ROOT) }.filter { it.isNotEmpty() }

    private class VCardBuilder {
        var displayName: String = ""
        var name: NameField? = null
        var phoneticGiven: String = ""
        var phoneticMiddle: String = ""
        var phoneticFamily: String = ""
        val nicknames = ArrayList<String>()
        var photo: ByteArray? = null
        val phones = ArrayList<PhoneField>()
        val emails = ArrayList<EmailField>()
        val orgs = ArrayList<OrganizationField>()
        val addresses = ArrayList<AddressField>()
        val events = ArrayList<EventField>()
        val websites = ArrayList<WebsiteField>()
        val ims = ArrayList<ImField>()
        val notes = ArrayList<NoteField>()
        val relations = ArrayList<RelationField>()
        val groups = ArrayList<String>()
        private var pendingTitle: String? = null

        fun accept(prop: String, params: Map<String, List<String>>, rawValue: String) {
            val encoding = param(params, "ENCODING")?.uppercase(Locale.ROOT)
            val charset = runCatching { Charset.forName(param(params, "CHARSET") ?: "UTF-8") }.getOrDefault(Charsets.UTF_8)
            val bareTokens = params.values.flatten().map { it.uppercase(Locale.ROOT) }
            val isQp = encoding == "QUOTED-PRINTABLE" || "QUOTED-PRINTABLE" in bareTokens
            val isB64 = encoding == "B" || encoding == "BASE64" || "BASE64" in bareTokens || "B" in bareTokens
            fun decodedPart(part: String): String = if (isQp) decodeQuotedPrintable(part, charset) else unescape(part)
            val text = decodedPart(rawValue)
            val types = paramTypes(params)
            when (prop) {
                "FN" -> displayName = text.trim()
                "N" -> {
                    val p = splitUnescaped(rawValue, ';')
                    name = NameField(
                        family = decodedPart(p.getOrElse(0) { "" }).trim(),
                        given = decodedPart(p.getOrElse(1) { "" }).trim(),
                        middle = decodedPart(p.getOrElse(2) { "" }).trim(),
                        prefix = decodedPart(p.getOrElse(3) { "" }).trim(),
                        suffix = decodedPart(p.getOrElse(4) { "" }).trim(),
                    )
                }
                "NICKNAME" -> splitUnescaped(rawValue, ',').map { decodedPart(it).trim() }
                    .filter { it.isNotEmpty() }.forEach { nicknames += it }
                "X-PHONETIC-FIRST-NAME", "X-PHONETIC-GIVEN-NAME" -> phoneticGiven = text.trim()
                "X-PHONETIC-MIDDLE-NAME" -> phoneticMiddle = text.trim()
                "X-PHONETIC-LAST-NAME", "X-PHONETIC-FAMILY-NAME" -> phoneticFamily = text.trim()
                "PHOTO" -> {
                    val dataUri = rawValue.trim().takeIf { it.startsWith("data:", ignoreCase = true) }
                    val payload = if (dataUri != null) {
                        if (!dataUri.substringBefore(',').contains("base64", ignoreCase = true)) null
                        else dataUri.substringAfter(',', "")
                    } else if (isB64) rawValue else null
                    if (payload != null) {
                        val clean = payload.filter { !it.isWhitespace() }
                        val bytes = runCatching { Base64.getDecoder().decode(clean) }.getOrNull()
                        if (bytes != null && bytes.size in 1..(3 * 1024 * 1024)) photo = bytes
                    }
                }
                "BDAY" -> parseDate(text)?.let { events += EventField(startDate = it, type = Event.TYPE_BIRTHDAY) }
                "ANNIVERSARY" -> parseDate(text)?.let { events += EventField(startDate = it, type = Event.TYPE_ANNIVERSARY) }
                "X-YS-EVENT" -> parseDate(text)?.let {
                    events += EventField(startDate = it, type = param(params, "TYPE")?.toIntOrNull() ?: Event.TYPE_OTHER, label = param(params, "LABEL").orEmpty())
                }
                "TEL" -> {
                    val number = stripScheme(text, "tel:")
                    if (number.isNotBlank()) {
                        val type = when {
                            "CELL" in types -> Phone.TYPE_MOBILE
                            "FAX" in types && "HOME" in types -> Phone.TYPE_FAX_HOME
                            "FAX" in types -> Phone.TYPE_FAX_WORK
                            "PAGER" in types -> Phone.TYPE_PAGER
                            "WORK" in types -> Phone.TYPE_WORK
                            "HOME" in types -> Phone.TYPE_HOME
                            "MAIN" in types -> Phone.TYPE_MAIN
                            else -> Phone.TYPE_OTHER
                        }
                        phones += PhoneField(
                            number = number, type = type,
                            isPrimary = "PREF" in types, isSuperPrimary = "PREF" in types,
                        )
                    }
                }
                "EMAIL" -> {
                    val address = stripScheme(text, "mailto:")
                    if (address.isNotBlank()) {
                        val type = when {
                            "HOME" in types -> Email.TYPE_HOME
                            "WORK" in types -> Email.TYPE_WORK
                            "CELL" in types -> Email.TYPE_MOBILE
                            else -> Email.TYPE_OTHER
                        }
                        emails += EmailField(address = address, type = type, isPrimary = "PREF" in types, isSuperPrimary = "PREF" in types)
                    }
                }
                "ADR" -> {
                    val p = splitUnescaped(rawValue, ';')
                    val street = listOf(p.getOrNull(1).orEmpty(), p.getOrNull(2).orEmpty())
                        .map { decodedPart(it).trim() }.filter { it.isNotEmpty() }.joinToString(" ")
                    val type = when {
                        "WORK" in types -> StructuredPostal.TYPE_WORK
                        "HOME" in types -> StructuredPostal.TYPE_HOME
                        else -> StructuredPostal.TYPE_OTHER
                    }
                    addresses += AddressField(
                        street = street,
                        city = decodedPart(p.getOrNull(3).orEmpty()).trim(),
                        region = decodedPart(p.getOrNull(4).orEmpty()).trim(),
                        postcode = decodedPart(p.getOrNull(5).orEmpty()).trim(),
                        country = decodedPart(p.getOrNull(6).orEmpty()).trim(),
                        type = type,
                    )
                }
                "ORG" -> {
                    val p = splitUnescaped(rawValue, ';').map { decodedPart(it).trim() }
                    val company = p.getOrNull(0).orEmpty()
                    val department = p.drop(1).filter { it.isNotBlank() }.joinToString(", ")
                    if (company.isNotBlank() || department.isNotBlank()) {
                        orgs += OrganizationField(company = company, title = pendingTitle.orEmpty(), department = department)
                        pendingTitle = null
                    }
                }
                "TITLE" -> {
                    val t = text.trim()
                    val last = orgs.lastOrNull()
                    if (last != null && last.title.isBlank()) orgs[orgs.lastIndex] = last.copy(title = t)
                    else pendingTitle = t
                }
                "URL" -> if (text.isNotBlank()) {
                    val type = when {
                        "HOME" in types -> Website.TYPE_HOME
                        "WORK" in types -> Website.TYPE_WORK
                        else -> Website.TYPE_OTHER
                    }
                    websites += WebsiteField(url = text.trim(), type = type)
                }
                "IMPP" -> if (text.isNotBlank()) {
                    val service = (param(params, "X-SERVICE-TYPE") ?: types.firstOrNull { it !in setOf("HOME", "WORK", "OTHER", "PREF") }).orEmpty()
                    val (protocol, custom) = protocolFor(service)
                    val type = when {
                        "WORK" in types -> Im.TYPE_WORK
                        "HOME" in types -> Im.TYPE_HOME
                        else -> Im.TYPE_OTHER
                    }
                    ims += ImField(handle = text.trim(), protocol = protocol, customProtocol = custom, type = type)
                }
                "NOTE" -> if (text.isNotBlank()) notes += NoteField(note = text.trim().replace("\r\n", "\n").replace('\r', '\n'))
                "X-RELATION", "RELATED" -> if (text.isNotBlank()) {
                    val typeToken = types.firstOrNull().orEmpty()
                    val (rtype, label) = relationFor(typeToken)
                    relations += RelationField(name = text.trim(), type = rtype, label = label)
                }
                "CATEGORIES" -> splitUnescaped(rawValue, ',').map { decodedPart(it).trim() }.filter { it.isNotEmpty() }.forEach { groups += it }
                "X-ANDROID-CUSTOM" -> parseAndroidCustom(text)
            }
        }

        private fun parseAndroidCustom(value: String) {
            val p = value.split(';')
            if (p.size >= 3 && p[0].contains("relation", ignoreCase = true)) {
                val name = p[1].trim()
                if (name.isNotEmpty()) {
                    val type = p[2].trim().toIntOrNull() ?: Relation.TYPE_FRIEND
                    relations += RelationField(name = name, type = type, label = p.getOrNull(3)?.trim().orEmpty())
                }
            }
        }

        fun build(): VCardEntry {
            val cleanPhones = dedupeByKey(phones, { phoneKey(it.number) }, { priority(it.isSuperPrimary, it.isPrimary) })
            val cleanEmails = dedupeByKey(emails, { it.address.trim().lowercase(Locale.ROOT) }, { priority(it.isSuperPrimary, it.isPrimary) })
            val cleanOrgs = mergeOrganizations(orgs)
            val cleanAddresses = dedupeByKey(addresses, { addressKey(it) })
            val cleanEvents = dedupeByKey(events, { "${it.type}|${it.startDate.trim().lowercase(Locale.ROOT)}" })
            val cleanWebsites = dedupeByKey(websites, { it.url.trim().trimEnd('/').lowercase(Locale.ROOT) })
            val cleanIms = dedupeByKey(ims, { "${it.protocol}|${it.customProtocol.trim().lowercase(Locale.ROOT)}|${it.handle.trim().lowercase(Locale.ROOT)}" })
            val cleanNotes = dedupeByKey(notes, { it.note.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT) })
            val cleanRelations = dedupeByKey(relations, { "${it.type}|${it.name.trim().lowercase(Locale.ROOT)}" })
            val cleanNicks = nicknames.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase(Locale.ROOT) }
                .map { NicknameField(name = it) }
            val finalName = name
            val fn = displayName.trim().ifBlank {
                finalName?.fullName()?.takeIf { it.isNotBlank() }
                    ?: cleanOrgs.firstOrNull()?.company?.takeIf { it.isNotBlank() }
                    ?: cleanPhones.firstOrNull()?.number?.takeIf { it.isNotBlank() }
                    ?: cleanEmails.firstOrNull()?.address?.takeIf { it.isNotBlank() }
                    ?: "Unnamed contact"
            }
            val baseName = finalName ?: NameField(given = fn)
            val fullName = baseName.copy(
                phoneticGiven = baseName.phoneticGiven.ifBlank { phoneticGiven },
                phoneticMiddle = baseName.phoneticMiddle.ifBlank { phoneticMiddle },
                phoneticFamily = baseName.phoneticFamily.ifBlank { phoneticFamily },
            )
            return VCardEntry(
                displayName = fn,
                name = fullName,
                phones = cleanPhones,
                emails = cleanEmails,
                organizations = cleanOrgs,
                addresses = cleanAddresses,
                events = cleanEvents,
                websites = cleanWebsites,
                ims = cleanIms,
                notes = cleanNotes,
                relations = cleanRelations,
                nicknames = cleanNicks,
                groupTitles = groups.distinctBy { it.lowercase(Locale.ROOT) },
                photoBytes = photo,
            )
        }
    }

    private fun stripScheme(value: String, scheme: String): String {
        val v = value.trim()
        return if (v.startsWith(scheme, ignoreCase = true)) v.substring(scheme.length).trim() else v
    }

    private fun protocolFor(service: String): Pair<Int, String> = when (service.lowercase()) {
        "skype" -> Im.PROTOCOL_SKYPE to ""
        "yahoo", "ymsgr" -> Im.PROTOCOL_YAHOO to ""
        "jabber", "xmpp" -> Im.PROTOCOL_JABBER to ""
        "gtalk", "google talk", "googletalk" -> Im.PROTOCOL_GOOGLE_TALK to ""
        "aim" -> Im.PROTOCOL_AIM to ""
        "msn" -> Im.PROTOCOL_MSN to ""
        "icq" -> Im.PROTOCOL_ICQ to ""
        "" -> Im.PROTOCOL_GOOGLE_TALK to ""
        else -> Im.PROTOCOL_CUSTOM to service
    }

    private fun relationFor(token: String): Pair<Int, String> = when (token.lowercase().replace('_', '-')) {
        "assistant" -> Relation.TYPE_ASSISTANT to ""
        "brother" -> Relation.TYPE_BROTHER to ""
        "child" -> Relation.TYPE_CHILD to ""
        "domestic-partner", "domesticpartner" -> Relation.TYPE_DOMESTIC_PARTNER to ""
        "father" -> Relation.TYPE_FATHER to ""
        "friend" -> Relation.TYPE_FRIEND to ""
        "manager" -> Relation.TYPE_MANAGER to ""
        "mother" -> Relation.TYPE_MOTHER to ""
        "parent" -> Relation.TYPE_PARENT to ""
        "partner" -> Relation.TYPE_PARTNER to ""
        "referred-by" -> Relation.TYPE_REFERRED_BY to ""
        "relative" -> Relation.TYPE_RELATIVE to ""
        "sister" -> Relation.TYPE_SISTER to ""
        "spouse" -> Relation.TYPE_SPOUSE to ""
        else -> Relation.TYPE_FRIEND to token.replace('-', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun parseDate(raw: String): String? {
        val v = raw.trim().substringBefore('T')
        if (v.isEmpty()) return null
        return when {
            Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(v) -> v
            Regex("^--\\d{2}-\\d{2}$").matches(v) -> v
            Regex("^\\d{8}$").matches(v) -> "${v.substring(0, 4)}-${v.substring(4, 6)}-${v.substring(6, 8)}"
            Regex("^--\\d{4}$").matches(v) -> "--${v.substring(2, 4)}-${v.substring(4, 6)}"
            Regex("^\\d{4}-\\d{2}$").matches(v) -> "$v-01"
            else -> null
        }
    }

    private fun splitUnescaped(s: String, separator: Char): List<String> {
        val out = ArrayList<String>()
        val cur = StringBuilder()
        var escaped = false
        for (c in s) {
            when {
                escaped -> { cur.append('\\').append(c); escaped = false }
                c == '\\' -> escaped = true
                c == separator -> { out += cur.toString(); cur.clear() }
                else -> cur.append(c)
            }
        }
        if (escaped) cur.append('\\')
        out += cur.toString()
        return out
    }

    private fun unescape(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val n = s[i + 1]) {
                    'n', 'N' -> sb.append('\n')
                    ',', ';', ':', '\\' -> sb.append(n)
                    else -> { sb.append('\\').append(n) }
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun decodeQuotedPrintable(value: String, charset: Charset): String {
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '=' && i + 2 < value.length) {
                val hi = Character.digit(value[i + 1], 16)
                val lo = Character.digit(value[i + 2], 16)
                if (hi >= 0 && lo >= 0) {
                    out.write((hi shl 4) or lo)
                    i += 3
                    continue
                }
            }
            if (c.code < 128) {
                out.write(c.code)
                i++
            } else {
                val bytes = c.toString().toByteArray(charset)
                out.write(bytes)
                i++
            }
        }
        return String(out.toByteArray(), charset)
    }
}

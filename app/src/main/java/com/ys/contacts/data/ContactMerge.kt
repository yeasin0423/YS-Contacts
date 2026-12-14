package com.ys.contacts.data

import android.provider.ContactsContract.CommonDataKinds.Phone

/** One value shown on a contact card, merged from every linked profile that stores it. */
data class MergedValue(
    val value: String,
    val type: Int,
    val label: String,
    /** Account labels that carry this value, e.g. Device, WhatsApp, Google. */
    val providers: List<String>,
    val isPrimary: Boolean,
    val isSuperPrimary: Boolean,
)

/**
 * Collapses the same phone number or email stored in several linked raw
 * contacts (Device + WhatsApp + Google ...) into one row and remembers which
 * accounts carry it. AOSP Contacts runs Collapser before it builds the detail
 * card for the same reason: a number saved in three profiles is one entry, not
 * three.
 */
object ContactMerge {
    fun phones(detail: ContactDetail): List<MergedValue> = merge(
        fields = detail.phones.sortedWith(
            compareByDescending<PhoneField> { it.isSuperPrimary }.thenByDescending { it.isPrimary }
        ),
        providers = providerLabels(detail),
        value = { it.number },
        type = { it.type },
        label = { it.label },
        primary = { it.isPrimary },
        superPrimary = { it.isSuperPrimary },
        same = ::samePhone,
        precedence = ::phoneTypePrecedence,
    )

    fun emails(detail: ContactDetail): List<MergedValue> = merge(
        fields = detail.emails.sortedWith(
            compareByDescending<EmailField> { it.isSuperPrimary }.thenByDescending { it.isPrimary }
        ),
        providers = providerLabels(detail),
        value = { it.address },
        type = { it.type },
        label = { it.label },
        primary = { it.isPrimary },
        superPrimary = { it.isSuperPrimary },
        same = { a, b -> a.trim().equals(b.trim(), ignoreCase = true) },
        precedence = { 0 },
    )

    /** Provider label per raw contact id, e.g. Device, WhatsApp, Google. */
    private fun providerLabels(detail: ContactDetail): Map<Long, String> =
        detail.rawContacts.associate { it.id to it.account.typeLabel() }

    private fun <T : ContactField> merge(
        fields: List<T>,
        providers: Map<Long, String>,
        value: (T) -> String,
        type: (T) -> Int,
        label: (T) -> String,
        primary: (T) -> Boolean,
        superPrimary: (T) -> Boolean,
        same: (String, String) -> Boolean,
        precedence: (Int) -> Int,
    ): List<MergedValue> {
        class Acc(
            val value: String,
            var type: Int,
            var label: String,
            val providers: MutableList<String>,
            var primary: Boolean,
            var superPrimary: Boolean,
        )
        val out = ArrayList<Acc>()
        for (f in fields) {
            val v = value(f).trim()
            if (v.isEmpty()) continue
            val provider = providers[f.rawContactId]
            val existing = out.firstOrNull { same(it.value, v) }
            if (existing == null) {
                out += Acc(
                    value = v,
                    type = type(f),
                    label = label(f),
                    providers = mutableListOf<String>().apply { if (provider != null) add(provider) },
                    primary = primary(f) || superPrimary(f),
                    superPrimary = superPrimary(f),
                )
            } else {
                if (provider != null && provider !in existing.providers) existing.providers += provider
                if (precedence(type(f)) > precedence(existing.type)) {
                    existing.type = type(f)
                    existing.label = label(f)
                }
                existing.primary = existing.primary || primary(f) || superPrimary(f)
                existing.superPrimary = existing.superPrimary || superPrimary(f)
            }
        }
        return out.map {
            MergedValue(
                value = it.value,
                type = it.type,
                label = it.label,
                providers = it.providers.toList(),
                isPrimary = it.primary,
                isSuperPrimary = it.superPrimary,
            )
        }
    }

    private fun phoneTypePrecedence(type: Int): Int = when (type) {
        Phone.TYPE_MOBILE -> 5
        Phone.TYPE_WORK -> 4
        Phone.TYPE_HOME -> 3
        Phone.TYPE_MAIN -> 2
        Phone.TYPE_OTHER -> 1
        else -> 0
    }

    /**
     * Two spellings are the same number when their digits match, or when the
     * last nine digits match (local "018..." vs E.164 "+880 18...").
     */
    fun samePhone(a: String, b: String): Boolean {
        val da = a.filter { it.isDigit() }
        val db = b.filter { it.isDigit() }
        if (da.isEmpty() || db.isEmpty()) return a.trim().equals(b.trim(), ignoreCase = true)
        if (da == db) return true
        val tail = 9
        return da.length >= tail && db.length >= tail && da.takeLast(tail) == db.takeLast(tail)
    }
}

package com.ys.contacts.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.SimPhonebookContract
import android.telephony.SubscriptionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the SIM address book. Android 13 added SimPhonebookContract; older
 * releases expose the same records through the ICC provider, and several OEMs
 * still only implement the older path, so both are tried.
 */
object SimRepository {
    suspend fun loadContacts(context: Context): List<SimContact> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, SimContact>()
        val subs = activeSubscriptions(context)
        if (subs.isEmpty()) {
            readFromUris(context, listOf("content://icc/adn"), "SIM", -1).forEach { c ->
                out.putIfAbsent("${c.name}|${c.number}", c)
            }
        } else {
            for ((index, sub) in subs.withIndex()) {
                val subId = sub.first
                val label = sub.second.ifBlank { "SIM ${index + 1}" }
                val uris = ArrayList<Uri>()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && subId >= 0) {
                    runCatching {
                        uris += SimPhonebookContract.SimRecords.getContentUri(
                            subId, SimPhonebookContract.ElementaryFiles.EF_ADN,
                        )
                    }
                }
                if (subId >= 0) uris += Uri.parse("content://icc/adn/subId/$subId")
                uris += Uri.parse("content://icc/adn")
                var rows = emptyList<SimContact>()
                for (uri in uris) {
                    rows = readFromUris(context, listOf(uri.toString()), label, subId)
                    if (rows.isNotEmpty()) break
                }
                rows.forEach { c -> out.putIfAbsent("${c.name}|${c.number}", c) }
            }
        }
        out.values.toList()
    }

    private fun activeSubscriptions(context: Context): List<Pair<Int, String>> {
        if (context.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }
        return runCatching {
            val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
            sm?.activeSubscriptionInfoList.orEmpty().map { info ->
                val name = runCatching { info.displayName?.toString().orEmpty() }.getOrDefault("")
                info.subscriptionId to name
            }
        }.getOrDefault(emptyList())
    }

    private fun readFromUris(context: Context, uris: List<String>, simLabel: String, subId: Int): List<SimContact> {
        for (raw in uris) {
            val rows = runCatching { readUri(context, Uri.parse(raw), simLabel, subId) }.getOrNull()
            if (!rows.isNullOrEmpty()) return rows
        }
        return emptyList()
    }

    private fun readUri(context: Context, uri: Uri, simLabel: String, subId: Int): List<SimContact> {
        val out = ArrayList<SimContact>()
        val cursor: Cursor = context.contentResolver.query(uri, null, null, null, null) ?: return out
        cursor.use { c ->
            val names = c.columnNames.map { it.lowercase() }
            val iName = names.indexOfFirst { it == "name" || it == "tag" || it == "alpha_id" || it == "alpha_tag" }
            val iPhone = names.indexOfFirst { it == "phone_number" || it == "number" || it == "phonenumber" }
            val iId = names.indexOfFirst { it == "record_number" || it == "_id" }
            if (iName < 0 && iPhone < 0) return out
            while (c.moveToNext()) {
                val name = if (iName >= 0) c.getString(iName).orEmpty().trim() else ""
                val number = if (iPhone >= 0) c.getString(iPhone).orEmpty().trim() else ""
                if (name.isEmpty() && number.isEmpty()) continue
                out += SimContact(
                    recordNumber = if (iId >= 0) c.getInt(iId) else out.size + 1,
                    name = name,
                    number = number,
                    subscriptionId = subId,
                    simLabel = simLabel,
                )
            }
        }
        return out
    }

    suspend fun importContacts(repository: ContactsRepository, contacts: List<SimContact>, account: AccountKey): ImportResult =
        withContext(Dispatchers.IO) {
            var imported = 0
            var failed = 0
            val ids = ArrayList<Long>()
            var lastError: String? = null
            for (c in contacts) {
                val draft = ContactDraft(
                    rawContactId = null,
                    account = account,
                    name = if (c.name.isNotBlank()) NameField(given = c.name) else null,
                    phones = if (c.number.isNotBlank()) listOf(PhoneField(number = c.number)) else emptyList(),
                )
                if (draft.isEmpty) continue
                val res = runCatching { repository.saveContact(null, draft, null) }
                val saved = res.getOrNull()
                if (saved != null) {
                    imported++
                    ids += saved.contactId
                } else {
                    failed++
                    lastError = res.exceptionOrNull()?.message
                }
            }
            ImportResult(imported, 0, failed, ids, lastError)
        }

    fun normalizePhone(number: String): String = number.filter { it.isDigit() }
}

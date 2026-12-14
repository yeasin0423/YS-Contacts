package com.ys.contacts.core

import android.content.ClipData
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.ys.contacts.MainActivity
import com.ys.contacts.R
import com.ys.contacts.data.ContactDetail
import com.ys.contacts.data.ContactSummary

/** Every external verb a contact card can perform, in one place. */
object ContactActions {
    /**
     * Places a call the way AOSP / ProjectInfinity Contacts does: ACTION_CALL
     * hands the number to the default dialer, which places it and asks which
     * SIM to use when the phone has several and no default. ACTION_DIAL only
     * opens the keypad with the number typed in, so it never prompts for a SIM.
     * Falls back to ACTION_DIAL when the call cannot be launched (no telephony,
     * or CALL_PHONE was declined).
     */
    fun call(context: Context, number: String) {
        val uri = Uri.fromParts("tel", number, null)
        val placed = launch(context, Intent(Intent.ACTION_CALL, uri))
        if (!placed) launch(context, Intent(Intent.ACTION_DIAL, uri))
    }

    /** Opens the dialer with the number prefilled. Used when CALL_PHONE is declined. */
    fun dial(context: Context, number: String) {
        launch(context, Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
    }

    fun message(context: Context, numbers: Collection<String>, text: String? = null) {
        val clean = numbers.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) return
        val uri = Uri.fromParts("smsto", clean.joinToString(","), null)
        val intent = Intent(Intent.ACTION_SENDTO, uri)
        if (!text.isNullOrBlank()) intent.putExtra("sms_body", text)
        launch(context, intent)
    }

    fun email(context: Context, addresses: Collection<String>, subject: String? = null, text: String? = null) {
        val clean = addresses.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.isEmpty()) return
        val uri = Uri.fromParts("mailto", clean.joinToString(","), null)
        val intent = Intent(Intent.ACTION_SENDTO, uri)
        if (!subject.isNullOrBlank()) intent.putExtra(Intent.EXTRA_SUBJECT, subject)
        if (!text.isNullOrBlank()) intent.putExtra(Intent.EXTRA_TEXT, text)
        launch(context, intent)
    }

    fun map(context: Context, address: String) {
        val uri = Uri.parse("geo:0,0?q=" + Uri.encode(address))
        launch(context, Intent(Intent.ACTION_VIEW, uri))
    }

    fun web(context: Context, url: String) {
        val fixed = if (url.startsWith("http://", true) || url.startsWith("https://", true)) url else "https://$url"
        launch(context, Intent(Intent.ACTION_VIEW, Uri.parse(fixed)))
    }

    fun addEvent(context: Context, title: String, description: String = "") {
        val intent = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
        if (description.isNotBlank()) intent.putExtra(CalendarContract.Events.DESCRIPTION, description)
        launch(context, intent)
    }

    fun shareText(context: Context, text: String, title: String = "Share contact") {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        launch(context, Intent.createChooser(send, title))
    }

    fun shareVCard(context: Context, uri: Uri) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/x-vcard"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("vCard", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "Share contact").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        launch(context, chooser)
    }

    fun viewContact(context: Context, contactId: Long) {
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
        val intent = Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java)
        launch(context, intent)
    }

    fun pinShortcut(context: Context, contact: ContactDetail): Boolean {
        return runCatching {
            val info = shortcutFor(context, contact.id, contact.displayName, longLived = false)
            ShortcutManagerCompat.requestPinShortcut(context, info, null)
        }.getOrDefault(false)
    }

    fun syncFavorites(context: Context, favorites: List<ContactSummary>) {
        runCatching {
            val shortcuts = favorites.take(4).map { c -> shortcutFor(context, c.id, c.displayName, longLived = true) }
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }
    }

    private fun shortcutFor(context: Context, id: Long, name: String, longLived: Boolean): ShortcutInfoCompat {
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
        val intent = Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return ShortcutInfoCompat.Builder(context, "contact-$id")
            .setShortLabel(name.take(40))
            .setLongLabel("Open $name")
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_contact))
            .setIntent(intent)
            .apply { if (longLived) setLongLived(true) }
            .build()
    }

    private fun launch(context: Context, intent: Intent): Boolean =
        runCatching {
            if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.isSuccess
}

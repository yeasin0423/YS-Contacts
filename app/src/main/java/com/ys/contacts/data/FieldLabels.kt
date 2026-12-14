package com.ys.contacts.data

import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Im
import android.provider.ContactsContract.CommonDataKinds.Nickname
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.Relation
import android.provider.ContactsContract.CommonDataKinds.SipAddress
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website

data class TypeOption(val value: Int, val label: String)

data class ProtocolOption(val value: Int, val label: String)

/** Labels and type choices for every field kind, kept in one place. */
object FieldLabels {
    fun typeOptions(kind: FieldKind): List<TypeOption> = when (kind) {
        FieldKind.Phone -> listOf(
            TypeOption(Phone.TYPE_MOBILE, "Mobile"),
            TypeOption(Phone.TYPE_HOME, "Home"),
            TypeOption(Phone.TYPE_WORK, "Work"),
            TypeOption(Phone.TYPE_MAIN, "Main"),
            TypeOption(Phone.TYPE_FAX_WORK, "Work fax"),
            TypeOption(Phone.TYPE_FAX_HOME, "Home fax"),
            TypeOption(Phone.TYPE_PAGER, "Pager"),
            TypeOption(Phone.TYPE_OTHER, "Other"),
            TypeOption(Phone.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Email -> listOf(
            TypeOption(Email.TYPE_HOME, "Home"),
            TypeOption(Email.TYPE_WORK, "Work"),
            TypeOption(Email.TYPE_OTHER, "Other"),
            TypeOption(Email.TYPE_MOBILE, "Mobile"),
            TypeOption(Email.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Address -> listOf(
            TypeOption(StructuredPostal.TYPE_HOME, "Home"),
            TypeOption(StructuredPostal.TYPE_WORK, "Work"),
            TypeOption(StructuredPostal.TYPE_OTHER, "Other"),
            TypeOption(StructuredPostal.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Event -> listOf(
            TypeOption(Event.TYPE_BIRTHDAY, "Birthday"),
            TypeOption(Event.TYPE_ANNIVERSARY, "Anniversary"),
            TypeOption(Event.TYPE_OTHER, "Other"),
            TypeOption(Event.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Website -> listOf(
            TypeOption(Website.TYPE_HOME, "Home"),
            TypeOption(Website.TYPE_WORK, "Work"),
            TypeOption(Website.TYPE_OTHER, "Other"),
            TypeOption(Website.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Im -> listOf(
            TypeOption(Im.TYPE_HOME, "Home"),
            TypeOption(Im.TYPE_WORK, "Work"),
            TypeOption(Im.TYPE_OTHER, "Other"),
            TypeOption(Im.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Relation -> listOf(
            TypeOption(Relation.TYPE_ASSISTANT, "Assistant"),
            TypeOption(Relation.TYPE_BROTHER, "Brother"),
            TypeOption(Relation.TYPE_CHILD, "Child"),
            TypeOption(Relation.TYPE_DOMESTIC_PARTNER, "Domestic partner"),
            TypeOption(Relation.TYPE_FATHER, "Father"),
            TypeOption(Relation.TYPE_FRIEND, "Friend"),
            TypeOption(Relation.TYPE_MANAGER, "Manager"),
            TypeOption(Relation.TYPE_MOTHER, "Mother"),
            TypeOption(Relation.TYPE_PARENT, "Parent"),
            TypeOption(Relation.TYPE_PARTNER, "Partner"),
            TypeOption(Relation.TYPE_REFERRED_BY, "Referred by"),
            TypeOption(Relation.TYPE_RELATIVE, "Relative"),
            TypeOption(Relation.TYPE_SISTER, "Sister"),
            TypeOption(Relation.TYPE_SPOUSE, "Spouse"),
            TypeOption(Relation.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Sip -> listOf(
            TypeOption(SipAddress.TYPE_HOME, "Home"),
            TypeOption(SipAddress.TYPE_WORK, "Work"),
            TypeOption(SipAddress.TYPE_OTHER, "Other"),
            TypeOption(SipAddress.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Nickname -> listOf(
            TypeOption(Nickname.TYPE_DEFAULT, "Default"),
            TypeOption(Nickname.TYPE_SHORT_NAME, "Short name"),
            TypeOption(Nickname.TYPE_INITIALS, "Initials"),
            TypeOption(Nickname.TYPE_MAIDEN_NAME, "Maiden name"),
            TypeOption(Nickname.TYPE_OTHER_NAME, "Other"),
        )
        FieldKind.Organization -> listOf(
            TypeOption(Organization.TYPE_WORK, "Work"),
            TypeOption(Organization.TYPE_OTHER, "Other"),
            TypeOption(Organization.TYPE_CUSTOM, "Custom"),
        )
        FieldKind.Name, FieldKind.Note, FieldKind.GroupMembership -> emptyList()
    }

    val protocols: List<ProtocolOption> = listOf(
        ProtocolOption(Im.PROTOCOL_GOOGLE_TALK, "Google Talk"),
        ProtocolOption(Im.PROTOCOL_SKYPE, "Skype"),
        ProtocolOption(Im.PROTOCOL_YAHOO, "Yahoo"),
        ProtocolOption(Im.PROTOCOL_JABBER, "Jabber"),
        ProtocolOption(Im.PROTOCOL_AIM, "AIM"),
        ProtocolOption(Im.PROTOCOL_MSN, "MSN"),
        ProtocolOption(Im.PROTOCOL_ICQ, "ICQ"),
        ProtocolOption(Im.PROTOCOL_CUSTOM, "Custom"),
    )

    fun protocolLabel(protocol: Int, custom: String = ""): String =
        if (protocol == Im.PROTOCOL_CUSTOM) custom.ifBlank { "Custom" }
        else protocols.firstOrNull { it.value == protocol }?.label ?: "Other"

    fun typeLabel(kind: FieldKind, type: Int, custom: String, context: Context): String {
        if (type == 0 && kind != FieldKind.Phone && kind != FieldKind.Email &&
            kind != FieldKind.Address && kind != FieldKind.Event && kind != FieldKind.Website &&
            kind != FieldKind.Im && kind != FieldKind.Relation && kind != FieldKind.Sip &&
            kind != FieldKind.Nickname && kind != FieldKind.Organization
        ) return ""
        return when (kind) {
            FieldKind.Phone -> Phone.getTypeLabel(context.resources, type, custom).toString()
            FieldKind.Email -> Email.getTypeLabel(context.resources, type, custom).toString()
            FieldKind.Address -> StructuredPostal.getTypeLabel(context.resources, type, custom).toString()
            FieldKind.Event -> Event.getTypeLabel(context.resources, type, custom).toString()
            FieldKind.Website -> when (type) {
                Website.TYPE_HOME -> "Home"
                Website.TYPE_WORK -> "Work"
                Website.TYPE_BLOG -> "Blog"
                Website.TYPE_FTP -> "FTP"
                Website.TYPE_PROFILE -> "Profile"
                Website.TYPE_HOMEPAGE -> "Homepage"
                Website.TYPE_OTHER -> "Other"
                else -> custom.ifBlank { "Custom" }
            }
            FieldKind.Im -> Im.getTypeLabel(context.resources, type, custom).toString()
            FieldKind.Relation -> Relation.getTypeLabel(context.resources, type, custom).toString()
            FieldKind.Sip -> SipAddress.getTypeLabel(context.resources, type, custom).toString()
            FieldKind.Nickname -> when (type) {
                Nickname.TYPE_DEFAULT -> "Default"
                Nickname.TYPE_SHORT_NAME -> "Short name"
                Nickname.TYPE_INITIALS -> "Initials"
                Nickname.TYPE_MAIDEN_NAME -> "Maiden name"
                Nickname.TYPE_OTHER_NAME -> "Other"
                else -> custom.ifBlank { "Custom" }
            }
            FieldKind.Organization -> when (type) {
                Organization.TYPE_WORK -> "Work"
                Organization.TYPE_OTHER -> "Other"
                else -> custom.ifBlank { "Custom" }
            }
            FieldKind.Name, FieldKind.Note, FieldKind.GroupMembership -> ""
        }
    }
}

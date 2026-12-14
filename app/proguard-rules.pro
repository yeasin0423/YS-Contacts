# ContactsContract and AndroidX are reached directly; no reflection or JSON
# binding needs a keep rule. Keep the vCard codec readable in crash reports.
-keep class com.ys.contacts.data.VCardCodec { *; }

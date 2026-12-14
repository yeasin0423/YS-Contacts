package com.ys.contacts

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Guards the intent filters the dialer and other system apps rely on.
 *
 * Android resolves the MIME type of a content:// URI through the provider
 * before matching intent filters. A filter that declares only a scheme
 * rejects a typed intent with NO_MATCH_TYPE, so quick contact intents (which
 * carry a lookup URI whose type resolves to vnd.android.cursor.item/contact)
 * need the contact MIME types declared explicitly or the dialer reports that
 * no contacts app is available.
 */
class ManifestTest {

    private fun manifest(): File? {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        )
        return candidates.firstOrNull { it.isFile }
    }

    private fun filters(): List<Pair<List<String>, List<String>>> {
        val file = manifest()
        assumeTrue("AndroidManifest.xml not found from ${File(".").absolutePath}", file != null)
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(file)
        val out = ArrayList<Pair<List<String>, List<String>>>()
        val filters = doc.getElementsByTagName("intent-filter")
        for (i in 0 until filters.length) {
            val filter = filters.item(i) as org.w3c.dom.Element
            val actions = ArrayList<String>()
            val types = ArrayList<String>()
            val children = filter.childNodes
            for (j in 0 until children.length) {
                val node = children.item(j)
                if (node !is org.w3c.dom.Element) continue
                when (node.tagName) {
                    "action" -> actions += node.getAttribute("android:name")
                    "data" -> node.getAttribute("android:mimeType").takeIf { it.isNotBlank() }?.let { types += it }
                }
            }
            out += actions to types
        }
        return out
    }

    @Test
    fun quickContactAcceptsResolvedContactTypes() {
        val required = listOf(
            "vnd.android.cursor.item/contact",
            "vnd.android.cursor.item/person",
            "vnd.android.cursor.item/raw_contact",
        )
        val matching = filters().filter { (actions, types) ->
            ("android.provider.action.QUICK_CONTACT" in actions ||
                "com.android.contacts.action.QUICK_CONTACT" in actions) &&
                required.all { it in types }
        }
        assertTrue(
            "QUICK_CONTACT filter must declare the contact MIME types the provider resolves for lookup URIs",
            matching.isNotEmpty(),
        )
    }

    @Test
    fun viewAcceptsResolvedContactTypes() {
        val required = listOf(
            "vnd.android.cursor.item/contact",
            "vnd.android.cursor.item/person",
        )
        val matching = filters().filter { (actions, types) ->
            "android.intent.action.VIEW" in actions && required.all { it in types }
        }
        assertTrue("VIEW filter must declare the contact MIME types", matching.isNotEmpty())
    }

    @Test
    fun insertAcceptsResolvedContactTypes() {
        val types = filters()
            .filter { (actions, _) -> "android.intent.action.INSERT" in actions }
            .flatMap { it.second }
        assertTrue("INSERT filter must accept vnd.android.cursor.dir/contact", "vnd.android.cursor.dir/contact" in types)
    }
}

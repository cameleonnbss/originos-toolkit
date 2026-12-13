package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.net.Uri
import dev.cameleonnbss.originostoolkit.core.ShortcutRoutes
import dev.cameleonnbss.originostoolkit.core.TweakFilter
import dev.cameleonnbss.originostoolkit.ui.AppRoutes
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.xmlpull.v1.XmlPullParser

/**
 * Static shortcuts cannot carry extras, so the three URIs are the contract.
 * This reads the XML that ships in the APK, then asks the production parser
 * where each one lands.
 */
@RunWith(RobolectricTestRunner::class)
class AppShortcutsTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private data class RawShortcut(val id: String, val data: String)

    private fun shortcuts(): List<RawShortcut> {
        val parser = context.resources.getXml(R.xml.shortcuts)
        val found = mutableListOf<RawShortcut>()
        var id: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "shortcut" -> id = parser.getAttributeValue(
                        "http://schemas.android.com/apk/res/android",
                        "shortcutId",
                    )
                    "intent" -> {
                        val data = parser.getAttributeValue(
                            "http://schemas.android.com/apk/res/android",
                            "data",
                        )
                        if (id != null && data != null) found += RawShortcut(id!!, data)
                    }
                }
            }
            event = parser.next()
        }
        return found
    }

    @Test
    fun `three static shortcuts exist and every URI has a destination`() {
        val raw = shortcuts()
        assertEquals(listOf("search", "favorites", "journal"), raw.map { it.id })
        raw.forEach { shortcut ->
            assertNotNull("${shortcut.id} has no navigation target", ShortcutRoutes.parse(Uri.parse(shortcut.data)))
        }
    }

    @Test
    fun `the three shortcuts land on the documented screens`() {
        val destinations = shortcuts().associate { it.id to ShortcutRoutes.parse(Uri.parse(it.data))!! }

        assertEquals(AppRoutes.TWEAKS, destinations.getValue("search").route)
        assertTrue(destinations.getValue("search").focusSearch)

        assertEquals(AppRoutes.TWEAKS, destinations.getValue("favorites").route)
        assertEquals(TweakFilter.FAVORITES, destinations.getValue("favorites").filter)

        assertEquals(AppRoutes.JOURNAL, destinations.getValue("journal").route)
        assertTrue(AppRoutes.showsBackArrow(AppRoutes.JOURNAL))
    }

    @Test
    fun `the manifest registers the shortcuts, the FileProvider and the VIEW filter`() {
        val manifest = listOf(
            File(System.getProperty("user.dir"), "src/main/AndroidManifest.xml"),
            File(System.getProperty("user.dir"), "app/src/main/AndroidManifest.xml"),
        ).firstOrNull { it.isFile }
        assertNotNull("AndroidManifest.xml not found from the test working directory", manifest)
        val text = manifest!!.readText()

        assertEquals(
            "every launcher alias must publish the shortcuts",
            3,
            Regex("android:name=\"android.app.shortcuts\"").findAll(text).count(),
        )
        assertTrue(text.contains("android:resource=\"@xml/shortcuts\""))
        assertTrue(text.contains("android:authorities=\"\${applicationId}.files\""))
        assertTrue(text.contains("android:name=\"androidx.core.content.FileProvider\""))
        assertTrue(text.contains("android.intent.action.VIEW"))
        assertTrue(text.contains("android:mimeType=\"application/json\""))
    }
}

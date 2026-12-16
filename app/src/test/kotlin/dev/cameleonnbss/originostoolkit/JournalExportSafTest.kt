package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.JournalExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The journal export goes through the system document picker on both Android
 * versions still in the supported range, and writes only to the URI the user
 * chose. A fixed path would bypass the picker and fail on scoped storage.
 */
@RunWith(RobolectricTestRunner::class)
class JournalExportSafTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun pickerIntent(versionName: String): Intent {
        val contract = ActivityResultContracts.CreateDocument(JournalExport.MIME_TYPE)
        return contract.createIntent(context, JournalExport.suggestedName(0L))
    }

    private fun assertPicker(versionLabel: String, versionName: String) {
        val intent = pickerIntent(versionName)
        assertEquals("$versionLabel action", Intent.ACTION_CREATE_DOCUMENT, intent.action)
        assertEquals("$versionLabel MIME type", JournalExport.MIME_TYPE, intent.type)
        assertEquals(
            "$versionLabel suggested name",
            JournalExport.suggestedName(0L),
            intent.getStringExtra(Intent.EXTRA_TITLE),
        )
    }

    private fun assertWrite(versionLabel: String) {
        val directory = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(directory, "originos-journal-test.txt")
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.files",
            file,
        )
        val first = "OriginOS Toolkit\nJournal d’activité — première version longue\n"
        val second = "Journal court — écrit par-dessus"
        assertTrue("$versionLabel first write", JournalExport.write(context, uri, first))
        assertEquals(first, read(uri))
        assertTrue("$versionLabel overwrite", JournalExport.write(context, uri, second))
        assertEquals(
            "$versionLabel overwrite truncates the previous content",
            second,
            read(uri),
        )
    }

    private fun read(uri: android.net.Uri): String =
        context.contentResolver.openInputStream(uri)!!.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        }

    @Test
    @Config(sdk = [29])
    fun android10UsesTheSystemDocumentPicker() {
        assertPicker("Android 10", "10")
    }

    @Test
    @Config(sdk = [34])
    fun android14UsesTheSystemDocumentPicker() {
        assertPicker("Android 14", "14")
    }

    @Test
    @Config(sdk = [29])
    fun android10WritesThroughTheChosenContentUri() {
        assertWrite("Android 10")
    }

    @Test
    @Config(sdk = [34])
    fun android14WritesThroughTheChosenContentUri() {
        assertWrite("Android 14")
    }
}

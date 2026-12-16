package dev.cameleonnbss.originostoolkit

import android.app.AlertDialog
import android.content.DialogInterface
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.CrashLog
import dev.cameleonnbss.originostoolkit.core.CrashRecovery
import dev.cameleonnbss.originostoolkit.core.JournalExport
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.SharedPrefsModificationStore
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowToast
import java.io.File

/** The recovery screen opened after a startup crash: reset settings or export the journal. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "fr-rFR-w411dp-h891dp")
class CrashRecoveryScreenTest {

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun seedJournalAndClearLastToast() {
        CrashLog.clear(context)
        ShadowToast.reset()
    }

    private fun seedCrash() {
        CrashLog.record(context, Thread.currentThread(), IllegalStateException("boom"))
    }

    private fun addJournalEntry(name: String, index: Int) {
        SharedPrefsModificationStore(context).append(
            Modification(
                id = "id-$index",
                tweakId = "tweak-$index",
                tweakName = name,
                kind = ModificationKind.APPLY,
                at = "2026-12-16T12:00:%02d".format(index),
                oldValue = "0",
                newValue = "1",
            ),
        )
    }

    @Test
    fun theCrashShowsASimpleScreenWithResetExportAndTrace() {
        seedCrash()
        ActivityScenario.launch(CrashReportActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val root = activity.window.decorView
                val title = root.findViewWithTag<TextView>("crash.title")
                val trace = root.findViewWithTag<TextView>("crash.trace")
                assertNotNull(root.findViewWithTag<Button>("crash.reset"))
                assertNotNull(root.findViewWithTag<Button>("crash.export"))
                assertNotNull(root.findViewWithTag<Button>("crash.copy"))
                assertNotNull(root.findViewWithTag<Button>("crash.continue"))
                assertEquals(activity.getString(R.string.crash_title), title.text.toString())
                assertTrue(trace.text.toString().contains("IllegalStateException: boom"))
                assertNull("the crash is shown once", CrashLog.read(context))
            }
        }
    }

    @Test
    fun resetSettingsKeepsTheJournalAndReopensTheAppWithTheCrashWaived() {
        seedCrash()
        addJournalEntry("Show taps", 1)
        addJournalEntry("Battery saver", 2)
        val prefs = Prefs(context)
        prefs.themeStyle = "glass"
        prefs.themeMode = "dark"
        prefs.languageTag = "de"
        prefs.experimentalEnabled = true
        prefs.firstStepsAutoShown = true
        prefs.favoriteTweaks = setOf("show-touches")

        ActivityScenario.launch(CrashReportActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val root = activity.window.decorView
                root.findViewWithTag<View>("crash.reset").performClick()

                val dialog = ShadowAlertDialog.getLatestAlertDialog()
                assertNotNull("reset asks for confirmation first", dialog)
                assertTrue(dialog.isShowing)
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
                shadowOf(Looper.getMainLooper()).idle()

                val next: Intent? = shadowOf(activity).nextStartedActivity
                assertNotNull("reset restarts the app", next)
                assertEquals(MainActivity::class.java.name, next?.component?.className)
                assertTrue(next?.getBooleanExtra(MainActivity.EXTRA_IGNORE_CRASH, false) == true)
                assertTrue(activity.isFinishing)
            }
        }

        assertEquals(ThemeStyle.ORIGIN.id, prefs.themeStyle)
        assertEquals("", prefs.languageTag)
        assertFalse(prefs.experimentalEnabled)
        assertFalse(prefs.firstStepsAutoShown)
        assertTrue(prefs.favoriteTweaks.isEmpty())
        assertEquals(
            "the journal is kept across the settings reset",
            listOf("Show taps", "Battery saver"),
            SharedPrefsModificationStore(context).load().map { it.tweakName },
        )
    }

    @Test
    fun cancelInTheResetDialogChangesNothing() {
        seedCrash()
        val prefs = Prefs(context)
        prefs.languageTag = "fr"

        ActivityScenario.launch(CrashReportActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.window.decorView.findViewWithTag<View>("crash.reset").performClick()
                val dialog = ShadowAlertDialog.getLatestAlertDialog()
                dialog.getButton(DialogInterface.BUTTON_NEGATIVE).performClick()
                assertNull("cancel does not leave the screen", shadowOf(activity).nextStartedActivity)
            }
        }
        assertEquals("fr", prefs.languageTag)
    }

    @Test
    fun exportOpensTheSystemPickerAndWritesTheJournalNewestFirst() {
        seedCrash()
        addJournalEntry("Ancien tweak", 1)
        addJournalEntry("Show taps", 2)

        ActivityScenario.launch(CrashReportActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.window.decorView.findViewWithTag<View>("crash.export").performClick()

                val picker = shadowOf(activity).nextStartedActivityForResult
                assertNotNull(picker)
                assertEquals(Intent.ACTION_CREATE_DOCUMENT, picker.intent.action)
                assertEquals(JournalExport.MIME_TYPE, picker.intent.type)
                assertEquals(Intent.CATEGORY_OPENABLE, picker.intent.categories?.firstOrNull())
                val title = picker.intent.getStringExtra(Intent.EXTRA_TITLE).orEmpty()
                assertTrue(title.startsWith("originos-journal-"))
                assertTrue(title.endsWith(".txt"))

                // A plain file URI keeps this test independent of FileProvider's
                // static path cache, which is keyed by authority and would point
                // at an earlier Robolectric cache directory for later test classes.
                // The real content:// path of the system picker is covered by
                // JournalExportSafTest.
                val directory = File(activity.cacheDir, "shared").apply { mkdirs() }
                val file = File(directory, "originos-journal-crash-test.txt")
                val uri = Uri.fromFile(file)
                activity.exportTo(uri)

                val exported = file.readText(Charsets.UTF_8)
                assertTrue(exported.contains(activity.getString(R.string.journal_export_header)))
                assertTrue(exported.contains("Show taps"))
                assertTrue(exported.contains("Ancien tweak"))
                assertTrue(
                    "newest entry comes first like the Journal screen",
                    exported.indexOf("Show taps") < exported.indexOf("Ancien tweak"),
                )
                assertEquals("Journal exporté.", ShadowToast.getTextOfLatestToast())
            }
        }
    }

    @Test
    fun exportFailureShowsAMessageInsteadOfCrashing() {
        seedCrash()
        ActivityScenario.launch(CrashReportActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.exportTo(null)
                assertEquals("Impossible d’exporter le journal.", ShadowToast.getTextOfLatestToast())
            }
        }
    }

    @Test
    fun openAnywayStartsMainWithTheCrashWaived() {
        seedCrash()
        ActivityScenario.launch(CrashReportActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.window.decorView.findViewWithTag<View>("crash.continue").performClick()
                val next = shadowOf(activity).nextStartedActivity
                assertEquals(MainActivity::class.java.name, next?.component?.className)
                assertTrue(next?.getBooleanExtra(MainActivity.EXTRA_IGNORE_CRASH, false) == true)
                assertTrue(activity.isFinishing)
            }
        }
    }

    @Test
    fun crashLogOnlyOpensTheRecoveryScreenFromTheMainProcess() {
        assertTrue(CrashLog.shouldOpenScreen("dev.cameleonnbss.originostoolkit.debug"))
        assertFalse(CrashLog.shouldOpenScreen("dev.cameleonnbss.originostoolkit.debug:crash"))
        assertFalse(CrashLog.shouldOpenScreen(""))
        assertFalse(CrashLog.shouldOpenScreen(null))
    }

    @Test
    fun journalTextHelperWorksWithoutTheActivity() {
        addJournalEntry("Show taps", 1)
        val text = CrashRecovery.journalText(context, 0L)
        assertTrue(text.contains("Show taps"))
        assertEquals(1, CrashRecovery.journalEntries(context).size)
    }
}

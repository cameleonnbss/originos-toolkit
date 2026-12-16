package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.AboutDiagnosticReader
import dev.cameleonnbss.originostoolkit.core.Modification
import dev.cameleonnbss.originostoolkit.core.ModificationKind
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.SharedPrefsModificationStore
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Reads the real device facts, saved look, language and last twenty journal rows. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-rFR-w411dp-h891dp-xxhdpi")
class AboutDiagnosticReaderTest {

    @Test
    fun readsVersionChannelDeviceDensityThemeLanguageAndLastTwentyRows() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = Prefs(context)
        prefs.themeStyle = "glass"
        prefs.themeMode = "dark"
        prefs.languageTag = "fr"
        val store = SharedPrefsModificationStore(context)
        repeat(25) { index ->
            store.append(
                Modification(
                    id = "id-$index",
                    tweakId = "tweak-$index",
                    tweakName = "Tweak $index",
                    kind = ModificationKind.APPLY,
                    at = "2026-12-16T12:00:%02d".format(index),
                    oldValue = "0",
                    newValue = "1",
                ),
            )
        }

        val report = AboutDiagnosticReader.build(context)

        assertTrue(report.contains("Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"))
        assertTrue(report.contains("Channel: Bêta"))
        assertTrue(report.contains("Device: ") && report.contains("Android "))
        assertTrue(report.contains("Density: 480 dpi (3.00x) · "))
        assertTrue(report.contains("Theme: glass · dark"))
        assertTrue(report.contains("Language: fr"))
        assertTrue(report.contains("tweak-24]"))
        assertTrue(report.contains("tweak-5]"))
        assertTrue(!report.contains("tweak-4]"))
        assertTrue(report.contains("Journal (last 20 lines, oldest first):"))
    }
}

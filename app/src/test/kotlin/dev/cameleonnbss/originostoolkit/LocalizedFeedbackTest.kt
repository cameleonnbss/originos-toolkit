package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.content.res.Configuration
import java.util.Locale
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Every action now leaves a visible sentence in the user's language: success,
 * failure or progress. These are the feedback resources added for the actions
 * that used to stay silent or answer in hard-coded English.
 */
@RunWith(RobolectricTestRunner::class)
class LocalizedFeedbackTest {

    private fun localize(tag: String): Context {
        val base = RuntimeEnvironment.getApplication() as Context
        val config = Configuration(base.resources.configuration)
        config.setLocale(Locale.forLanguageTag(tag))
        return base.createConfigurationContext(config)
    }

    @Test
    fun rateWatcherPackageAndConsoleActionsAnswerInFrenchAndChinese() {
        val keys = listOf(
            R.string.vm_default_rate,
            R.string.vm_per_app_rate,
            R.string.vm_per_app_cleared,
            R.string.vm_rates_cleared,
            R.string.vm_overlay_on,
            R.string.vm_overlay_off,
            R.string.vm_watcher_on,
            R.string.vm_watcher_off,
            R.string.vm_package_enabled,
            R.string.vm_package_disabled,
            R.string.vm_animation_applied,
            R.string.vm_animation_failed,
            R.string.vm_profile_applied,
            R.string.vm_console_cleared,
            R.string.vm_revert_empty,
            R.string.vm_revert_done,
            R.string.vm_revert_partial,
            R.string.vm_lock_released,
            R.string.vm_lock_pinned,
            R.string.vm_helper_restarted,
            R.string.vm_helper_failed,
            R.string.vm_packages_empty,
            R.string.island_picker_empty,
            R.string.discover_no_root_empty,
            R.string.profiles_export_empty,
        )
        val en = RuntimeEnvironment.getApplication() as Context
        val fr = localize("fr")
        val zh = localize("zh")
        keys.forEach { id ->
            val english = en.resources.getText(id).toString()
            val french = fr.resources.getText(id).toString()
            val chinese = zh.resources.getText(id).toString()
            assertTrue("empty French message ${en.resources.getResourceEntryName(id)}", french.isNotBlank())
            assertTrue("empty Chinese message ${en.resources.getResourceEntryName(id)}", chinese.isNotBlank())
            assertNotEquals("French still English: ${en.resources.getResourceEntryName(id)}", english, french)
            assertNotEquals("Chinese still English: ${en.resources.getResourceEntryName(id)}", english, chinese)
        }
    }
}

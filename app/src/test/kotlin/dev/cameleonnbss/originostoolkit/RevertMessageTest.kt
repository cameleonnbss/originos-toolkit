package dev.cameleonnbss.originostoolkit

import android.content.Context
import dev.cameleonnbss.originostoolkit.core.RestoreSummary
import dev.cameleonnbss.originostoolkit.core.model.Action
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The snackbar must say which value went back, not only "done". */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr-rFR-w400dp")
class RevertMessageTest {

    @Test
    fun `the French undo message names the restored settings value`() {
        val summary = RestoreSummary.describe(
            listOf(
                Action(
                    "settings_put",
                    mapOf("ns" to "system", "key" to "show_touches", "value" to "0"),
                ),
            ),
        )
        val context: Context = RuntimeEnvironment.getApplication()
        val message = context.getString(
            R.string.vm_revert_restored,
            "Afficher les touches",
            summary,
        )

        assertTrue(message, message.contains("Valeurs remises"))
        assertTrue(message, message.contains("show_touches=0"))
    }
}

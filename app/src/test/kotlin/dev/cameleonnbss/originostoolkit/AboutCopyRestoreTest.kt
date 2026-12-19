package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.AboutFacts
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.screens.AboutScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The copy confirmations on the About page survive a recreation. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h3000dp-xhdpi")
class AboutCopyRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val facts = AboutFacts(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        certificateSha256 =
            "DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:" +
                "94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D",
        apkSha256 = "c91ab0224b01b80bab05b6d7aa6e4fe4e1a44d1645828e542483a4fbe71d6c4b",
    )
    private val report = "OriginOS Toolkit diagnostic report"

    @Test
    fun theSha256CopyConfirmationStaysAfterARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AboutScreen(
                    onOpenUrl = {},
                    onOpenFirstSteps = {},
                    facts = facts,
                    diagnosticReport = { report },
                )
            }
        }

        compose.onNodeWithTag("about.copy.sha256")
            .performScrollTo()
            .performClick()
        val copied = context.getString(R.string.about_sha_copied)
        compose.onNodeWithText(copied).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(copied).assertExists()
    }

    @Test
    fun theDiagnosticCopyConfirmationStaysAfterARecreation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AboutScreen(
                    onOpenUrl = {},
                    onOpenFirstSteps = {},
                    facts = facts,
                    diagnosticReport = { report },
                )
            }
        }

        compose.onNodeWithTag("about.diagnostic.button")
            .performScrollTo()
            .performClick()
        val copied = context.getString(R.string.about_diag_copied)
        compose.onNodeWithText(copied).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(copied).assertExists()
    }
}

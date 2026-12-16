package dev.cameleonnbss.originostoolkit

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.cameleonnbss.originostoolkit.core.AboutFacts
import dev.cameleonnbss.originostoolkit.core.AboutInfo
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.AppRoutes
import dev.cameleonnbss.originostoolkit.ui.screens.AboutScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The dedicated About page names the installed version, channel, certificate and APK hash. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h3000dp-xhdpi")
class AboutPageUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val certificate =
        "DB:D2:98:E8:9C:9D:74:C1:8D:C1:77:BA:08:51:C3:97:" +
            "94:CD:E7:8A:FE:03:2D:06:B6:BB:E0:18:9C:B2:57:7D"
    private val apkSha256 =
        "c91ab0224b01b80bab05b6d7aa6e4fe4e1a44d1645828e542483a4fbe71d6c4b"

    private val facts = AboutFacts(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        certificateSha256 = certificate,
        apkSha256 = apkSha256,
    )

    private fun showAbout() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AboutScreen(onOpenUrl = {}, onOpenFirstSteps = {}, facts = facts)
            }
        }
    }

    @Test
    fun theAboutPageShowsTheVersionAndTheBetaChannel() {
        showAbout()

        compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertExists()
        compose.onNodeWithText("Canal : Bêta").assertExists()
        compose.onNodeWithText("Bêta").assertExists()
        compose.onNodeWithText("Premiers pas").assertExists()
    }

    @Test
    fun theAboutPageShowsTheCertificateAndTheFullApkSha256() {
        showAbout()

        compose.onNodeWithText("Certificat de signature (SHA-256)").assertExists()
        compose.onNodeWithText(AboutInfo.fingerprintLines(certificate)).assertExists()
        compose.onNodeWithText("SHA-256 de l’APK installé").assertExists()
        compose.onNodeWithText(AboutInfo.sha256Lines(apkSha256)).assertExists()
        compose.onNodeWithText("SIGNATURE DE L’INSTALLATION").assertExists()
    }

    @Test
    fun theCopyButtonCopiesTheUnbrokenSha256AndConfirmsIt() {
        showAbout()

        compose.onNodeWithTag("about.copy.sha256")
            .assertHasClickAction()
            .performClick()

        val clipboard = context.getSystemService(ClipboardManager::class.java)
        assertEquals(
            apkSha256,
            clipboard?.primaryClip?.getItemAt(0)?.text?.toString(),
        )
        compose.onNodeWithTag("about.sha.copied").assertExists()
        compose.onNodeWithText("SHA-256 copié dans le presse-papiers.").assertExists()
    }

    @Test
    fun theDiagnosticButtonCopiesTheReportAndConfirmsIt() {
        val report = "OriginOS Toolkit diagnostic report\n" +
            "Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
            "Journal (last 20 lines, oldest first):\n" +
            "- 2026-12-16T12:00:00 · APPLY · Show taps [show-touches] · 0 → 1"
        compose.setContent {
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
            .assertHasClickAction()
            .performClick()

        val clipboard = context.getSystemService(ClipboardManager::class.java)
        assertEquals(
            report,
            clipboard?.primaryClip?.getItemAt(0)?.text?.toString(),
        )
        compose.onNodeWithTag("about.diagnostic.result").assertExists()
        compose.onNodeWithText("Rapport de diagnostic copié.").assertExists()
    }

    @Test
    fun missingFactsShowUnavailableInsteadOfACopyButton() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                AboutScreen(
                    onOpenUrl = {},
                    onOpenFirstSteps = {},
                    facts = AboutFacts(
                        versionName = BuildConfig.VERSION_NAME,
                        versionCode = BuildConfig.VERSION_CODE,
                        certificateSha256 = null,
                        apkSha256 = null,
                    ),
                )
            }
        }
        compose.onNodeWithTag("about.fact.certificate").assertExists()
        compose.onNodeWithTag("about.fact.apk.sha256").assertExists()
        compose.onNodeWithTag("about.copy.sha256").assertDoesNotExist()
    }

    @Test
    fun theAboutRouteIsItsOwnPageWithABackArrow() {
        assertTrue(AppRoutes.showsBackArrow(AppRoutes.ABOUT))
        assertTrue(!AppRoutes.isTopLevel(AppRoutes.ABOUT))
    }
}

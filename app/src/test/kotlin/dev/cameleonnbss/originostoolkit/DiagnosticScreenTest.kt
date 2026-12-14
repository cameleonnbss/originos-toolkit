package dev.cameleonnbss.originostoolkit

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import dev.cameleonnbss.originostoolkit.core.DiagnosticPermissions
import dev.cameleonnbss.originostoolkit.core.DiagnosticStatus
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.screens.DiagnosticScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2000dp-xhdpi")
class DiagnosticScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun anAbsentHelperShowsTheUnconnectedValues() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DiagnosticScreen(
                    status = DiagnosticStatus(
                        appVersion = "1.30.0",
                        appVersionCode = 43,
                        androidRelease = "15",
                        sdk = 35,
                    ),
                    report = { "report" },
                    onReconnect = {},
                )
            }
        }
        compose.onNodeWithText("Non connecté").assertExists()
        compose.onNodeWithText("Non exposée").assertExists()
        compose.onNodeWithText("Aucune").assertExists()
        compose.onNodeWithText("1.30.0 (43)").assertExists()
        compose.onNodeWithText("15 (SDK 35)").assertExists()
    }

    @Test
    fun aPresentHelperShowsVersionMethodAndPermissions() {
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                DiagnosticScreen(
                    status = DiagnosticStatus(
                        helper = ShizukuState(binderAlive = true, permissionGranted = true),
                        helperVersion = 13,
                        helperUid = 2000,
                        appVersion = "1.30.0",
                        appVersionCode = 43,
                        androidRelease = "15",
                        sdk = 35,
                        permissions = DiagnosticPermissions(
                            writeSettings = true,
                            usageAccess = true,
                        ),
                    ),
                    report = { "report" },
                    onReconnect = {},
                )
            }
        }
        compose.onNodeWithText("Connecté et autorisé").assertExists()
        compose.onNodeWithText("Shizuku 13").assertExists()
        compose.onNodeWithText("ADB ou débogage sans fil").assertExists()
        compose.onAllNodesWithText("Accordée").assertCountEquals(2)
        compose.onNodeWithText("Reconnecter Shizuku").assertExists()
        compose.onNodeWithText("Copier le rapport").assertExists()
    }
}

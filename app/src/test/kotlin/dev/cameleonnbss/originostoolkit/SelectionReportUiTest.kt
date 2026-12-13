package dev.cameleonnbss.originostoolkit

import android.content.Context
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.cameleonnbss.originostoolkit.core.SelectionItem
import dev.cameleonnbss.originostoolkit.core.SelectionNote
import dev.cameleonnbss.originostoolkit.core.SelectionReport
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.ui.screens.SelectionReportDialog
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The post-import report must say which of the three things happened to each tweak. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w320dp-h1600dp-xhdpi")
class SelectionReportUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun reportShowsAppliedIgnoredAndRefusedWithReasons() {
        val report = SelectionReport(
            applied = listOf(SelectionItem("show-touches", "Show taps and swipes")),
            ignored = listOf(
                SelectionItem(
                    "clock-24-hour",
                    "Use a 24-hour clock",
                    note = SelectionNote.ALREADY_APPLIED,
                ),
            ),
            refused = listOf(
                SelectionItem(
                    "private-dns-adguard",
                    "Private DNS with ad-blocking (DoT)",
                    note = SelectionNote.NEEDS_ACCESS,
                ),
                SelectionItem(
                    "density-compact",
                    "Increase screen real estate",
                    note = SelectionNote.FAILED,
                    detail = "settings put system density 414 -> Permission denied",
                ),
            ),
        )
        compose.setContent {
            ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                SelectionReportDialog(report = report, onDismiss = {})
            }
        }

        compose.onNodeWithText(context.getString(R.string.profiles_report_title)).assertExists()
        compose.onNodeWithText(
            context.getString(R.string.profiles_report_summary, 1, 1, 2),
        ).assertExists()
        compose.onNodeWithText(context.getString(R.string.profiles_report_applied, 1))
            .assertTextContains(context.getString(R.string.profiles_report_applied, 1), substring = true)
        compose.onNodeWithText(
            "• Use a 24-hour clock — " +
                context.getString(R.string.profiles_report_note_already),
        ).assertExists()
        compose.onNodeWithText(
            "• Private DNS with ad-blocking (DoT) — " +
                context.getString(R.string.profiles_report_note_access),
        ).assertExists()
        compose.onNodeWithText("settings put system density 414 -> Permission denied")
            .assertExists()
        compose.onNodeWithText(context.getString(R.string.profiles_report_close)).assertExists()
    }
}

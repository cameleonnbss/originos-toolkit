package dev.cameleonnbss.originostoolkit

import android.Manifest
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToLog
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import dev.cameleonnbss.originostoolkit.widget.ToolkitWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * The real-device journey that CI runs on a headless Android emulator.
 *
 * It proves what Robolectric cannot: the Activity actually starts, a settings
 * tweak is written through Android's Settings provider, a real AppWidgetHost
 * binds the widget through AppWidgetManager, and the journal goes through the
 * system document picker and creates a readable file on the emulator's storage.
 */
@RunWith(AndroidJUnit4::class)
class EmulatorJourneyTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    private fun hasTag(tag: String): Boolean =
        runCatching { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
            .getOrDefault(false)

    private fun hasText(text: String): Boolean =
        runCatching {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }.getOrDefault(false)

    private fun waitForTag(tag: String, timeoutMillis: Long = 20_000) {
        try {
            compose.waitUntil(timeoutMillis) { hasTag(tag) }
        } catch (error: Throwable) {
            runCatching { compose.onRoot(useUnmergedTree = true).printToLog("EmulatorJourney") }
            throw AssertionError("tag '$tag' did not appear within ${timeoutMillis} ms", error)
        }
    }

    /**
     * Runs the node's click action. The semantics action invokes the same
     * handler as a tap without depending on display coordinates, which a
     * headless emulator can shift around system bars. Nodes without a click
     * action fall back to an injected tap.
     */
    private fun SemanticsNodeInteraction.activate() {
        val node = fetchSemanticsNode()
        val actions = node.config
        val clickable = actions.contains(SemanticsActions.OnClick)
        Log.i(
            "EmulatorJourney",
            "activate bounds=" + node.boundsInRoot + " semanticClick=" + clickable +
                " actions=" + actions,
        )
        Log.i(
            "EmulatorJourney",
            "before action clockAuto=${compose.mainClock.autoAdvance} " +
                "clock=${compose.mainClock.currentTime}",
        )
        if (clickable) {
            performSemanticsAction(SemanticsActions.OnClick)
        } else {
            performClick()
        }
        Log.i(
            "EmulatorJourney",
            "after action clockAuto=${compose.mainClock.autoAdvance} " +
                "clock=${compose.mainClock.currentTime}",
        )
        compose.runOnUiThread {
            Log.i(
                "EmulatorJourney",
                "pending before notify=" +
                    androidx.compose.runtime.snapshots.Snapshot.current.hasPendingChanges(),
            )
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        Log.i(
            "EmulatorJourney",
            "after advance clock=${compose.mainClock.currentTime}",
        )
        compose.runOnUiThread {
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            Log.i("EmulatorJourney", "sent apply notifications again")
        }
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            Log.i(
                "EmulatorJourney",
                "after frame $it clock=${compose.mainClock.currentTime}",
            )
        }
        compose.waitForIdle()
        val mainTicked = CountDownLatch(1)
        compose.activityRule.scenario.onActivity { activity ->
            activity.runOnUiThread {
                Log.i("EmulatorJourney", "main thread ran posted tick")
                mainTicked.countDown()
            }
        }
        Log.i(
            "EmulatorJourney",
            "main thread tick within 2s=" +
                mainTicked.await(2, TimeUnit.SECONDS) +
                " clock=${compose.mainClock.currentTime}",
        )
        val dashboard = runCatching {
            compose.onNodeWithTag("tab.dashboard").fetchSemanticsNode().config.toString()
        }.getOrNull()
        val tweaks = runCatching {
            compose.onNodeWithTag("tab.tweaks").fetchSemanticsNode().config.toString()
        }.getOrNull()
        Log.i("EmulatorJourney", "after activate dashboard=$dashboard tweaks=$tweaks")
    }

    @Test
    fun realJourneyStartupScreenWidgetAndJournalExport() {
        val homeLabel = context.getString(R.string.nav_home)
        assertTrue(
            "modify-system-settings is not granted; emulator-journey.sh must run " +
                "'appops set $PACKAGE android:write_settings allow'",
            Settings.System.canWrite(context),
        )

        // 1. The app starts for real: either the first-steps screen opens on a
        // fresh install, or the dashboard shows the device snapshot on a rerun.
        // The header title is visible before the snapshot is read, so wait for
        // the first-steps page or for the "reading" placeholder to disappear.
        val readingLabel = context.getString(R.string.dash_reading)
        try {
            compose.waitUntil(30_000) {
                hasTag("firststeps.root") || (hasText(homeLabel) && !hasText(readingLabel))
            }
        } catch (error: Throwable) {
            throw AssertionError(startupDiagnostics(homeLabel), error)
        }
        Log.i("EmulatorJourney", "startup firststeps=" + hasTag("firststeps.root"))
        if (hasTag("firststeps.root")) {
            // The three step cards push the Later button below the fold on a
            // phone screen; scroll the lazy list to it before tapping.
            compose.onNodeWithTag("firststeps.root")
                .performScrollToNode(hasTestTag("firststeps.later"))
            compose.onNodeWithTag("firststeps.later").activate()
            compose.waitUntil(10_000) { !hasTag("firststeps.root") }
        }
        compose.waitUntil(10_000) { hasTag("quick.tweaks") && !hasText(readingLabel) }

        // 2. A real widget is bound through the system AppWidgetManager and
        // inflated by a real AppWidgetHost, as a launcher would do.
        placeAndRenderWidget()

        // 3. Open the Tweaks tab, find a real settings tweak, expand its
        // card, apply it through the real Settings provider (write_settings
        // granted by CI) and read the value back from the system. This is a
        // public system key (time_12_24): Android refuses private keys such as
        // show_touches from a non-privileged app even with that grant.
        val tweakId = "clock-24-hour"
        waitForTag("tab.tweaks")
        compose.onNodeWithTag("tab.tweaks").activate()
        Log.i("EmulatorJourney", "recreating activity for diagnostics")
        runCatching { compose.activityRule.scenario.recreate() }
        Thread.sleep(3_000)
        Log.i(
            "EmulatorJourney",
            "after recreate firststeps=" + hasTag("firststeps.root") +
                " tweakslist=" + hasTag("tweaks.list"),
        )
        waitForTag("tweaks.list")
        compose.onNodeWithTag("tweaks.list")
            .performScrollToNode(hasTestTag("search.field"))
        waitForTag("search.field")
        compose.onNodeWithTag("search.field").performTextInput(tweakId)
        compose.onNodeWithTag("tweaks.list")
            .performScrollToNode(hasTestTag("tweak.header.$tweakId"))
        compose.onNodeWithTag("tweak.header.$tweakId").activate()
        waitForTag("tweak.apply.$tweakId")
        compose.onNodeWithTag("tweaks.list")
            .performScrollToNode(hasTestTag("tweak.apply.$tweakId"))
        compose.onNodeWithTag("tweak.apply.$tweakId").activate()

        compose.waitUntil(15_000) {
            hasTag("tweak.unsupported.dialog") || hasTag("tweak.revert.$tweakId")
        }
        if (hasTag("tweak.unsupported.dialog")) {
            compose.onNodeWithTag("tweak.unsupported.confirm").activate()
        }
        compose.waitUntil(20_000) {
            hasTag("tweak.revert.$tweakId") || hasTag("tweak.apply.$tweakId")
        }
        assertTrue(
            "$tweakId was not applied; journal did not get a row",
            hasTag("tweak.revert.$tweakId"),
        )
        assertEquals(
            "Settings.System time_12_24 was not written",
            "24",
            Settings.System.getString(context.contentResolver, "time_12_24"),
        )

        // 4. Open Settings, then the journal, and export through the real
        // system picker.
        waitForTag("header.settings")
        compose.onNodeWithTag("header.settings").activate()
        val journalLabel = context.getString(R.string.prefs_shortcut_journal)
        compose.waitUntil(10_000) { hasText(journalLabel) }
        compose.onNodeWithText(journalLabel)
            .performScrollTo()
            .activate()
        compose.waitUntil(20_000) { hasTag("journal.list") || hasTag("journal.empty") }
        assertTrue(
            "the journal screen is empty after applying a tweak",
            hasTag("journal.list"),
        )
        compose.onNodeWithTag("journal.list")
            .performScrollToNode(hasTestTag("journal.export"))
        compose.onNodeWithTag("journal.export").activate()

        acceptSystemSaveDialog()
        val exported = waitForExportedFile()
        assertTrue("exported file is empty", exported.isNotBlank())
        assertTrue("exported file is not the journal header", exported.contains("OriginOS Toolkit"))
        assertTrue(
            "exported file does not name the applied tweak",
            exported.contains("24-hour", ignoreCase = true),
        )
        // Let the document picker finish returning to the app before the rule
        // closes the activity.
        compose.waitUntil(15_000) {
            compose.activityRule.scenario.state == Lifecycle.State.RESUMED && hasTag("journal.list")
        }
    }

    /**
     * What the screen shows when the first wait times out: the window tree
     * and the foreground package separate an app problem from a system dialog.
     */
    private fun startupDiagnostics(homeLabel: String): String {
        val device = UiDevice.getInstance(instrumentation)
        val hierarchy = runCatching {
            java.io.ByteArrayOutputStream().also { device.dumpWindowHierarchy(it) }
                .toString("UTF-8")
        }.getOrDefault("<no window hierarchy>")
        val message = buildString {
            append("startup wait failed (homeLabel='").append(homeLabel).append("')")
            append("; currentPackage=").append(runCatching { device.currentPackageName }.getOrNull())
            append("; firststeps=").append(hasTag("firststeps.root"))
            append("; crashTitle=").append(hasText(context.getString(R.string.crash_title)))
            append("\nwindow hierarchy:\n").append(hierarchy.take(6000))
        }
        Log.e("EmulatorJourney", message)
        return message
    }

    /**
     * Runs a widget-service call with the shell's BIND_APPWIDGET permission.
     * CI also grants the package through `appwidget grantbind`; this keeps the
     * test working with host/allocate calls that check the binder identity.
     */
    private inline fun <T> withShellBindPermission(block: () -> T): T {
        val automation = instrumentation.uiAutomation ?: return block()
        var adopted = false
        runCatching {
            automation.adoptShellPermissionIdentity(Manifest.permission.BIND_APPWIDGET)
            adopted = true
        }
        return try {
            block()
        } finally {
            if (adopted) runCatching { automation.dropShellPermissionIdentity() }
        }
    }

    private fun placeAndRenderWidget() {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, ToolkitWidgetProvider::class.java)
        val host = AppWidgetHost(appContext, HOST_ID)
        var widgetId = -1
        try {
            val startFailure = runCatching {
                withShellBindPermission {
                    instrumentation.runOnMainSync {
                        host.startListening()
                        widgetId = host.allocateAppWidgetId()
                    }
                }
            }.exceptionOrNull()
            if (startFailure != null) {
                throw AssertionError("AppWidgetHost.startListening/allocate failed", startFailure)
            }
            val bound = runCatching {
                withShellBindPermission { manager.bindAppWidgetIdIfAllowed(widgetId, component) }
            }.getOrDefault(false) ||
                runCatching { manager.bindAppWidgetIdIfAllowed(widgetId, component) }.getOrDefault(false)
            assertTrue(
                "AppWidgetManager refused the bind; emulator-journey.sh must run " +
                    "'appwidget grantbind --package ${appContext.packageName} --user 0'",
                bound,
            )
            compose.waitUntil(15_000) { manager.getAppWidgetIds(component).contains(widgetId) }
            val info = manager.getAppWidgetInfo(widgetId)
            assertNotNull("no AppWidgetProviderInfo for the bound widget", info)

            var hostView: AppWidgetHostView? = null
            compose.activityRule.scenario.onActivity { activity ->
                hostView = host.createView(activity, widgetId, info)
                val container = FrameLayout(activity)
                activity.addContentView(container, ViewGroup.LayoutParams(1, 1))
                container.addView(hostView)
                hostView!!.measure(
                    View.MeasureSpec.makeMeasureSpec(560, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(240, View.MeasureSpec.AT_MOST),
                )
                hostView!!.layout(0, 0, 560, 240)
            }
            assertNotNull("AppWidgetHost could not create the widget view", hostView)
            compose.waitUntil(15_000) { (hostView?.childCount ?: 0) > 0 }
        } finally {
            runCatching {
                withShellBindPermission {
                    instrumentation.runOnMainSync {
                        if (widgetId >= 0) host.deleteAppWidgetId(widgetId)
                        host.stopListening()
                        host.deleteHost()
                    }
                }
            }
        }
    }

    private fun acceptSystemSaveDialog() {
        val device = UiDevice.getInstance(instrumentation)
        val deadline = SystemClock.uptimeMillis() + 25_000
        val saveText = Pattern.compile("(?i)^(save|enregistrer|保存)$")
        while (SystemClock.uptimeMillis() < deadline) {
            val save = device.findObject(By.text(saveText))
                ?: device.findObject(By.res("android:id/button1"))
                ?: device.findObject(
                    By.res(
                        Pattern.compile(
                            ".*(action_menu_save|button_save|save_button).*",
                            Pattern.CASE_INSENSITIVE,
                        ),
                    ),
                )
            if (save != null) {
                save.click()
                return
            }
            Thread.sleep(300)
        }
        throw AssertionError(
            "System document picker did not show a Save button (current package: ${device.currentPackageName})",
        )
    }

    private fun waitForExportedFile(): String {
        val deadline = SystemClock.uptimeMillis() + 20_000
        var lastDiscovery = ""
        while (SystemClock.uptimeMillis() < deadline) {
            // DocumentsUI writes in Downloads or Documents on the emulator; list
            // those directly instead of relying on find flags (toybox find does
            // not always support -maxdepth).
            val listing = runCatching {
                shell(
                    "ls -t /storage/emulated/0/Download/originos-journal-*.txt " +
                        "/storage/emulated/0/Documents/originos-journal-*.txt " +
                        "/storage/emulated/0/originos-journal-*.txt 2>/dev/null",
                )
            }.getOrDefault("")
            lastDiscovery = listing
            val path = listing.lineSequence().map { it.trim() }.firstOrNull { it.endsWith(".txt") }
            if (path != null) {
                val content = runCatching { shell("cat '$path'") }.getOrDefault("")
                if (content.isNotBlank()) return content
            }
            Thread.sleep(400)
        }
        throw AssertionError("no exported journal file found under /storage/emulated/0: $lastDiscovery")
    }

    private fun shell(command: String): String {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(descriptor)
            .use { input -> input.readBytes().toString(Charsets.UTF_8) }
    }

    private companion object {
        const val HOST_ID = 0x1307
        const val PACKAGE = "dev.cameleonnbss.originostoolkit.debug"
    }
}

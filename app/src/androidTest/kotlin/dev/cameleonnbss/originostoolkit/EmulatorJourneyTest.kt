package dev.cameleonnbss.originostoolkit

import android.Manifest
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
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

    private fun debloatRows() = compose.onAllNodes(
        SemanticsMatcher("testTag starts with debloat.pkg.") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("debloat.pkg.") == true
        },
    ).fetchSemanticsNodes()

    private fun dismissFirstStepsIfNeeded(timeoutMillis: Long = 5_000) {
        flushCompose()
        val shown = runCatching {
            compose.waitUntil(timeoutMillis) { hasTag("firststeps.root") }
            true
        }.getOrDefault(false)
        if (!shown) return
        compose.onNodeWithTag("firststeps.root")
            .performScrollToNode(hasTestTag("firststeps.later"))
        compose.onNodeWithTag("firststeps.later").activate()
        compose.waitUntil(10_000) { !hasTag("firststeps.root") }
    }

    /**
     * Flushes pending snapshot writes into the test Recomposer and pumps one
     * frame. The instrumented test clock can miss the notification of a write
     * made inside a LaunchedEffect (the first-steps auto-open, for example),
     * which leaves the UI on its previous screen; sending the apply
     * notifications explicitly closes that gap without bypassing the app.
     */
    private fun flushCompose() {
        runCatching {
            compose.runOnUiThread { Snapshot.sendApplyNotifications() }
            compose.waitForIdle()
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
        }
    }

    private fun waitForTag(tag: String, timeoutMillis: Long = 20_000) {
        flushCompose()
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
        if (node.config.contains(SemanticsActions.OnClick)) {
            performSemanticsAction(SemanticsActions.OnClick)
        } else {
            performClick()
        }
        flushCompose()
    }

    @Test
    fun realJourneyStartupScreenWidgetAndJournalExport() {
        val homeLabel = context.getString(R.string.nav_home)
        assertTrue(
            "modify-system-settings is not granted; emulator-journey.sh must run " +
                "'appops set $PACKAGE android:write_settings allow'",
            Settings.System.canWrite(context),
        )

        // 1. The app starts for real. CI clears the app data, so the first-steps
        // screen always auto-opens once the first device read has landed; waiting
        // for it also lets Compose pump its frames instead of racing a partial
        // dashboard. On a rerun with saved preferences it never opens, so fall
        // back to the dashboard after a bounded wait.
        flushCompose()
        val firstStepsShown = runCatching {
            compose.waitUntil(FIRST_STEPS_TIMEOUT_MS) { hasTag("firststeps.root") }
            true
        }.getOrDefault(false)
        if (!firstStepsShown && !hasText(homeLabel)) {
            throw AssertionError(startupDiagnostics(homeLabel))
        }
        if (firstStepsShown) {
            // The three step cards push the Later button below the fold on a
            // phone screen; scroll the lazy list to it before tapping.
            compose.onNodeWithTag("firststeps.root")
                .performScrollToNode(hasTestTag("firststeps.later"))
            compose.onNodeWithTag("firststeps.later").activate()
            compose.waitUntil(10_000) { !hasTag("firststeps.root") }
        }
        try {
            compose.waitUntil(10_000) { hasText(homeLabel) }
        } catch (error: Throwable) {
            throw AssertionError(startupDiagnostics(homeLabel), error)
        }

        // The live battery, storage and memory tiles sit under the hero and
        // read the phone through public APIs. They must be on screen before
        // any Shizuku or settings grant is used.
        waitForTag("dash.status.battery")
        waitForTag("dash.status.storage")
        waitForTag("dash.status.ram")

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
        waitForTag("tweaks.list")
        compose.onNodeWithTag("tweaks.list")
            .performScrollToNode(hasTestTag("search.field"))
        waitForTag("search.field")
        compose.onNodeWithTag("search.field").performTextInput(tweakId)
        flushCompose()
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
        compose.waitUntil(10_000) {
            hasText(context.getString(R.string.prefs_shortcut_journal))
        }
        compose.onNodeWithText(context.getString(R.string.prefs_shortcut_journal))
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
     * Issue #19 retest on a real Android runtime: the installed package list
     * is a vertical list (each row keeps its own band, never drawn on top of
     * the next one) and the next page can be loaded from the bottom.
     */
    @Test
    fun issue19DebloatInstalledRowsKeepTheirOwnBands() {
        dismissFirstStepsIfNeeded()
        val debloatLabel = context.getString(R.string.nav_debloat)
        compose.waitUntil(15_000) { hasTag("tab.debloat") || hasText(debloatLabel) }
        compose.onNodeWithTag("tab.debloat").activate()
        waitForTag("filter.installed")
        compose.onNodeWithTag("filter.installed").performScrollTo().activate()
        compose.waitUntil(20_000) { debloatRows().isNotEmpty() }

        val rows = debloatRows().sortedBy { it.boundsInRoot.top }
        assertTrue("no installed package rows were rendered", rows.isNotEmpty())
        for (index in 1 until rows.size) {
            val previous = rows[index - 1]
            val current = rows[index]
            val previousTag = previous.config.getOrNull(SemanticsProperties.TestTag)
            val currentTag = current.config.getOrNull(SemanticsProperties.TestTag)
            assertTrue(
                "$previousTag bottom=${previous.boundsInRoot.bottom} overlaps " +
                    "$currentTag top=${current.boundsInRoot.top}",
                current.boundsInRoot.top >= previous.boundsInRoot.bottom - 0.5f,
            )
        }
        if (hasTag("debloat.show_more")) {
            val before = rows.size
            compose.onNodeWithTag("debloat.show_more").performScrollTo().activate()
            compose.waitUntil(10_000) { debloatRows().size > before }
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
        val waitText = Pattern.compile("(?i)^(wait|attendre|等待)$")
        while (SystemClock.uptimeMillis() < deadline) {
            // A slow google_apis emulator can raise a launcher ANR dialog over
            // the picker; Wait dismisses it without killing the launcher.
            val wait = device.findObject(By.res("android:id/aerr_wait"))
                ?: device.findObject(By.text(waitText))
            if (wait != null) {
                wait.click()
                Thread.sleep(300)
                continue
            }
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
        val deadline = SystemClock.uptimeMillis() + 25_000
        var lastDiscovery = "no probe ran"
        val resolver = context.contentResolver
        val filename = "originos-journal-%.txt"
        val header = "OriginOS Toolkit"
        // DocumentsUI writes in Downloads on the emulator. The shell command
        // channel runs in the system namespace, where /storage/emulated/0 can
        // look empty; MediaStore sees the same file from the app or the system
        // side, and the /data/media/0 path is the backing directory.
        val storeCollections = listOf(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            MediaStore.Files.getContentUri("external"),
        )
        val directories = listOf(
            "/data/media/0/Download",
            "/data/media/0/Documents",
            "/data/media/0",
            "/storage/emulated/0/Download",
            "/storage/emulated/0/Documents",
            "/storage/emulated/0",
        )
        val rowPattern = Regex("_id=(\\d+)[^\\n]*?_display_name=(originos-journal-[^,\\s]+\\.txt)")
        while (SystemClock.uptimeMillis() < deadline) {
            val probes = StringBuilder()
            for (collection in storeCollections) {
                val cursor = runCatching {
                    resolver.query(
                        collection,
                        arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME),
                        "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?",
                        arrayOf(filename),
                        "${MediaStore.MediaColumns.DATE_ADDED} DESC",
                    )
                }.onFailure { probes.append("$collection query: $it; ") }.getOrNull() ?: continue
                cursor.use {
                    probes.append("$collection rows=${it.count}; ")
                    while (it.moveToNext()) {
                        val id = it.getLong(0)
                        val name = it.getString(1)
                        val content = runCatching {
                            resolver.openInputStream(ContentUris.withAppendedId(collection, id))
                                ?.bufferedReader()?.use { reader -> reader.readText() }
                        }.onFailure { error -> probes.append("$name read: $error; ") }.getOrNull()
                        if (!content.isNullOrBlank() && content.contains(header)) return content
                        probes.append("$collection listed $name without content; ")
                    }
                }
            }
            // UiAutomation executes the command without a shell: no quotes,
            // no redirection and no glob expansion, so pass plain tokens only.
            val rows = runCatching {
                shell("content query --uri content://media/external/downloads --projection _id:_display_name")
            }.onFailure { probes.append("content query: $it; ") }.getOrDefault("")
            if (rows.isNotBlank()) probes.append("content query: ${rows.take(400)}; ")
            for (match in rowPattern.findAll(rows)) {
                val id = match.groupValues[1]
                val content = runCatching {
                    shell("content read --uri content://media/external/downloads/$id")
                }.onFailure { probes.append("content read $id: $it; ") }.getOrDefault("")
                if (content.contains(header)) return content
                probes.append("content read $id: ${content.take(200)}; ")
            }
            for (directory in directories) {
                val listing = runCatching { shell("ls -t $directory") }
                    .onFailure { probes.append("$directory: $it; ") }
                    .getOrDefault("")
                if (listing.isNotBlank()) probes.append("$directory: ${listing.take(300)}; ")
                val name = listing.lineSequence().map { it.trim() }
                    .firstOrNull { it.startsWith("originos-journal-") && it.endsWith(".txt") }
                    ?: continue
                val path = "$directory/$name"
                val content = runCatching { shell("cat $path") }
                    .onFailure { error -> probes.append("cat $path: $error; ") }
                    .getOrDefault("")
                if (content.contains(header)) return content
                probes.append("cat $path: ${content.take(200)}; ")
            }
            lastDiscovery = probes.toString()
            Thread.sleep(400)
        }
        throw AssertionError("no exported journal file found: $lastDiscovery")
    }

    private fun shell(command: String): String =
        UiDevice.getInstance(instrumentation).executeShellCommand(command)

    private companion object {
        const val HOST_ID = 0x1307
        const val PACKAGE = "dev.cameleonnbss.originostoolkit.debug"
        const val FIRST_STEPS_TIMEOUT_MS = 20_000L
    }
}

package dev.cameleonnbss.originostoolkit

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.cameleonnbss.originostoolkit.core.CrashLog
import dev.cameleonnbss.originostoolkit.core.CrashRecovery
import dev.cameleonnbss.originostoolkit.core.JournalExport

/**
 * The recovery screen shown when the app crashed on startup.
 *
 * Deliberately not Compose, not a ViewModel, and not in the app's main process:
 * the whole point is to survive the thing that just killed the app. It uses
 * only platform widgets, because a recovery screen that can itself crash is
 * worse than no recovery screen at all.
 *
 * Two actions come first: reset the saved settings while keeping the journal
 * and the applied changes, or export the journal through the system document
 * picker. Copying the trace and opening the app anyway stay as secondary
 * actions, and a crash that cannot open this screen right away is shown on the
 * next launch instead.
 */
class CrashReportActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val report = CrashLog.read(this).orEmpty()
        // Cleared as soon as it is on screen. The text stays in `report` for the
        // whole life of this screen, but a report the user never tapped through
        // (back, Home, recents) used to greet the next launch all over again.
        // One crash is shown once.
        CrashLog.clear(this)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
        }

        column.addView(
            TextView(this).apply {
                text = getString(R.string.crash_title)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                setPadding(0, 0, 0, dp(8))
                tag = "crash.title"
            },
        )
        column.addView(
            TextView(this).apply {
                text = getString(R.string.crash_hint)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                alpha = 0.7f
                setPadding(0, 0, 0, dp(16))
                tag = "crash.hint"
            },
        )

        column.addView(
            recoveryButton(R.string.crash_reset, "crash.reset") { confirmReset() },
        )
        column.addView(
            recoveryButton(R.string.crash_export, "crash.export") { launchJournalExport() },
        )

        val trace = TextView(this).apply {
            text = report
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            tag = "crash.trace"
        }
        column.addView(
            ScrollView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f,
                )
                setPadding(0, dp(12), 0, dp(12))
                addView(trace)
            },
        )

        column.addView(
            recoveryButton(R.string.crash_copy, "crash.copy") {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.crash_title), report))
                Toast.makeText(this, R.string.crash_copy_done, Toast.LENGTH_SHORT).show()
            },
        )
        column.addView(
            recoveryButton(R.string.crash_continue, "crash.continue") {
                openMain(ignoreCrash = true)
            },
        )

        setContentView(column)
    }

    private fun recoveryButton(labelRes: Int, tagValue: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = getString(labelRes)
            isAllCaps = false
            tag = tagValue
            setOnClickListener { onClick() }
        }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle(R.string.crash_reset_title)
            .setMessage(R.string.crash_reset_body)
            .setNegativeButton(R.string.crash_cancel, null)
            .setPositiveButton(R.string.crash_reset) { _, _ -> resetAndRestart() }
            .show()
    }

    /** Resets saved settings only, then opens the app with the crash waived. */
    internal fun resetAndRestart() {
        runCatching { CrashRecovery.resetSettings(applicationContext) }
        openMain(ignoreCrash = true)
    }

    private fun openMain(ignoreCrash: Boolean) {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                if (ignoreCrash) putExtra(MainActivity.EXTRA_IGNORE_CRASH, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            },
        )
        finish()
    }

    private fun launchJournalExport() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = JournalExport.MIME_TYPE
            putExtra(Intent.EXTRA_TITLE, JournalExport.suggestedName(System.currentTimeMillis()))
        }
        runCatching { startActivityForResult(intent, REQUEST_EXPORT) }
            .onFailure {
                Toast.makeText(this, R.string.crash_export_failed, Toast.LENGTH_SHORT).show()
            }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_EXPORT && resultCode == RESULT_OK) {
            exportTo(data?.data)
        }
    }

    /** Writes the journal to the URI returned by the system picker. */
    internal fun exportTo(uri: Uri?) {
        val written = uri != null && runCatching {
            val text = CrashRecovery.journalText(applicationContext, System.currentTimeMillis())
            JournalExport.write(applicationContext, uri, text)
        }.getOrDefault(false)
        Toast.makeText(
            this,
            if (written) R.string.crash_export_ok else R.string.crash_export_failed,
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        internal const val REQUEST_EXPORT = 0x1307
    }
}

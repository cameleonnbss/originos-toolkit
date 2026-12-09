package dev.cameleonnbss.originostoolkit

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import dev.cameleonnbss.originostoolkit.core.CrashLog

/**
 * Shows the trace of the crash that ended the previous run — before the app
 * starts.
 *
 * Deliberately not Compose, not a ViewModel, and not in the app's main process:
 * the whole point is to survive the thing that just killed the app. It touches
 * exactly one file, and every view here is a platform widget, because a crash
 * screen that can itself crash is worse than no crash screen at all.
 *
 * From here the user can copy the trace, drop it, or continue into the app.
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
            },
        )
        column.addView(
            TextView(this).apply {
                text = getString(R.string.crash_hint)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                alpha = 0.7f
                setPadding(0, 0, 0, dp(16))
            },
        )

        val trace = TextView(this).apply {
            text = report
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = android.graphics.Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        column.addView(
            ScrollView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f,
                )
                addView(trace)
            },
        )

        column.addView(
            Button(this).apply {
                text = getString(R.string.crash_copy)
                setOnClickListener {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.crash_title), report))
                }
            },
        )
        column.addView(
            Button(this).apply {
                text = getString(R.string.crash_continue)
                setOnClickListener {
                    startActivity(
                        Intent(this@CrashReportActivity, MainActivity::class.java)
                            .putExtra(MainActivity.EXTRA_IGNORE_CRASH, true),
                    )
                    finish()
                }
            },
        )

        setContentView(column)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}

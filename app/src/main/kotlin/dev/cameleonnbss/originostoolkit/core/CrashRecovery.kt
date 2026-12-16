package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The two recovery actions on the crash screen, kept out of the Activity so
 * their effect can be checked without a phone.
 *
 * Resetting clears only the `settings` file: the journal, the modification
 * history, saved configuration snapshots and the crash trace live in other
 * files and stay where they are. Exporting reads the same history as the
 * Journal screen, newest first, and formats it with the same exporter.
 */
object CrashRecovery {

    fun resetSettings(context: Context) {
        Prefs(context).resetSettings()
    }

    /** The journal rows, newest first, as shown on the Journal screen. */
    fun journalEntries(context: Context): List<Modification> =
        SharedPrefsModificationStore(context).load().reversed()

    fun journalText(context: Context, now: Long): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            .format(Date(now))
        return JournalExport.format(
            context = context,
            entries = journalEntries(context),
            exportedAt = stamp,
        )
    }
}

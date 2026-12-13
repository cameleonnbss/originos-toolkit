package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Writes a backup into the app's own cache and exposes it through FileProvider.
 *
 * A raw `file://` path is never put in the share intent: StrictMode refuses it
 * on modern Android, and the receiving app could not read it anyway. The
 * content URI grants one read to the app the user picks.
 */
object ConfigShare {

    const val MIME_TYPE = "application/json"

    fun authority(context: Context): String = "${context.packageName}.files"

    fun writeSharedFile(context: Context, json: String): Uri {
        val directory = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(directory, "originos-toolkit-${System.currentTimeMillis()}.json")
        file.writeText(json)
        prune(directory)
        return FileProvider.getUriForFile(context, authority(context), file)
    }

    fun shareIntent(context: Context, json: String): Intent {
        val uri = writeSharedFile(context, json)
        return Intent(Intent.ACTION_SEND).apply {
            type = MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // The chooser is launched by the caller; the clip data keeps older
            // receivers working, which only look at the grant on the intent.
            clipData = android.content.ClipData.newRawUri("OriginOS Toolkit backup", uri)
        }
    }

    /** At most five shared files, so repeated sharing does not grow the cache. */
    private fun prune(directory: File) {
        directory.listFiles()
            ?.filter { it.isFile && it.extension == "json" }
            ?.sortedByDescending { it.lastModified() }
            ?.drop(4)
            ?.forEach { it.delete() }
    }
}

/**
 * Reads a configuration from an `ACTION_VIEW` intent.
 *
 * This is the only place an external content URI enters the app. The content
 * resolver is used, never `File(uri.path)`, and the read is capped so a huge
 * file cannot freeze the main thread.
 */
object ConfigImport {

    const val MAX_BYTES = 2 * 1024 * 1024

    fun read(context: Context, intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        // A content URI only. Accepting file:// here would let a caller point the
        // app at a path and turn a read grant into an existence oracle.
        if (uri.scheme != "content") return null

        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(16 * 1024)
            val output = java.io.ByteArrayOutputStream()
            while (output.size() < MAX_BYTES) {
                val read = stream.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        } ?: return null
        if (bytes.size >= MAX_BYTES) return null
        return runCatching { bytes.toString(Charsets.UTF_8) }.getOrNull()
    }
}

/**
 * The three static App Shortcuts, decoded without Android resources.
 *
 * Keeping the mapping here means the manifest XML, the resource XML and the
 * navigation test all consult one table instead of three copies of a string.
 */
data class ShortcutDestination(
    val route: String,
    val filter: TweakFilter? = null,
    val focusSearch: Boolean = false,
)

object ShortcutRoutes {

    const val SCHEME = "originostoolkit"
    const val HOST = "shortcut"

    fun uri(name: String): Uri = Uri.parse("$SCHEME://$HOST/$name")

    fun parse(uri: Uri?): ShortcutDestination? {
        if (uri?.scheme != SCHEME || uri.host != HOST) return null
        return when (uri.path?.trim('/')) {
            "search" -> ShortcutDestination("tweaks", focusSearch = true)
            "favorites" -> ShortcutDestination("tweaks", filter = TweakFilter.FAVORITES)
            "journal" -> ShortcutDestination("journal")
            else -> null
        }
    }
}

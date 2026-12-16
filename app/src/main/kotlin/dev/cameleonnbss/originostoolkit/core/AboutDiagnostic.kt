package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import dev.cameleonnbss.originostoolkit.BuildConfig
import dev.cameleonnbss.originostoolkit.R
import java.util.Locale

/** The facts the compact diagnostic report copies from About. */
data class AboutDiagnosticInput(
    val versionName: String,
    val versionCode: Int,
    val channel: String,
    val device: String,
    val androidRelease: String,
    val sdk: Int,
    val densityDpi: Int,
    val densityScale: Float,
    val widthPx: Int,
    val heightPx: Int,
    val themeStyle: String,
    val themeMode: String,
    val language: String,
    val journal: List<Modification>,
)

/**
 * The short report copied by the **Diagnostic** button on About.
 *
 * It is English on purpose, like the full diagnostic report and the crash
 * trace: one report reads the same in every issue. Every value is flattened to
 * one line and capped, so a tweak name cannot forge a new line, and the last
 * [MAX_JOURNAL_LINES] journal rows are the only history included.
 */
object AboutDiagnostic {

    /** The report carries the last twenty journal rows, never the whole log. */
    const val MAX_JOURNAL_LINES = 20

    /** Longest single value; keeps one fact on one line. */
    const val MAX_VALUE = 160

    private val WHITESPACE = Regex("\\s+")

    fun build(input: AboutDiagnosticInput): String = buildString {
        appendLine("OriginOS Toolkit diagnostic report")
        appendLine("Version: ${value(input.versionName)} (${input.versionCode})")
        appendLine("Channel: ${value(input.channel)}")
        appendLine(
            "Device: ${value(input.device)} · Android ${value(input.androidRelease)} " +
                "(SDK ${input.sdk})",
        )
        appendLine(
            "Density: ${input.densityDpi} dpi " +
                "(${"%.2f".format(Locale.US, input.densityScale)}x) · " +
                "${input.widthPx}x${input.heightPx}",
        )
        appendLine("Theme: ${value(input.themeStyle)} · ${value(input.themeMode)}")
        appendLine("Language: ${value(input.language)}")
        appendLine("Journal (last $MAX_JOURNAL_LINES lines, oldest first):")
        if (input.journal.isEmpty()) {
            appendLine("- No entry")
        } else {
            input.journal.takeLast(MAX_JOURNAL_LINES).forEach { entry ->
                appendLine(
                    "- ${value(entry.at)} · ${entry.kind.name} · " +
                        "${value(entry.tweakName)} [${value(entry.tweakId)}] · " +
                        "${value(entry.oldValue, "—")} → ${value(entry.newValue, "—")}",
                )
            }
        }
    }

    private fun value(raw: String?, fallback: String = "unknown"): String {
        val text = raw.orEmpty().replace(WHITESPACE, " ").trim()
        if (text.isEmpty()) return fallback
        return if (text.length <= MAX_VALUE) text else text.take(MAX_VALUE - 1) + "…"
    }
}

/** Reads the real device and preferences for [AboutDiagnostic.build]. */
object AboutDiagnosticReader {

    fun build(context: Context): String = AboutDiagnostic.build(input(context))

    fun input(context: Context): AboutDiagnosticInput {
        val prefs = Prefs(context)
        val appearance = Appearance.read(prefs)
        val configuration = context.resources.configuration
        val systemDark =
            (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        val mode = when (appearance.mode) {
            ThemeMode.SYSTEM -> "system (${if (systemDark) "dark" else "light"})"
            ThemeMode.LIGHT -> "light"
            ThemeMode.DARK -> "dark"
        }
        val metrics = context.resources.displayMetrics
        val systemLanguage = runCatching {
            configuration.locales[0].toLanguageTag()
        }.getOrDefault("system")
        val language = prefs.languageTag.takeIf { it.isNotBlank() } ?: systemLanguage
        val maker = listOf(Build.MANUFACTURER, Build.BRAND)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("unknown", ignoreCase = true) }
            .distinct()
            .joinToString(" / ")
        val model = Build.MODEL.trim().ifEmpty { "unknown" }
        val device = if (maker.isEmpty() || model.contains(maker, ignoreCase = true)) {
            model
        } else {
            "$maker $model"
        }
        val journal = runCatching {
            SharedPrefsModificationStore(context).load().takeLast(AboutDiagnostic.MAX_JOURNAL_LINES)
        }.getOrDefault(emptyList())
        return AboutDiagnosticInput(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            channel = context.getString(R.string.about_channel_beta),
            device = device,
            androidRelease = Build.VERSION.RELEASE,
            sdk = Build.VERSION.SDK_INT,
            densityDpi = metrics.densityDpi,
            densityScale = metrics.density,
            widthPx = metrics.widthPixels,
            heightPx = metrics.heightPixels,
            themeStyle = appearance.style.id,
            themeMode = mode,
            language = language,
            journal = journal,
        )
    }
}

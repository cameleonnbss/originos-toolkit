package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.Ops
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import java.util.Locale

/**
 * Everything the diagnostic report may say, as plain values.
 *
 * There is no `Context` here on purpose: the report is built by a pure function,
 * so its shape — and what it refuses to print — is pinned by JVM tests. That
 * matters more for this text than for any other, because it is written to leave
 * the phone and land in a public issue.
 *
 * [preferences] is the same snapshot the backup writes. A `null` there means
 * "not set", which the report prints as off or as the system default.
 */
data class DiagnosticInput(
    val appVersion: String = "unknown",
    val appVersionCode: Int = 0,
    val generatedAt: String = "",
    val device: DeviceSnapshot = DeviceSnapshot(),
    val currentHz: Float? = null,
    val supportedHz: List<Float> = emptyList(),
    val shizuku: ShizukuState = ShizukuState(),
    val runner: String = "",
    val level: AccessLevel = AccessLevel.NONE,
    val helperVersion: Int? = null,
    val helperStart: String = "",
    val helperError: String? = null,
    val writeSettings: Boolean = false,
    val usageAccess: Boolean = false,
    val overlayAccess: Boolean = false,
    val notificationAccess: Boolean = false,
    val preferences: BackupPreferences = BackupPreferences(),
    val overlayEnabled: Boolean = false,
    val frameLockHz: Int = 0,
    val perAppRates: Map<String, Int> = emptyMap(),
    val journal: List<JournalEntry> = emptyList(),
    val failures: List<FailureRecord> = emptyList(),
)

/**
 * The text the *Copy a diagnostic report* row puts on the clipboard.
 *
 * Three rules shape it:
 *
 * - **A value for every fact.** A healthy phone must read as a list of answers
 *   (`granted`, `not running`, `none`, `not pinned`), not as empty sections that
 *   only make sense when something is wrong.
 * - **Nothing that identifies the person.** No account, serial number, Android
 *   ID, IP address, notification content, file path or build fingerprint. The
 *   journal's free-text note is left out too: a restored file could carry any
 *   text in it. The only app names are the package names of the rates the user
 *   set, because that *is* the setting being reported.
 * - **One fact per line.** Every external value is flattened and capped, so a
 *   crafted tweak name cannot forge a section or a bullet.
 *
 * It is English on purpose, like the crash trace: one issue then reads the same
 * for every report, whatever language the app is set to.
 */
object Diagnostics {

    /** Journal rows shown; beyond this the report says how many were left out. */
    const val MAX_JOURNAL_ROWS = 25

    /** Inverse commands shown per row: enough to see a bad revert, not a dump. */
    const val MAX_INVERSE_STEPS = 4

    /** A failure is one line; more than this is not a report, it is a log file. */
    const val MAX_FAILURE_ROWS = 10

    /** Longest single value; keeps one fact on one line. */
    const val MAX_VALUE = 160

    private val WHITESPACE = Regex("\\s+")

    fun build(input: DiagnosticInput): String = buildString {
        val choices = input.preferences

        appendLine("## OriginOS Toolkit diagnostics")
        appendLine()
        appendLine(
            "Generated ${value(input.generatedAt)} by ${value(input.appVersion)} " +
                "(${input.appVersionCode}).",
        )
        appendLine("Paste this report into a GitHub issue. It has no account, serial number,")
        appendLine("Android ID, IP address or notification content.")
        appendLine()

        appendLine("### Device")
        appendLine("- Android: ${value(input.device.androidRelease)} (SDK ${input.device.sdk})")
        appendLine("- Phone: ${phone(input.device)}")
        appendLine("- OriginOS: ${originOs(input.device)}")
        appendLine("- Display: ${display(input)}")
        appendLine()

        appendLine("### Access")
        appendLine("- Shizuku: ${shizuku(input.shizuku)}")
        input.helperVersion?.let { appendLine("- Shizuku version: $it") }
        if (input.helperStart.isNotBlank()) {
            appendLine("- Shizuku start method: ${value(input.helperStart)}")
        }
        appendLine("- Shell: ${value(input.runner)} · level ${input.level.name}")
        appendLine(
            "- Shell helper: " +
                (input.helperError?.let { "error: ${value(it)}" } ?: "no error reported"),
        )
        appendLine("- Modify system settings: ${granted(input.writeSettings)}")
        appendLine("- Usage access: ${granted(input.usageAccess)}")
        appendLine("- Draw over other apps: ${granted(input.overlayAccess)}")
        appendLine("- Notification access: ${granted(input.notificationAccess)}")
        appendLine()

        appendLine("### Settings")
        appendLine("- Experimental tweaks: ${onOff(choices.experimentalEnabled == true)}")
        appendLine("- Verified entries only: ${onOff(choices.verifiedOnly == true)}")
        appendLine("- Advanced tools: ${onOff(choices.advancedMode == true)}")
        appendLine("- Default refresh rate: ${rate(choices.defaultRefreshRate)}")
        appendLine("- Last rate picked: ${rate(choices.lastRefreshTargetHz)}")
        appendLine(
            "- Frame lock: " +
                if (input.frameLockHz > 0) "${input.frameLockHz} Hz" else "not pinned",
        )
        appendLine("- Refresh watcher: ${onOff(choices.refreshWatcherEnabled == true)}")
        appendLine("- FPS overlay: ${onOff(input.overlayEnabled)}")
        appendLine(
            "- Island recast: ${onOff(choices.islandRecastEnabled == true)} · " +
                "${choices.islandApps.orEmpty().size} app(s) · " +
                "${choices.islandTemplates.orEmpty().size} template override(s)",
        )
        val rates = input.perAppRates.toSortedMap()
        appendLine("- Per-app rates: ${if (rates.isEmpty()) "none" else "${rates.size} app(s)"}")
        rates.forEach { (packageName, hz) -> appendLine("  - ${value(packageName)}: $hz Hz") }
        appendLine("- Language: ${language(choices.languageTag)}")
        appendLine(
            "- Theme: ${value(choices.themeStyle, "default")} · " +
                value(choices.themeMode, "system"),
        )
        appendLine("- Launcher icon: ${value(choices.iconStyle, "default")}")
        appendLine("- Dismissed suggestions: ${choices.dismissedSuggestions?.size ?: 0}")
        appendLine()

        appendLine("### Recent failures")
        if (input.failures.isEmpty()) {
            appendLine("- No failure recorded")
        } else {
            input.failures.takeLast(MAX_FAILURE_ROWS).forEach { failure ->
                appendLine(
                    "- ${value(failure.at)} · ${value(failure.tweakId)} · " +
                        value(failure.message),
                )
            }
        }
        appendLine()

        appendLine("### Journal")
        if (input.journal.isEmpty()) {
            appendLine("- Entries: none · nothing was applied from this app")
        } else {
            val shown = input.journal.takeLast(MAX_JOURNAL_ROWS)
            val total = input.journal.size
            appendLine(
                if (shown.size < total) {
                    "- Entries: $total, showing the last ${shown.size}, oldest first"
                } else {
                    "- Entries: $total, oldest first"
                },
            )
            shown.forEach { entry ->
                appendLine(
                    "- ${value(entry.appliedAt)} · ${value(entry.tweakId)} · " +
                        "${value(entry.name)} · ${entry.inverse.size} undo step(s)",
                )
                // An inverse is an action, not a command: one action can be
                // several calls, and a restored file can carry an op this build
                // no longer knows. Both cases stay readable instead of throwing.
                val commands = entry.inverse.flatMap { step ->
                    runCatching { Ops.shellCalls(step).map { it.render() } }
                        .getOrElse { listOf("<unknown step ${step.op}>") }
                }
                commands.take(MAX_INVERSE_STEPS).forEach { command ->
                    appendLine("  - ${value(command)}")
                }
                if (commands.size > MAX_INVERSE_STEPS) {
                    appendLine("  - (+${commands.size - MAX_INVERSE_STEPS} more)")
                }
                // entry.note is deliberately not printed: it is free text, and a
                // restored backup can carry anything in it.
            }
        }
        appendLine()

        appendLine("### Privacy")
        appendLine(
            "- No account, serial number, Android ID, IP address or notification content.",
        )
        appendLine(
            "- App package names appear in the rates and journal above; review them " +
                "before you paste.",
        )
    }

    private fun phone(device: DeviceSnapshot): String {
        val makers = listOf(device.brand, device.manufacturer)
            .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
            .distinct()
        return if (makers.isEmpty()) {
            value(device.model)
        } else {
            "${value(device.model)} · ${makers.joinToString(" / ") { value(it) }}"
        }
    }

    private fun originOs(device: DeviceSnapshot): String {
        val version = device.originOsVersion
        val name = device.originOsName
        val build = device.originOsBuild
        return when {
            version != null -> buildString {
                append(value(version))
                if (name != null && name != version) append(" (").append(value(name)).append(")")
                if (build != null) append(" · build ").append(value(build))
            }
            name != null -> value(name)
            device.isVivo -> "version not readable from this app"
            else -> "not a Vivo/iQOO build"
        }
    }

    private fun display(input: DiagnosticInput): String {
        val parts = mutableListOf<String>()
        parts += input.device.resolution ?: "resolution unknown"
        input.device.density?.let { parts += "$it dpi" }
        input.currentHz?.let { parts += "${hz(it)} now" }
        parts += if (input.supportedHz.isEmpty()) {
            "modes not readable"
        } else {
            "modes " + input.supportedHz.joinToString(" / ") { hz(it) }
        }
        return parts.joinToString(" · ")
    }

    private fun hz(raw: Float): String =
        if (raw == raw.toInt().toFloat()) "${raw.toInt()} Hz" else "%.1f Hz".format(Locale.US, raw)

    private fun shizuku(state: ShizukuState): String = when {
        state.ready -> "running, permission granted"
        state.binderAlive -> "running, permission not granted"
        else -> "not running"
    }

    private fun rate(stored: Int?): String = when {
        stored == null -> "not set"
        stored <= 0 -> "system default"
        else -> "$stored Hz"
    }

    private fun language(tag: String?): String =
        tag?.takeIf { it.isNotBlank() } ?: "system"

    private fun granted(value: Boolean): String = if (value) "granted" else "not granted"

    private fun onOff(value: Boolean): String = if (value) "on" else "off"

    /** One line, capped; a missing or blank value becomes [fallback]. */
    private fun value(raw: String?, fallback: String = "unknown"): String {
        val text = raw.orEmpty().replace(WHITESPACE, " ").trim()
        if (text.isEmpty()) return fallback
        return if (text.length <= MAX_VALUE) text else text.take(MAX_VALUE - 1) + "…"
    }
}

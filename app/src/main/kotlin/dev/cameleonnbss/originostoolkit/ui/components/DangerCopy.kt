package dev.cameleonnbss.originostoolkit.ui.components

import androidx.annotation.StringRes
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.model.Tweak

/**
 * The two localized sentences shown before a risky tweak.
 *
 * The catalog stays the source of truth for *which* tweaks are risky, and keeps
 * an English fallback for the CLI and the generated docs. The app asks this
 * table first so a French or Chinese build never shows the English data verbatim
 * in its last confirmation step.
 */
object DangerCopy {

    /**
     * True for every tweak that must ask before it writes.
     *
     * A catalog notice is not the only reason to ask: a one-shot with no revert
     * can still surprise someone, so the irreversibility flag asks too. The
     * catalog test keeps both paths covered by a notice.
     */
    fun requiresConfirmation(tweak: Tweak): Boolean =
        tweak.danger != null || !tweak.reversible

    @StringRes
    fun warningRes(tweakId: String): Int? = when (tweakId) {
        "density-compact" -> R.string.danger_density_warning
        "private-dns-adguard" -> R.string.danger_private_dns_warning
        "enable-wireless-debugging" -> R.string.danger_wireless_warning
        "fixed-performance-mode" -> R.string.danger_fixed_performance_warning
        "trim-caches" -> R.string.danger_trim_caches_warning
        "kill-background-apps" -> R.string.danger_kill_apps_warning
        "doze-force-idle" -> R.string.danger_doze_warning
        "record-fps-sample" -> R.string.danger_fps_sample_warning
        "enable-developer-options" -> R.string.danger_developer_warning
        else -> null
    }

    @StringRes
    fun recoveryRes(tweakId: String): Int? = when (tweakId) {
        "density-compact" -> R.string.danger_density_recovery
        "private-dns-adguard" -> R.string.danger_private_dns_recovery
        "enable-wireless-debugging" -> R.string.danger_wireless_recovery
        "fixed-performance-mode" -> R.string.danger_fixed_performance_recovery
        "trim-caches" -> R.string.danger_trim_caches_recovery
        "kill-background-apps" -> R.string.danger_kill_apps_recovery
        "doze-force-idle" -> R.string.danger_doze_recovery
        "record-fps-sample" -> R.string.danger_fps_sample_recovery
        "enable-developer-options" -> R.string.danger_developer_recovery
        else -> null
    }
}

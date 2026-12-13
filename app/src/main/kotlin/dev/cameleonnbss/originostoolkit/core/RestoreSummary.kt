package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Action

/**
 * What an undo puts back, in the same names the commands use.
 *
 * The journal stores the exact inverse actions; this turns them into one short
 * line for the snackbar. It is deliberately made of values, not prose: the
 * prefix around it is translated, while `show_touches=0` must stay exactly the
 * key and value the phone received.
 */
object RestoreSummary {

    fun describe(actions: List<Action>): String =
        actions.mapNotNull(::one).distinct().joinToString(", ")

    private fun one(action: Action): String? = when (action.op) {
        "settings_put", "device_config_put" ->
            "${action.settingKey}=${action.settingValue}"
        "settings_delete", "device_config_delete" -> "${action.settingKey}=default"
        "pm_enable", "pm_disable" -> action.packageName
        "overlay_enable", "overlay_disable" -> action.packageName
        "wm_density_set" -> "density=${action.string("value")}"
        "svc" -> action.string("service")
        else -> action.target.substringAfterLast('/').ifBlank { action.target }
    }?.takeIf { it.isNotBlank() }
}

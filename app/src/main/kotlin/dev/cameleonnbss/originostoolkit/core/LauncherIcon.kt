package dev.cameleonnbss.originostoolkit.core

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The launcher icon, switchable from Settings → Appearance.
 *
 * Android has no API for "change my icon": the honest way is a set of
 * `activity-alias` entries in the manifest, each pointing at [MainActivity] and
 * each carrying its own icon, of which exactly one is enabled. Switching is
 * therefore a package-manager flag flip, not a reinstall, and every launcher
 * picks it up on its next refresh.
 *
 * The default alias is enabled in the manifest, so a fresh install has an icon
 * before this class ever runs. [apply] enables the target *first* and only then
 * disables the others: doing it the other way round leaves a window with no
 * launcher component at all, and if the process were killed in that window the
 * app would be missing from the launcher until it was reinstalled.
 */
enum class LauncherIcon(
    val id: String,
    val alias: String,
    val label: String,
    val blurb: String,
) {
    GAUGE("gauge", "IconDefault", "Gauge", "An open dial and a coral needle on cobalt."),
    PRISM("prism", "IconGlass", "Prism", "A glass pane over a deep gradient."),
    HAIRLINE("hairline", "IconMinimal", "Hairline", "One thin ring on ink. Almost monochrome.");

    /**
     * Fully-qualified alias component for this package.
     *
     * The manifest declares these with the `${applicationId}` placeholder, not
     * with a leading dot: a relative name resolves against the *namespace*, so on
     * a debug build (`.debug` applicationId suffix) it would point at a class
     * that does not exist and the switch would silently do nothing.
     */
    fun component(context: Context): ComponentName =
        ComponentName(context.packageName, "${context.packageName}.$alias")

    companion object {
        fun fromId(id: String?): LauncherIcon = values().firstOrNull { it.id == id } ?: GAUGE

        /** The icon the user last picked, or the manifest default. */
        fun current(prefs: Prefs): LauncherIcon = fromId(prefs.iconStyle)

        /**
         * Switches the launcher icon. Returns false only when the package
         * manager refused every write, which in practice means a device that
         * blocks component changes.
         */
        fun apply(context: Context, prefs: Prefs, icon: LauncherIcon): Boolean {
            val manager = context.packageManager
            val enabled = runCatching {
                manager.setComponentEnabledSetting(
                    icon.component(context),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }.isSuccess

            if (!enabled) return false

            values().filter { it != icon }.forEach { other ->
                runCatching {
                    manager.setComponentEnabledSetting(
                        other.component(context),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
            prefs.iconStyle = icon.id
            return true
        }
    }
}

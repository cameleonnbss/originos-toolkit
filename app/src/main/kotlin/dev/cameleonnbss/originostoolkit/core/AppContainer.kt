package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.CatalogParser
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.shell.ShellProvider
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner

/** An installed, launchable app — the unit the per-app refresh picker works on. */
data class AppEntry(val packageName: String, val label: String)

/** One installed package, with the two things a debloat list needs to be readable. */
data class PackageEntry(
    val packageName: String,
    val label: String,
    /** `ApplicationInfo.enabled` for this user: false is what `pm disable-user` leaves behind. */
    val enabled: Boolean,
)

/**
 * Manual dependency container.
 *
 * The app is small enough that a DI framework would be more moving parts than it
 * is worth, and holding the object graph in one readable class is a feature when
 * you are auditing something that has shell privileges.
 */
class AppContainer(
    val appContext: Context,
    /**
     * Test seam only: a test can pass an engine with a blocking runner. In the
     * app this is `null`, so production always builds the real engine below.
     */
    engineOverride: TweakEngine? = null,
) {

    val prefs: Prefs = Prefs(appContext)

    val journalStore: JournalStore = SharedPrefsJournalStore(appContext)

    /** Append-only log of apply, revert and reapply events. */
    val historyStore: ModificationStore = SharedPrefsModificationStore(appContext)

    /** The ten safety points taken before each apply. */
    val snapshots: SnapshotStore = SharedPrefsSnapshotStore(appContext)

    /** Last failed commands, for the diagnostic report only. */
    val failureStore: FailureStore = SharedPrefsFailureStore(appContext)

    /** Export and restore of the choices above; see `Backup.kt`. */
    val backup: BackupManager = BackupManager(prefs, journalStore)

    val shellProvider = ShellProvider(appContext)

    val engine = engineOverride ?: TweakEngine(shellProvider, journalStore, historyStore, snapshots)

    /** The shell we currently talk to; re-resolved on every call. */
    val shell: ShellRunner get() = shellProvider.active

    var catalogError: String? = null
        private set

    /**
     * The catalog ships in assets and *is* the repository's `catalog` directory,
     * wired through Gradle, so the CLI and the app can never disagree about what
     * a tweak does.
     */
    val catalog: Catalog = runCatching { CatalogParser.parseAssets(appContext.assets) }
        .onFailure { error -> catalogError = error.message ?: "catalog could not be parsed" }
        .getOrElse {
            Catalog(
                version = 0,
                updatedAt = "",
                categories = emptyList(),
                tweaks = emptyList(),
                profiles = emptyList(),
                awesome = emptyList(),
            )
        }

    /** The same undo path the UI calls, with its message built here. */
    val undo = TweakUndo(engine, catalog, appContext)

    fun currentRefreshRate(): Float? = DeviceInfo.currentRefreshRate(appContext)

    fun supportedRefreshRates(): List<Float> = DeviceInfo.supportedRefreshRates(appContext)

    fun snapshot(): DeviceSnapshot = DeviceInfo.read(appContext, shell)

    // -- access ------------------------------------------------------------

    /** The strongest thing the runner we currently have may do. */
    val accessLevel: AccessLevel get() = shell.level

    /** True once the user grants *modify system settings*. */
    fun writeSettingsGranted(): Boolean = shell.canWrite

    /** Why [tweak] cannot be applied right now, or `null` when it can. */
    fun refusalFor(tweak: dev.cameleonnbss.originostoolkit.core.model.Tweak): String? =
        engine.refusalFor(tweak)

    fun writeSettingsIntent(): Intent = SpecialAccess.writeSettingsIntent(appContext)

    /**
     * Every launchable app, for the per-app refresh picker.
     *
     * Resolved through the launcher intent rather than the raw package list:
     * pinning a refresh rate for a background service is meaningless, and
     * OriginOS ships a lot of them.
     */
    fun installedApps(): List<AppEntry> {
        val manager: PackageManager = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return manager.queryIntentActivities(intent, 0)
            .map { resolved ->
                AppEntry(
                    packageName = resolved.activityInfo.packageName,
                    label = resolved.loadLabel(manager).toString(),
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Every installed package, read by this app.
     *
     * `pm list packages` needs the shell user, but a package list does not: the
     * app holds QUERY_ALL_PACKAGES, so the debloat screen can show what is on the
     * phone before Shizuku is anywhere near it. The shell is still preferred when
     * it is up (it is what system settings itself reads), and this is the
     * fallback — and the source of the human-readable names either way.
     */
    fun installedPackages(): List<PackageEntry> {
        val manager: PackageManager = appContext.packageManager
        val packages = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                manager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                manager.getInstalledPackages(0)
            }
        }.getOrDefault(emptyList())

        return packages.mapNotNull { info ->
            val application = info.applicationInfo ?: return@mapNotNull null
            PackageEntry(
                packageName = info.packageName,
                label = runCatching { manager.getApplicationLabel(application).toString() }
                    .getOrDefault(info.packageName),
                enabled = application.enabled,
            )
        }.sortedBy { it.packageName }
    }
}

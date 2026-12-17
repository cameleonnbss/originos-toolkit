package dev.cameleonnbss.originostoolkit

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.cameleonnbss.originostoolkit.core.AppLanguage
import dev.cameleonnbss.originostoolkit.core.ConfigImport
import dev.cameleonnbss.originostoolkit.core.ShortcutRoutes
import dev.cameleonnbss.originostoolkit.core.Appearance
import dev.cameleonnbss.originostoolkit.core.CrashLog
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.SpecialAccess
import dev.cameleonnbss.originostoolkit.core.StartupRecovery
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.service.FavoriteTileService
import dev.cameleonnbss.originostoolkit.service.FpsOverlayService
import dev.cameleonnbss.originostoolkit.service.PerAppRefreshService
import dev.cameleonnbss.originostoolkit.ui.AppNav
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.theme.AuraBackground
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    /**
     * The tab a home-screen component asked for, if it did.
     *
     * Snapshot state rather than a `lateinit` field, because the request can also
     * arrive while the activity is already on screen: `onNewIntent` updates this
     * and the navigation surface reacts.
     */
    private val requestedRoute = mutableStateOf<String?>(null)
    private val requestedFilter = mutableStateOf<String?>(null)
    private val requestedFocusSearch = mutableStateOf(false)
    private val shortcutRequest = mutableStateOf(0)

    /** A config read from an ACTION_VIEW intent, waiting for the user's yes. */
    private val pendingImport = mutableStateOf<String?>(null)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* best effort */ }

    /**
     * The look this activity resolved from preferences before the first frame.
     *
     * Held rather than read inline in `setContent` so the value that actually
     * built the UI can be inspected: a recreation must re-read the saved choice,
     * not keep the one the dead activity had in memory.
     */
    internal var activeThemeStyle: ThemeStyle = ThemeStyle.ORIGIN
        private set

    internal var activeThemeMode: ThemeMode = ThemeMode.SYSTEM
        private set

    /** High contrast is resolved with the look so it can be inspected too. */
    internal var activeHighContrast: Boolean = false
        private set

    /**
     * Where the in-app language choice lands. Pinning the locale here rather than
     * in `setContent` means the whole activity — resources, dialogs, the
     * launcher-provided label — resolves in the chosen language, not just the
     * Compose tree.
     */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase, Prefs(newBase).languageTag))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // A fatal exception from a previous run is shown before the app itself
        // starts: the alternative was a window that closes instantly and a user
        // with nothing to report but "it crashes". The crash screen can send
        // them back here with EXTRA_IGNORE_CRASH set.
        val ignored = intent?.getBooleanExtra(EXTRA_IGNORE_CRASH, false) == true
        if (!ignored && CrashLog.read(this) != null) {
            startActivity(Intent(this, CrashReportActivity::class.java))
            finish()
            return
        }

        val container = (application as OriginOsApp).container
        // The app can be forced light or dark independently of the phone. Bar
        // icons must follow the app's own mode, not the system's: a forced-light
        // app on a dark phone was drawing white status icons on a pale aura.
        val prefs = container.prefs
        // Resolved once per launch. A restart and an activity recreation both
        // come through here, so both read the value that was written to disk.
        val appearance = Appearance.read(prefs)
        activeThemeStyle = appearance.style
        activeThemeMode = appearance.mode
        activeHighContrast = appearance.highContrast
        val appDark = when (activeThemeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM ->
                (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { appDark },
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { appDark },
        )

        askForNotificationPermissionIfNeeded()
        handleIntent(intent)

        setContent {
            // The look is resolved once, from the preferences, and can be changed
            // in Settings → Appearance (which recreates this activity).
            ToolkitTheme(
                style = activeThemeStyle,
                mode = activeThemeMode,
                highContrast = activeHighContrast,
            ) {
                val viewModel: ToolkitViewModel = viewModel(factory = ToolkitViewModel.Factory(container))
                // The aura sits behind everything and the navigation surface draws
                // transparent over it, so the warm/cool wash is continuous from the
                // status bar to the gesture bar instead of being cut off by the
                // scaffold's own background.
                AuraBackground {
                    AppNav(
                        viewModel = viewModel,
                        container = container,
                        startRoute = requestedRoute.value,
                        startFilter = requestedFilter.value,
                        startFocusSearch = requestedFocusSearch.value,
                        startRequest = shortcutRequest.value,
                        pendingImport = pendingImport.value,
                        onImportConsumed = { pendingImport.value = null },
                        // Consumed once: otherwise a rotation replayed the tile's
                        // route and pulled the user off the tab they were on.
                        onRouteHandled = { requestedRoute.value = null },
                        onShortcutHandled = {
                            requestedFilter.value = null
                            requestedFocusSearch.value = false
                        },
                    )
                }
            }
        }
    }

    /**
     * Puts the per-app watcher back on screen, because a foreground service does
     * not survive a reboot, a force-stop or a low-memory kill.
     *
     * The preference records what the user asked for, so the switch had been
     * able to say "on" over a watcher that was not running. Opening the app is
     * the point where that can be checked and corrected. Nothing starts at
     * boot: this still happens only because the user opened the app.
     */
    override fun onStart() {
        super.onStart()
        val prefs = (application as OriginOsApp).container.prefs
        // One rule for reboot, force-stop and a revoked grant: start a service
        // whose grant is present, keep the saved choice when the grant is
        // missing, and do nothing when the user never turned it on.
        StartupRecovery.resume(
            prefs = prefs,
            hasUsageAccess = SpecialAccess.hasUsageAccess(this),
            canDrawOverlays = SpecialAccess.canDrawOverlays(this),
            startWatcher = { PerAppRefreshService.start(this) },
            startOverlay = { FpsOverlayService.start(this) },
            refreshWidgets = { WidgetUpdater.refreshAll(this) },
        )
    }

    /**
     * Re-resolves the automatic dark window when the app comes back. A window
     * that ended while the app was in the background must not leave the light
     * UI on screen until the next cold start.
     */
    override fun onResume() {
        super.onResume()
        val prefs = (application as OriginOsApp).container.prefs
        val next = Appearance.read(prefs)
        if (next.mode != activeThemeMode || next.highContrast != activeHighContrast) {
            activeThemeMode = next.mode
            activeHighContrast = next.highContrast
            recreate()
        }
        // The quick-settings tile reads the journal; ask the system to refresh
        // it whenever the app comes back, instead of waiting for a panel swipe.
        FavoriteTileService.requestRefresh(this)
    }

    /** A second tap on the same component while the app is open still navigates. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /**
     * One entry point for three launch shapes: a widget's route extra, a static
     * App Shortcut URI, and a JSON config opened from a file manager.
     */
    private fun handleIntent(incoming: Intent?) {
        if (incoming == null) return
        val shortcut = ShortcutRoutes.parse(incoming.data)
        if (shortcut != null) {
            requestedRoute.value = shortcut.route
            requestedFilter.value = shortcut.filter?.name
            requestedFocusSearch.value = shortcut.focusSearch
            shortcutRequest.value++
            return
        }

        val extraRoute = incoming.getStringExtra(EXTRA_ROUTE)
        if (extraRoute != null) {
            requestedRoute.value = extraRoute
            requestedFilter.value = incoming.getStringExtra(EXTRA_FILTER)
            requestedFocusSearch.value = incoming.getBooleanExtra(EXTRA_FOCUS_SEARCH, false)
            shortcutRequest.value++
            return
        }

        if (incoming.action == Intent.ACTION_VIEW && incoming.data != null) {
            lifecycleScope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching { ConfigImport.read(this@MainActivity, incoming) }.getOrNull()
                }
                if (raw != null) pendingImport.value = raw
            }
        }
    }

    /**
     * Only needed so the frame-rate overlay and the per-app watcher can show
     * their foreground notification. Denying it does not break the app: the
     * services simply run silently on Android 13+.
     */
    private fun askForNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        /** Extra a home-screen component uses to open the app on a given tab. */
        const val EXTRA_ROUTE = "dev.cameleonnbss.originostoolkit.extra.ROUTE"
        const val EXTRA_FILTER = "dev.cameleonnbss.originostoolkit.extra.FILTER"
        const val EXTRA_FOCUS_SEARCH = "dev.cameleonnbss.originostoolkit.extra.FOCUS_SEARCH"

        /** Set by the crash screen when the user chooses to continue anyway. */
        const val EXTRA_IGNORE_CRASH = "dev.cameleonnbss.originostoolkit.extra.IGNORE_CRASH"

        const val ROUTE_HOME = "dashboard"
        const val ROUTE_REFRESH = "refresh"
    }
}

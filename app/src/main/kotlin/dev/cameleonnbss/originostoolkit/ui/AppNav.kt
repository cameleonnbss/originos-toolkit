package dev.cameleonnbss.originostoolkit.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NotificationImportant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.StringRes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.MonotonicFrameClock
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.AppTheme
import dev.cameleonnbss.originostoolkit.core.FirstSteps
import dev.cameleonnbss.originostoolkit.core.LauncherIcon
import dev.cameleonnbss.originostoolkit.core.SpecialAccess
import dev.cameleonnbss.originostoolkit.core.TweakFilter
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.isUndoable
import dev.cameleonnbss.originostoolkit.ui.components.BrandMark
import dev.cameleonnbss.originostoolkit.ui.components.BusyIndicator
import dev.cameleonnbss.originostoolkit.ui.components.CommandOutputDialog
import dev.cameleonnbss.originostoolkit.ui.components.ConfirmDialog
import dev.cameleonnbss.originostoolkit.ui.components.MessageSnackbarEffect
import dev.cameleonnbss.originostoolkit.ui.components.QuickUndoBar
import dev.cameleonnbss.originostoolkit.ui.components.PreviewDialog
import dev.cameleonnbss.originostoolkit.ui.components.ResultDialog
import dev.cameleonnbss.originostoolkit.ui.theme.LocalReduceMotion
import dev.cameleonnbss.originostoolkit.ui.theme.LocalThemeStyle
import dev.cameleonnbss.originostoolkit.ui.theme.glassPanel
import dev.cameleonnbss.originostoolkit.ui.theme.panelLook
import dev.cameleonnbss.originostoolkit.ui.screens.AboutScreen
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DiagnosticScreen
import dev.cameleonnbss.originostoolkit.ui.screens.EmergencyRollbackScreen
import dev.cameleonnbss.originostoolkit.ui.screens.FirstStepsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.HelpScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ImportReportDialog
import dev.cameleonnbss.originostoolkit.ui.screens.JournalScreen
import dev.cameleonnbss.originostoolkit.ui.screens.OriginIslandScreen
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileFilesScreen
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen

// The label is a resource id rather than a string: this table is a top-level
// constant, so it cannot call `stringResource`, and a resolved string here would
// freeze the language at whatever it was when the class loaded.
private data class Destination(val route: String, @StringRes val labelRes: Int, val icon: ImageVector)

private val DESTINATIONS = listOf(
    // A dashboard glyph, not a memory-chip one: the tab is the page that shows
    // what the app read about this phone, and a RAM chip told nobody that.
    Destination("dashboard", R.string.nav_home, Icons.Filled.Dashboard),
    Destination("tweaks", R.string.nav_tweaks, Icons.Filled.Tune),
    Destination("refresh", R.string.nav_refresh, Icons.Filled.Speed),
    Destination("debloat", R.string.nav_debloat, Icons.Filled.DeleteSweep),
    Destination("originisland", R.string.nav_island, Icons.Filled.NotificationImportant),
    Destination("settings", R.string.nav_settings, Icons.Filled.Settings),
)

/** The header title for a route, including the two routes that are not tabs. */
@StringRes
private fun titleRes(route: String): Int = when (route) {
    "awesome" -> R.string.nav_awesome
    "console" -> R.string.nav_console
    "help" -> R.string.cap_action_help
    "profiles" -> R.string.profiles_title
    "emergency" -> R.string.emergency_title
    "journal" -> R.string.journal_title
    AppRoutes.ABOUT -> R.string.prefs_entry_about
    "firststeps" -> R.string.firststeps_title
    "diagnostic" -> R.string.diag_screen_title
    "settings" -> R.string.nav_settings
    else -> DESTINATIONS.firstOrNull { it.route == route }?.labelRes ?: R.string.nav_home
}

/**
 * What the bottom bar shows.
 *
 * It used to show seven items — these six plus Discover, which was added
 * separately and pushed the count past anything a bottom bar can carry. Material
 * sizes a bar for three to five, and at seven every label shrinks to nothing and
 * the icons stop being distinguishable at a glance. The five that remain are the
 * daily-use tabs; Discover and Settings moved to the header, where they read as
 * "go somewhere else" rather than "this is a place you live".
 */
private val TABS = DESTINATIONS.filter {
    it.route == "dashboard" ||
        it.route == "tweaks" ||
        it.route == "refresh" ||
        it.route == "debloat" ||
        it.route == "originisland"
}

/**
 * The five tabs, shared by the flat bar and the floating glass dock, so the two
 * can never drift apart. A label is one line: Material already sizes the bar for
 * five items, and an ellipsis is better than a second line that moves the icons.
 */
@Composable
private fun RowScope.NavigationItems(currentRoute: String, onSelect: (Destination) -> Unit) {
    val expressive = LocalThemeStyle.current == ThemeStyle.EXPRESSIVE
    // A labelled five-tab bar needs about 60dp per label. At a large font the
    // words cannot fit, so the icons carry the bar and the descriptions stay in
    // the accessibility tree. That is better than a row of clipped labels.
    val showLabels = LocalDensity.current.fontScale < 1.3f
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        // Expressive tints its bar with the same violet as the primary container;
        // the indicator has to come from the secondary family or the selected
        // pill disappears into the bar.
        indicatorColor = if (expressive) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TABS.forEach { destination ->
        NavigationBarItem(
            selected = currentRoute == destination.route,
            modifier = Modifier.testTag("tab.${destination.route}"),
            colors = colors,
            onClick = { onSelect(destination) },
            icon = {
                Icon(
                    destination.icon,
                    // The label is already in the same merged node. A description
                    // too made TalkBack say "Home, Home, tab". At 2x the labels
                    // are hidden, so the icon carries the name there.
                    contentDescription = if (showLabels) {
                        null
                    } else {
                        stringResource(destination.labelRes)
                    },
                )
            },
            label = if (showLabels) {
                {
                    Text(
                        stringResource(destination.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            } else {
                null
            },
        )
    }
}

/**
 * The page bar.
 *
 * A fixed-height bar cannot hold a translated page name at 130 % text or more,
 * and “Retour d’urgence” already needed two lines at 100 % on a 360 dp phone.
 * The row grows to three lines instead of ellipsising the title; the arrow and
 * the two actions keep their 48 dp targets, centred on the row.
 */
@Composable
internal fun PageHeader(
    page: String,
    themeStyle: ThemeStyle,
    denseText: Boolean,
    backVisible: Boolean,
    onBack: () -> Unit,
    onAwesome: () -> Unit,
    onSettings: () -> Unit,
) {
    // Not a fixed-height TopAppBar: a page name such as "Retour d’urgence"
    // wraps at normal size on a 360 dp phone, and a single ellipsised line is
    // exactly the truncation this release removes. The row grows, while the
    // three 48 dp targets stay centred and the transparent header keeps the
    // aura continuous.
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = if (denseText) 72.dp else 64.dp)
            .padding(horizontal = 4.dp, vertical = if (denseText) 8.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (backVisible) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.nav_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        Text(
            stringResource(titleRes(page)),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .semantics { heading() },
            style = when {
                denseText -> MaterialTheme.typography.titleMedium
                themeStyle == ThemeStyle.ORIGIN -> MaterialTheme.typography.headlineSmall
                else -> MaterialTheme.typography.titleLarge
            },
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold,
        )
        IconButton(onClick = onAwesome) {
            Icon(
                Icons.Filled.Explore,
                contentDescription = stringResource(R.string.nav_awesome),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onSettings, modifier = Modifier.testTag("header.settings")) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = stringResource(R.string.nav_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Runs [onResume] every time the lifecycle reaches `RESUMED` again.
 *
 * Extracted so a lifecycle test can prove the return from a system settings
 * screen triggers the read without mounting the whole navigation graph.
 */
@Composable
internal fun OnResumeRefresh(onResume: () -> Unit) {
    LifecycleResumeEffect(onResume) {
        onResume()
        onPauseOrDispose { }
    }
}

/**
 * The navigation surface: five daily-use tabs, plus Discover, which is a
 * reference list rather than something you open every day.
 *
 * [startRoute] is how a home-screen component asks for a tab — the refresh tile
 * opens the refresh screen rather than dropping the user on Home. It is checked
 * against the real destinations, so nothing outside this file can name a route
 * that does not exist.
 */
@Composable
fun AppNav(
    viewModel: ToolkitViewModel,
    container: AppContainer,
    startRoute: String? = null,
    startFilter: String? = null,
    startFocusSearch: Boolean = false,
    /** Changes on every shortcut tap, so the same route can be requested twice. */
    startRequest: Int = 0,
    pendingImport: String? = null,
    onImportConsumed: () -> Unit = {},
    onRouteHandled: () -> Unit = {},
    onShortcutHandled: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val themeStyle = LocalThemeStyle.current
    val reduceMotion = LocalReduceMotion.current
    val denseText = LocalDensity.current.fontScale >= 1.3f
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    // The destination route can carry a `?tweak=` argument, so the page name
    // and the selected tab are decided on its base. Back keeps the full route
    // so a help entry still returns to the page that opened it.
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.DASHBOARD
    val currentPage = AppRoutes.baseRoute(currentRoute)
    val previousRoute = navController.previousBackStackEntry?.destination?.route
    val backTarget = AppRoutes.backTarget(currentRoute, previousRoute)
    // Dispatch instead of popping directly: Settings' pane handler is closer to
    // the top than the navigation handler, so the arrow closes Appearance first.
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val firstStepsProgress = state.firstStepsProgress()
    Log.i(
        "OriginNav",
        "compose route=$currentRoute page=$currentPage top=${navController.currentBackStackEntry?.destination?.route}",
    )
    val lifecycleState = LocalLifecycleOwner.current.lifecycle.currentState
    Log.i("OriginNav", "lifecycle=$lifecycleState")
    LaunchedEffect(Unit) {
        Log.i(
            "OriginNav",
            "frame effect start clock=${coroutineContext[MonotonicFrameClock]?.javaClass?.name} " +
                "interceptor=${coroutineContext[ContinuationInterceptor]?.javaClass?.name}",
        )
        try {
            repeat(6) { index ->
                Log.i("OriginNav", "frame await $index")
                withFrameNanos { Log.i("OriginNav", "frame tick $index") }
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            Log.i("OriginNav", "frame effect cancelled", error)
            throw error
        }
    }
    LaunchedEffect(navController) {
        Log.i("OriginNav", "entry flow collector start")
        try {
            navController.currentBackStackEntryFlow.collect { entry ->
                Log.i("OriginNav", "entry flow ${entry.destination.route}")
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            Log.i("OriginNav", "entry flow cancelled", error)
            throw error
        } finally {
            Log.i("OriginNav", "entry flow ended")
        }
    }
    LaunchedEffect(Unit) {
        Log.i("OriginNav", "delay effect start")
        try {
            delay(200)
            Log.i("OriginNav", "delay effect woke")
        } catch (error: kotlinx.coroutines.CancellationException) {
            Log.i("OriginNav", "delay effect cancelled", error)
            throw error
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        Log.i("OriginNav", "app nav entered")
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val tick = Runnable { Log.i("OriginNav", "handler delayed tick") }
        handler.postDelayed(tick, 500)
        onDispose {
            handler.removeCallbacks(tick)
            Log.i("OriginNav", "app nav disposed")
        }
    }

    // Granting a permission in Android's own settings screens pauses this
    // activity. Re-read the device state on every return to the foreground so
    // the new grant, access level and refresh values appear immediately.
    OnResumeRefresh { viewModel.refresh() }

    // One automatic visit: once shown, or once all three steps are true, About
    // is the only way back. Waiting for the first device read prevents a false
    // "first launch" on an update where the journal is already full.
    LaunchedEffect(state.snapshot, firstStepsProgress, currentRoute) {
        if (state.snapshot == null) return@LaunchedEffect
        if (firstStepsProgress.complete && !container.prefs.firstStepsCompleted) {
            container.prefs.firstStepsCompleted = true
        }
        val shouldShow = FirstSteps.shouldAutoShow(
            autoShownBefore = container.prefs.firstStepsAutoShown,
            completedBefore = container.prefs.firstStepsCompleted,
            progress = firstStepsProgress,
        )
        Log.i("OriginNav", "firstSteps shouldShow=$shouldShow route=$currentRoute complete=${firstStepsProgress.complete}")
        if (shouldShow && currentRoute == AppRoutes.DASHBOARD) {
            container.prefs.firstStepsAutoShown = true
            navController.navigate(AppRoutes.FIRST_STEPS) { launchSingleTop = true }
        }
    }

    // A backup restore can change the look, the language or the launcher icon.
    // Apply the icon alias, then recreate once so the new look and locale are
    // read from disk, instead of asking the user to restart the app by hand.
    LaunchedEffect(state.restoreRestartPending) {
        if (!state.restoreRestartPending) return@LaunchedEffect
        runCatching {
            LauncherIcon.apply(context, container.prefs, LauncherIcon.current(container.prefs))
        }
        viewModel.consumeRestoreRestart()
        AppTheme.apply(context, container.prefs)
    }

    LaunchedEffect(startRoute, startRequest) {
        val route = startRoute?.takeIf { candidate ->
            candidate == AppRoutes.JOURNAL || DESTINATIONS.any { it.route == candidate }
        }
        if (route != null && route != currentRoute) {
            navController.navigate(route) { launchSingleTop = true }
        }
        Log.i("OriginNav", "startRoute=$startRoute current=$currentRoute page=$currentPage")
        // A one-shot request must stay one-shot: keeping it would send the app
        // back to the tile's tab after every recreation (rotation, theme change).
        onRouteHandled()
    }

    // Transient messages ("Reverted 3 tweak(s)", "Still working on the previous
    // action") used to open a modal dialog that the user had to dismiss. They
    // now arrive as a snackbar: same words, one less tap, and the page stays
    // visible behind them.
    val snackbarHostState = remember { SnackbarHostState() }
    val quickUndo = state.quickUndo
    MessageSnackbarEffect(
        message = state.message,
        hostState = snackbarHostState,
        onShown = viewModel::clearMessage,
        actionLabel = quickUndo?.let { stringResource(R.string.action_revert) },
        onAction = quickUndo?.let { undo -> { viewModel.undoQuick(undo.entry) } },
    )

    val openUrl: (String) -> Unit = { url -> context.openUrl(url) }
    val overlayAccess: () -> Unit = { context.startActivity(SpecialAccess.overlaySettingsIntent(context)) }
    val usageAccess: () -> Unit = { context.startActivity(SpecialAccess.usageAccessIntent()) }

    // OriginOS header: the page name on the left, the product mark on the right,
    // exactly how the system's own apps title themselves. Both bars are
    // transparent-ish so the aura behind the page stays continuous.
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                QuickUndoBar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = { data.performAction() },
                )
            }
        },
        topBar = {
            Column {
                PageHeader(
                    page = currentPage,
                    themeStyle = themeStyle,
                    denseText = denseText,
                    backVisible = AppRoutes.showsBackArrow(currentRoute),
                    onBack = {
                        if (backDispatcher != null) {
                            backDispatcher.onBackPressed()
                        } else if (!navController.popBackStack() && backTarget != null) {
                            navController.navigate(backTarget) { launchSingleTop = true }
                        }
                    },
                    onAwesome = {
                        if (currentPage != "awesome") {
                            navController.navigate("awesome") { launchSingleTop = true }
                        }
                    },
                    onSettings = {
                        if (currentPage != AppRoutes.SETTINGS) {
                            // No `popUpTo`: Settings must return to the tab
                            // it was opened from, not always to Home. The
                            // stack is what makes that back route honest.
                            navController.navigate(AppRoutes.SETTINGS) {
                                launchSingleTop = true
                            }
                        }
                    },
                )
                HorizontalDivider(color = hairline)
                BusyIndicator(state.busy)
            }
        },
        bottomBar = {
            if (themeStyle == ThemeStyle.GLASS) {
                // A floating glass dock, not a painted bar: the page keeps
                // showing behind it, and the rim is the same one every card
                // wears. It costs one animated pane, not five.
                val look = panelLook(elevated = true)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .glassPanel(look),
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        // Clip the item ripples and the indicator to the dock's
                        // silhouette; a transparent bar does not do it on its own.
                        modifier = Modifier.clip(look.shape),
                    ) {
                        NavigationItems(
                            currentRoute = currentPage,
                            onSelect = { destination ->
                                Log.i("OriginNav", "select ${destination.route} from $currentPage")
                                if (currentPage != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo("dashboard") { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                                Log.i("OriginNav", "top now ${navController.currentBackStackEntry?.destination?.route}")
                            },
                        )
                    }
                }
            } else {
                Column {
                    HorizontalDivider(color = hairline)
                    NavigationBar(
                        // `fill` (not `elevatedFill`) keeps the bar a surface: the
                        // Expressive elevated fill is the primary container, and a
                        // selected pill of the same colour on that bar is invisible.
                        containerColor = panelLook(elevated = true).fill,
                    ) {
                        NavigationItems(
                            currentRoute = currentPage,
                            onSelect = { destination ->
                                Log.i("OriginNav", "select ${destination.route} from $currentPage")
                                if (currentPage != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo("dashboard") { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                                Log.i("OriginNav", "top now ${navController.currentBackStackEntry?.destination?.route}")
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            // Pages slide past each other; they never sit on top of each other.
            // Any overlap transition (fade, scale, fade-through) keeps two sets
            // of labels at the same coordinates for a moment, and that is what
            // still read as stacked text on the phone. A slide moves the old
            // page fully out of the way before the new one arrives.
            enterTransition = {
                if (reduceMotion) EnterTransition.None
                else slideInHorizontally(tween(240)) { width -> width }
            },
            exitTransition = {
                if (reduceMotion) ExitTransition.None
                else slideOutHorizontally(tween(240)) { width -> -width }
            },
            popEnterTransition = {
                if (reduceMotion) EnterTransition.None
                else slideInHorizontally(tween(220)) { width -> -width }
            },
            popExitTransition = {
                if (reduceMotion) ExitTransition.None
                else slideOutHorizontally(tween(220)) { width -> width }
            },
        ) {
            // One entry point for both shapes of the page. `null` is the
            // general access guide; an id aims at that tweak's reference entry.
            val openHelp: (String?) -> Unit = { tweakId ->
                navController.navigate(AppRoutes.helpRoute(tweakId)) { launchSingleTop = true }
            }
            val help: () -> Unit = { openHelp(null) }
            composable("dashboard") {
                DashboardScreen(
                    state = state,
                    viewModel = viewModel,
                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                    onOpenUrl = openUrl,
                    onRequestOverlayAccess = overlayAccess,
                    onRequestUsageAccess = usageAccess,
                    onOpenHelp = help,
                )
            }
            composable("tweaks") {
                Log.i("OriginNav", "tweaks content composed")
                TweaksScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenHelp = help,
                    initialFilter = startFilter?.let { name ->
                        runCatching { TweakFilter.valueOf(name) }.getOrNull()
                    },
                    focusSearch = startFocusSearch,
                    onShortcutConsumed = onShortcutHandled,
                    onOpenTweakHelp = { tweakId -> openHelp(tweakId) },
                )
            }
            composable("refresh") { RefreshScreen(state, viewModel, usageAccess, onOpenHelp = help) }
            composable("debloat") { DebloatScreen(state, viewModel, onOpenHelp = help) }
            composable("originisland") { OriginIslandScreen() }
            composable("awesome") { AwesomeScreen(state, viewModel, openUrl) }
            composable(AppRoutes.JOURNAL) {
                JournalScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenTweaks = { navController.navigate(AppRoutes.TWEAKS) { launchSingleTop = true } },
                )
            }
            composable(AppRoutes.FIRST_STEPS) {
                FirstStepsScreen(
                    progress = state.firstStepsProgress(),
                    onOpenHelp = help,
                    onRetryHelper = { viewModel.retryShizuku() },
                    onRequestSettings = { viewModel.requestWriteSettings() },
                    onOpenTweaks = {
                        navController.navigate(AppRoutes.TWEAKS) { launchSingleTop = true }
                    },
                    onClose = {
                        if (state.firstStepsProgress().complete) {
                            container.prefs.firstStepsCompleted = true
                        }
                        navController.popBackStack()
                    },
                )
            }
            // The in-app console: the same shell the tweaks use, exposed for
            // one-off commands. Reached from Settings → Tools.
            composable("console") {
                ConsoleScreen(state, viewModel, openUrl, onOpenHelp = help)
            }
            composable("help") {
                HelpScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenUrl = openUrl,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = "help?tweak={tweakId}",
                arguments = listOf(
                    navArgument("tweakId") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                HelpScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenUrl = openUrl,
                    onBack = { navController.popBackStack() },
                    focusTweakId = entry.arguments?.getString("tweakId")?.takeIf(String::isNotBlank),
                )
            }
            composable("profiles") {
                ProfileFilesScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenHelp = help,
                )
            }
            composable("emergency") {
                EmergencyRollbackScreen(
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenHelp = help,
                )
            }
            composable(AppRoutes.ABOUT) {
                AboutScreen(
                    onOpenUrl = openUrl,
                    onOpenFirstSteps = {
                        navController.navigate(AppRoutes.FIRST_STEPS) { launchSingleTop = true }
                    },
                )
            }
            composable("diagnostic") {
                val status = remember(
                    state.shizuku,
                    state.helperError,
                    state.accessLevel,
                    state.writeSettingsGranted,
                ) { viewModel.diagnosticStatus() }
                DiagnosticScreen(
                    status = status,
                    report = viewModel::diagnosticReport,
                    onReconnect = viewModel::reconnectShizuku,
                )
            }
            composable("settings") {
                // Re-read whenever the screen *resumes*, not when the tab
                // changes. The flow this exists for is: tap Grant, land in the
                // system screen, come back. The route never changed during any
                // of that, so keying on it left the row saying "not granted"
                // right after the user had granted it.
                var permissions by remember {
                    mutableStateOf(
                        PermissionsState(
                            overlay = SpecialAccess.canDrawOverlays(context),
                            usage = SpecialAccess.hasUsageAccess(context),
                        ),
                    )
                }
                LifecycleResumeEffect(Unit) {
                    permissions = PermissionsState(
                        overlay = SpecialAccess.canDrawOverlays(context),
                        usage = SpecialAccess.hasUsageAccess(context),
                    )
                    onPauseOrDispose { }
                }
                SettingsScreen(
                    state = state,
                    viewModel = viewModel,
                    prefs = container.prefs,
                    onOpenUrl = openUrl,
                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                    onRequestOverlayAccess = overlayAccess,
                    onRequestUsageAccess = usageAccess,
                    permissions = permissions,
                    onOpenFirstSteps = {
                        navController.navigate(AppRoutes.FIRST_STEPS) { launchSingleTop = true }
                    },
                )
            }
        }
    }

    state.preview?.let { preview -> PreviewDialog(preview) { viewModel.dismissPreview() } }
    state.lastResult?.let { result ->
        val undoable = result.ok && !result.reverted &&
            state.catalog.tweak(result.tweakId)?.isUndoable(state.journal) == true
        ResultDialog(
            result = result,
            onDismiss = viewModel::dismissResult,
            onRevert = if (undoable) {
                {
                    viewModel.dismissResult()
                    viewModel.revertTweak(result.tweakId)
                }
            } else {
                null
            },
        )
    }
    state.commandOutput?.let { output -> CommandOutputDialog(output) { viewModel.dismissCommandOutput() } }

    pendingImport?.let { raw ->
        ConfirmDialog(
            title = stringResource(R.string.import_confirm_title),
            body = stringResource(R.string.import_confirm_body),
            confirmLabel = stringResource(R.string.import_confirm_action),
            onConfirm = {
                onImportConsumed()
                viewModel.importConfig(raw)
            },
            onDismiss = onImportConsumed,
        )
    }

    state.importReport?.let { report ->
        ImportReportDialog(report) { viewModel.dismissImportReport() }
    }
}

private fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No browser installed: nothing sensible to do.
    }
}

package dev.cameleonnbss.originostoolkit.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import dev.cameleonnbss.originostoolkit.core.SpecialAccess
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.isUndoable
import dev.cameleonnbss.originostoolkit.ui.components.BrandMark
import dev.cameleonnbss.originostoolkit.ui.components.BusyIndicator
import dev.cameleonnbss.originostoolkit.ui.components.CommandOutputDialog
import dev.cameleonnbss.originostoolkit.ui.components.MessageSnackbarEffect
import dev.cameleonnbss.originostoolkit.ui.components.PreviewDialog
import dev.cameleonnbss.originostoolkit.ui.components.ResultDialog
import dev.cameleonnbss.originostoolkit.ui.theme.LocalThemeStyle
import dev.cameleonnbss.originostoolkit.ui.theme.glassPanel
import dev.cameleonnbss.originostoolkit.ui.theme.panelLook
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.screens.EmergencyRollbackScreen
import dev.cameleonnbss.originostoolkit.ui.screens.HelpScreen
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                null
            },
        )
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNav(
    viewModel: ToolkitViewModel,
    container: AppContainer,
    startRoute: String? = null,
    onRouteHandled: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val themeStyle = LocalThemeStyle.current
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

    LaunchedEffect(startRoute) {
        val route = startRoute?.takeIf { candidate -> DESTINATIONS.any { it.route == candidate } }
        if (route != null && route != currentRoute) {
            navController.navigate(route) { launchSingleTop = true }
        }
        // A one-shot request must stay one-shot: keeping it would send the app
        // back to the tile's tab after every recreation (rotation, theme change).
        onRouteHandled()
    }

    // Transient messages ("Reverted 3 tweak(s)", "Still working on the previous
    // action") used to open a modal dialog that the user had to dismiss. They
    // now arrive as a snackbar: same words, one less tap, and the page stays
    // visible behind them.
    val snackbarHostState = remember { SnackbarHostState() }
    MessageSnackbarEffect(
        message = state.message,
        hostState = snackbarHostState,
        onShown = viewModel::clearMessage,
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        // One label, never two. A cross-fade drew the old and the
                        // new title on top of each other for 180 ms, which is
                        // exactly the doubled text this app kept being reported
                        // for. The swap is instant and reads as a page change.
                        Text(
                            stringResource(titleRes(currentPage)),
                            // OriginOS sets its page titles large; Expressive
                            // and Glass keep the slightly tighter scale that
                            // their own type ramp already defines.
                            style = if (themeStyle == ThemeStyle.ORIGIN && !denseText) {
                                MaterialTheme.typography.headlineSmall
                            } else {
                                MaterialTheme.typography.titleLarge
                            },
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    },
                    navigationIcon = {
                        // A page reached from another tab gets the same arrow in
                        // every look, with a 48 dp target. Settings keeps its own
                        // pane arrow: a global one would skip the pane.
                        if (AppRoutes.showsBackArrow(currentRoute)) {
                            IconButton(
                                onClick = {
                                    if (backDispatcher != null) {
                                        backDispatcher.onBackPressed()
                                    } else if (!navController.popBackStack() && backTarget != null) {
                                        navController.navigate(backTarget) { launchSingleTop = true }
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.nav_back),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (currentPage != "awesome") {
                                    navController.navigate("awesome") { launchSingleTop = true }
                                }
                            },
                        ) {
                            Icon(
                                Icons.Filled.Explore,
                                contentDescription = stringResource(R.string.nav_awesome),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (currentPage != AppRoutes.SETTINGS) {
                                    // No `popUpTo`: Settings must return to the tab
                                    // it was opened from, not always to Home. The
                                    // stack is what makes that back route honest.
                                    navController.navigate(AppRoutes.SETTINGS) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                        ) {
                            Icon(
                                Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.nav_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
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
                                if (currentPage != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo("dashboard") { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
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
                                if (currentPage != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo("dashboard") { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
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
            enterTransition = { slideInHorizontally(tween(240)) { width -> width } },
            exitTransition = { slideOutHorizontally(tween(240)) { width -> -width } },
            popEnterTransition = { slideInHorizontally(tween(220)) { width -> -width } },
            popExitTransition = { slideOutHorizontally(tween(220)) { width -> width } },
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
                TweaksScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenHelp = help,
                    onOpenTweakHelp = { tweakId -> openHelp(tweakId) },
                )
            }
            composable("refresh") { RefreshScreen(state, viewModel, usageAccess, onOpenHelp = help) }
            composable("debloat") { DebloatScreen(state, viewModel, onOpenHelp = help) }
            composable("originisland") { OriginIslandScreen() }
            composable("awesome") { AwesomeScreen(state, viewModel, openUrl) }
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
}

private fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No browser installed: nothing sensible to do.
    }
}

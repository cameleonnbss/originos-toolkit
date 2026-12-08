package dev.cameleonnbss.originostoolkit.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationImportant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.SpecialAccess
import dev.cameleonnbss.originostoolkit.ui.components.BrandMark
import dev.cameleonnbss.originostoolkit.ui.components.BusyIndicator
import dev.cameleonnbss.originostoolkit.ui.components.CommandOutputDialog
import dev.cameleonnbss.originostoolkit.ui.components.PreviewDialog
import dev.cameleonnbss.originostoolkit.ui.components.ResultDialog
import dev.cameleonnbss.originostoolkit.ui.theme.panelLook
import dev.cameleonnbss.originostoolkit.ui.screens.AwesomeScreen
import dev.cameleonnbss.originostoolkit.ui.screens.ConsoleScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DashboardScreen
import dev.cameleonnbss.originostoolkit.ui.screens.DebloatScreen
import dev.cameleonnbss.originostoolkit.ui.screens.OriginIslandScreen
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.RefreshScreen
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.screens.TweaksScreen

// The label is a resource id rather than a string: this table is a top-level
// constant, so it cannot call `stringResource`, and a resolved string here would
// freeze the language at whatever it was when the class loaded.
private data class Destination(val route: String, @StringRes val labelRes: Int, val icon: ImageVector)

private val DESTINATIONS = listOf(
    Destination("dashboard", R.string.nav_home, Icons.Filled.Memory),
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
fun AppNav(viewModel: ToolkitViewModel, container: AppContainer, startRoute: String? = null) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

    LaunchedEffect(startRoute) {
        val route = startRoute?.takeIf { candidate -> DESTINATIONS.any { it.route == candidate } }
        if (route != null && route != currentRoute) {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    // Transient messages ("Reverted 3 tweak(s)", "Still working on the previous
    // action") used to open a modal dialog that the user had to dismiss. They
    // now arrive as a snackbar: same words, one less tap, and the page stays
    // visible behind them.
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        viewModel.clearMessage()
        snackbarHostState.showSnackbar(message, withDismissAction = message.length > 60)
    }

    val openUrl: (String) -> Unit = { url -> context.openUrl(url) }
    val overlayAccess: () -> Unit = { context.startActivity(SpecialAccess.overlaySettingsIntent(context)) }
    val usageAccess: () -> Unit = { context.startActivity(SpecialAccess.usageAccessIntent()) }

    // OriginOS header: the page name on the left, the product mark on the right,
    // exactly how the system's own apps title themselves. Both bars are
    // transparent-ish so the aura behind the page stays continuous.
    val hairline = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        // The title swaps under the bar rather than blinking, so
                        // the header reads as one continuous surface while the
                        // page under it changes.
                        Crossfade(currentRoute, animationSpec = tween(180), label = "title") { route ->
                            Text(
                                stringResource(titleRes(route)),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                if (currentRoute != "awesome") {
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
                                if (currentRoute != "settings") {
                                    navController.navigate("settings") {
                                        popUpTo("dashboard") { inclusive = false }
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
            Column {
                HorizontalDivider(color = hairline)
                NavigationBar(
                    containerColor = panelLook(elevated = true).elevatedFill,
                ) {
                    TABS.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            colors = itemColors,
                            onClick = {
                                if (currentRoute != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo("dashboard") { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    destination.icon,
                                    contentDescription = stringResource(destination.labelRes),
                                )
                            },
                            label = {
                                Text(
                                    stringResource(destination.labelRes),
                                    style = MaterialTheme.typography.labelSmall,
                                )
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
            // Tabs are siblings, not a stack, so a lateral slide would imply a
            // direction that does not exist. A short cross-fade keeps the
            // bottom bar's indicator meaningfully in place while the page under
            // it changes.
            // A plain cross-fade, no scale: scaling the incoming page while the
            // outgoing one is still fading left two copies of every label on
            // screen long enough to read as stacked text. Fading only keeps the
            // two layers from ever disagreeing on where a line sits.
            enterTransition = { fadeIn(tween(150)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(150)) },
            popExitTransition = { fadeOut(tween(120)) },
        ) {
            composable("dashboard") {
                DashboardScreen(
                    state = state,
                    viewModel = viewModel,
                    onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                    onOpenUrl = openUrl,
                    onRequestOverlayAccess = overlayAccess,
                    onRequestUsageAccess = usageAccess,
                )
            }
            composable("tweaks") { TweaksScreen(state, viewModel) }
            composable("refresh") { RefreshScreen(state, viewModel, usageAccess) }
            composable("debloat") { DebloatScreen(state, viewModel) }
            composable("originisland") { OriginIslandScreen() }
            composable("awesome") { AwesomeScreen(state, viewModel, openUrl) }
            // The in-app console: the same shell the tweaks use, exposed for
            // one-off commands. Reached from Settings → Tools.
            composable("console") { ConsoleScreen(state, viewModel, openUrl) }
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
    state.lastResult?.let { result -> ResultDialog(result) { viewModel.dismissResult() } }
    state.commandOutput?.let { output -> CommandOutputDialog(output) { viewModel.dismissCommandOutput() } }
}

private fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No browser installed: nothing sensible to do.
    }
}

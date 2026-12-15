package dev.cameleonnbss.originostoolkit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import android.view.View
import android.widget.RemoteViews
import dev.cameleonnbss.originostoolkit.MainActivity
import dev.cameleonnbss.originostoolkit.OriginOsApp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.DeviceInfo
import dev.cameleonnbss.originostoolkit.core.FrameLock
import dev.cameleonnbss.originostoolkit.core.IslandRecast
import dev.cameleonnbss.originostoolkit.core.NotificationDigest
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.TweakResult
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuBridge

/**
 * Draws the two home-screen components and handles the one thing they do.
 *
 * The state they show is read here, with the app's own APIs only:
 *
 *  * the panel's rates come from `DisplayManager`, not from the shell;
 *  * the two settings values come from the `system` namespace, which any app may
 *    read;
 *  * the access level is Shizuku's binder state and `Settings.System.canWrite`,
 *    both of which are cheap to ask;
 *  * the applied count is the revert journal's own length.
 *
 * Deliberately *not* here: anything that would make Shizuku spin up its helper
 * process to draw a label. A home-screen tile must be free to render, and the
 * one place a binder is genuinely needed — applying the tweak — is on the other
 * side of an explicit tap.
 */
object WidgetUpdater {

    /** The tweak the 2×2 component switches: the app's headline feature. */
    const val FORCE_MAX_TWEAK = "force-max-refresh-rate"

    /** Internal broadcast the component's chip sends. */
    const val ACTION_TOGGLE_FORCE_MAX = "dev.cameleonnbss.originostoolkit.widget.TOGGLE_FORCE_MAX"

    /** The quick-actions row: cap, pin, undo. */
    const val ACTION_QUICK_CAP = "dev.cameleonnbss.originostoolkit.widget.QUICK_CAP"
    const val ACTION_QUICK_MAX = "dev.cameleonnbss.originostoolkit.widget.QUICK_MAX"
    const val ACTION_QUICK_UNDO = "dev.cameleonnbss.originostoolkit.widget.QUICK_UNDO"

    /** What [QuickActionsWidgetProvider] is allowed to receive. */
    val QUICK_ACTIONS = setOf(ACTION_QUICK_CAP, ACTION_QUICK_MAX, ACTION_QUICK_UNDO)

    /** The notifications + toggles row: torch, DND, Wi-Fi, shade. */
    const val ACTION_NOTIF_TORCH = "dev.cameleonnbss.originostoolkit.widget.NOTIF_TORCH"
    const val ACTION_NOTIF_DND = "dev.cameleonnbss.originostoolkit.widget.NOTIF_DND"
    const val ACTION_NOTIF_WIFI = "dev.cameleonnbss.originostoolkit.widget.NOTIF_WIFI"
    const val ACTION_NOTIF_SHADE = "dev.cameleonnbss.originostoolkit.widget.NOTIF_SHADE"

    /** What [NotifWidgetProvider] is allowed to receive. */
    val NOTIF_ACTIONS = setOf(ACTION_NOTIF_TORCH, ACTION_NOTIF_DND, ACTION_NOTIF_WIFI, ACTION_NOTIF_SHADE)

    private const val REQUEST_TOGGLE = 91
    private const val REQUEST_OPEN_REFRESH = 92
    private const val REQUEST_OPEN_REFRESH_BLOCKED = 93
    private const val REQUEST_OPEN_HOME = 94
    private const val REQUEST_QUICK_CAP = 95
    private const val REQUEST_QUICK_MAX = 96
    private const val REQUEST_QUICK_UNDO = 97
    private const val REQUEST_OPEN_QUICK = 98
    private const val REQUEST_OPEN_TWEAKS = 101
    private const val REQUEST_OPEN_ISLAND = 102
    private const val REQUEST_OPEN_DEBLOAT = 103
    private const val REQUEST_OPEN_NOTIF = 110
    private const val REQUEST_NOTIF_TORCH = 111
    private const val REQUEST_NOTIF_DND = 112
    private const val REQUEST_NOTIF_WIFI = 113
    private const val REQUEST_NOTIF_SHADE = 114
    private const val REQUEST_OPEN_NOTIF_SOURCE = 115
    private const val REQUEST_OPEN_NOTIF_ACCESS = 116

    /** `FLAG_IMMUTABLE` is mandatory from API 31; nothing here is mutated later. */
    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    // -- entry points ------------------------------------------------------

    /** Redraws every placed component. Cheap and safe to call when none exists. */
    fun refreshAll(context: Context) {
        update(context, RefreshWidgetProvider::class.java, ::refreshViews)
        update(context, ToolkitWidgetProvider::class.java, ::toolkitViews)
        update(context, QuickActionsWidgetProvider::class.java, ::quickViews)
        update(context, ShortcutsWidgetProvider::class.java, ::shortcutsViews)
        FavoritesWidgetProvider.refreshAll(context)
        refreshNotifications(context)
    }

    /**
     * Redraws only the notifications tile.
     *
     * The notification listener calls this for every posted or removed
     * notification. Rebuilding the other four tiles at that rate would be work
     * for nothing, and `update` already returns before building anything when
     * the tile is not placed.
     */
    fun refreshNotifications(context: Context) {
        update(context, NotifWidgetProvider::class.java, ::notifViews)
    }

    /**
     * Runs one chip of the quick-actions row.
     *
     * *Cap* is a toggle: tapping it while 60 Hz is already pinned releases the
     * lock, which is why it reads "Uncap" on the tile. It reverts the catalog's
     * force-maximum entry first, for the same reason the app's own picker does —
     * writing a lock on top of a forced maximum would journal the forced value
     * as if it were the phone's.
     */
    fun performQuickAction(context: Context, action: String?): TweakResult? {
        val container = container(context) ?: return null
        val engine = container.engine
        return runCatching {
            when (action) {
                ACTION_QUICK_CAP -> {
                    val alreadyCapped = container.prefs.frameLockHz == 60
                    listOf(FrameLock.TWEAK_ID, FrameLock.MAX_TWEAK_ID).forEach { id ->
                        if (engine.isApplied(id)) engine.revert(container.catalog.tweak(id), id)
                    }
                    if (alreadyCapped) {
                        container.prefs.frameLockHz = 0
                        null
                    } else {
                        engine.apply(FrameLock.tweakFor(60)).also {
                            container.prefs.frameLockHz = 60
                        }
                    }
                }

                ACTION_QUICK_MAX -> toggleForceMax(context)

                ACTION_QUICK_UNDO -> {
                    val last = engine.journal.lastOrNull()
                    if (last == null) {
                        null
                    } else {
                        if (last.tweakId == FrameLock.TWEAK_ID) container.prefs.frameLockHz = 0
                        engine.revert(container.catalog.tweak(last.tweakId), last.tweakId)
                    }
                }

                else -> null
            }
        }.getOrNull()
    }

    /**
     * Applies or reverts [FORCE_MAX_TWEAK] through the real engine.
     *
     * The journal is written by the engine before the first setting is touched,
     * so a tap on the home screen is exactly as revertible as one in the app —
     * the widget is a second door into the same room, not a shortcut around it.
     */
    fun toggleForceMax(context: Context): TweakResult? {
        val container = container(context) ?: return null
        val tweak = container.catalog.tweak(FORCE_MAX_TWEAK) ?: return null
        return runCatching {
            if (container.engine.isApplied(tweak.id)) {
                container.engine.revert(tweak, tweak.id)
            } else {
                container.engine.apply(tweak)
            }
        }.getOrNull()
    }

    // -- views -------------------------------------------------------------

    fun refreshViews(context: Context): RemoteViews {
        val state = refreshState(context)
        val views = RemoteViews(context.packageName, R.layout.widget_refresh)
        views.setInt(R.id.widget_refresh_root, "setBackgroundResource", lookCard(context))

        views.setTextViewText(R.id.widget_refresh_value, state.headline)
        views.setTextViewText(
            R.id.widget_refresh_summary,
            context.getString(R.string.widget_refresh_summary, state.panelText, state.minText),
        )

        val acts = state.action != WidgetAction.NONE
        views.setTextViewText(R.id.widget_refresh_chip, chipLabel(context, state.action))
        views.setInt(
            R.id.widget_refresh_chip,
            "setBackgroundResource",
            if (acts) lookAction(context) else lookChip(context),
        )
        views.setTextColor(
            R.id.widget_refresh_chip,
            if (acts) lookActionText(context) else context.getColor(R.color.widget_muted),
        )

        views.setOnClickPendingIntent(
            R.id.widget_refresh_root,
            openApp(context, MainActivity.ROUTE_REFRESH, REQUEST_OPEN_REFRESH),
        )
        // Without write access the chip is not a dead end: it opens the screen
        // that asks for the grant, which is the only way to fix it.
        views.setOnClickPendingIntent(
            R.id.widget_refresh_chip,
            if (acts) {
                toggle(context)
            } else {
                openApp(context, MainActivity.ROUTE_REFRESH, REQUEST_OPEN_REFRESH_BLOCKED)
            },
        )
        return views
    }

    fun quickViews(context: Context): RemoteViews {
        val container = container(context)
        val capped = container?.prefs?.frameLockHz == 60
        val pinned = runCatching {
            container?.engine?.isApplied(FORCE_MAX_TWEAK) == true
        }.getOrDefault(false)
        val undoable = runCatching { container?.engine?.journal?.size ?: 0 }.getOrDefault(0)

        val views = RemoteViews(context.packageName, R.layout.widget_quick)
        views.setInt(R.id.widget_quick_root, "setBackgroundResource", lookCard(context))
        views.setTextViewText(
            R.id.widget_quick_cap,
            context.getString(if (capped) R.string.widget_quick_uncap else R.string.widget_quick_cap),
        )
        views.setTextViewText(
            R.id.widget_quick_max,
            context.getString(if (pinned) R.string.widget_quick_unpin else R.string.widget_quick_max),
        )
        views.setTextViewText(R.id.widget_quick_undo, context.getString(R.string.widget_quick_undo))
        listOf(R.id.widget_quick_cap, R.id.widget_quick_max, R.id.widget_quick_undo).forEach { id ->
            views.setInt(id, "setBackgroundResource", lookChip(context))
        }

        val status = buildList {
            if (capped) add("60 Hz")
            if (pinned) add(context.getString(R.string.widget_quick_status_max))
            if (undoable > 0) add("$undoable undo")
        }.joinToString(" · ").ifBlank { UNKNOWN }
        views.setTextViewText(R.id.widget_quick_state, status)

        views.setOnClickPendingIntent(
            R.id.widget_quick_root,
            openApp(context, MainActivity.ROUTE_REFRESH, REQUEST_OPEN_QUICK),
        )
        views.setOnClickPendingIntent(
            R.id.widget_quick_cap,
            quickAction(context, ACTION_QUICK_CAP, REQUEST_QUICK_CAP),
        )
        views.setOnClickPendingIntent(
            R.id.widget_quick_max,
            quickAction(context, ACTION_QUICK_MAX, REQUEST_QUICK_MAX),
        )
        views.setOnClickPendingIntent(
            R.id.widget_quick_undo,
            quickAction(context, ACTION_QUICK_UNDO, REQUEST_QUICK_UNDO),
        )
        return views
    }

    /**
     * The four doors of the shortcuts tile.
     *
     * Nothing is read from the device: these are pure navigation, so the tile
     * renders identically before the first refresh and after a reboot.
     */
    fun shortcutsViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_shortcuts)
        views.setInt(R.id.widget_shortcuts_root, "setBackgroundResource", lookCard(context))
        listOf(
            R.id.widget_shortcuts_tweaks,
            R.id.widget_shortcuts_island,
            R.id.widget_shortcuts_refresh,
            R.id.widget_shortcuts_debloat,
        ).forEach { id ->
            views.setInt(id, "setBackgroundResource", lookChip(context))
        }
        views.setOnClickPendingIntent(
            R.id.widget_shortcuts_tweaks,
            openApp(context, "tweaks", REQUEST_OPEN_TWEAKS),
        )
        views.setOnClickPendingIntent(
            R.id.widget_shortcuts_island,
            openApp(context, "originisland", REQUEST_OPEN_ISLAND),
        )
        views.setOnClickPendingIntent(
            R.id.widget_shortcuts_refresh,
            openApp(context, MainActivity.ROUTE_REFRESH, REQUEST_OPEN_REFRESH),
        )
        views.setOnClickPendingIntent(
            R.id.widget_shortcuts_debloat,
            openApp(context, "debloat", REQUEST_OPEN_DEBLOAT),
        )
        return views
    }

    /**
     * The 4×2 notifications + toggles tile.
     *
     * The notification block is honest about the one thing that can be missing:
     * without notification access there is no list to read, so the tile says so
     * and its tap opens the grant screen. The four switches stay live either
     * way, because torch and the shade need no grant at all.
     */
    fun notifViews(context: Context): RemoteViews {
        val access = notificationsGranted(context)
        val latest = if (access) NotificationDigest.snapshot().firstOrNull() else null
        val count = if (access) NotificationDigest.count() else 0

        val views = RemoteViews(context.packageName, R.layout.widget_notif)
        views.setInt(R.id.widget_notif_root, "setBackgroundResource", lookCard(context))
        views.setTextViewText(R.id.widget_notif_count, if (access) countText(count) else UNKNOWN)
        views.setTextColor(
            R.id.widget_notif_count,
            context.getColor(if (count > 0) lookAccent(context) else R.color.widget_muted),
        )

        when {
            !access -> {
                showAppLine(views, context.getString(R.string.widget_notif_access), age = null)
                hideBody(views)
                views.setTextViewText(
                    R.id.widget_notif_headline,
                    context.getString(R.string.widget_notif_access_hint),
                )
                views.setTextColor(R.id.widget_notif_headline, context.getColor(R.color.widget_muted))
                views.setOnClickPendingIntent(
                    R.id.widget_notif_latest,
                    openNotificationAccess(context),
                )
            }

            latest == null -> {
                // Nothing to attribute and no age to print: the one line says it all.
                hideAppLine(views)
                hideBody(views)
                views.setTextViewText(
                    R.id.widget_notif_headline,
                    context.getString(R.string.widget_notif_empty),
                )
                views.setTextColor(R.id.widget_notif_headline, context.getColor(R.color.widget_muted))
                views.setOnClickPendingIntent(R.id.widget_notif_latest, shade(context))
            }

            else -> {
                val headline = latest.title.ifBlank { latest.text }
                showAppLine(views, appLabel(context, latest.packageName), ageText(context, latest.postedAt))
                views.setTextViewText(R.id.widget_notif_headline, headline)
                views.setTextColor(R.id.widget_notif_headline, context.getColor(R.color.widget_text))
                // The body repeats the title when a notification has one and nothing
                // else; printing it twice would look like the doubled text again.
                val body = if (latest.title.isBlank() || latest.text == headline) "" else latest.text
                views.setTextViewText(R.id.widget_notif_text, body)
                views.setViewVisibility(
                    R.id.widget_notif_text,
                    if (body.isBlank()) View.GONE else View.VISIBLE,
                )
                views.setOnClickPendingIntent(
                    R.id.widget_notif_latest,
                    openNotification(context, latest.packageName),
                )
            }
        }

        bindChip(views, context, R.id.widget_notif_torch, Toggles.torchOn(context))
        bindChip(views, context, R.id.widget_notif_dnd, Toggles.dndOn(context))
        bindChip(views, context, R.id.widget_notif_wifi, Toggles.wifiOn(context) == true)
        // The shade chip is a one-shot action, never "on".
        bindChip(views, context, R.id.widget_notif_shade, false)

        views.setOnClickPendingIntent(
            R.id.widget_notif_torch,
            notifAction(context, ACTION_NOTIF_TORCH, REQUEST_NOTIF_TORCH),
        )
        views.setOnClickPendingIntent(
            R.id.widget_notif_dnd,
            if (Toggles.dndGranted(context)) {
                notifAction(context, ACTION_NOTIF_DND, REQUEST_NOTIF_DND)
            } else {
                openDndAccess(context)
            },
        )
        views.setOnClickPendingIntent(
            R.id.widget_notif_wifi,
            if (Toggles.canToggleWifi(context)) {
                notifAction(context, ACTION_NOTIF_WIFI, REQUEST_NOTIF_WIFI)
            } else {
                openWifiPanel(context)
            },
        )
        views.setOnClickPendingIntent(
            R.id.widget_notif_shade,
            notifAction(context, ACTION_NOTIF_SHADE, REQUEST_NOTIF_SHADE),
        )
        views.setOnClickPendingIntent(
            R.id.widget_notif_root,
            openApp(context, MainActivity.ROUTE_HOME, REQUEST_OPEN_NOTIF),
        )
        return views
    }

    /** Runs one chip of the notifications tile. */
    fun performNotifAction(context: Context, action: String?) {
        when (action) {
            ACTION_NOTIF_TORCH -> Toggles.toggleTorch(context)
            ACTION_NOTIF_DND -> Toggles.toggleDnd(context)
            ACTION_NOTIF_WIFI -> Toggles.toggleWifi(context)
            ACTION_NOTIF_SHADE -> Toggles.expandShade(context)
        }
    }

    fun toolkitViews(context: Context): RemoteViews {
        val state = toolkitState(context)
        val views = RemoteViews(context.packageName, R.layout.widget_toolkit)
        views.setInt(R.id.widget_toolkit_root, "setBackgroundResource", lookCard(context))

        views.setTextViewText(R.id.widget_toolkit_title, state.model)
        views.setTextViewText(
            R.id.widget_toolkit_subtitle,
            context.getString(R.string.widget_toolkit_subtitle, state.osLabel, state.panelText),
        )
        views.setTextViewText(R.id.widget_toolkit_density_value, state.densityText)
        views.setTextViewText(R.id.widget_toolkit_panel_value, state.panelText)
        views.setTextViewText(R.id.widget_toolkit_applied_value, state.appliedText)
        views.setTextViewText(R.id.widget_toolkit_access, accessLabel(context, state.level))
        views.setTextColor(
            R.id.widget_toolkit_access,
            context.getColor(if (state.level == AccessLevel.NONE) R.color.widget_muted else lookAccent(context)),
        )
        views.setOnClickPendingIntent(
            R.id.widget_toolkit_root,
            openApp(context, MainActivity.ROUTE_HOME, REQUEST_OPEN_HOME),
        )
        return views
    }

    // -- state -------------------------------------------------------------

    fun refreshState(context: Context): RefreshWidgetState {
        val container = container(context)
        return RefreshWidgetState(
            panelHz = panelMaxHz(context),
            peakSetting = systemSetting(context, "peak_refresh_rate"),
            minSetting = systemSetting(context, "min_refresh_rate"),
            journaled = runCatching { container?.engine?.isApplied(FORCE_MAX_TWEAK) == true }
                .getOrDefault(false),
            canWrite = accessLevel(context) != AccessLevel.NONE,
        )
    }

    fun toolkitState(context: Context): ToolkitWidgetState {
        val container = container(context)
        return ToolkitWidgetState(
            model = Build.MODEL.orEmpty().ifBlank { UNKNOWN },
            // The `ro.vivo.os.*` properties need the shell user, so the component
            // says which Android it is on instead of guessing an OriginOS number.
            osLabel = "Android ${Build.VERSION.RELEASE}",
            densityDpi = context.resources.displayMetrics.densityDpi,
            panelHz = panelMaxHz(context),
            appliedCount = runCatching { container?.engine?.journal?.size ?: 0 }.getOrDefault(0),
            level = accessLevel(context),
        )
    }

    /**
     * The plate a tile is drawn on, following the look chosen in Settings.
     *
     * Text colours are deliberately *not* touched: the layouts already resolve
     * `widget_text`/`widget_muted` from the phone's light or dark mode, and a
     * tile whose fill changed but whose text did not is exactly the kind of
     * half-themed surface that ends up unreadable in one of the two modes.
     */
    internal fun lookStyle(context: Context): ThemeStyle =
        ThemeStyle.fromId(container(context)?.prefs?.themeStyle)

    internal fun lookCard(context: Context): Int = when (lookStyle(context)) {
        ThemeStyle.ORIGIN -> R.drawable.widget_card
        ThemeStyle.EXPRESSIVE -> R.drawable.widget_card_expressive
        ThemeStyle.GLASS -> R.drawable.widget_card_glass
    }

    /** The one accent fill a widget uses when a chip is active. */
    internal fun lookAction(context: Context): Int = when (lookStyle(context)) {
        ThemeStyle.ORIGIN -> R.drawable.widget_action
        ThemeStyle.EXPRESSIVE -> R.drawable.widget_action_expressive
        ThemeStyle.GLASS -> R.drawable.widget_action_glass
    }

    /** The quiet wash a widget uses when a chip is not active. */
    internal fun lookChip(context: Context): Int = when (lookStyle(context)) {
        ThemeStyle.ORIGIN -> R.drawable.widget_chip
        ThemeStyle.EXPRESSIVE -> R.drawable.widget_chip_expressive
        ThemeStyle.GLASS -> R.drawable.widget_chip_glass
    }

    /** The accent colour for small labels such as a favorite's ON state. */
    internal fun lookAccent(context: Context): Int = when (lookStyle(context)) {
        ThemeStyle.ORIGIN -> R.color.widget_accent
        ThemeStyle.EXPRESSIVE -> R.color.widget_accent_expressive
        ThemeStyle.GLASS -> R.color.widget_accent_glass
    }

    internal fun lookActionText(context: Context): Int = context.getColor(
        when (lookStyle(context)) {
            ThemeStyle.ORIGIN -> R.color.widget_action_text
            ThemeStyle.EXPRESSIVE -> R.color.widget_action_text_expressive
            ThemeStyle.GLASS -> R.color.widget_action_text_glass
        },
    )

    /** The strongest identity the toolkit currently has, by the app's own rules. */
    fun accessLevel(context: Context): AccessLevel = when {
        ShizukuBridge.state.value.ready -> AccessLevel.SHELL
        runCatching { Settings.System.canWrite(context) }.getOrDefault(false) -> AccessLevel.SETTINGS
        else -> AccessLevel.NONE
    }

    private fun panelMaxHz(context: Context): Float? =
        DeviceInfo.supportedRefreshRates(context).maxOrNull() ?: DeviceInfo.currentRefreshRate(context)

    private fun systemSetting(context: Context, key: String): String? =
        runCatching { Settings.System.getString(context.contentResolver, key) }.getOrNull()

    private fun container(context: Context): AppContainer? =
        (context.applicationContext as? OriginOsApp)?.container

    // -- labels and intents ------------------------------------------------

    /**
     * Paints one switch: accent when it is on, quiet when it is off.
     *
     * State is carried by the fill so a glance is enough; the label stays the
     * same, because swapping "Torch" for "Torch on" on a 9sp chip is how labels
     * start truncating in the languages that need the room most.
     */
    private fun bindChip(views: RemoteViews, context: Context, id: Int, on: Boolean) {
        views.setInt(
            id,
            "setBackgroundResource",
            if (on) lookAction(context) else lookChip(context),
        )
        views.setTextColor(
            id,
            if (on) lookActionText(context) else context.getColor(R.color.widget_text),
        )
    }

    /** The friendly app name for the notification line, never a blank. */
    private fun appLabel(context: Context, packageName: String): String = runCatching {
        val manager = context.packageManager
        val info = manager.getApplicationInfo(packageName, 0)
        manager.getApplicationLabel(info).toString()
    }.getOrElse { packageName }

    /** The source app and how fresh the notification is, on the muted line. */
    private fun showAppLine(views: RemoteViews, label: String, age: String?) {
        views.setViewVisibility(R.id.widget_notif_app, View.VISIBLE)
        views.setTextViewText(R.id.widget_notif_app, label)
        views.setTextViewText(R.id.widget_notif_age, age.orEmpty())
        views.setViewVisibility(
            R.id.widget_notif_age,
            if (age.isNullOrBlank()) View.GONE else View.VISIBLE,
        )
    }

    private fun hideAppLine(views: RemoteViews) {
        views.setViewVisibility(R.id.widget_notif_app, View.GONE)
        views.setViewVisibility(R.id.widget_notif_age, View.GONE)
    }

    private fun hideBody(views: RemoteViews) {
        views.setTextViewText(R.id.widget_notif_text, "")
        views.setViewVisibility(R.id.widget_notif_text, View.GONE)
    }

    /**
     * "now" under a minute, then Android's own abbreviated relative span
     * ("3 min. ago", "il y a 3 min") so the line is short and translated.
     */
    private fun ageText(context: Context, postedAt: Long): String {
        val now = System.currentTimeMillis()
        if (now - postedAt < DateUtils.MINUTE_IN_MILLIS) {
            return context.getString(R.string.widget_notif_now)
        }
        return DateUtils.getRelativeTimeSpanString(
            postedAt,
            now,
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
    }

    private fun notificationsGranted(context: Context): Boolean = IslandRecast.listenerEnabled(
        runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull(),
        context.packageName,
    )

    private fun chipLabel(context: Context, action: WidgetAction): String = when (action) {
        WidgetAction.APPLY -> context.getString(R.string.widget_refresh_action_pin)
        WidgetAction.REVERT -> context.getString(R.string.widget_refresh_action_unpin)
        WidgetAction.NONE -> context.getString(R.string.widget_refresh_action_blocked)
    }

    private fun accessLabel(context: Context, level: AccessLevel): String = when (level) {
        AccessLevel.SHELL -> context.getString(R.string.widget_access_shell)
        AccessLevel.SETTINGS -> context.getString(R.string.widget_access_settings)
        AccessLevel.NONE -> context.getString(R.string.widget_access_none)
    }

    private fun update(context: Context, provider: Class<*>, build: (Context) -> RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, provider))
        // No instance placed: do not build a RemoteViews nobody will see.
        if (ids.isEmpty()) return
        val views = build(context)
        ids.forEach { id -> manager.updateAppWidget(id, views) }
    }

    private fun quickAction(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, QuickActionsWidgetProvider::class.java).setAction(action)
        return PendingIntent.getBroadcast(context, requestCode, intent, FLAGS)
    }

    private fun toggle(context: Context): PendingIntent {
        val intent = Intent(context, RefreshWidgetProvider::class.java)
            .setAction(ACTION_TOGGLE_FORCE_MAX)
        return PendingIntent.getBroadcast(context, REQUEST_TOGGLE, intent, FLAGS)
    }

    private fun openApp(context: Context, route: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_ROUTE, route)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, requestCode, intent, FLAGS)
    }

    private fun notifAction(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, NotifWidgetProvider::class.java).setAction(action)
        return PendingIntent.getBroadcast(context, requestCode, intent, FLAGS)
    }

    private fun shade(context: Context): PendingIntent = notifAction(
        context,
        ACTION_NOTIF_SHADE,
        REQUEST_NOTIF_SHADE,
    )

    /**
     * Opens the source app of the newest notification when it has a launcher
     * entry, and the shade when it does not. A system alert with no activity is
     * common enough that a dead tap would be noticeable.
     */
    private fun openNotification(context: Context, packageName: String): PendingIntent {
        val launch = runCatching { context.packageManager.getLaunchIntentForPackage(packageName) }
            .getOrNull()
            ?: return shade(context)
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return PendingIntent.getActivity(context, REQUEST_OPEN_NOTIF_SOURCE, launch, FLAGS)
    }

    private fun openNotificationAccess(context: Context): PendingIntent {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, REQUEST_OPEN_NOTIF_ACCESS, intent, FLAGS)
    }

    private fun openDndAccess(context: Context): PendingIntent {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, REQUEST_NOTIF_DND, intent, FLAGS)
    }

    /** One tap to Android's own Wi-Fi panel when the shell cannot toggle it. */
    private fun openWifiPanel(context: Context): PendingIntent {
        val intent = runCatching { Intent(Settings.Panel.ACTION_WIFI) }
            .getOrElse { Intent(Settings.ACTION_WIFI_SETTINGS) }
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(context, REQUEST_NOTIF_WIFI, intent, FLAGS)
    }
}

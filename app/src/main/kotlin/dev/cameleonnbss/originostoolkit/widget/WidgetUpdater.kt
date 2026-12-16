package dev.cameleonnbss.originostoolkit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateUtils
import android.util.TypedValue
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
import dev.cameleonnbss.originostoolkit.service.FavoriteTileService

/**
 * Draws the home-screen components and handles the one thing they do.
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
 *
 * Every colour and plate is written explicitly from [WidgetSkin] using the
 * phone's night mode, and every text size and padding follows the width and
 * height the launcher reports. A host that stays light while the system is dark,
 * or that resizes a tile down to its minimum, still gets readable content.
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
        update(context, RefreshWidgetProvider::class.java, 250, 120) { c, w, h -> refreshViews(c, w, h) }
        update(context, ToolkitWidgetProvider::class.java, 250, 110) { c, w, h -> toolkitViews(c, w, h) }
        update(context, QuickActionsWidgetProvider::class.java, 250, 60) { c, w, h -> quickViews(c, w, h) }
        update(context, ShortcutsWidgetProvider::class.java, 250, 110) { c, w, h -> shortcutsViews(c, w, h) }
        FavoritesWidgetProvider.refreshAll(context)
        refreshNotifications(context)
        // The quick-settings tile reads the same journal and saved look. Ask
        // SystemUI to redraw it after every app-side change, a system dark-mode
        // switch or a restart, so a third-party launcher and the tile never
        // disagree about what is applied.
        runCatching { FavoriteTileService.requestRefresh(context) }
    }

    /**
     * Redraws only the notifications tile.
     *
     * The notification listener calls this for every posted or removed
     * notification. Rebuilding the other tiles at that rate would be work for
     * nothing, and `update` already returns before building anything when the
     * tile is not placed.
     */
    fun refreshNotifications(context: Context) {
        update(context, NotifWidgetProvider::class.java, 250, 110) { c, w, h -> notifViews(c, w, h) }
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

    // -- sizes -------------------------------------------------------------

    /** Reads one placed widget's size, falling back when the host reports none. */
    fun sizeOf(
        manager: AppWidgetManager,
        widgetId: Int,
        options: Bundle?,
        defaultWidth: Int,
        defaultHeight: Int,
    ): WidgetSize {
        val bundle = options ?: runCatching { manager.getAppWidgetOptions(widgetId) }.getOrNull()
        return sizeOf(bundle, defaultWidth, defaultHeight)
    }

    /** Pure size parser, also used by tests and the providers. */
    fun sizeOf(options: Bundle?, defaultWidth: Int, defaultHeight: Int): WidgetSize {
        if (options == null) return WidgetSize(defaultWidth, defaultHeight)
        return WidgetSize(
            widthDp = sizeFrom(options, AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, defaultWidth),
            heightDp = sizeFrom(options, AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, defaultHeight),
        )
    }

    /**
     * Third-party launchers do not all fill the same options bundle. Some
     * report only the max size, or a zero min width while the widget is still
     * being laid out; falling back to max and then the default keeps the tree
     * readable instead of rendering the full-width layout in one cell.
     */
    private fun sizeFrom(options: Bundle, minKey: String, maxKey: String, fallback: Int): Int {
        val min = options.getInt(minKey, 0)
        if (min > 0) return min
        val max = options.getInt(maxKey, 0)
        if (max > 0) return max
        return fallback
    }

    // -- views -------------------------------------------------------------

    private fun RemoteViews.sp(id: Int, value: Float) =
        setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, value)

    fun refreshViews(context: Context, widthDp: Int = 250, heightDp: Int = 120): RemoteViews {
        val state = refreshState(context)
        val palette = WidgetSkin.palette(context, lookStyle(context))
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val compact = widthDp < 200 || heightDp < 100
        val views = RemoteViews(context.packageName, R.layout.widget_refresh)
        views.setInt(R.id.widget_refresh_root, "setBackgroundResource", palette.card)
        val pad = dp(if (compact) 8 else 14)
        views.setViewPadding(R.id.widget_refresh_root, pad, pad, pad, pad)

        views.setTextViewText(R.id.widget_refresh_value, state.headline)
        views.setTextViewText(
            R.id.widget_refresh_summary,
            context.getString(R.string.widget_refresh_summary, state.panelText, state.minText),
        )
        views.setTextColor(R.id.widget_refresh_label, palette.muted)
        views.setTextColor(R.id.widget_refresh_value, palette.text)
        views.setTextColor(R.id.widget_refresh_unit, palette.muted)
        views.setTextColor(R.id.widget_refresh_summary, palette.muted)
        views.sp(R.id.widget_refresh_label, if (compact) 8f else 9f)
        views.sp(R.id.widget_refresh_value, if (compact) 26f else 34f)
        views.sp(R.id.widget_refresh_unit, if (compact) 11f else 13f)
        views.sp(R.id.widget_refresh_summary, if (compact) 9f else 10f)

        val acts = state.action != WidgetAction.NONE
        views.setTextViewText(R.id.widget_refresh_chip, chipLabel(context, state.action))
        views.sp(R.id.widget_refresh_chip, if (compact) 8f else 9f)
        views.setInt(
            R.id.widget_refresh_chip,
            "setBackgroundResource",
            if (acts) palette.action else palette.chip,
        )
        views.setTextColor(
            R.id.widget_refresh_chip,
            if (acts) palette.actionText else palette.muted,
        )
        val chipH = dp(if (compact) 7 else 9)
        val chipV = dp(if (compact) 3 else 4)
        views.setViewPadding(R.id.widget_refresh_chip, chipH, chipV, chipH, chipV)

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

    fun quickViews(context: Context, widthDp: Int = 250, heightDp: Int = 60): RemoteViews {
        val container = container(context)
        val capped = container?.prefs?.frameLockHz == 60
        val pinned = runCatching {
            container?.engine?.isApplied(FORCE_MAX_TWEAK) == true
        }.getOrDefault(false)
        val undoable = runCatching { container?.engine?.journal?.size ?: 0 }.getOrDefault(0)
        val palette = WidgetSkin.palette(context, lookStyle(context))
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val compact = widthDp < 230 || heightDp < 52

        val views = RemoteViews(context.packageName, R.layout.widget_quick)
        views.setInt(R.id.widget_quick_root, "setBackgroundResource", palette.card)
        val pad = dp(if (compact) 8 else 12)
        views.setViewPadding(R.id.widget_quick_root, pad, pad, pad, pad)
        views.setTextColor(R.id.widget_quick_title, palette.muted)
        views.setTextColor(R.id.widget_quick_state, palette.accent)
        views.sp(R.id.widget_quick_title, if (compact) 8f else 9f)
        views.sp(R.id.widget_quick_state, if (compact) 9f else 10f)
        views.setTextViewText(
            R.id.widget_quick_cap,
            context.getString(if (capped) R.string.widget_quick_uncap else R.string.widget_quick_cap),
        )
        views.setTextViewText(
            R.id.widget_quick_max,
            context.getString(if (pinned) R.string.widget_quick_unpin else R.string.widget_quick_max),
        )
        views.setTextViewText(R.id.widget_quick_undo, context.getString(R.string.widget_quick_undo))
        val startPad = dp(if (compact) 8 else 12)
        val endPad = dp(if (compact) 6 else 8)
        listOf(R.id.widget_quick_cap, R.id.widget_quick_max, R.id.widget_quick_undo).forEach { id ->
            views.setInt(id, "setBackgroundResource", palette.chip)
            views.setTextColor(id, palette.text)
            views.sp(id, if (compact) 9f else 10f)
            views.setViewPadding(id, startPad, 0, endPad, 0)
        }
        views.setInt(R.id.widget_quick_undo, "setBackgroundResource", palette.action)
        views.setTextColor(R.id.widget_quick_undo, palette.actionText)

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
    fun shortcutsViews(context: Context, widthDp: Int = 250, heightDp: Int = 110): RemoteViews {
        val palette = WidgetSkin.palette(context, lookStyle(context))
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val compact = widthDp < 230 || heightDp < 100
        val views = RemoteViews(context.packageName, R.layout.widget_shortcuts)
        views.setInt(R.id.widget_shortcuts_root, "setBackgroundResource", palette.card)
        val pad = dp(if (compact) 8 else 12)
        views.setViewPadding(R.id.widget_shortcuts_root, pad, pad, pad, pad)
        views.setTextColor(R.id.widget_shortcuts_title, palette.muted)
        views.sp(R.id.widget_shortcuts_title, if (compact) 8f else 9f)
        val chipIds = listOf(
            R.id.widget_shortcuts_tweaks,
            R.id.widget_shortcuts_island,
            R.id.widget_shortcuts_refresh,
            R.id.widget_shortcuts_debloat,
        )
        val labelIds = listOf(
            R.id.widget_shortcuts_label_tweaks,
            R.id.widget_shortcuts_label_island,
            R.id.widget_shortcuts_label_refresh,
            R.id.widget_shortcuts_label_debloat,
        )
        val iconIds = listOf(
            R.id.widget_shortcuts_icon_tweaks,
            R.id.widget_shortcuts_icon_island,
            R.id.widget_shortcuts_icon_refresh,
            R.id.widget_shortcuts_icon_debloat,
        )
        val startPad = dp(if (compact) 8 else 12)
        val endPad = dp(if (compact) 6 else 8)
        chipIds.forEachIndexed { index, id ->
            views.setInt(id, "setBackgroundResource", palette.chip)
            views.setViewPadding(id, startPad, 0, endPad, 0)
            views.setInt(iconIds[index], "setColorFilter", palette.muted)
            views.setTextColor(labelIds[index], palette.text)
            views.sp(labelIds[index], if (compact) 10f else 12f)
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
    fun notifViews(context: Context, widthDp: Int = 250, heightDp: Int = 110): RemoteViews {
        val access = notificationsGranted(context)
        val latest = if (access) NotificationDigest.snapshot().firstOrNull() else null
        val count = if (access) NotificationDigest.count() else 0
        val palette = WidgetSkin.palette(context, lookStyle(context))
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val compact = widthDp < 230 || heightDp < 96

        val views = RemoteViews(context.packageName, R.layout.widget_notif)
        views.setInt(R.id.widget_notif_root, "setBackgroundResource", palette.card)
        val pad = dp(if (compact) 6 else 8)
        views.setViewPadding(R.id.widget_notif_root, pad, pad, pad, pad)
        views.setTextColor(R.id.widget_notif_title, palette.muted)
        views.sp(R.id.widget_notif_title, if (compact) 8f else 9f)
        views.setTextColor(R.id.widget_notif_app, palette.muted)
        views.setTextColor(R.id.widget_notif_age, palette.muted)
        views.sp(R.id.widget_notif_app, if (compact) 8f else 9f)
        views.sp(R.id.widget_notif_age, if (compact) 8f else 9f)
        views.setTextColor(R.id.widget_notif_text, palette.muted)
        views.sp(R.id.widget_notif_text, if (compact) 9f else 10f)
        views.sp(R.id.widget_notif_headline, if (compact) 11f else 12f)
        views.sp(R.id.widget_notif_count, if (compact) 10f else 11f)
        views.setTextViewText(R.id.widget_notif_count, if (access) countText(count) else UNKNOWN)
        views.setTextColor(
            R.id.widget_notif_count,
            if (count > 0) palette.accent else palette.muted,
        )

        when {
            !access -> {
                showAppLine(views, context.getString(R.string.widget_notif_access), age = null)
                hideBody(views)
                views.setTextViewText(
                    R.id.widget_notif_headline,
                    context.getString(R.string.widget_notif_access_hint),
                )
                views.setTextColor(R.id.widget_notif_headline, palette.muted)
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
                views.setTextColor(R.id.widget_notif_headline, palette.muted)
                views.setOnClickPendingIntent(R.id.widget_notif_latest, shade(context))
            }

            else -> {
                val headline = latest.title.ifBlank { latest.text }
                showAppLine(views, appLabel(context, latest.packageName), ageText(context, latest.postedAt))
                views.setTextViewText(R.id.widget_notif_headline, headline)
                views.setTextColor(R.id.widget_notif_headline, palette.text)
                // The body repeats the title when a notification has one and nothing
                // else; printing it twice would look like the doubled text again.
                val body = if (latest.title.isBlank() || latest.text == headline) "" else latest.text
                views.setTextViewText(R.id.widget_notif_text, body)
                views.setViewVisibility(
                    R.id.widget_notif_text,
                    if (body.isBlank() || compact) View.GONE else View.VISIBLE,
                )
                views.setOnClickPendingIntent(
                    R.id.widget_notif_latest,
                    openNotification(context, latest.packageName),
                )
            }
        }

        bindChip(views, palette, R.id.widget_notif_torch, Toggles.torchOn(context))
        bindChip(views, palette, R.id.widget_notif_dnd, Toggles.dndOn(context))
        bindChip(views, palette, R.id.widget_notif_wifi, Toggles.wifiOn(context) == true)
        // The shade chip is a one-shot action, never "on".
        bindChip(views, palette, R.id.widget_notif_shade, false)
        val startPad = dp(if (compact) 6 else 8)
        val endPad = dp(if (compact) 2 else 3)
        listOf(
            R.id.widget_notif_torch,
            R.id.widget_notif_dnd,
            R.id.widget_notif_wifi,
            R.id.widget_notif_shade,
        ).forEach { id ->
            views.setViewPadding(id, startPad, 0, endPad, 0)
            views.sp(id, if (compact) 8f else 9f)
        }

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

    fun toolkitViews(context: Context, widthDp: Int = 250, heightDp: Int = 110): RemoteViews {
        val state = toolkitState(context)
        val palette = WidgetSkin.palette(context, lookStyle(context))
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density + 0.5f).toInt()
        val compact = widthDp < 230 || heightDp < 100
        val views = RemoteViews(context.packageName, R.layout.widget_toolkit)
        views.setInt(R.id.widget_toolkit_root, "setBackgroundResource", palette.card)
        val pad = dp(if (compact) 8 else 14)
        views.setViewPadding(R.id.widget_toolkit_root, pad, pad, pad, pad)

        views.setTextViewText(R.id.widget_toolkit_title, state.model)
        views.setTextViewText(
            R.id.widget_toolkit_subtitle,
            context.getString(R.string.widget_toolkit_subtitle, state.osLabel, state.panelText),
        )
        views.setTextViewText(R.id.widget_toolkit_density_value, state.densityText)
        views.setTextViewText(R.id.widget_toolkit_panel_value, state.panelText)
        views.setTextViewText(R.id.widget_toolkit_applied_value, state.appliedText)
        views.setTextViewText(R.id.widget_toolkit_access, accessLabel(context, state.level))
        views.setTextColor(R.id.widget_toolkit_title, palette.text)
        views.setTextColor(R.id.widget_toolkit_subtitle, palette.muted)
        views.setTextColor(R.id.widget_toolkit_density_value, palette.text)
        views.setTextColor(R.id.widget_toolkit_panel_value, palette.text)
        views.setTextColor(R.id.widget_toolkit_applied_value, palette.text)
        views.setTextColor(R.id.widget_toolkit_density_label, palette.muted)
        views.setTextColor(R.id.widget_toolkit_panel_label, palette.muted)
        views.setTextColor(R.id.widget_toolkit_applied_label, palette.muted)
        views.setTextColor(
            R.id.widget_toolkit_access,
            if (state.level == AccessLevel.NONE) palette.muted else palette.accent,
        )
        views.setInt(R.id.widget_toolkit_access, "setBackgroundResource", palette.chip)
        views.sp(R.id.widget_toolkit_title, if (compact) 10f else 12f)
        views.sp(R.id.widget_toolkit_subtitle, if (compact) 8f else 10f)
        views.sp(R.id.widget_toolkit_density_value, if (compact) 13f else 15f)
        views.sp(R.id.widget_toolkit_panel_value, if (compact) 13f else 15f)
        views.sp(R.id.widget_toolkit_applied_value, if (compact) 13f else 15f)
        views.sp(R.id.widget_toolkit_density_label, if (compact) 8f else 9f)
        views.sp(R.id.widget_toolkit_panel_label, if (compact) 8f else 9f)
        views.sp(R.id.widget_toolkit_applied_label, if (compact) 8f else 9f)
        views.sp(R.id.widget_toolkit_access, if (compact) 8f else 9f)
        val accessH = dp(if (compact) 6 else 8)
        val accessV = dp(if (compact) 2 else 3)
        views.setViewPadding(R.id.widget_toolkit_access, accessH, accessV, accessH, accessV)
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

    internal fun lookStyle(context: Context): ThemeStyle =
        ThemeStyle.fromId(container(context)?.prefs?.themeStyle)

    internal fun lookCard(context: Context): Int = WidgetSkin.palette(context, lookStyle(context)).card

    internal fun lookChip(context: Context): Int = WidgetSkin.palette(context, lookStyle(context)).chip

    internal fun lookAction(context: Context): Int = WidgetSkin.palette(context, lookStyle(context)).action

    internal fun lookAccent(context: Context): Int = WidgetSkin.palette(context, lookStyle(context)).accent

    internal fun lookActionText(context: Context): Int = WidgetSkin.palette(context, lookStyle(context)).actionText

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
    private fun bindChip(views: RemoteViews, palette: WidgetPalette, id: Int, on: Boolean) {
        views.setInt(
            id,
            "setBackgroundResource",
            if (on) palette.action else palette.chip,
        )
        views.setTextColor(id, if (on) palette.actionText else palette.text)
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

    private fun update(
        context: Context,
        provider: Class<*>,
        defaultWidth: Int,
        defaultHeight: Int,
        build: (Context, Int, Int) -> RemoteViews,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, provider))
        // No instance placed: do not build a RemoteViews nobody will see.
        if (ids.isEmpty()) return
        ids.forEach { id ->
            val size = sizeOf(manager, id, null, defaultWidth, defaultHeight)
            manager.updateAppWidget(id, build(context, size.widthDp, size.heightDp))
        }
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

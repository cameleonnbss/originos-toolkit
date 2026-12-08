package dev.cameleonnbss.originostoolkit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/**
 * The 4×2 shortcuts component: one chip per daily screen.
 *
 * It holds no state and runs nothing — every chip is a `PendingIntent` that opens
 * the app on a route, which is the only kind of home-screen tile that can never
 * be stale: there is nothing to keep in sync.
 */
class ShortcutsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = WidgetUpdater.shortcutsViews(context)
        ids.forEach { id -> manager.updateAppWidget(id, views) }
    }
}

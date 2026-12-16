package dev.cameleonnbss.originostoolkit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

/**
 * The 4×2 shortcuts component: one chip per daily screen.
 *
 * It holds no state and runs nothing — every chip is a `PendingIntent` that opens
 * the app on a route, which is the only kind of home-screen tile that can never
 * be stale: there is nothing to keep in sync.
 */
class ShortcutsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> render(context, manager, id, null) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        render(context, manager, appWidgetId, newOptions)
    }

    private fun render(context: Context, manager: AppWidgetManager, id: Int, options: Bundle?) {
        val size = WidgetUpdater.sizeOf(manager, id, options, 250, 110)
        manager.updateAppWidget(
            id,
            WidgetUpdater.shortcutsViews(context, size.widthDp, size.heightDp),
        )
    }
}

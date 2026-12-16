package dev.cameleonnbss.originostoolkit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

/**
 * The 4×2 status component: read-only by design.
 *
 * It answers "is this phone actually set up, and what has been changed on it"
 * without offering a second way to change anything — the refresh component is
 * the one place a tap does something, and one is enough.
 */
class ToolkitWidgetProvider : AppWidgetProvider() {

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
            WidgetUpdater.toolkitViews(context, size.widthDp, size.heightDp),
        )
    }
}

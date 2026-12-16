package dev.cameleonnbss.originostoolkit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The 4×1 quick-actions component: cap at 60, pin at the panel maximum, undo the
 * last change.
 *
 * Every chip goes through the same engine the app uses, so a tap on the home
 * screen is exactly as revertible as one in the app — and the status line reads
 * the journal back, so "undo" is never offered on a phone where it would do
 * nothing confusing.
 *
 * Like the refresh component, the work happens off the broadcast thread with
 * `goAsync`, because a write may have to wait for Shizuku's binder.
 */
class QuickActionsWidgetProvider : AppWidgetProvider() {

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
        val size = WidgetUpdater.sizeOf(manager, id, options, 250, 60)
        manager.updateAppWidget(
            id,
            WidgetUpdater.quickViews(context, size.widthDp, size.heightDp),
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action !in WidgetUpdater.QUICK_ACTIONS) {
            super.onReceive(context, intent)
            return
        }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.performQuickAction(context, action)
            } finally {
                WidgetUpdater.refreshAll(context)
                pending.finish()
            }
        }
    }
}

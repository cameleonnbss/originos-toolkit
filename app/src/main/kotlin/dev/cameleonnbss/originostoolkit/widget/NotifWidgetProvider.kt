package dev.cameleonnbss.originostoolkit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The 4×2 notifications + toggles component.
 *
 * It answers two questions a home screen is actually for: what did I just miss,
 * and can I switch the torch or Wi-Fi without opening anything. The notification
 * line comes from [dev.cameleonnbss.originostoolkit.core.NotificationDigest],
 * which the existing notification listener fills while access is granted; the
 * four chips act immediately.
 *
 * Wi-Fi goes through Shizuku when it is available. Without it the chip opens
 * Android's own Wi-Fi panel instead of pretending to be a switch — the one thing
 * a tile must never do is show a change that did not happen.
 */
class NotifWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = WidgetUpdater.notifViews(context)
        ids.forEach { id -> manager.updateAppWidget(id, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action !in WidgetUpdater.NOTIF_ACTIONS) {
            super.onReceive(context, intent)
            return
        }

        // A Wi-Fi toggle may wait for Shizuku's binder, so the broadcast is kept
        // alive while the work runs off the main thread, then the tile redraws
        // from the state that actually landed.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.performNotifAction(context, action)
            } finally {
                WidgetUpdater.refreshNotifications(context)
                pending.finish()
            }
        }
    }
}

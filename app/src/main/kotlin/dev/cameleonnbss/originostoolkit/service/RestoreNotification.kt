package dev.cameleonnbss.originostoolkit.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import dev.cameleonnbss.originostoolkit.MainActivity
import dev.cameleonnbss.originostoolkit.OriginOsApp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.ConfigSnapshot
import dev.cameleonnbss.originostoolkit.core.RestoreNotice
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater

/** "Restored 3 tweaks" with the names, and one action that puts the old state back. */
object RestoreNotification {

    const val CHANNEL = "restore"
    const val ID = 1003
    const val ACTION_UNDO = "dev.cameleonnbss.originostoolkit.action.UNDO_RESTORE"
    const val EXTRA_UNDO_ID = "dev.cameleonnbss.originostoolkit.extra.UNDO_SNAPSHOT_ID"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.channel_restore_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_restore_desc)
            },
        )
    }

    fun show(context: Context, restored: ConfigSnapshot, undoId: String?) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(context)
        val notice = RestoreNotice.from(restored)
        val body = describe(context, notice)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.restore_notice_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    20,
                    Intent(context, MainActivity::class.java)
                        .putExtra(MainActivity.EXTRA_ROUTE, "journal"),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        if (undoId != null) {
            val undo = Intent(context, RestoreUndoReceiver::class.java)
                .setAction(ACTION_UNDO)
                .putExtra(EXTRA_UNDO_ID, undoId)
            builder.addAction(
                R.drawable.ic_notification,
                context.getString(R.string.restore_notice_undo),
                PendingIntent.getBroadcast(
                    context,
                    21,
                    undo,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        }
        runCatching { manager.notify(ID, builder.build()) }
    }

    fun describe(context: Context, notice: RestoreNotice): String = when {
        notice.count == 0 -> context.getString(R.string.restore_notice_none)
        notice.hiddenCount > 0 -> context.getString(
            R.string.restore_notice_more,
            notice.names.joinToString(", "),
            notice.hiddenCount,
        )
        else -> context.getString(
            R.string.restore_notice_body,
            notice.names.joinToString(", "),
        )
    }

    fun cancel(context: Context) {
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(ID)
        }
    }
}

/**
 * Undoes the whole restore from the notification. The snapshot id travels in
 * the PendingIntent, so a process restart before the tap loses nothing.
 */
class RestoreUndoReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != RestoreNotification.ACTION_UNDO) return
        val id = intent.getStringExtra(RestoreNotification.EXTRA_UNDO_ID) ?: return
        val container = (context.applicationContext as? OriginOsApp)?.container ?: return
        val pending = goAsync()
        Thread {
            try {
                val before = container.snapshots.load().firstOrNull { it.id == id }
                if (before != null) {
                    container.engine.restoreSnapshot(before, container.catalog)
                    RestoreNotification.cancel(context)
                    WidgetUpdater.refreshAll(context)
                    FavoriteTileService.requestRefresh(context)
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}

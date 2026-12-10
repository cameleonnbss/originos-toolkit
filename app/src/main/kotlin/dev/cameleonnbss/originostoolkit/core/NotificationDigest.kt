package dev.cameleonnbss.originostoolkit.core

import android.app.Notification
import android.service.notification.StatusBarNotification

/**
 * The small, in-memory answer to "what did I just miss?".
 *
 * A `NotificationListenerService` can list the active notifications, but it is
 * suspended most of the time: Android binds it only while notification access
 * is granted, and it can be re-created at any moment. The home-screen tile
 * therefore cannot ask it on demand, so the listener keeps this digest up to
 * date as notifications arrive and disappear.
 *
 * Deliberately not persisted. A notification can carry a one-time code or a
 * private message, and writing that to disk to draw a home-screen tile would
 * outlive the notification it came from. When the process dies the digest is
 * empty, which is exactly what the tile shows as "no notifications" until the
 * listener reconnects and re-reads the active list.
 *
 * The class is plain Kotlin on purpose: trimming, ordering and de-duplication
 * are the parts that can be wrong, and they are unit-testable without Android.
 */
data class DigestNotification(
    val key: String,
    val packageName: String,
    /** Flattened `EXTRA_TITLE`; empty when the app posted none. */
    val title: String,
    /** Flattened `EXTRA_TEXT`, or `EXTRA_BIG_TEXT` when the shade line is empty. */
    val text: String,
    val postedAt: Long,
)

object NotificationDigest {

    /** Enough for an honest count, far from enough to become a notification log. */
    private const val LIMIT = 64

    /** One long message must not be able to bloat a RemoteViews payload. */
    private const val TEXT_LIMIT = 160

    private val lock = Any()
    private val active = HashMap<String, DigestNotification>()

    /** Adds or replaces one posted notification. Cheap and safe to call often. */
    fun record(sbn: StatusBarNotification) {
        val notification: Notification = sbn.notification ?: return
        // A group summary repeats its children; counting it would double the badge.
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = notification.extras ?: return
        val title = clean(extras.getCharSequence(Notification.EXTRA_TITLE))
        val text = clean(extras.getCharSequence(Notification.EXTRA_TEXT))
            ?: clean(extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
        // A progress bar or a custom view with no text has nothing to show on a tile.
        if (title.isEmpty() && text.isEmpty()) return

        synchronized(lock) {
            active[sbn.key] = DigestNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                title = title,
                text = text,
                postedAt = sbn.postTime,
            )
            trim()
        }
    }

    fun remove(sbn: StatusBarNotification) {
        synchronized(lock) { active.remove(sbn.key) }
    }

    /**
     * Replaces the whole digest, used when the listener connects after a gap.
     * Reading `activeNotifications` then gives the truth instead of a history
     * that starts when this process happened to wake up.
     */
    fun replaceAll(notifications: List<StatusBarNotification>) {
        synchronized(lock) {
            active.clear()
            notifications.forEach { notification ->
                val posted = recordOf(notification) ?: return@forEach
                active[posted.key] = posted
                trim()
            }
        }
    }

    fun snapshot(): List<DigestNotification> = synchronized(lock) {
        active.values.sortedByDescending { it.postedAt }
    }

    fun count(): Int = synchronized(lock) { active.size }

    fun clear() {
        synchronized(lock) { active.clear() }
    }

    private fun recordOf(sbn: StatusBarNotification): DigestNotification? {
        val notification = sbn.notification ?: return null
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val extras = notification.extras ?: return null
        val title = clean(extras.getCharSequence(Notification.EXTRA_TITLE))
        val text = clean(extras.getCharSequence(Notification.EXTRA_TEXT))
            ?: clean(extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
        if (title.isEmpty() && text.isEmpty()) return null
        return DigestNotification(sbn.key, sbn.packageName, title, text, sbn.postTime)
    }

    /** Drops the oldest entries once the digest is over its limit. */
    private fun trim() {
        if (active.size <= LIMIT) return
        active.values
            .sortedBy { it.postedAt }
            .take(active.size - LIMIT)
            .forEach { active.remove(it.key) }
    }

    private fun clean(raw: CharSequence?): String =
        raw?.toString()
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(TEXT_LIMIT)
            .orEmpty()
}

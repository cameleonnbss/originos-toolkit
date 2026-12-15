package dev.cameleonnbss.originostoolkit.service

import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import dev.cameleonnbss.originostoolkit.OriginOsApp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.WatcherOriginals
import dev.cameleonnbss.originostoolkit.core.WatcherPolicy
import dev.cameleonnbss.originostoolkit.core.WatcherSettings
import dev.cameleonnbss.originostoolkit.core.WatcherStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The headline feature: **per-app refresh rate**.
 *
 * OriginOS already has a high-refresh whitelist, but it is not editable. This
 * watcher polls which app is in the foreground and pins `peak_refresh_rate` /
 * `min_refresh_rate` to the rate you chose for that app, restoring the original
 * values the moment you leave it.
 *
 * It writes `peak_refresh_rate` / `min_refresh_rate`, which live in the `system`
 * namespace — so with the *modify system settings* grant it works with no
 * Shizuku at all, and with Shizuku it works with no grant. Because it changes a
 * value repeatedly by design, it keeps its own two originals in [Prefs] instead
 * of writing to the revert journal — the journal is for deliberate, one-off
 * changes you want to see listed and undo.
 *
 * The watcher stops working with the screen off. Nothing is drawn then, the
 * original values go back, and the lock screen therefore never inherits the
 * rate chosen for a game. It resumes on the screen-on broadcast, before the
 * first frame the user can see.
 */
class PerAppRefreshService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Serialises polls and screen transitions, so a restore cannot be overtaken. */
    private val gate = Mutex()
    private var pollJob: Job? = null

    private lateinit var container: AppContainer
    private var appliedPackage: String? = null
    private var appliedRate = 0
    private var screenOn = true
    private var screenReceiverRegistered = false

    /**
     * Screen on/off is a protected system broadcast, so a dynamic receiver sees
     * it without any permission. Registered for the life of the service: the
     * watcher lives in the foreground, it does not need a manifest entry.
     */
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> setScreen(false)
                Intent.ACTION_SCREEN_ON -> setScreen(true)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        container = (application as OriginOsApp).container
        screenOn = runCatching {
            getSystemService(PowerManager::class.java)?.isInteractive ?: true
        }.getOrDefault(true)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            screenReceiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        container.prefs.refreshWatcherEnabled = true

        startForeground(
            Notifications.ID_REFRESH,
            Notifications.build(
                this,
                Notifications.CHANNEL_REFRESH,
                getString(R.string.refresh_watcher_on),
                getString(
                    if (screenOn) {
                        R.string.refresh_watcher_on
                    } else {
                        R.string.refresh_watcher_paused_text
                    },
                ),
            ),
        )

        if (screenOn) {
            startPolling()
        } else {
            notify(
                getString(R.string.refresh_watcher_paused_title),
                getString(R.string.refresh_watcher_paused_text),
            )
        }
        return START_STICKY
    }

    override fun onDestroy() {
        pollJob?.cancel()
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        scope.cancel()
        restoreOriginals()
        // The preference is the user's choice, not this process's lifetime. It
        // is cleared by the switch, never here: Android may destroy a foreground
        // service on its own, and that is not the user turning the watcher off.
        super.onDestroy()
    }

    // -- polling -----------------------------------------------------------

    private fun startPolling() {
        if (!screenOn || pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive) {
                gate.withLock { runCatching { tick() } }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    /** One poll. The caller holds [gate]. */
    private fun tick() {
        // Either route will do: Shizuku, or the settings grant. This used to
        // insist on Shizuku, which was simply wrong for a system-namespace key.
        if (!container.shell.canWrite) {
            notify(
                getString(R.string.refresh_watcher_no_write_title),
                getString(R.string.refresh_watcher_no_write_text),
            )
            return
        }

        val foreground = currentForegroundPackage()
        val target = foreground?.let { app ->
            container.prefs.perAppRates()[app] ?: container.prefs.defaultRefreshRate
        } ?: 0

        when (
            val step = WatcherPolicy.next(
                screenOn = screenOn,
                foreground = foreground,
                self = packageName,
                appliedPackage = appliedPackage,
                appliedHz = appliedRate,
                targetHz = target,
                originalsPending = WatcherOriginals.pending(container.prefs),
            )
        ) {
            WatcherStep.Idle -> Unit
            WatcherStep.Restore -> {
                if (restoreOriginals()) {
                    appliedPackage = null
                    appliedRate = 0
                    notify(
                        getString(R.string.refresh_watcher_on),
                        getString(R.string.dash_system_default),
                    )
                } else {
                    // Keep appliedPackage/appliedRate so the next poll retries
                    // the restore instead of claiming the system default.
                    notify(
                        getString(R.string.refresh_watcher_no_write_title),
                        getString(R.string.refresh_watcher_no_write_text),
                    )
                }
            }
            is WatcherStep.Apply -> if (applyRate(step.hz)) {
                appliedPackage = step.packageName
                appliedRate = step.hz
                notify(label(step.packageName), "${step.hz} Hz")
            }
        }
    }

    /**
     * Most recently resumed activity wins — the same signal the system uses to
     * decide what "foreground" means.
     */
    private fun currentForegroundPackage(): String? {
        val manager = getSystemService(UsageStatsManager::class.java) ?: return null
        val now = System.currentTimeMillis()
        val events = manager.queryEvents(now - EVENT_LOOKBACK_MS, now)
        val event = UsageEvents.Event()
        var latest: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                latest = event.packageName
            }
        }
        return latest
    }

    // -- screen state ------------------------------------------------------

    private fun setScreen(on: Boolean) {
        if (screenOn == on) return
        screenOn = on
        scope.launch {
            gate.withLock { if (on) resume() else pause() }
        }
    }

    /** Screen off: stop polling and give the panel its own values back. */
    private fun pause() {
        pollJob?.cancel()
        pollJob = null
        if (appliedPackage != null || appliedRate != 0 || WatcherOriginals.pending(container.prefs)) {
            // Keep the pin when the restore is refused. Clearing it here made
            // the next poll believe the phone was already back on its own
            // values, so a revoked grant could leave the pinned rate in place
            // until the service was destroyed.
            if (restoreOriginals()) {
                appliedPackage = null
                appliedRate = 0
            }
        }
        notify(
            getString(R.string.refresh_watcher_paused_title),
            getString(R.string.refresh_watcher_paused_text),
        )
    }

    /** Screen on: pin what is in front at once, capturing originals lazily. */
    private fun resume() {
        if (!screenOn) return
        notify(getString(R.string.refresh_watcher_on), getString(R.string.refresh_watcher_on))
        startPolling()
        // The next poll would wait 2.5 s; the first frame after unlock should
        // already run at the right rate.
        runCatching { tick() }
    }

    // -- writing -----------------------------------------------------------

    private fun applyRate(rate: Int): Boolean {
        // Capture immediately before the first write. A failed read must stop
        // the write: without the original, a later restore would have nothing
        // to put back. Keeping the capture lazy also means a saved original
        // always signals that a write may have happened, even after a crash.
        if (!WatcherOriginals.capture(container.shell, container.prefs)) return false
        val value = "${rate}.0"
        val peak = container.shell.exec(WatcherSettings.put(WatcherSettings.PEAK, value))
        if (!peak.ok) return false
        val min = container.shell.exec(WatcherSettings.put(WatcherSettings.MIN, value))
        if (!min.ok) {
            // Do not leave one key pinned while the other is not. If the
            // rollback is refused too, the saved originals stay pending and
            // the next poll retries the restore.
            restoreOriginals()
            return false
        }
        return true
    }

    private fun restoreOriginals(): Boolean =
        WatcherOriginals.restore(container.shell, container.prefs)

    // -- notification ------------------------------------------------------

    private fun notify(title: String, text: String) {
        Notifications.update(
            this,
            Notifications.ID_REFRESH,
            Notifications.CHANNEL_REFRESH,
            title,
            text,
        )
    }

    private fun label(pkg: String): String = runCatching {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    }.getOrElse { pkg }

    companion object {
        private const val POLL_INTERVAL_MS = 2500L
        private const val EVENT_LOOKBACK_MS = 60_000L

        const val ACTION_START = "dev.cameleonnbss.originostoolkit.REFRESH_START"
        const val ACTION_STOP = "dev.cameleonnbss.originostoolkit.REFRESH_STOP"

        fun start(context: Context) {
            val intent = Intent(context, PerAppRefreshService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, PerAppRefreshService::class.java).setAction(ACTION_STOP)
            runCatching { context.startService(intent) }
        }
    }
}

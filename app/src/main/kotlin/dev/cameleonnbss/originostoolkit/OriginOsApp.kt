package dev.cameleonnbss.originostoolkit

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.CrashLog
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuBridge
import dev.cameleonnbss.originostoolkit.service.Notifications
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater

class OriginOsApp : Application() {

    lateinit var container: AppContainer
        private set

    /** For services that can fire before [onCreate] has run: null rather than a crash. */
    val containerOrNull: AppContainer?
        get() = if (::container.isInitialized) container else null

    /** Redraws the widgets when the phone switches between light and dark. */
    private val configurationChanged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
                runCatching { WidgetUpdater.refreshAll(context) }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        // Installed first, before anything that could throw: a crash on the way
        // up has to be recorded, otherwise the next launch has nothing to show
        // and "it does not open" stays unanswerable.
        CrashLog.install(this)

        // The crash screen runs in its own process and must not start any of
        // this: it exists precisely for the case where this code is what fails.
        if (getProcessName().endsWith(":crash")) return

        // Observe the Shizuku binder before the first UI frame, so the status
        // card is never wrong-then-corrected.
        ShizukuBridge.register()
        container = AppContainer(this)

        // As soon as Shizuku is up and authorised, bind the user service: the
        // first command should not have to wait for a cold binder handshake.
        ShizukuBridge.onReady = { container.shellProvider.connect() }
        ShizukuBridge.refresh()

        runCatching { Notifications.ensureChannels(this) }
        ContextCompat.registerReceiver(
            this,
            configurationChanged,
            IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }
}

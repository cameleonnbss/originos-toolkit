package dev.cameleonnbss.originostoolkit.widget

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import dev.cameleonnbss.originostoolkit.OriginOsApp
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.ops.ShellCall

/**
 * The four switches of the notifications tile, kept out of the updater.
 *
 * Every one of them is chosen because it works within the permissions this app
 * already has: the torch needs no permission at all, do not disturb needs one
 * user grant, and Wi-Fi is toggled through Shizuku when it is up — otherwise the
 * tile opens Android's own Wi-Fi panel, which is still one tap and cannot lie
 * about what happened.
 *
 * Nothing here throws: a home-screen tile that crashes its provider on a phone
 * without a flash unit would take the whole widget down with it.
 */
object Toggles {

    // -- torch -------------------------------------------------------------

    /**
     * Last state the camera service reported.
     *
     * Kept in a field rather than read on demand because `CameraManager` has no
     * synchronous "is the torch on" call. Registering the callback once means
     * the value also follows the torch when it is switched from Quick Settings,
     * and the callback redraws the tile so the two cannot disagree for long.
     */
    @Volatile
    private var torchOn = false

    private var torchBound = false
    private var torchCamera: String? = null
    private var torchContext: Context? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != torchCamera) return
            torchOn = enabled
            torchContext?.let { WidgetUpdater.refreshNotifications(it) }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId != torchCamera) return
            torchOn = false
            torchContext?.let { WidgetUpdater.refreshNotifications(it) }
        }
    }

    fun torchOn(context: Context): Boolean {
        bindTorch(context)
        return torchOn
    }

    /** Flips the torch. Returns the state the tile should draw next. */
    fun toggleTorch(context: Context): Boolean {
        val manager = bindTorch(context) ?: return torchOn
        val camera = torchCamera ?: flashCamera(manager)?.also { torchCamera = it } ?: return false
        val next = !torchOn
        val accepted = runCatching { manager.setTorchMode(camera, next) }.isSuccess
        if (!accepted) return torchOn
        // The callback repeats this, but drawing the new state without waiting
        // for a camera round trip is what makes a home-screen tap feel instant.
        torchOn = next
        return torchOn
    }

    private fun bindTorch(context: Context): CameraManager? {
        val manager = runCatching { context.getSystemService(CameraManager::class.java) }.getOrNull()
            ?: return null
        if (torchBound) return manager
        torchBound = true
        torchContext = context.applicationContext
        // Resolve the camera before registering: the callback fires immediately
        // for every camera, and `torchCamera` has to be known by then.
        torchCamera = flashCamera(manager)
        runCatching { manager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper())) }
        return manager
    }

    private fun flashCamera(manager: CameraManager): String? = runCatching {
        manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    // -- do not disturb ----------------------------------------------------

    /** True once the user allowed this app to change the interruption filter. */
    fun dndGranted(context: Context): Boolean = runCatching {
        context.getSystemService(NotificationManager::class.java)
            ?.isNotificationPolicyAccessGranted == true
    }.getOrDefault(false)

    fun dndOn(context: Context): Boolean = runCatching {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager != null && manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }.getOrDefault(false)

    fun toggleDnd(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!dndGranted(context)) return false
        val next = if (manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        } else {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        }
        return runCatching { manager.setInterruptionFilter(next) }.isSuccess
    }

    // -- Wi-Fi -------------------------------------------------------------

    /**
     * The radio state, or `null` when the phone will not tell an app.
     *
     * `WifiManager.isWifiEnabled` is deprecated in favour of the state machine,
     * but the replacement needs a callback and the tile needs one value to draw.
     * This is the same read Android's own Wi-Fi panel uses, and the app holds
     * `ACCESS_WIFI_STATE` for it.
     */
    @Suppress("DEPRECATION")
    fun wifiOn(context: Context): Boolean? = runCatching {
        context.getSystemService(WifiManager::class.java)?.isWifiEnabled
    }.getOrNull()

    /** Only Shizuku's shell identity may turn the radio on or off. */
    fun canToggleWifi(context: Context): Boolean = container(context)?.accessLevel == AccessLevel.SHELL

    fun toggleWifi(context: Context): Boolean {
        val container = container(context) ?: return false
        if (container.accessLevel != AccessLevel.SHELL) return false
        val enable = wifiOn(context) != true
        val call = ShellCall.Argv(listOf("svc", "wifi", if (enable) "enable" else "disable"))
        val result = runCatching { container.shell.exec(call) }.getOrNull() ?: return false
        return result.code == 0
    }

    // -- notification shade ------------------------------------------------

    /**
     * Opens the notification shade.
     *
     * `StatusBarManager` has no public expand method, so this is the reflection
     * every notification-tile app uses, backed by the normal `EXPAND_STATUS_BAR`
     * permission. A ROM that blocks it simply does nothing; the tile's root and
     * its notification line still open the app or the source notification.
     */
    // `statusbar` is the platform's own service name and is not in the public
    // `getSystemService` StringDef, which is why lint needs telling.
    @SuppressLint("WrongConstant")
    fun expandShade(context: Context): Boolean = runCatching {
        val service = context.getSystemService("statusbar") ?: return false
        service.javaClass.getMethod("expandNotificationsPanel").invoke(service)
        true
    }.getOrDefault(false)

    private fun container(context: Context): AppContainer? =
        (context.applicationContext as? OriginOsApp)?.container
}

package dev.cameleonnbss.originostoolkit.service

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.cameleonnbss.originostoolkit.MainActivity
import dev.cameleonnbss.originostoolkit.OriginOsApp
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.FavoriteTileAction
import dev.cameleonnbss.originostoolkit.core.FavoriteTileCopy
import dev.cameleonnbss.originostoolkit.core.FavoriteTileModel
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetToggle
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One favourite in the Android quick settings. A tap applies or reverts it
 * through the same engine and journal as the app and the home-screen widget.
 *
 * The label and content description change with the favourite, so TalkBack says
 * both the tweak name and the state instead of reading "OriginOS Toolkit".
 */
class FavoriteTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        showState()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        showState()
    }

    override fun onClick() {
        super.onClick()
        val model = model() ?: run {
            openApp()
            return
        }
        val tweakId = model.tweakId
        if (tweakId == null || model.action == FavoriteTileAction.OPEN_APP) {
            openApp()
            return
        }
        val container = (applicationContext as? OriginOsApp)?.container ?: return
        val tweak = container.catalog.tweak(tweakId) ?: return
        scope.launch {
            withContext(Dispatchers.IO) {
                FavoritesWidgetToggle.run(container.engine, tweak)
            }
            showState()
            WidgetUpdater.refreshAll(this@FavoriteTileService)
        }
    }

    private fun model(): FavoriteTileModel? {
        val container = (applicationContext as? OriginOsApp)?.container ?: return null
        return FavoriteTileModel.from(
            favorites = container.prefs.favoriteTweaks,
            tweaks = container.catalog.tweaks,
            applied = container.engine.journal.map { it.tweakId }.toSet(),
            canRun = container.engine::canRun,
        )
    }

    private fun showState() {
        val model = model() ?: return
        val tile = qsTile ?: return
        // The visual state follows the device, never the tap that is possible.
        val copy = FavoriteTileCopy.from(this, model)
        tile.state = if (copy.active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = copy.label
        tile.subtitle = copy.subtitle
        tile.contentDescription = copy.contentDescription
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tile.stateDescription = copy.contentDescription
        }
        tile.icon = Icon.createWithResource(this, copy.iconRes)
        tile.updateTile()
    }

    // The Intent overload is the only one on Android 10–13; the PendingIntent
    // overload is required from Android 14. Both branches are deliberate.
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pending = android.app.PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    android.app.PendingIntent.FLAG_IMMUTABLE or
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT,
                )
                startActivityAndCollapse(pending)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
    }

    companion object {
        /** Asks the system to call [onStartListening] again after an app-side change. */
        fun requestRefresh(context: android.content.Context) {
            runCatching {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, FavoriteTileService::class.java),
                )
            }
        }
    }
}

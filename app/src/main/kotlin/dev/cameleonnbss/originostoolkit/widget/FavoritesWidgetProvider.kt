package dev.cameleonnbss.originostoolkit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import dev.cameleonnbss.originostoolkit.MainActivity
import dev.cameleonnbss.originostoolkit.OriginOsApp
import dev.cameleonnbss.originostoolkit.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Three favorite tweaks on the home screen, without Glance.
 *
 * The model and the write path are unchanged: [FavoritesWidgetModel] picks the
 * three rows in catalog order, and [FavoritesWidgetToggle] applies or reverts
 * through the same engine and journal as the app and the quick-settings tile.
 * This class only turns that model into a [RemoteViews] tree.
 *
 * The layout is one vertical plate with a header and three weighted rows. A
 * 2×1 and a 4×1 widget therefore get the same content; the rows share whatever
 * height the launcher gives them, and the compact width uses smaller type and
 * padding. `onAppWidgetOptionsChanged` re-renders the instance after a resize.
 *
 * Colours come only from XML resources (`widget_text`, `widget_muted`,
 * `widget_accent`) with `values-night` counterparts. No colour is baked into a
 * RemoteViews action, so a launcher can re-apply the same tree when the system
 * changes between light and dark; no app screen has to be open.
 */
class FavoritesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> render(context, manager, id) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        render(context, manager, appWidgetId, newOptions)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TOGGLE) {
            super.onReceive(context, intent)
            return
        }
        val tweakId = intent.getStringExtra(EXTRA_TWEAK_ID) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as? OriginOsApp)?.container
                val tweak = container?.catalog?.tweak(tweakId)
                if (container != null && tweak != null) {
                    FavoritesWidgetToggle.run(container.engine, tweak)
                }
            } finally {
                refreshAll(context)
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "dev.cameleonnbss.originostoolkit.widget.FAVORITE_TOGGLE"
        const val EXTRA_TWEAK_ID = "dev.cameleonnbss.originostoolkit.widget.FAVORITE_TWEAK_ID"

        private const val REQUEST_OPEN = 120
        private const val REQUEST_ROW = 130
        private val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        /** Redraws every placed instance, including after an in-app change. */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, FavoritesWidgetProvider::class.java),
            )
            ids.forEach { id -> render(context, manager, id) }
        }

        internal fun views(
            context: Context,
            model: FavoritesWidgetModel,
            minWidthDp: Int,
            widgetId: Int = 0,
            minHeightDp: Int = 120,
        ): RemoteViews {
            val style = SizeStyle.from(minWidthDp, minHeightDp)
            val palette = WidgetSkin.palette(context, WidgetUpdater.lookStyle(context))
            val views = RemoteViews(context.packageName, R.layout.widget_favorites)
            // The other five home-screen components already read the saved
            // look. This one kept the OriginOS plate in every theme, so a Glass
            // or Expressive app still had one flat white widget on the launcher.
            views.setInt(
                R.id.widget_favorites_root,
                "setBackgroundResource",
                palette.card,
            )
            val padH = (style.horizontalPaddingDp * context.resources.displayMetrics.density).toInt()
            val padV = (style.verticalPaddingDp * context.resources.displayMetrics.density).toInt()
            views.setViewPadding(R.id.widget_favorites_root, padH, padV, padH, padV)
            views.setTextColor(R.id.widget_favorites_title, palette.muted)
            views.setTextViewTextSize(
                R.id.widget_favorites_title,
                TypedValue.COMPLEX_UNIT_SP,
                if (style.compact) 8f else 9f,
            )
            views.setTextColor(R.id.widget_favorites_empty, palette.muted)
            views.setTextViewTextSize(R.id.widget_favorites_empty, TypedValue.COMPLEX_UNIT_SP, style.statusSp + 1f)
            views.setOnClickPendingIntent(
                R.id.widget_favorites_root,
                openApp(context, REQUEST_OPEN + widgetId),
            )
            views.setOnClickPendingIntent(
                R.id.widget_favorites_title,
                openApp(context, REQUEST_OPEN + widgetId),
            )

            val empty = model.empty
            views.setViewVisibility(R.id.widget_favorites_empty, if (empty) View.VISIBLE else View.GONE)
            views.setViewVisibility(
                R.id.widget_favorites_rows,
                if (empty) View.GONE else View.VISIBLE,
            )

            repeat(3) { index ->
                val row = model.rows.getOrNull(index)
                val rowId = rowIds[index]
                views.setViewVisibility(rowId, if (row == null) View.GONE else View.VISIBLE)
                if (row == null) return@repeat

                val titleId = titleIds[index]
                val onId = onIds[index]
                val offId = offIds[index]
                val openId = openIds[index]
                views.setTextColor(onId, palette.accent)
                views.setTextColor(openId, palette.muted)
                views.setTextColor(offId, palette.muted)
                views.setTextColor(titleId, palette.text)
                views.setTextViewText(titleId, row.title)
                views.setTextViewTextSize(
                    titleId,
                    TypedValue.COMPLEX_UNIT_SP,
                    style.titleSp,
                )
                views.setTextViewTextSize(onId, TypedValue.COMPLEX_UNIT_SP, style.statusSp)
                views.setTextViewTextSize(offId, TypedValue.COMPLEX_UNIT_SP, style.statusSp)
                views.setTextViewTextSize(openId, TypedValue.COMPLEX_UNIT_SP, style.statusSp)

                val showOpen = row.action == FavoriteWidgetAction.OPEN
                views.setViewVisibility(onId, if (row.state) View.VISIBLE else View.GONE)
                views.setViewVisibility(offId, if (!row.state) View.VISIBLE else View.GONE)
                views.setViewVisibility(openId, if (showOpen && !row.state) View.VISIBLE else View.GONE)
                views.setContentDescription(
                    rowId,
                    rowDescription(context, row),
                )
                views.setOnClickPendingIntent(
                    rowId,
                    if (showOpen) {
                        openApp(context, REQUEST_OPEN + widgetId * 10 + index + 1)
                    } else {
                        toggle(context, row.tweakId, widgetId * 10 + index)
                    },
                )
            }
            return views
        }

        private fun render(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            options: Bundle? = null,
        ) {
            val container = (context.applicationContext as? OriginOsApp)?.container
            val model = container?.let {
                FavoritesWidgetModel.from(
                    favorites = it.prefs.favoriteTweaks,
                    tweaks = it.catalog.tweaks,
                    applied = it.engine.journal.map { entry -> entry.tweakId }.toSet(),
                    canRun = it.engine::canRun,
                )
            } ?: FavoritesWidgetModel(emptyList())
            val bundle = options ?: runCatching { manager.getAppWidgetOptions(widgetId) }
                .getOrDefault(Bundle.EMPTY)
            val minWidth = bundle.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val minHeight = bundle.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)
            manager.updateAppWidget(widgetId, views(context, model, minWidth, widgetId, minHeight))
        }

        private fun rowDescription(context: Context, row: FavoriteWidgetRow): String {
            val state = if (row.state) {
                context.getString(R.string.widget_favorites_on)
            } else {
                context.getString(R.string.widget_favorites_off)
            }
            return if (row.action == FavoriteWidgetAction.OPEN) {
                context.getString(R.string.widget_favorites_talkback_open, row.title, state)
            } else {
                context.getString(R.string.widget_favorites_talkback, row.title, state)
            }
        }

        private fun toggle(context: Context, tweakId: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, FavoritesWidgetProvider::class.java)
                .setAction(ACTION_TOGGLE)
                .putExtra(EXTRA_TWEAK_ID, tweakId)
            return PendingIntent.getBroadcast(context, REQUEST_ROW + requestCode, intent, FLAGS)
        }

        private fun openApp(context: Context, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return PendingIntent.getActivity(context, requestCode, intent, FLAGS)
        }

        private val rowIds = intArrayOf(
            R.id.widget_favorites_row_0,
            R.id.widget_favorites_row_1,
            R.id.widget_favorites_row_2,
        )
        private val titleIds = intArrayOf(
            R.id.widget_favorites_title_0,
            R.id.widget_favorites_title_1,
            R.id.widget_favorites_title_2,
        )
        private val onIds = intArrayOf(
            R.id.widget_favorites_on_0,
            R.id.widget_favorites_on_1,
            R.id.widget_favorites_on_2,
        )
        private val offIds = intArrayOf(
            R.id.widget_favorites_off_0,
            R.id.widget_favorites_off_1,
            R.id.widget_favorites_off_2,
        )
        private val openIds = intArrayOf(
            R.id.widget_favorites_open_0,
            R.id.widget_favorites_open_1,
            R.id.widget_favorites_open_2,
        )
    }
}

/** Compact/wide type and padding choices, kept pure for the tests. */
internal data class SizeStyle(
    val compact: Boolean,
    val horizontalPaddingDp: Int,
    val verticalPaddingDp: Int,
    val titleSp: Float,
    val statusSp: Float,
) {
    companion object {
        fun from(minWidthDp: Int, minHeightDp: Int = 120): SizeStyle =
            if (minWidthDp < 200 || minHeightDp < 70) {
                SizeStyle(true, horizontalPaddingDp = 6, verticalPaddingDp = 4, titleSp = 10f, statusSp = 8f)
            } else {
                SizeStyle(false, horizontalPaddingDp = 10, verticalPaddingDp = 7, titleSp = 13f, statusSp = 10f)
            }
    }
}

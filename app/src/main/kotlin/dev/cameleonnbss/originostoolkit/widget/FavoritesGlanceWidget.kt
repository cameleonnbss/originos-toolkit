package dev.cameleonnbss.originostoolkit.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.cameleonnbss.originostoolkit.MainActivity
import dev.cameleonnbss.originostoolkit.OriginOsApp
import dev.cameleonnbss.originostoolkit.R

/** Three favorite tweaks, their live state, and one tap to switch each. */
class FavoritesGlanceWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(
        setOf(
            androidx.compose.ui.unit.DpSize(250.dp, 110.dp),
            androidx.compose.ui.unit.DpSize(300.dp, 150.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val model = state(context)
        provideContent {
            Column(
                GlanceModifier
                    .fillMaxSize()
                    .background(paper)
                    .padding(12.dp),
            ) {
                Text(
                    context.getString(R.string.widget_favorites_title),
                    style = TextStyle(
                        color = ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    ),
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity<MainActivity>()),
                )
                Spacer(GlanceModifier.height(6.dp))
                if (model.empty) {
                    Text(
                        context.getString(R.string.widget_favorites_empty),
                        style = TextStyle(color = muted),
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .clickable(actionStartActivity<MainActivity>()),
                    )
                } else {
                    model.rows.forEach { row -> FavoriteRow(context, row) }
                }
            }
        }
    }

    private fun state(context: Context): FavoritesWidgetModel {
        val container = (context.applicationContext as? OriginOsApp)?.container
            ?: return FavoritesWidgetModel(emptyList())
        return FavoritesWidgetModel.from(
            favorites = container.prefs.favoriteTweaks,
            tweaks = container.catalog.tweaks,
            applied = container.engine.journal.map { it.tweakId }.toSet(),
            canRun = container.engine::canRun,
        )
    }
}

@androidx.compose.runtime.Composable
private fun FavoriteRow(context: Context, row: FavoriteWidgetRow) {
    Row(
        GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clickable(
                if (row.action == FavoriteWidgetAction.OPEN) {
                    actionStartActivity<MainActivity>()
                } else {
                    actionRunCallback<FavoriteToggleAction>(
                        actionParametersOf(FavoriteToggleAction.TWEAK_ID to row.tweakId),
                    )
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            row.title,
            style = TextStyle(
                color = ink,
                fontSize = 13.sp,
            ),
            maxLines = 1,
        )
        Spacer(GlanceModifier.defaultWeight())
        Text(
            context.getString(
                if (row.action == FavoriteWidgetAction.OPEN) {
                    R.string.widget_favorites_needs_access
                } else if (row.state) {
                    R.string.widget_favorites_on
                } else {
                    R.string.widget_favorites_off
                },
            ),
            style = TextStyle(
                color = if (row.state) accent else muted,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            ),
        )
    }
}

/** Glance callbacks run in the widget process; the engine writes as usual. */
class FavoriteToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TWEAK_ID] ?: return
        val container = (context.applicationContext as? OriginOsApp)?.container ?: return
        val tweak = container.catalog.tweak(id) ?: return
        FavoritesWidgetToggle.run(container.engine, tweak)
        FavoritesGlanceWidget().update(context, glanceId)
    }

    companion object {
        val TWEAK_ID = ActionParameters.Key<String>("tweakId")
    }
}

class FavoritesGlanceReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FavoritesGlanceWidget()
}

private val paper = ColorProvider(Color(0xFFF7F9FC))
private val ink = ColorProvider(Color(0xFF101418))
private val muted = ColorProvider(Color(0xFF59616E))
private val accent = ColorProvider(Color(0xFF0F5ED9))

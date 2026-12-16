package dev.cameleonnbss.originostoolkit.widget

import android.content.Context
import android.content.res.Configuration
import dev.cameleonnbss.originostoolkit.R
import dev.cameleonnbss.originostoolkit.core.ThemeStyle

/** Width and height the launcher reports for one placed widget, in dp. */
data class WidgetSize(val widthDp: Int, val heightDp: Int)

/**
 * Every colour and plate a widget writes into its RemoteViews.
 *
 * The values are chosen from the phone's own night mode, not from the
 * launcher's configuration: a third-party launcher can stay light while the
 * system is dark (or the reverse), and a RemoteViews tree inflated in that host
 * would otherwise pick the wrong colours. The provider therefore sets literal
 * colours and explicit light/dark plates, so the same tree renders readably in
 * any host.
 */
internal data class WidgetPalette(
    val dark: Boolean,
    val card: Int,
    val chip: Int,
    val action: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
    val actionText: Int,
)

internal object WidgetSkin {

    fun isNight(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun palette(context: Context, style: ThemeStyle): WidgetPalette {
        val dark = isNight(context)
        val colors = when (style) {
            ThemeStyle.ORIGIN -> listOf(
                R.color.widget_text_light, R.color.widget_text_dark,
                R.color.widget_muted_light, R.color.widget_muted_dark,
                R.color.widget_accent_light, R.color.widget_accent_dark,
                R.color.widget_action_text_light, R.color.widget_action_text_dark,
            )
            ThemeStyle.EXPRESSIVE -> listOf(
                R.color.widget_text_light, R.color.widget_text_dark,
                R.color.widget_muted_light, R.color.widget_muted_dark,
                R.color.widget_accent_expressive_light, R.color.widget_accent_expressive_dark,
                R.color.widget_action_text_expressive_light, R.color.widget_action_text_expressive_dark,
            )
            ThemeStyle.GLASS -> listOf(
                R.color.widget_text_light, R.color.widget_text_dark,
                R.color.widget_muted_light, R.color.widget_muted_dark,
                R.color.widget_accent_glass_light, R.color.widget_accent_glass_dark,
                R.color.widget_action_text_glass_light, R.color.widget_action_text_glass_dark,
            )
        }
        val side = if (dark) 1 else 0
        val drawables = when (style) {
            ThemeStyle.ORIGIN -> listOf(
                R.drawable.widget_card_light, R.drawable.widget_card_dark,
                R.drawable.widget_chip_light, R.drawable.widget_chip_dark,
                R.drawable.widget_action_light, R.drawable.widget_action_dark,
            )
            ThemeStyle.EXPRESSIVE -> listOf(
                R.drawable.widget_card_expressive_light, R.drawable.widget_card_expressive_dark,
                R.drawable.widget_chip_expressive_light, R.drawable.widget_chip_expressive_dark,
                R.drawable.widget_action_expressive_light, R.drawable.widget_action_expressive_dark,
            )
            ThemeStyle.GLASS -> listOf(
                R.drawable.widget_card_glass_light, R.drawable.widget_card_glass_dark,
                R.drawable.widget_chip_glass_light, R.drawable.widget_chip_glass_dark,
                R.drawable.widget_action_glass_light, R.drawable.widget_action_glass_dark,
            )
        }
        return WidgetPalette(
            dark = dark,
            card = drawables[0 + side],
            chip = drawables[2 + side],
            action = drawables[4 + side],
            text = context.getColor(colors[0 + side]),
            muted = context.getColor(colors[2 + side]),
            accent = context.getColor(colors[4 + side]),
            actionText = context.getColor(colors[6 + side]),
        )
    }
}

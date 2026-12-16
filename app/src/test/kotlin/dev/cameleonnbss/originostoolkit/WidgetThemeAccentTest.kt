package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.widget.FavoriteWidgetRow
import dev.cameleonnbss.originostoolkit.widget.FavoriteWidgetAction
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetModel
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Every home-screen component takes the card, chip and accent of the saved look. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class WidgetThemeAccentTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val prefs = Prefs(context)

    private fun view(remote: android.widget.RemoteViews): View =
        remote.apply(context, FrameLayout(context))

    private fun bg(view: View): Int = shadowOf(view.background).createdFromResId

    @Test
    fun everyComponentUsesTheLookCardAndAccent() {
        val expected = mapOf(
            ThemeStyle.ORIGIN to listOf(
                R.drawable.widget_card_light,
                R.drawable.widget_action_light,
                R.drawable.widget_chip_light,
                R.color.widget_accent_light,
            ),
            ThemeStyle.EXPRESSIVE to listOf(
                R.drawable.widget_card_expressive_light,
                R.drawable.widget_action_expressive_light,
                R.drawable.widget_chip_expressive_light,
                R.color.widget_accent_expressive_light,
            ),
            ThemeStyle.GLASS to listOf(
                R.drawable.widget_card_glass_light,
                R.drawable.widget_action_glass_light,
                R.drawable.widget_chip_glass_light,
                R.color.widget_accent_glass_light,
            ),
        )
        expected.forEach { (style, ids) ->
            val (card, action, chip, accent) = ids
            prefs.themeStyle = style.id

            val refresh = view(WidgetUpdater.refreshViews(context))
            assertEquals("refresh card ${style.id}", card, bg(refresh.findViewById(R.id.widget_refresh_root)))

            val quick = view(WidgetUpdater.quickViews(context))
            assertEquals("quick card ${style.id}", card, bg(quick.findViewById(R.id.widget_quick_root)))
            assertEquals("quick chip ${style.id}", chip, bg(quick.findViewById(R.id.widget_quick_cap)))

            val shortcuts = view(WidgetUpdater.shortcutsViews(context))
            assertEquals(
                "shortcuts chip ${style.id}",
                chip,
                bg(shortcuts.findViewById(R.id.widget_shortcuts_tweaks)),
            )

            val notif = view(WidgetUpdater.notifViews(context))
            assertEquals("notif card ${style.id}", card, bg(notif.findViewById(R.id.widget_notif_root)))

            val toolkit = view(WidgetUpdater.toolkitViews(context))
            assertEquals("toolkit card ${style.id}", card, bg(toolkit.findViewById(R.id.widget_toolkit_root)))

            val model = FavoritesWidgetModel(
                listOf(FavoriteWidgetRow("a", "Veille", true, FavoriteWidgetAction.REVERT)),
            )
            val favorites = view(FavoritesWidgetProvider.views(context, model, 250))
            assertEquals("favorites card ${style.id}", card, bg(favorites.findViewById(R.id.widget_favorites_root)))
            assertEquals(
                "favorites accent ${style.id}",
                context.getColor(accent),
                favorites.findViewById<TextView>(R.id.widget_favorites_on_0).currentTextColor,
            )
        }
    }

    @Test
    fun allThreeLooksUseDifferentChipsAndActions() {
        val actions = ThemeStyle.values().map { style ->
            prefs.themeStyle = style.id
            WidgetUpdater.lookAction(context)
        }
        val chips = ThemeStyle.values().map { style ->
            prefs.themeStyle = style.id
            WidgetUpdater.lookChip(context)
        }
        assertEquals(3, actions.toSet().size)
        assertEquals(3, chips.toSet().size)
        assertNotEquals(actions[0], actions[1])
    }
}

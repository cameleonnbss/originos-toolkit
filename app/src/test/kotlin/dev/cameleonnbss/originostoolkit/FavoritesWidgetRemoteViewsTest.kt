package dev.cameleonnbss.originostoolkit

import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.widget.FavoriteWidgetAction
import dev.cameleonnbss.originostoolkit.widget.FavoriteWidgetRow
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetModel
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.SizeStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class FavoritesWidgetRemoteViewsTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private val model = FavoritesWidgetModel(
        listOf(
            FavoriteWidgetRow("a", "Veille", true, FavoriteWidgetAction.REVERT),
            FavoriteWidgetRow("b", "Sons", false, FavoriteWidgetAction.APPLY),
            FavoriteWidgetRow("c", "NFC", false, FavoriteWidgetAction.OPEN),
        ),
    )

    private fun apply(minWidthDp: Int): View =
        FavoritesWidgetProvider.views(context, model, minWidthDp).apply(context, FrameLayout(context))

    @Test
    fun threeRowsAreVisibleAtTwoByOneAndFourByOne() {
        listOf(110, 250).forEach { width ->
            val view = apply(width)
            assertEquals("Veille", view.findViewById<TextView>(R.id.widget_favorites_title_0).text)
            assertEquals("Sons", view.findViewById<TextView>(R.id.widget_favorites_title_1).text)
            assertEquals("NFC", view.findViewById<TextView>(R.id.widget_favorites_title_2).text)
            repeat(3) { index ->
                val row = view.findViewById<View>(
                    listOf(
                        R.id.widget_favorites_row_0,
                        R.id.widget_favorites_row_1,
                        R.id.widget_favorites_row_2,
                    )[index],
                )
                assertEquals("row $index at ${width}dp", View.VISIBLE, row.visibility)
            }
            val density = context.resources.displayMetrics.density
            val expectedPad = ((if (width < 200) 6 else 10) * density).toInt()
            assertEquals(expectedPad, view.findViewById<View>(R.id.widget_favorites_root).paddingLeft)
        }
    }

    @Test
    fun theStateAndTheOpenActionChooseTheirOwnLabels() {
        val view = apply(250)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_favorites_on_0).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_favorites_off_0).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_favorites_off_1).visibility)
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_favorites_open_2).visibility)
        assertEquals(
            context.getString(
                R.string.widget_favorites_talkback_open,
                "NFC",
                context.getString(R.string.widget_favorites_off),
            ),
            view.findViewById<View>(R.id.widget_favorites_row_2).contentDescription,
        )
    }

    @Test
    fun thePlateFollowsTheSavedLook() {
        val prefs = Prefs(context)
        val expected = mapOf(
            ThemeStyle.ORIGIN to R.drawable.widget_card_light,
            ThemeStyle.EXPRESSIVE to R.drawable.widget_card_expressive_light,
            ThemeStyle.GLASS to R.drawable.widget_card_glass_light,
        )
        expected.forEach { (style, drawable) ->
            prefs.themeStyle = style.id
            val view = apply(250)
            assertEquals(
                "the favorites plate must use the ${style.id} card",
                drawable,
                shadowOf(view.background).createdFromResId,
            )
        }
    }

    @Test
    fun theTextStaysInsideTheRowsAtTwoByOne() {
        val view = apply(110)
        val density = context.resources.displayMetrics.density
        val width = (110 * density).toInt()
        val height = (60 * density).toInt()
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, width, height)

        repeat(3) { index ->
            val title = view.findViewById<TextView>(
                listOf(
                    R.id.widget_favorites_title_0,
                    R.id.widget_favorites_title_1,
                    R.id.widget_favorites_title_2,
                )[index],
            )
            val status = view.findViewById<View>(
                listOf(
                    R.id.widget_favorites_on_0,
                    R.id.widget_favorites_off_0,
                    R.id.widget_favorites_open_0,
                )[index],
            )
            assertTrue("row $index title has no width", title.width > 0)
            assertTrue("row $index title leaves the plate", title.right <= width)
            if (status.visibility == View.VISIBLE) {
                assertTrue(
                    "row $index title overlaps its status",
                    title.right <= status.left || title.bottom <= status.top,
                )
            }
        }
    }

    @Test
    fun anEmptyWidgetSaysHowToAddOne() {
        val view = FavoritesWidgetProvider.views(
            context,
            FavoritesWidgetModel(emptyList()),
            250,
        ).apply(context, FrameLayout(context))
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_favorites_empty).visibility)
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_favorites_row_0).visibility)
    }

    @Test
    fun theCompactWidthUsesSmallerPadding() {
        assertTrue(SizeStyle.from(110).compact)
        assertEquals(10f, SizeStyle.from(110).titleSp)
        assertTrue(!SizeStyle.from(250).compact)
        assertEquals(13f, SizeStyle.from(250).titleSp)
    }

    @Test
    @Config(qualifiers = "night")
    fun theTextColoursComeFromTheNightResources() {
        val view = apply(250)
        val title = view.findViewById<TextView>(R.id.widget_favorites_title_0)
        assertEquals(context.getColor(R.color.widget_text), title.currentTextColor)
    }
}

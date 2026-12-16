package dev.cameleonnbss.originostoolkit

import android.app.AppOpsManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.os.Process
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.FavoriteTileCopy
import dev.cameleonnbss.originostoolkit.core.FavoriteTileModel
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.StartupRecovery
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.widget.FavoriteWidgetAction
import dev.cameleonnbss.originostoolkit.widget.FavoriteWidgetRow
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetModel
import dev.cameleonnbss.originostoolkit.widget.FavoritesWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.NotifWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.QuickActionsWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.RefreshWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.ShortcutsWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.ToolkitWidgetProvider
import dev.cameleonnbss.originostoolkit.widget.WidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * Widgets and the quick-settings tile in the configurations a real launcher
 * imposes: system dark mode, a launcher whose own configuration differs, a
 * reduced tile size, and each of the three interface languages.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h800dp-xhdpi")
class WidgetRobustnessTest {

    private lateinit var context: Context
    private val model = FavoritesWidgetModel(
        listOf(
            FavoriteWidgetRow("a", "Veille", true, FavoriteWidgetAction.REVERT),
            FavoriteWidgetRow("b", "Sons", false, FavoriteWidgetAction.APPLY),
        ),
    )

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        // Write access makes the action chips render in their active style.
        val appOps = context.getSystemService(AppOpsManager::class.java)
        shadowOf(appOps).setMode(
            AppOpsManager.OPSTR_WRITE_SETTINGS,
            Process.myUid(),
            context.packageName,
            AppOpsManager.MODE_ALLOWED,
        )
    }

    private fun views(remote: RemoteViews, host: Context = context): View =
        remote.apply(host, FrameLayout(host))

    private fun background(view: View): Int = shadowOf(view.background).createdFromResId

    private fun favorites(width: Int = 250, height: Int = 120): RemoteViews =
        FavoritesWidgetProvider.views(context, model, width, 1, height)

    private fun allWidgets(width: Int = 250, height: Int = 110): List<RemoteViews> = listOf(
        WidgetUpdater.refreshViews(context, width, height),
        WidgetUpdater.quickViews(context, width, 60),
        WidgetUpdater.shortcutsViews(context, width, height),
        WidgetUpdater.toolkitViews(context, width, height),
        WidgetUpdater.notifViews(context, width, height),
        favorites(width, height),
    )

    @Test
    fun aDarkSystemUsesDarkColoursEvenWhenTheLauncherStaysLight() {
        // Force the phone's configuration to night for this call only.
        val night = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    Configuration.UI_MODE_NIGHT_YES
            },
        )
        // The host (another launcher) reports light mode.
        val host = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    Configuration.UI_MODE_NIGHT_NO
            },
        )
        val prefs = Prefs(night)
        listOf(
            ThemeStyle.ORIGIN to Triple(R.drawable.widget_card_dark, R.color.widget_text_dark, R.drawable.widget_chip_dark),
            ThemeStyle.EXPRESSIVE to Triple(
                R.drawable.widget_card_expressive_dark,
                R.color.widget_text_dark,
                R.drawable.widget_chip_expressive_dark,
            ),
            ThemeStyle.GLASS to Triple(
                R.drawable.widget_card_glass_dark,
                R.color.widget_text_dark,
                R.drawable.widget_chip_glass_dark,
            ),
        ).forEach { (style, expected) ->
            prefs.themeStyle = style.id
            val (card, text, chip) = expected

            val refresh = views(WidgetUpdater.refreshViews(night), host)
            assertEquals("refresh card ${style.id}", card, background(refresh.findViewById(R.id.widget_refresh_root)))
            assertEquals(
                "refresh text ${style.id}",
                night.getColor(text),
                refresh.findViewById<TextView>(R.id.widget_refresh_value).currentTextColor,
            )
            val action = when (style) {
                ThemeStyle.ORIGIN -> R.drawable.widget_action_dark
                ThemeStyle.EXPRESSIVE -> R.drawable.widget_action_expressive_dark
                ThemeStyle.GLASS -> R.drawable.widget_action_glass_dark
            }
            assertEquals(
                "refresh chip ${style.id}",
                action,
                background(refresh.findViewById(R.id.widget_refresh_chip)),
            )

            val quick = views(WidgetUpdater.quickViews(night), host)
            assertEquals(card, background(quick.findViewById(R.id.widget_quick_root)))
            assertEquals(
                night.getColor(text),
                quick.findViewById<TextView>(R.id.widget_quick_cap).currentTextColor,
            )

            val shortcuts = views(WidgetUpdater.shortcutsViews(night), host)
            assertEquals(card, background(shortcuts.findViewById(R.id.widget_shortcuts_root)))
            assertEquals(
                night.getColor(text),
                shortcuts.findViewById<TextView>(R.id.widget_shortcuts_label_tweaks).currentTextColor,
            )
            assertEquals(chip, background(shortcuts.findViewById(R.id.widget_shortcuts_tweaks)))

            val toolkit = views(WidgetUpdater.toolkitViews(night), host)
            assertEquals(card, background(toolkit.findViewById(R.id.widget_toolkit_root)))
            assertEquals(
                night.getColor(text),
                toolkit.findViewById<TextView>(R.id.widget_toolkit_title).currentTextColor,
            )
            assertEquals(chip, background(toolkit.findViewById(R.id.widget_toolkit_access)))

            val notif = views(WidgetUpdater.notifViews(night), host)
            assertEquals(card, background(notif.findViewById(R.id.widget_notif_root)))
            assertEquals(
                night.getColor(R.color.widget_muted_dark),
                notif.findViewById<TextView>(R.id.widget_notif_title).currentTextColor,
            )

            val fav = views(
                FavoritesWidgetProvider.views(
                    night,
                    model,
                    250,
                    1,
                    120,
                ),
                host,
            )
            assertEquals(card, background(fav.findViewById(R.id.widget_favorites_root)))
            assertEquals(
                night.getColor(text),
                fav.findViewById<TextView>(R.id.widget_favorites_title_0).currentTextColor,
            )
        }
    }

    @Test
    @Config(qualifiers = "night")
    fun aLightLauncherUnderDarkSystemStillGetsTheDarkPalette() {
        val host = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    Configuration.UI_MODE_NIGHT_NO
            },
        )
        val view = views(WidgetUpdater.refreshViews(context), host)
        assertEquals(
            R.drawable.widget_card_dark,
            background(view.findViewById(R.id.widget_refresh_root)),
        )
        assertEquals(
            context.getColor(R.color.widget_text_dark),
            view.findViewById<TextView>(R.id.widget_refresh_value).currentTextColor,
        )
        val fav = views(favorites(), host)
        assertEquals(
            R.drawable.widget_card_dark,
            background(fav.findViewById(R.id.widget_favorites_root)),
        )
        assertEquals(
            context.getColor(R.color.widget_text_dark),
            fav.findViewById<TextView>(R.id.widget_favorites_title_0).currentTextColor,
        )
    }

    @Test
    fun aDarkLauncherUnderLightSystemStillGetsTheLightPalette() {
        val host = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    Configuration.UI_MODE_NIGHT_YES
            },
        )
        val view = views(WidgetUpdater.refreshViews(context), host)
        assertEquals(
            R.drawable.widget_card_light,
            background(view.findViewById(R.id.widget_refresh_root)),
        )
        assertEquals(
            context.getColor(R.color.widget_text_light),
            view.findViewById<TextView>(R.id.widget_refresh_value).currentTextColor,
        )
        val fav = views(favorites(), host)
        assertEquals(
            R.drawable.widget_card_light,
            background(fav.findViewById(R.id.widget_favorites_root)),
        )
        assertEquals(
            context.getColor(R.color.widget_text_light),
            fav.findViewById<TextView>(R.id.widget_favorites_title_0).currentTextColor,
        )
    }

    @Test
    fun everyWidgetShrinksItsTypeAndPaddingAtReducedSize() {
        // Default and minimum sizes per widget; each pair has the same text.
        val pairs = listOf(
            Triple(WidgetUpdater.refreshViews(context), WidgetUpdater.refreshViews(context, 110, 110), R.id.widget_refresh_value),
            Triple(WidgetUpdater.quickViews(context), WidgetUpdater.quickViews(context, 180, 60), R.id.widget_quick_cap),
            Triple(
                WidgetUpdater.shortcutsViews(context),
                WidgetUpdater.shortcutsViews(context, 180, 110),
                R.id.widget_shortcuts_label_tweaks,
            ),
            Triple(WidgetUpdater.toolkitViews(context), WidgetUpdater.toolkitViews(context, 180, 110), R.id.widget_toolkit_title),
            Triple(WidgetUpdater.notifViews(context), WidgetUpdater.notifViews(context, 180, 110), R.id.widget_notif_headline),
            Triple(favorites(), favorites(110, 60), R.id.widget_favorites_on_0),
        )
        pairs.forEachIndexed { index, (normal, compact, textId) ->
            val normalView = views(normal)
            val compactView = views(compact)
            val normalText = normalView.findViewById<TextView>(textId)
            val compactText = compactView.findViewById<TextView>(textId)
            assertTrue("widget $index keeps text at minimum size", compactText.text.isNotBlank())
            assertTrue(
                "widget $index compact type ${compactText.textSize} < ${normalText.textSize}",
                compactText.textSize < normalText.textSize,
            )
        }
        val normalRoot = views(WidgetUpdater.refreshViews(context)).findViewById<View>(R.id.widget_refresh_root)
        val compactRoot = views(WidgetUpdater.refreshViews(context, 110, 110)).findViewById<View>(R.id.widget_refresh_root)
        assertTrue(compactRoot.paddingLeft < normalRoot.paddingLeft)

        val normalQuick = views(WidgetUpdater.quickViews(context)).findViewById<View>(R.id.widget_quick_root)
        val compactQuick = views(WidgetUpdater.quickViews(context, 180, 60)).findViewById<View>(R.id.widget_quick_root)
        assertTrue(compactQuick.paddingLeft < normalQuick.paddingLeft)
    }

    @Test
    fun widgetSizeComesFromTheHostOptionsAndFallsBackWhenMissing() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        }
        assertEquals(180, WidgetUpdater.sizeOf(options, 250, 120).widthDp)
        assertEquals(110, WidgetUpdater.sizeOf(options, 250, 120).heightDp)
        assertEquals(250, WidgetUpdater.sizeOf(null, 250, 120).widthDp)
        assertEquals(
            250,
            WidgetUpdater.sizeOf(Bundle(), 250, 120).widthDp,
        )
        assertEquals(
            120,
            WidgetUpdater.sizeOf(Bundle(), 250, 120).heightDp,
        )
        assertFalse(
            WidgetUpdater.sizeOf(Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, -1)
            }, 250, 120).let { it.widthDp != 250 || it.heightDp != 120 },
        )
        val maxOnly = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 300)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150)
        }
        assertEquals(300, WidgetUpdater.sizeOf(maxOnly, 250, 120).widthDp)
        assertEquals(150, WidgetUpdater.sizeOf(maxOnly, 250, 120).heightDp)
    }

    @Test
    fun everyProviderReRendersOnResizeWithoutCrashing() {
        val manager = AppWidgetManager.getInstance(context)
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60)
        }
        val shadow = shadowOf(manager)
        listOf(
            RefreshWidgetProvider() to R.layout.widget_refresh,
            QuickActionsWidgetProvider() to R.layout.widget_quick,
            ShortcutsWidgetProvider() to R.layout.widget_shortcuts,
            ToolkitWidgetProvider() to R.layout.widget_toolkit,
            NotifWidgetProvider() to R.layout.widget_notif,
        ).forEach { (provider, layout) ->
            val id = shadow.createWidget(provider::class.java, layout)
            provider.onAppWidgetOptionsChanged(context, manager, id, options)
        }
    }

    @Test
    fun allSixWidgetsBuildAtTheirSmallestSize() {
        allWidgets(180, 60).forEachIndexed { index, remote ->
            val view = views(remote)
            assertEquals("widget $index root exists", View.VISIBLE, view.visibility)
        }
    }

    @Test
    @Config(qualifiers = "fr")
    fun compactLabelsStayNonEmptyInFrench() {
        assertCompactLabels()
        val title = context.getString(R.string.widget_refresh_title)
        assertTrue(title.isNotBlank())
    }

    @Test
    @Config(qualifiers = "zh")
    fun compactLabelsStayNonEmptyInChinese() {
        assertCompactLabels()
        val title = context.getString(R.string.widget_refresh_title)
        assertTrue(title.isNotBlank())
    }

    private fun assertCompactLabels() {
        val quick = views(WidgetUpdater.quickViews(context, 180, 60))
        listOf(R.id.widget_quick_cap, R.id.widget_quick_max, R.id.widget_quick_undo).forEach { id ->
            assertTrue(quick.findViewById<TextView>(id).text.isNotBlank())
        }
        val shortcuts = views(WidgetUpdater.shortcutsViews(context, 180, 110))
        listOf(
            R.id.widget_shortcuts_label_tweaks,
            R.id.widget_shortcuts_label_island,
            R.id.widget_shortcuts_label_refresh,
            R.id.widget_shortcuts_label_debloat,
        ).forEach { id ->
            assertTrue(shortcuts.findViewById<TextView>(id).text.isNotBlank())
        }
        val notif = views(WidgetUpdater.notifViews(context, 180, 110))
        assertTrue(notif.findViewById<TextView>(R.id.widget_notif_headline).text.isNotBlank())
    }

    @Test
    @Config(qualifiers = "night")
    fun providersWriteTheDarkPaletteIntoTheLauncherTree() {
        val prefs = Prefs(context)
        prefs.favoriteTweaks = setOf("show-touches")
        val manager = AppWidgetManager.getInstance(context)
        val shadow = shadowOf(manager)

        val refreshId = shadow.createWidget(RefreshWidgetProvider::class.java, R.layout.widget_refresh)
        RefreshWidgetProvider().onUpdate(context, manager, intArrayOf(refreshId))
        val refresh = shadow.getViewFor(refreshId)
        assertEquals(
            R.drawable.widget_card_dark,
            background(refresh.findViewById(R.id.widget_refresh_root)),
        )
        assertEquals(
            context.getColor(R.color.widget_text_dark),
            refresh.findViewById<TextView>(R.id.widget_refresh_value).currentTextColor,
        )

        val favId = shadow.createWidget(FavoritesWidgetProvider::class.java, R.layout.widget_favorites)
        FavoritesWidgetProvider().onUpdate(context, manager, intArrayOf(favId))
        val fav = shadow.getViewFor(favId)
        assertEquals(
            R.drawable.widget_card_dark,
            background(fav.findViewById(R.id.widget_favorites_root)),
        )
        assertEquals(
            context.getColor(R.color.widget_text_dark),
            fav.findViewById<TextView>(R.id.widget_favorites_title_0).currentTextColor,
        )
    }

    @Test
    fun openingTheAppAfterARebootRefreshesPlacedWidgetsFromSavedChoices() {
        val prefs = Prefs(context)
        prefs.themeStyle = ThemeStyle.ORIGIN.id
        val manager = AppWidgetManager.getInstance(context)
        val shadow = shadowOf(manager)
        val id = shadow.createWidget(ToolkitWidgetProvider::class.java, R.layout.widget_toolkit)
        ToolkitWidgetProvider().onUpdate(context, manager, intArrayOf(id))
        assertEquals(
            R.drawable.widget_card_light,
            background(shadow.getViewFor(id).findViewById(R.id.widget_toolkit_root)),
        )

        // The choice was saved before the reboot, then a fresh Prefs reads it.
        Prefs(context).themeStyle = ThemeStyle.GLASS.id
        var refreshes = 0
        StartupRecovery.resume(
            prefs = Prefs(context),
            hasUsageAccess = true,
            canDrawOverlays = true,
            startWatcher = {},
            startOverlay = {},
            refreshWidgets = {
                refreshes++
                WidgetUpdater.refreshAll(context)
            },
        )
        assertEquals("the startup path asks for a widget refresh", 1, refreshes)
        assertEquals(
            R.drawable.widget_card_glass_light,
            background(shadow.getViewFor(id).findViewById(R.id.widget_toolkit_root)),
        )
    }

    @Test
    fun everyProviderIsReadableAtItsDeclaredMinimumResizeSize() {
        data class MinCase(
            val xml: Int,
            val name: String,
            val default: RemoteViews,
            val textId: Int,
            val at: (Int, Int) -> RemoteViews,
        )
        val cases = listOf(
            MinCase(
                R.xml.widget_refresh_info,
                "refresh",
                WidgetUpdater.refreshViews(context),
                R.id.widget_refresh_value,
            ) { w, h -> WidgetUpdater.refreshViews(context, w, h) },
            MinCase(
                R.xml.widget_quick_info,
                "quick",
                WidgetUpdater.quickViews(context),
                R.id.widget_quick_cap,
            ) { w, h -> WidgetUpdater.quickViews(context, w, h) },
            MinCase(
                R.xml.widget_shortcuts_info,
                "shortcuts",
                WidgetUpdater.shortcutsViews(context),
                R.id.widget_shortcuts_label_tweaks,
            ) { w, h -> WidgetUpdater.shortcutsViews(context, w, h) },
            MinCase(
                R.xml.widget_toolkit_info,
                "toolkit",
                WidgetUpdater.toolkitViews(context),
                R.id.widget_toolkit_title,
            ) { w, h -> WidgetUpdater.toolkitViews(context, w, h) },
            MinCase(
                R.xml.widget_notif_info,
                "notif",
                WidgetUpdater.notifViews(context),
                R.id.widget_notif_headline,
            ) { w, h -> WidgetUpdater.notifViews(context, w, h) },
            MinCase(
                R.xml.widget_favorites_info,
                "favorites",
                favorites(),
                R.id.widget_favorites_on_0,
            ) { w, h -> favorites(w, h) },
        )
        val density = context.resources.displayMetrics.density
        cases.forEach { case ->
            val (minW, minH) = declaredMinSize(case.xml)
            assertTrue("${case.name} declares a positive min width", minW > 0)
            assertTrue("${case.name} declares a positive min height", minH > 0)
            val compact = case.at(minW, minH)
            val defaultView = views(case.default)
            val minView = views(compact)
            val defaultText = defaultView.findViewById<TextView>(case.textId)
            val minText = minView.findViewById<TextView>(case.textId)
            assertTrue("${case.name} keeps its main label", minText.text.isNotBlank())
            assertTrue(
                "${case.name} shrinks its type at ${minW}x$minH",
                minText.textSize < defaultText.textSize,
            )
            val widthPx = (minW * density).toInt().coerceAtLeast(1)
            val heightPx = (minH * density).toInt().coerceAtLeast(1)
            minView.measure(
                MeasureSpec.makeMeasureSpec(widthPx, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(heightPx, MeasureSpec.EXACTLY),
            )
            minView.layout(0, 0, widthPx, heightPx)
            assertEquals("${case.name} fills its minimum width", widthPx, minView.measuredWidth)
            assertEquals("${case.name} fills its minimum height", heightPx, minView.measuredHeight)
            assertTrue("${case.name} keeps its label on screen", minText.height > 0 && minText.width > 0)
        }
    }

    private fun declaredMinSize(xmlRes: Int): Pair<Int, Int> {
        val parser = context.resources.getXml(xmlRes)
        val values = mutableMapOf<String, Int>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "appwidget-provider") {
                for (index in 0 until parser.attributeCount) {
                    val raw = parser.getAttributeValue(index) ?: continue
                    val number = Regex("\\d+").find(raw)?.value?.toIntOrNull() ?: continue
                    values[parser.getAttributeName(index)] = number
                }
            }
        }
        val width = values["minResizeWidth"]?.takeIf { it > 0 } ?: values["minWidth"] ?: 0
        val height = values["minResizeHeight"]?.takeIf { it > 0 } ?: values["minHeight"] ?: 0
        return width to height
    }

    // -- quick-settings tile ------------------------------------------------

    private val catalog get() = AppContainer(context).catalog

    private fun tileModel() = FavoriteTileModel.from(
        favorites = setOf("show-touches"),
        tweaks = catalog.tweaks,
        applied = setOf("show-touches"),
    ) { true }

    @Test
    fun theTileUsesAShortLabelAndKeepsStateInItsSubtitleAndDescription() {
        val model = tileModel()
        val copy = FavoriteTileCopy.from(context, model)
        assertEquals(model.title, copy.label)
        assertTrue(copy.active)
        assertTrue(copy.subtitle.isNotBlank())
        assertTrue(copy.contentDescription.contains(model.title))
        assertEquals(R.drawable.ic_tile_favorite, copy.iconRes)
    }

    @Test
    @Config(qualifiers = "fr")
    fun theTileLabelIsTheTweakNameInFrench() {
        val model = tileModel()
        val copy = FavoriteTileCopy.from(context, model)
        assertEquals(model.title, copy.label)
        assertTrue(copy.subtitle.isNotBlank())
        assertTrue(copy.contentDescription.contains(model.title))
    }

    @Test
    @Config(qualifiers = "zh")
    fun theTileLabelIsTheTweakNameInChinese() {
        val model = tileModel()
        val copy = FavoriteTileCopy.from(context, model)
        assertEquals(model.title, copy.label)
        assertTrue(copy.subtitle.isNotBlank())
        assertTrue(copy.contentDescription.contains(model.title))
    }

    @Test
    @Config(qualifiers = "night")
    fun theTileCopyDoesNotDependOnTheSystemMode() {
        val copy = FavoriteTileCopy.from(context, tileModel())
        assertEquals(tileModel().title, copy.label)
        assertTrue(copy.active)
        assertEquals(R.drawable.ic_tile_favorite, copy.iconRes)
    }

    @Test
    fun theTileWithoutAFavouriteSaysSoInEveryLanguage() {
        val empty = FavoriteTileModel.from(emptySet(), catalog.tweaks, emptySet()) { true }
        listOf("", "fr", "zh").forEach { language ->
            val localised = if (language.isEmpty()) context else {
                val config = Configuration(context.resources.configuration)
                config.setLocale(java.util.Locale(language))
                context.createConfigurationContext(config)
            }
            val copy = FavoriteTileCopy.from(localised, empty)
            assertTrue(copy.label.isNotBlank())
            assertTrue(copy.subtitle.isNotBlank())
            assertFalse(copy.active)
        }
    }
}

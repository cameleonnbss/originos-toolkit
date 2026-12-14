package dev.cameleonnbss.originostoolkit.widget

import dev.cameleonnbss.originostoolkit.core.TweakEngine
import dev.cameleonnbss.originostoolkit.core.model.Tweak

/** What a row's tap can do. */
enum class FavoriteWidgetAction { APPLY, REVERT, OPEN }

data class FavoriteWidgetRow(
    val tweakId: String,
    val title: String,
    val state: Boolean,
    val action: FavoriteWidgetAction,
)

data class FavoritesWidgetModel(val rows: List<FavoriteWidgetRow>) {
    val empty: Boolean get() = rows.isEmpty()

    companion object {
        /**
         * At most three favorites, in catalog order. A tweak
         * that cannot run right now still gets a row: its tap opens the app,
         * where the missing grant is explained, instead of doing nothing.
         */
        fun from(
            favorites: Set<String>,
            tweaks: List<Tweak>,
            applied: Set<String>,
            canRun: (Tweak) -> Boolean,
        ): FavoritesWidgetModel = FavoritesWidgetModel(
            rows = tweaks
                .filter { it.id in favorites }
                .take(3)
                .map { tweak ->
                    val on = tweak.id in applied
                    FavoriteWidgetRow(
                        tweakId = tweak.id,
                        title = tweak.name,
                        state = on,
                        action = when {
                            !canRun(tweak) -> FavoriteWidgetAction.OPEN
                            on -> FavoriteWidgetAction.REVERT
                            else -> FavoriteWidgetAction.APPLY
                        },
                    )
                },
        )
    }
}

/** The one write path the RemoteViews provider, tile and tests share. */
object FavoritesWidgetToggle {
    fun run(engine: TweakEngine, tweak: Tweak): Boolean = runCatching {
        if (engine.isApplied(tweak.id)) {
            engine.revert(tweak, tweak.id).ok
        } else {
            engine.apply(tweak).ok
        }
    }.getOrDefault(false)
}

package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Tweak

/** What a tap on the quick-settings tile can do. */
enum class FavoriteTileAction { APPLY, REVERT, OPEN_APP }

/**
 * The one favourite the tile controls: the first starred tweak in catalog
 * order, the same choice as the first row of the favorites widget.
 */
data class FavoriteTileModel(
    val tweakId: String?,
    val title: String,
    val active: Boolean,
    val action: FavoriteTileAction,
) {
    val hasFavorite: Boolean get() = tweakId != null

    companion object {
        fun from(
            favorites: Set<String>,
            tweaks: List<Tweak>,
            applied: Set<String>,
            canRun: (Tweak) -> Boolean,
        ): FavoriteTileModel {
            val tweak = tweaks.firstOrNull { it.id in favorites }
                ?: return FavoriteTileModel(
                    tweakId = null,
                    title = "",
                    active = false,
                    action = FavoriteTileAction.OPEN_APP,
                )
            val on = tweak.id in applied
            return FavoriteTileModel(
                tweakId = tweak.id,
                title = tweak.name,
                active = on,
                action = when {
                    !canRun(tweak) -> FavoriteTileAction.OPEN_APP
                    on -> FavoriteTileAction.REVERT
                    else -> FavoriteTileAction.APPLY
                },
            )
        }
    }
}

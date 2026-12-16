package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import dev.cameleonnbss.originostoolkit.R

/**
 * What the quick-settings tile writes onto its [android.service.quicksettings.Tile].
 *
 * Separated from the service so the copy can be tested in every locale and
 * mode without a SystemUI process. The label is deliberately just the tweak
 * name (or a short empty-state line): on a narrow panel or a launcher that
 * shows four tiles per row, a long "On: …" prefix is the first thing the system
 * cuts off. State is carried by the active colour, the subtitle and the
 * content description, so TalkBack and a compact layout both stay truthful.
 */
data class FavoriteTileCopy(
    val label: String,
    val subtitle: String,
    val contentDescription: String,
    val active: Boolean,
    val iconRes: Int = R.drawable.ic_tile_favorite,
) {
    companion object {
        fun from(context: Context, model: FavoriteTileModel): FavoriteTileCopy {
            val label = when {
                !model.hasFavorite -> context.getString(R.string.tile_favorite_none)
                else -> model.title
            }
            val subtitle = when {
                !model.hasFavorite -> context.getString(R.string.tile_favorite_open_hint)
                model.action == FavoriteTileAction.OPEN_APP ->
                    context.getString(R.string.tile_favorite_open_hint)
                model.active -> context.getString(R.string.tile_favorite_subtitle_on)
                else -> context.getString(R.string.tile_favorite_subtitle_off)
            }
            val description = when {
                !model.hasFavorite -> context.getString(R.string.tile_favorite_talkback_none)
                model.active && model.action == FavoriteTileAction.OPEN_APP ->
                    context.getString(R.string.tile_favorite_talkback_open_on, model.title)
                model.action == FavoriteTileAction.OPEN_APP ->
                    context.getString(R.string.tile_favorite_talkback_open, model.title)
                model.active ->
                    context.getString(R.string.tile_favorite_talkback_on, model.title)
                else -> context.getString(R.string.tile_favorite_talkback_off, model.title)
            }
            return FavoriteTileCopy(
                label = label,
                subtitle = subtitle,
                contentDescription = description,
                active = model.active,
            )
        }
    }
}

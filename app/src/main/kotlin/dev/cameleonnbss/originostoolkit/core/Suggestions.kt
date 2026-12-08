package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Tweak

/**
 * What the app noticed about this phone, and what it thinks is worth doing
 * about it.
 *
 * This is the "read the device, then suggest" pass that runs on every launch.
 * It is deliberately a pure function of facts the app already collects — no new
 * permission, no background service, no network — so it can be unit-tested and
 * can never block the first frame.
 *
 * The rules are ordered by how much they unblock: access first (nothing else
 * can run without it), then a fact about the panel, then a couple of verified
 * low-risk starting points. Every entry is dismissible, and a dismissal is
 * keyed by [Suggestion.id] so it survives restarts.
 */
enum class SuggestionKind {
    /** Nothing can be written yet: grant settings access or start Shizuku. */
    NO_ACCESS,

    /** A Vivo build whose OriginOS version cannot be read without the shell user. */
    ORIGINOS_UNREADABLE,

    /** The panel goes faster than the rate it is currently pinned to. */
    REFRESH_HEADROOM,

    /** This is not a Vivo build, so the OriginOS-only tweaks will not apply. */
    OTHER_VENDOR,

    /** A specific catalog tweak the app recommends on this device. */
    TWEAK,
}

/**
 * One card on the dashboard.
 *
 * [tweakId] is only set for [SuggestionKind.TWEAK]; the others are explanations
 * with an action the UI already has (open a screen, request access).
 */
data class Suggestion(
    val id: String,
    val kind: SuggestionKind,
    val tweakId: String? = null,
)

object Suggestions {

    /**
     * The starting points, in the order the app offers them.
     *
     * All of these are verified, low risk and reversible, and they touch
     * different parts of the system on purpose: one is motion, one is privacy,
     * one is the screen. A list that recommended three display tweaks would read
     * as a preset rather than as advice.
     */
    private val STARTERS = listOf(
        "animation-speed-fast",
        "disable-ad-tracking",
        "wide-back-gesture",
        "disable-touch-sounds",
        "screen-timeout-30s",
    )

    /** At most this many cards; the dashboard is not a catalog. */
    const val MAX = 3

    /**
     * Reads the snapshot and the access state, and returns the cards to show.
     *
     * @param peakHz the fastest refresh rate the panel advertises, when known.
     * @param applied tweak ids already in the revert journal.
     * @param runnable tweaks the device can actually run right now.
     * @param dismissed ids the user has already put away.
     */
    fun detect(
        snapshot: DeviceSnapshot?,
        peakHz: Float? = null,
        currentHz: Float? = null,
        canWrite: Boolean = false,
        shellReady: Boolean = false,
        applied: Set<String> = emptySet(),
        runnable: List<Tweak> = emptyList(),
        dismissed: Set<String> = emptySet(),
        frameLockHz: Int = 0,
    ): List<Suggestion> {
        val out = mutableListOf<Suggestion>()

        if (!canWrite && !shellReady) {
            out += Suggestion("access", SuggestionKind.NO_ACCESS)
        }

        if (snapshot != null && snapshot.isVivo && snapshot.originOsLabel == null && !shellReady) {
            out += Suggestion("originos-unreadable", SuggestionKind.ORIGINOS_UNREADABLE)
        }

        if (snapshot != null && !snapshot.isVivo) {
            out += Suggestion("other-vendor", SuggestionKind.OTHER_VENDOR)
        }

        // The panel's fastest mode is a fact; whether it is being used is a
        // second one. Only suggest pinning when the gap is real (a 120 Hz panel
        // running at 60, not a 120 Hz panel running at 120).
        val fastest = peakHz?.takeIf { it > 0f }
        val slowestSeen = listOfNotNull(currentHz, fastest).minOrNull()
        if (
            fastest != null && fastest >= 90f && frameLockHz == 0 &&
            (currentHz == null || slowestSeen != null && fastest - slowestSeen >= 20f) &&
            "force-max-refresh-rate" !in applied
        ) {
            out += Suggestion(
                "refresh-headroom",
                SuggestionKind.TWEAK,
                tweakId = "force-max-refresh-rate",
            )
        }

        val byId = runnable.associateBy { it.id }
        STARTERS.forEach { id ->
            if (out.size >= MAX) return@forEach
            val tweak = byId[id] ?: return@forEach
            if (id in applied || !tweak.verified || tweak.risk != dev.cameleonnbss.originostoolkit.core.model.Risk.LOW) {
                return@forEach
            }
            out += Suggestion("start-$id", SuggestionKind.TWEAK, tweakId = id)
        }

        return out
            .filterNot { it.id in dismissed }
            .distinctBy { it.id }
            .take(MAX)
    }
}

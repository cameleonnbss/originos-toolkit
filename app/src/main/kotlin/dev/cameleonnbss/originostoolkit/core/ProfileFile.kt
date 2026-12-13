package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Profile
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import org.json.JSONArray
import org.json.JSONObject

/** Why one tweak in a profile file is not applied here. */
enum class ProfileSkipReason {
    NOT_IN_CATALOG,
    NEEDS_ACCESS,
}

/** A catalog profile, or the list of tweaks currently applied on this phone. */
enum class ProfileKind { PROFILE, SELECTION }

data class ProfileSkip(
    val id: String,
    val name: String,
    val reason: ProfileSkipReason,
)

/**
 * A portable list of tweak ids.
 *
 * It is deliberately small: no device values, no journal, no preference that
 * belongs to this phone. The same file is valid on another OriginOS phone.
 * `skipped` records what the *exporting* phone could not run; it is information
 * for the reader, and an import recomputes it against the current phone.
 */
data class ProfileFile(
    val name: String,
    val profileId: String,
    val tweakIds: List<String>,
    val skipped: List<ProfileSkip> = emptyList(),
    val kind: ProfileKind = ProfileKind.PROFILE,
)

/** What an imported file would do on this phone, before anything is applied. */
data class ProfileImport(
    val name: String,
    val accepted: List<Tweak>,
    val skipped: List<ProfileSkip>,
    val kind: ProfileKind = ProfileKind.PROFILE,
)

/**
 * Reads and writes `originos-toolkit-profile` files.
 *
 * The reader refuses a file from a newer version instead of guessing. An unknown
 * tweak id is skipped with a reason, not silently dropped: the summary that the
 * screen shows is the whole contract of this format.
 */
object ProfileFileCodec {

    const val FORMAT = "originos-toolkit-profile"
    const val CURRENT_VERSION = 1

    enum class Reason { NOT_JSON, NOT_A_PROFILE, TOO_NEW, NO_TWEAKS }

    sealed interface Result {
        data class Ok(val profile: ProfileFile) : Result
        data class Failed(val reason: Reason) : Result
    }

    fun build(profile: Profile, catalog: Catalog, canRun: (Tweak) -> Boolean): ProfileFile {
        val resolved = catalog.resolve(listOf(profile.id))
        return ProfileFile(
            name = profile.name,
            profileId = profile.id,
            tweakIds = resolved.map { it.id },
            skipped = resolved.filterNot(canRun).map { tweak ->
                ProfileSkip(tweak.id, tweak.name, ProfileSkipReason.NEEDS_ACCESS)
            },
        )
    }

    fun encode(profile: ProfileFile): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", CURRENT_VERSION)
        root.put("name", profile.name)
        root.put("profileId", profile.profileId)
        root.put("kind", profile.kind.name.lowercase())
        root.put("tweaks", JSONArray(profile.tweakIds))
        val skipped = JSONArray()
        profile.skipped.forEach { entry ->
            skipped.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("name", entry.name)
                    .put("reason", entry.reason.name.lowercase()),
            )
        }
        root.put("skipped", skipped)
        return root.toString(2)
    }

    fun decode(raw: String): Result {
        val root = runCatching { JSONObject(raw) }.getOrElse { return Result.Failed(Reason.NOT_JSON) }
        if (root.optString("format") != FORMAT) return Result.Failed(Reason.NOT_A_PROFILE)
        val version = root.optInt("version", 0)
        if (version > CURRENT_VERSION) return Result.Failed(Reason.TOO_NEW)
        val tweaks = root.optJSONArray("tweaks") ?: return Result.Failed(Reason.NO_TWEAKS)
        val ids = List(tweaks.length()) { tweaks.optString(it) }
            .filter { it.isNotBlank() }
            .distinct()
        if (ids.isEmpty()) return Result.Failed(Reason.NO_TWEAKS)
        val kind = runCatching {
            ProfileKind.valueOf(root.optString("kind", "profile").uppercase())
        }.getOrDefault(ProfileKind.PROFILE)
        val skipped = root.optJSONArray("skipped")?.let { array ->
            List(array.length()) { index ->
                val entry = array.optJSONObject(index) ?: return@List null
                val id = entry.optString("id").ifBlank { return@List null }
                val reason = runCatching {
                    ProfileSkipReason.valueOf(entry.optString("reason").uppercase())
                }.getOrDefault(ProfileSkipReason.NEEDS_ACCESS)
                ProfileSkip(id, entry.optString("name", id), reason)
            }.filterNotNull()
        }.orEmpty()
        return Result.Ok(
            ProfileFile(
                name = root.optString("name").ifBlank { "Imported profile" },
                profileId = root.optString("profileId").ifBlank { "imported" },
                tweakIds = ids,
                skipped = skipped,
                kind = kind,
            ),
        )
    }

    /** The current applied selection, portable and independent of this phone. */
    fun selection(tweakIds: List<String>): ProfileFile = ProfileFile(
        name = "Current selection",
        profileId = "current-selection",
        tweakIds = tweakIds.distinct(),
        kind = ProfileKind.SELECTION,
    )

    fun resolve(
        profile: ProfileFile,
        catalog: Catalog,
        canRun: (Tweak) -> Boolean,
    ): ProfileImport {
        val accepted = LinkedHashMap<String, Tweak>()
        val skipped = mutableListOf<ProfileSkip>()
        profile.tweakIds.forEach { id ->
            val tweak = catalog.tweak(id)
            when {
                tweak == null -> skipped += ProfileSkip(id, id, ProfileSkipReason.NOT_IN_CATALOG)
                !canRun(tweak) -> skipped += ProfileSkip(tweak.id, tweak.name, ProfileSkipReason.NEEDS_ACCESS)
                else -> accepted[tweak.id] = tweak
            }
        }
        return ProfileImport(profile.name, accepted.values.toList(), skipped, profile.kind)
    }
}

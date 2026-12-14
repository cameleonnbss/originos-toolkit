package dev.cameleonnbss.originostoolkit.core

/**
 * Facts shown on About, kept out of the screen so they can be tested without a
 * rendered page. The version and code come from `BuildConfig`; this object only
 * owns the parts that must stay stable: the repository and the release-note URL.
 */
object AboutInfo {

    const val REPOSITORY_URL = "https://github.com/cameleonnbss/originos-toolkit"

    /** The tag page for exactly the installed version, never `latest`. */
    fun releaseNotesUrl(version: String): String {
        val tag = version.trim().removePrefix("v").removePrefix("V")
        return "$REPOSITORY_URL/releases/tag/v$tag"
    }
}

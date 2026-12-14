package dev.cameleonnbss.originostoolkit.core

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The update check.
 *
 * This is the only code in the app that touches the network. The Home banner
 * calls it once per app launch and Settings → About calls it on a tap. It reads
 * the latest GitHub release: the tag and the release page URL. It sends no
 * device data, no identifier and no analytics.
 *
 * The comparison is deliberately simple. Release tags are `vMAJOR.MINOR.PATCH`;
 * a pre-release suffix (`-beta.1`) sorts below the plain release with the same
 * numbers. That is enough for this project and it is unit-tested.
 */
object UpdateChecker {

    /** Where a person can read the release and download the APK. */
    const val RELEASES_URL = "https://github.com/cameleonnbss/originos-toolkit/releases/latest"

    private const val API =
        "https://api.github.com/repos/cameleonnbss/originos-toolkit/releases/latest"

    private const val TIMEOUT_MS = 8_000

    data class Release(val version: String, val url: String)

    sealed interface Outcome {
        /** A newer release exists. [url] is its GitHub page. */
        data class Available(val version: String, val url: String) : Outcome

        /** The installed version is the latest one. */
        data object UpToDate : Outcome

        /** The phone could not reach GitHub: no connection, DNS or timeout. */
        data object NoNetwork : Outcome

        /** GitHub answered, but not with a release we can read. */
        data object Failed : Outcome
    }

    /**
     * Reads the latest release. Never throws: every failure becomes an [Outcome]
     * the screen can explain in the user's language.
     */
    suspend fun check(installed: String): Outcome = check(installed) { fetchLatest() }

    /**
     * The testable core. [fetch] returns the release JSON, `null` for a bad HTTP
     * answer, or throws [IOException] when the phone has no usable network.
     */
    internal suspend fun check(
        installed: String,
        fetch: suspend () -> String?,
    ): Outcome = withContext(Dispatchers.IO) {
        try {
            val body = fetch() ?: return@withContext Outcome.Failed
            val release = parseRelease(body) ?: return@withContext Outcome.Failed
            if (isNewer(installed, release.version)) {
                Outcome.Available(release.version, release.url)
            } else {
                Outcome.UpToDate
            }
        } catch (_: IOException) {
            // UnknownHost, ConnectException, SocketTimeout: all mean "no usable
            // network" from the user's point of view.
            Outcome.NoNetwork
        } catch (_: Exception) {
            Outcome.Failed
        }
    }

    private fun fetchLatest(): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "OriginOS-Toolkit")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection?.disconnect()
        }
    }

    /** Parses the two fields the screen needs; `null` when the body is not a release. */
    fun parseRelease(body: String): Release? = runCatching {
        val json = JSONObject(body)
        val tag = json.optString("tag_name").trim()
        if (tag.isEmpty()) return@runCatching null
        val url = json.optString("html_url").trim().ifEmpty { RELEASES_URL }
        Release(version = tag.removePrefix("v").removePrefix("V"), url = url)
    }.getOrNull()

    /** True when [latest] is a later release than [installed]. */
    fun isNewer(installed: String, latest: String): Boolean = compare(installed, latest) < 0

    /**
     * Compares two version strings. Negative when [a] is older, positive when it
     * is newer, zero when they are the same release.
     */
    fun compare(a: String, b: String): Int {
        val left = numbers(a)
        val right = numbers(b)
        for (index in 0 until maxOf(left.size, right.size)) {
            val x = left.getOrElse(index) { 0 }
            val y = right.getOrElse(index) { 0 }
            if (x != y) return x.compareTo(y)
        }
        val leftPre = prerelease(a)
        val rightPre = prerelease(b)
        return when {
            leftPre == null && rightPre == null -> 0
            leftPre == null -> 1
            rightPre == null -> -1
            else -> leftPre.compareTo(rightPre)
        }
    }

    private fun numbers(version: String): List<Int> = version
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .split('.')
        .map { it.toIntOrNull() ?: 0 }

    private fun prerelease(version: String): String? = version
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringAfter('-', "")
        .substringBefore('+')
        .ifBlank { null }
}

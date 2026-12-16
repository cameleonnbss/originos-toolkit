package dev.cameleonnbss.originostoolkit.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dev.cameleonnbss.originostoolkit.BuildConfig
import java.io.File
import java.security.MessageDigest

/** Build facts shown on About; injected in tests, read from the installed APK in the app. */
data class AboutFacts(
    val versionName: String,
    val versionCode: Int,
    /** Uppercase colon-separated SHA-256 of the signing certificate, or null if unavailable. */
    val certificateSha256: String?,
    /** Lowercase 64-char SHA-256 of the installed APK, or null if unreadable. */
    val apkSha256: String?,
)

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

    /** `DB:D2:...:57:7D` from raw digest bytes, the form `apksigner` prints. */
    fun formatFingerprint(digest: ByteArray): String =
        digest.joinToString(":") { "%02X".format(it) }

    /**
     * Wraps a colon fingerprint across lines of eight bytes so the whole
     * value fits on a 320 dp phone at 200 % text without a horizontal scroll.
     */
    fun fingerprintLines(fingerprint: String): String =
        fingerprint.split(':')
            .filter { it.isNotBlank() }
            .chunked(8)
            .joinToString("\n") { it.joinToString(":") }

    /** Wraps a 64-char SHA-256 into four lines of 16 characters for display. */
    fun sha256Lines(sha256: String): String =
        sha256.trim().chunked(16).joinToString("\n")
}

/**
 * Reads the installed build's signature and APK hash through Android's package
 * manager. The APK path comes from `ApplicationInfo.sourceDir`; no file picked
 * by the user is involved.
 */
object AboutFactsReader {

    fun read(context: Context): AboutFacts = AboutFacts(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        certificateSha256 = certificateSha256(context),
        apkSha256 = apkSha256(context),
    )

    fun certificateSha256(context: Context): String? = runCatching {
        val manager = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(
                    PackageManager.GET_SIGNING_CERTIFICATES.toLong(),
                ),
            )
        } else {
            @Suppress("DEPRECATION")
            manager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        }
        val signatures = info.signingInfo?.apkContentsSigners ?: info.signatures
        val certificate = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching null
        AboutInfo.formatFingerprint(MessageDigest.getInstance("SHA-256").digest(certificate))
    }.getOrNull()

    fun apkSha256(context: Context): String? = runCatching {
        val source = File(context.applicationInfo.sourceDir)
        sha256Of(source)
    }.getOrNull()

    /** SHA-256 of a file as lowercase hex, the same form as `sha256sum` output. */
    fun sha256Of(file: File): String? = runCatching {
        if (!file.isFile) return@runCatching null
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()
}

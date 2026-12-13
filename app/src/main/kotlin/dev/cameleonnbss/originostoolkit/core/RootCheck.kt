package dev.cameleonnbss.originostoolkit.core

import java.io.File

/**
 * A conservative check for a rooted phone.
 *
 * The app never uses root: every privileged action goes through Shizuku's
 * `shell` user or the `system` settings namespace. This exists so the Settings
 * header can tell the truth about the phone instead of pretending root is not
 * there. It looks for the files a root install leaves behind; it does not run
 * `su`, because that can open a permission prompt or hang.
 */
object RootCheck {

    /** Paths written by the common root installs. */
    val PATHS: List<String> = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/system/sd/xbin/su",
        "/system/app/Superuser.apk",
        "/system/app/Magisk.apk",
        "/data/adb/magisk",
    )

    /**
     * Pure decision, so a unit test can drive it without a device.
     *
     * [exists] is checked in order and stops at the first hit. Any read error is
     * treated as "not there": a missing permission must not turn into a claim
     * that the phone is rooted.
     */
    fun detect(exists: (String) -> Boolean): Boolean = PATHS.any { path ->
        runCatching { exists(path) }.getOrDefault(false)
    }

    /** The check against this phone. */
    fun isRooted(): Boolean = detect { path -> File(path).exists() }
}

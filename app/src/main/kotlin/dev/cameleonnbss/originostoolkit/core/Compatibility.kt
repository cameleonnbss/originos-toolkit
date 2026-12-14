package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.ops.Access
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel

/** What the app can say about one tweak on the phone in front of it. */
enum class SupportState {
    WORKS,
    VERIFY,
    UNSUPPORTED,
}

/** Why [SupportState] has that value. The screen turns it into one sentence. */
enum class SupportReason {
    READY,
    NOT_VERIFIED,
    HELPER_MISSING,
    SETTINGS_MISSING,
    NOT_VIVO,
    ORIGINOS_UNKNOWN,
    VERSION_NOT_LISTED,
    ANDROID_TOO_OLD,
}

data class TweakSupport(
    val state: SupportState,
    val reason: SupportReason,
)

/**
 * The facts a compatibility decision needs.
 *
 * Kept free of Android types so the three simulated phones in the tests are
 * plain data, and so the same rule runs on a phone and in the JVM suite.
 */
data class DeviceProfile(
    val manufacturer: String = "unknown",
    val brand: String = "unknown",
    val model: String = "unknown",
    val fingerprint: String = "",
    val androidRelease: String = "?",
    val sdk: Int = 0,
    val originOsVersion: String? = null,
    val originOsName: String? = null,
    val funTouchVersion: String? = null,
    val shellReady: Boolean = false,
    val settingsGranted: Boolean = false,
) {
    /** The vendor check the Home page already uses, without a Context. */
    val isVivo: Boolean
        get() = DeviceSnapshot.isVivoBuild(brand, manufacturer, model, fingerprint)

    /**
     * True when the test phone has no usable identity at all.
     *
     * A preview or a JVM test leaves the defaults; that is not evidence that the
     * phone is not a Vivo. Such a profile is "unknown", never "unsupported".
     */
    val hasIdentity: Boolean
        get() = listOf(brand, manufacturer, model, fingerprint).any { value ->
            value.isNotBlank() && !value.equals("unknown", ignoreCase = true)
        }

    /**
     * The catalogue tag for the OS in use, for example `originos5` or
     * `funtouch14`. `null` when the version could not be read.
     */
    fun osTag(): String? {
        originOsVersion?.let { version ->
            major(version)?.let { return "originos$it" }
        }
        originOsName?.let { name ->
            major(name)?.let { return "originos$it" }
        }
        funTouchVersion?.let { version ->
            major(version)?.let { return "funtouch$it" }
        }
        return null
    }

    private fun major(value: String): Int? =
        Regex("(\\d+)").find(value)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..99 }

    companion object {
        fun from(snapshot: DeviceSnapshot?, shellReady: Boolean, settingsGranted: Boolean) =
            DeviceProfile(
                manufacturer = snapshot?.manufacturer ?: "unknown",
                brand = snapshot?.brand ?: "unknown",
                model = snapshot?.model ?: "unknown",
                fingerprint = snapshot?.fingerprint.orEmpty(),
                androidRelease = snapshot?.androidRelease ?: "?",
                sdk = snapshot?.sdk ?: 0,
                originOsVersion = snapshot?.originOsVersion,
                originOsName = snapshot?.originOsName,
                funTouchVersion = snapshot?.funTouchVersion,
                shellReady = shellReady,
                settingsGranted = settingsGranted,
            )
    }
}

/**
 * One rule for every tweak: works, check it, or not supported.
 *
 * The order is deliberate. Access is what the user can fix now; the vendor and
 * the OS version are facts about the phone; "not verified" is the last word,
 * because a verified tweak that cannot run is still unsupported.
 */
object TweakCompatibility {

    fun evaluate(tweak: Tweak, profile: DeviceProfile): TweakSupport {
        // A preview or JVM test has no phone identity. It is not a Vivo, but it
        // is not evidence against one either, so the card stays neutral.
        if (!profile.hasIdentity && profile.sdk == 0) {
            return TweakSupport(SupportState.VERIFY, SupportReason.ORIGINOS_UNKNOWN)
        }
        if (profile.sdk in 1 until 29) {
            return TweakSupport(SupportState.UNSUPPORTED, SupportReason.ANDROID_TOO_OLD)
        }
        if (profile.hasIdentity && !profile.isVivo) {
            return TweakSupport(SupportState.UNSUPPORTED, SupportReason.NOT_VIVO)
        }

        when (Access.of(tweak)) {
            AccessLevel.SHELL -> if (!profile.shellReady) {
                return TweakSupport(SupportState.UNSUPPORTED, SupportReason.HELPER_MISSING)
            }

            AccessLevel.SETTINGS -> if (!profile.settingsGranted && !profile.shellReady) {
                return TweakSupport(SupportState.UNSUPPORTED, SupportReason.SETTINGS_MISSING)
            }

            AccessLevel.NONE -> Unit
        }

        val tag = profile.osTag()
            ?: return TweakSupport(SupportState.VERIFY, SupportReason.ORIGINOS_UNKNOWN)
        if (tweak.originOs.isNotEmpty() && tag !in tweak.originOs) {
            return TweakSupport(SupportState.UNSUPPORTED, SupportReason.VERSION_NOT_LISTED)
        }
        if (!tweak.verified) {
            return TweakSupport(SupportState.VERIFY, SupportReason.NOT_VERIFIED)
        }
        return TweakSupport(SupportState.WORKS, SupportReason.READY)
    }
}

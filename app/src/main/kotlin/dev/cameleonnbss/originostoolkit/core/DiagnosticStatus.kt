package dev.cameleonnbss.originostoolkit.core

import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState

/** How the Shizuku server was started, as far as its uid can tell. */
enum class HelperStartMethod { NONE, ROOT, ADB_OR_WIRELESS, UNKNOWN;

    companion object {
        fun from(state: ShizukuState, uid: Int?): HelperStartMethod = when {
            !state.binderAlive -> NONE
            uid == 0 -> ROOT
            uid == 2000 -> ADB_OR_WIRELESS
            else -> UNKNOWN
        }
    }
}

/** The permissions the toolkit actually uses, read at the moment the page opens. */
data class DiagnosticPermissions(
    val writeSettings: Boolean = false,
    val usageAccess: Boolean = false,
    val overlay: Boolean = false,
    val notificationAccess: Boolean = false,
)

/** Everything the Diagnostic screen shows, with no Android type in the way. */
data class DiagnosticStatus(
    val helper: ShizukuState = ShizukuState(),
    val helperVersion: Int? = null,
    val helperUid: Int? = null,
    val helperError: String? = null,
    val appVersion: String = "unknown",
    val appVersionCode: Int = 0,
    val androidRelease: String = "unknown",
    val sdk: Int = 0,
    val language: String = "",
    val accessLevel: AccessLevel = AccessLevel.NONE,
    val writeSettingsGranted: Boolean = false,
    val permissions: DiagnosticPermissions = DiagnosticPermissions(),
) {
    /** True when the Shizuku binder answers. */
    val helperConnected: Boolean get() = helper.binderAlive

    /** True when the binder answers and this app is allowed to use it. */
    val helperReady: Boolean get() = helper.ready

    val startMethod: HelperStartMethod
        get() = HelperStartMethod.from(helper, helperUid)

    /** English value used in the copyable report. */
    val startMethodReport: String
        get() = when (startMethod) {
            HelperStartMethod.NONE -> "not running"
            HelperStartMethod.ROOT -> "root"
            HelperStartMethod.ADB_OR_WIRELESS -> "adb or wireless debugging"
            HelperStartMethod.UNKNOWN -> "not exposed"
        }
}

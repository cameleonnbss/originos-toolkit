package dev.cameleonnbss.originostoolkit.core

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import android.view.Display
import dev.cameleonnbss.originostoolkit.core.ops.AccessLevel
import dev.cameleonnbss.originostoolkit.core.shell.ShellRunner

/**
 * What we can learn about this phone, with or without privilege.
 *
 * Almost everything here comes from the app's own APIs — `Build`, the display
 * manager, and the `system` settings namespace, which any app may read. Only the
 * Vivo-specific `ro.vivo.os.*` properties need the shell user, and when they are
 * unavailable we say so instead of guessing: an unreadable OriginOS version is
 * `null`, never a fabricated one.
 */
data class DeviceSnapshot(
    val model: String = "unknown",
    val brand: String = "unknown",
    val manufacturer: String = "unknown",
    /** `Build.FINGERPRINT`, which spells the vendor out even when the rest does not. */
    val fingerprint: String = "",
    val androidRelease: String = "?",
    val sdk: Int = 0,
    val originOsVersion: String? = null,
    /** `ro.vivo.os.name` — "OriginOS" on builds that publish a name but no number. */
    val originOsName: String? = null,
    val originOsBuild: String? = null,
    val funTouchVersion: String? = null,
    val density: Int? = null,
    val resolution: String? = null,
    val peakRefreshRate: String? = null,
    val minRefreshRate: String? = null,
    /** True when the values came from the shell user rather than the app itself. */
    val viaShell: Boolean = false,
    /** Battery charge in percent, or null when the system does not report it. */
    val batteryPercent: Int? = null,
    val charging: Boolean = false,
    /** Free and total bytes on the data partition. */
    val storageFreeBytes: Long? = null,
    val storageTotalBytes: Long? = null,
    /** Available and total RAM bytes as Android reports them. */
    val ramFreeBytes: Long? = null,
    val ramTotalBytes: Long? = null,
) {
    /** OriginOS devices expose `ro.vivo.os.version`; others do not. */
    val isOriginOs: Boolean get() = !originOsVersion.isNullOrBlank()

    /**
     * Whether this is a Vivo or iQOO build at all.
     *
     * Read from four independent places rather than one: `Build.BRAND` alone is
     * not enough on every OriginOS build, and the version being unreadable says
     * nothing about the vendor. That confusion is what made a vivo V2547A show
     * "Not a Vivo/iQOO build" (issue #13).
     */
    val isVivo: Boolean
        get() = isVivoBuild(brand, manufacturer, model, fingerprint)

    /**
     * True when the OS is Vivo's but no OriginOS version could be read — with or
     * without the shell user. It is a fact about this build, not about access.
     */
    val originOsVersionUnreadable: Boolean get() = isVivo && originOsVersion == null

    /**
     * Likely OriginOS without being able to prove the version. Vivo ships only
     * OriginOS and FuntouchOS, so on a Vivo build this is a strong hint — and it
     * is labelled as a hint everywhere it is shown.
     */
    val likelyOriginOs: Boolean get() = isVivo && !isOriginOs

    /** The best label for the system: a version, else its name, else nothing. */
    val originOsLabel: String? get() = originOsVersion ?: originOsName

    companion object {
        /** Case-insensitive vendor match, because vivo writes both "vivo" and "iQOO". */
        fun isVivoBuild(vararg values: String?): Boolean = values.any { value ->
            value != null && (
                value.contains("vivo", ignoreCase = true) ||
                    value.contains("iqoo", ignoreCase = true)
                )
        }
    }
}

object DeviceInfo {

    private val PROPS = listOf(
        "ro.vivo.os.version",
        "ro.vivo.os.name",
        "ro.vivo.os.build.display.id",
        "ro.vivo.product.version",
    )

    fun read(context: Context, runner: ShellRunner): DeviceSnapshot {
        val hasShell = runner.level.covers(AccessLevel.SHELL)
        val props = if (hasShell) readProps(runner) else emptyMap()
        val resolver = context.contentResolver

        val density = if (hasShell) {
            runner.exec("wm density").stdout.let(::parseDensity)
        } else {
            runCatching { context.resources.displayMetrics.densityDpi }.getOrNull()
        }

        val resolution = if (hasShell) {
            parseResolution(runner.exec("wm size").stdout)
        } else {
            currentMode(context)?.let { "${it.physicalWidth}x${it.physicalHeight}" }
        }

        val battery = readBattery(context)
        val storage = readStorage(context)
        val ram = readRam(context)

        return DeviceSnapshot(
            model = Build.MODEL ?: "unknown",
            brand = Build.BRAND ?: "unknown",
            manufacturer = Build.MANUFACTURER ?: "unknown",
            fingerprint = Build.FINGERPRINT ?: "",
            androidRelease = Build.VERSION.RELEASE ?: "?",
            sdk = Build.VERSION.SDK_INT,
            originOsVersion = props["ro.vivo.os.version"]?.takeIf { it.isNotBlank() && it != "unknown" },
            originOsName = props["ro.vivo.os.name"]?.takeIf { it.isNotBlank() && it != "unknown" },
            originOsBuild = props["ro.vivo.os.build.display.id"]?.takeIf { it.isNotBlank() },
            funTouchVersion = props["ro.vivo.product.version"]?.takeIf { it.isNotBlank() },
            density = density,
            resolution = resolution,
            // Reads of the `system` namespace need no permission, so these work
            // in every mode.
            peakRefreshRate = readSetting(context, "peak_refresh_rate"),
            minRefreshRate = readSetting(context, "min_refresh_rate"),
            viaShell = hasShell,
            batteryPercent = battery.first,
            charging = battery.second,
            storageFreeBytes = storage?.first,
            storageTotalBytes = storage?.second,
            ramFreeBytes = ram?.first,
            ramTotalBytes = ram?.second,
        )
    }

    /** Battery charge and whether the phone is plugged in; best effort. */
    private fun readBattery(context: Context): Pair<Int?, Boolean> = runCatching {
        val manager = context.getSystemService(BatteryManager::class.java)
        val percent = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
        percent to (manager?.isCharging == true)
    }.getOrElse { null to false }

    /** Free and total bytes on the data partition. */
    private fun readStorage(context: Context): Pair<Long, Long>? = runCatching {
        val stats = StatFs(context.filesDir.absolutePath)
        stats.availableBytes to stats.totalBytes
    }.getOrNull()

    /** Available and total RAM as Android reports them. */
    private fun readRam(context: Context): Pair<Long, Long>? = runCatching {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return@runCatching null
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        info.availMem to info.totalMem
    }.getOrNull()

    /** One `getprop` call instead of three; needs the shell user. */
    private fun readProps(runner: ShellRunner): Map<String, String> {
        val result = runner.exec("getprop")
        if (!result.ok && result.stdout.isBlank()) return emptyMap()
        val wanted = PROPS.toSet()
        val out = mutableMapOf<String, String>()
        Regex("\\[([^\\]]+)]:\\s*\\[(.*)]").findAll(result.stdout).forEach { match ->
            val key = match.groupValues[1]
            if (key in wanted) out[key] = match.groupValues[2]
        }
        return out
    }

    private fun readSetting(context: Context, key: String): String? = runCatching {
        Settings.System.getString(context.contentResolver, key)
    }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() && it != "null" }

    /** Prefers the override, which is the density the user actually sees. */
    fun parseDensity(output: String): Int? {
        var override: Int? = null
        var physical: Int? = null
        output.lineSequence().forEach { line ->
            val digits = line.filter { it.isDigit() }
            if (digits.isEmpty()) return@forEach
            val value = digits.toIntOrNull() ?: return@forEach
            when {
                line.contains("override", ignoreCase = true) -> override = value
                line.contains("physical", ignoreCase = true) -> physical = value
            }
        }
        return override ?: physical
    }

    fun parseResolution(output: String): String? =
        Regex("(?i)(override|physical) size:\\s*(\\d+x\\d+)")
            .findAll(output).lastOrNull()?.groupValues?.get(2)

    private fun currentMode(context: Context): Display.Mode? {
        val manager = context.getSystemService(DisplayManager::class.java) ?: return null
        return manager.getDisplay(Display.DEFAULT_DISPLAY)?.mode
    }

    /** The refresh rate of the mode the panel is actually using right now. */
    fun currentRefreshRate(context: Context): Float? = currentMode(context)?.refreshRate

    /** Every distinct refresh rate the panel advertises, ascending. */
    fun supportedRefreshRates(context: Context): List<Float> {
        val manager = context.getSystemService(DisplayManager::class.java) ?: return emptyList()
        val display = manager.getDisplay(Display.DEFAULT_DISPLAY) ?: return emptyList()
        return display.supportedModes.map { it.refreshRate }.distinct().sorted()
    }
}

/** The live numbers the dashboard tiles show, kept pure for the JVM tests. */
object DeviceMetrics {
    /** Bytes as gibibytes, the unit Android's storage and memory screens use. */
    fun gigabytes(bytes: Long): Float = bytes / (1024f * 1024f * 1024f)
}

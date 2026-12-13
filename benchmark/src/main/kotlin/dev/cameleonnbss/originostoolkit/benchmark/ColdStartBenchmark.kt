package dev.cameleonnbss.originostoolkit.benchmark

import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The real cold-start measurement.
 *
 * It lives in its own test APK because an AndroidJUnitRunner test shares the
 * app process; measuring there would only warm-start the activity already in
 * memory. Macrobenchmark force-stops the app between iterations and reports the
 * StartupTimingMetric, so the number is the time from process start to first
 * frame, not from a warm Activity.
 *
 * Run on a connected phone:
 *   ./gradlew :benchmark:connectedBenchmarkAndroidTest
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class ColdStartBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartup() = benchmarkRule.measureRepeated(
        packageName = "dev.cameleonnbss.originostoolkit",
        metrics = listOf(StartupTimingMetric()),
        iterations = 10,
        startupMode = StartupMode.COLD,
    ) {
        pressHome()
        // startActivityAndWait() ends at the first drawn frame, which is what
        // StartupTimingMetric reports; there is no separate warm activity here.
        startActivityAndWait()
    }
}

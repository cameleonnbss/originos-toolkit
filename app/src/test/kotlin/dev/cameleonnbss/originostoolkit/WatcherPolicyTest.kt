package dev.cameleonnbss.originostoolkit

import dev.cameleonnbss.originostoolkit.core.WatcherPolicy
import dev.cameleonnbss.originostoolkit.core.WatcherStep
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The watcher's poll decision, without Android: what to do with the screen off,
 * an app that follows the system, the toolkit itself, and a rate that has not
 * changed.
 */
class WatcherPolicyTest {

    private fun next(
        screenOn: Boolean = true,
        foreground: String? = "com.game",
        self: String = "dev.cameleonnbss.originostoolkit",
        appliedPackage: String? = null,
        appliedHz: Int = 0,
        targetHz: Int = 120,
        originalsPending: Boolean = false,
    ) = WatcherPolicy.next(
        screenOn = screenOn,
        foreground = foreground,
        self = self,
        appliedPackage = appliedPackage,
        appliedHz = appliedHz,
        targetHz = targetHz,
        originalsPending = originalsPending,
    )

    @Test
    fun `screen off restores a pinned rate`() {
        assertEquals(WatcherStep.Restore, next(screenOn = false, appliedHz = 120))
    }

    @Test
    fun `screen off with nothing pinned does nothing`() {
        assertEquals(WatcherStep.Idle, next(screenOn = false))
    }

    @Test
    fun `an unreadable foreground keeps the current rate`() {
        assertEquals(WatcherStep.Idle, next(foreground = null, appliedHz = 120))
    }

    @Test
    fun `the toolkit does not pin itself`() {
        val self = "dev.cameleonnbss.originostoolkit"
        assertEquals(WatcherStep.Idle, next(foreground = self, self = self))
    }

    @Test
    fun `system default for the app in front restores`() {
        assertEquals(WatcherStep.Restore, next(targetHz = 0, appliedHz = 120))
    }

    @Test
    fun `system default with nothing pinned does nothing`() {
        assertEquals(WatcherStep.Idle, next(targetHz = 0))
    }

    @Test
    fun `an unchanged app and rate is not written again`() {
        assertEquals(
            WatcherStep.Idle,
            next(appliedPackage = "com.game", appliedHz = 120, targetHz = 120),
        )
    }

    @Test
    fun `a new app is pinned to its rate`() {
        assertEquals(
            WatcherStep.Apply("com.game", 120),
            next(appliedPackage = "com.other", appliedHz = 90),
        )
    }

    @Test
    fun `a changed rate for the same app is written`() {
        assertEquals(
            WatcherStep.Apply("com.game", 90),
            next(appliedPackage = "com.game", appliedHz = 120, targetHz = 90),
        )
    }

    @Test
    fun `a pending original is restored when the app follows the system`() {
        assertEquals(WatcherStep.Restore, next(targetHz = 0, originalsPending = true))
    }

    @Test
    fun `a pending original is restored with the screen off`() {
        assertEquals(
            WatcherStep.Restore,
            next(screenOn = false, originalsPending = true),
        )
    }

    @Test
    fun `a pending original is restored when no foreground is known`() {
        assertEquals(
            WatcherStep.Restore,
            next(foreground = null, originalsPending = true),
        )
    }

    @Test
    fun `a pinned app is not restored just because an original is pending`() {
        assertEquals(
            WatcherStep.Idle,
            next(
                appliedPackage = "com.game",
                appliedHz = 120,
                targetHz = 120,
                originalsPending = true,
            ),
        )
    }

    @Test
    fun `the toolkit keeps a pinned app rate while an original is pending`() {
        assertEquals(
            WatcherStep.Idle,
            next(
                foreground = "dev.cameleonnbss.originostoolkit",
                appliedHz = 120,
                originalsPending = true,
            ),
        )
    }
}

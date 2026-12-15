package dev.cameleonnbss.originostoolkit

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cameleonnbss.originostoolkit.ui.OnResumeRefresh
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Returning from Android's settings screens must trigger a fresh device read.
 *
 * The Settings screen already refreshes its permission rows on resume; this
 * proves the app-level callback that re-reads the ViewModel state also fires on
 * every return to the foreground, and only then.
 */
@RunWith(RobolectricTestRunner::class)
class ResumeRefreshTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun returningToTheForegroundRefreshesTheDeviceState() {
        var refreshes = 0
        val owner = object : LifecycleOwner {
            val registry: LifecycleRegistry = LifecycleRegistry.createUnsafe(this).apply {
                currentState = Lifecycle.State.CREATED
            }
            override val lifecycle: Lifecycle get() = registry
        }
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                OnResumeRefresh { refreshes++ }
            }
        }
        compose.waitForIdle()
        assertEquals("a CREATED activity must not refresh yet", 0, refreshes)

        owner.registry.currentState = Lifecycle.State.RESUMED
        compose.waitForIdle()
        assertEquals("the first foreground visit refreshes once", 1, refreshes)

        owner.registry.currentState = Lifecycle.State.STARTED
        compose.waitForIdle()
        assertEquals("going to the system settings screen does not refresh", 1, refreshes)

        owner.registry.currentState = Lifecycle.State.RESUMED
        compose.waitForIdle()
        assertEquals("coming back refreshes again", 2, refreshes)
    }
}

package dev.cameleonnbss.originostoolkit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import dev.cameleonnbss.originostoolkit.core.Appearance
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme

/**
 * A minimal activity that reads the saved look exactly as `MainActivity` does.
 *
 * Debug-only, and never referenced by the app. It exists because the real
 * activity cannot be recreated in a JVM test: its aura is an infinite Compose
 * animation, and Robolectric's `recreate()` drains frames until the test times
 * out. This host has no animation, so the test can observe a real recreation,
 * while both activities resolve the choice through [Appearance.read].
 */
class ThemeProbeActivity : ComponentActivity() {

    // No `Prefs(this)` in a property initializer: an activity has no base
    // context until `attachBaseContext`, which runs after construction.
    var resolvedStyle = dev.cameleonnbss.originostoolkit.core.ThemeStyle.ORIGIN
        private set

    var resolvedMode = dev.cameleonnbss.originostoolkit.core.ThemeMode.SYSTEM
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appearance = Appearance.read(Prefs(this))
        resolvedStyle = appearance.style
        resolvedMode = appearance.mode
        setContent {
            ToolkitTheme(style = appearance.style, mode = appearance.mode) {
                Text("theme probe")
            }
        }
    }
}

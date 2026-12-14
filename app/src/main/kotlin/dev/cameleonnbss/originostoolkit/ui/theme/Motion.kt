package dev.cameleonnbss.originostoolkit.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import dev.cameleonnbss.originostoolkit.core.Motion

/** True when the system asks every app to remove its animations. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/**
 * Reads the system animation scales and keeps watching them.
 *
 * A fresh composition would be enough for a launch, but the accessibility
 * toggle can be flipped while the app is open. The content observer makes the
 * transitions and the glass drift stop without waiting for a restart.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember { mutableStateOf(Motion.isReduced(context)) }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = Motion.isReduced(context)
            }
        }
        Motion.KEYS.forEach { key ->
            runCatching {
                context.contentResolver.registerContentObserver(
                    Settings.Global.getUriFor(key),
                    false,
                    observer,
                )
            }
        }
        onDispose { runCatching { context.contentResolver.unregisterContentObserver(observer) } }
    }
    return reduced
}

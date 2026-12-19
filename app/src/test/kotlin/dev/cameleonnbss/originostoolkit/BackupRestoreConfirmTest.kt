package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.cameleonnbss.originostoolkit.core.AppContainer
import dev.cameleonnbss.originostoolkit.core.Prefs
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.PermissionsState
import dev.cameleonnbss.originostoolkit.ui.screens.SettingsScreen
import dev.cameleonnbss.originostoolkit.ui.theme.ToolkitTheme
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The backup restore confirmation in Settings → Maintenance survives a recreation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class BackupRestoreConfirmTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val lifecycleOwner = object : LifecycleOwner {
        override val lifecycle: Lifecycle =
            LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    }
    private val backOwner = object : OnBackPressedDispatcherOwner {
        override val onBackPressedDispatcher = OnBackPressedDispatcher()
        override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
    }

    @Test
    fun theRestoreConfirmationStaysOpenAfterARecreation() {
        val file = File.createTempFile("originos-backup-", ".json").apply {
            writeText("backup-fixture")
            deleteOnExit()
        }
        val resultOwner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    if (contract is ActivityResultContracts.OpenDocument) {
                        Handler(Looper.getMainLooper()).post {
                            @Suppress("UNCHECKED_CAST")
                            dispatchResult(requestCode, Uri.fromFile(file) as O)
                        }
                    }
                }
            }
        }
        val viewModel = mock(ToolkitViewModel::class.java)
        val state = ToolkitUiState(
            catalog = AppContainer(context).catalog,
            shizuku = ShizukuState(binderAlive = true, permissionGranted = true),
        )
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CompositionLocalProvider(
                LocalOnBackPressedDispatcherOwner provides backOwner,
                LocalActivityResultRegistryOwner provides resultOwner,
                LocalLifecycleOwner provides lifecycleOwner,
            ) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    SettingsScreen(
                        state = state,
                        viewModel = viewModel,
                        prefs = Prefs(context),
                        onOpenUrl = {},
                        onNavigate = {},
                        onRequestOverlayAccess = {},
                        onRequestUsageAccess = {},
                        permissions = PermissionsState(false, false),
                        initialPane = "MAINTENANCE",
                    )
                }
            }
        }

        compose.onNodeWithText(context.getString(R.string.backup_action_restore))
            .performScrollTo()
            .performClick()
        val title = context.getString(R.string.backup_confirm_title)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(title).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(title).assertExists()
        compose.onNode(
            hasText(context.getString(R.string.backup_action_restore)) and
                hasAnyAncestor(isDialog()),
        ).performClick()
        verify(viewModel).restoreBackup("backup-fixture")
    }
}

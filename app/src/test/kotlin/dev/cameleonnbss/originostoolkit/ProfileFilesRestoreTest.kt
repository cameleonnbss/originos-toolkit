package dev.cameleonnbss.originostoolkit

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.LocalActivityResultRegistryOwner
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
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import dev.cameleonnbss.originostoolkit.core.ProfileFile
import dev.cameleonnbss.originostoolkit.core.ProfileFileCodec
import dev.cameleonnbss.originostoolkit.core.ThemeMode
import dev.cameleonnbss.originostoolkit.core.ThemeStyle
import dev.cameleonnbss.originostoolkit.core.model.Action
import dev.cameleonnbss.originostoolkit.core.model.Catalog
import dev.cameleonnbss.originostoolkit.core.model.Category
import dev.cameleonnbss.originostoolkit.core.model.Profile
import dev.cameleonnbss.originostoolkit.core.model.Requirement
import dev.cameleonnbss.originostoolkit.core.model.Risk
import dev.cameleonnbss.originostoolkit.core.model.Tweak
import dev.cameleonnbss.originostoolkit.core.shell.ShizukuState
import dev.cameleonnbss.originostoolkit.ui.ToolkitUiState
import dev.cameleonnbss.originostoolkit.ui.ToolkitViewModel
import dev.cameleonnbss.originostoolkit.ui.screens.ProfileFilesScreen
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

/** The profile export and import reports survive a recreation. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-rFR-w400dp-h2400dp-xhdpi")
class ProfileFilesRestoreTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()

    private val tweak = Tweak(
        id = "fixture-profile-tweak",
        name = "Fixture réglage",
        category = "display",
        summary = "Un réglage de test.",
        details = "Détails.",
        risk = Risk.LOW,
        requires = Requirement.SETTINGS,
        verified = true,
        declaredOneShot = false,
        originOs = emptyList(),
        actions = listOf(
            Action("settings_put", mapOf("ns" to "system", "key" to "time_12_24", "value" to "24")),
        ),
        revert = emptyList(),
        verify = emptyList(),
    )

    private val profile = Profile(
        id = "fixture-profile",
        name = "Profil test",
        blurb = "Un profil de test.",
        icon = "balance",
        tweaks = listOf(tweak.id),
    )

    private val state = ToolkitUiState(
        catalog = Catalog(
            version = 1,
            updatedAt = "",
            categories = listOf(Category("display", "Affichage", "", "")),
            tweaks = listOf(tweak),
            profiles = listOf(profile),
            awesome = emptyList(),
        ),
        shizuku = ShizukuState(),
        writeSettingsGranted = true,
    )

    private class FakeOwner(
        val importFile: () -> File?,
        val onCreate: () -> Unit,
    ) : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?,
            ) {
                when (contract) {
                    is ActivityResultContracts.CreateDocument -> onCreate()
                    is ActivityResultContracts.OpenDocument -> {
                        val file = importFile() ?: return
                        Handler(Looper.getMainLooper()).post {
                            @Suppress("UNCHECKED_CAST")
                            dispatchResult(requestCode, Uri.fromFile(file) as O)
                        }
                    }
                }
            }
        }
    }

    private fun mount(
        restoration: StateRestorationTester,
        owner: ActivityResultRegistryOwner,
        viewModel: ToolkitViewModel,
    ) {
        restoration.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                ToolkitTheme(ThemeStyle.ORIGIN, ThemeMode.LIGHT) {
                    ProfileFilesScreen(
                        state = state,
                        viewModel = viewModel,
                        onBack = {},
                    )
                }
            }
        }
    }

    @Test
    fun theExportReportStaysOpenAndStillLaunchesTheFilePicker() {
        var createLaunches = 0
        val owner = FakeOwner(importFile = { null }, onCreate = { createLaunches++ })
        val viewModel = mock(ToolkitViewModel::class.java)
        val restoration = StateRestorationTester(compose)
        mount(restoration, owner, viewModel)

        compose.onAllNodesWithText(context.getString(R.string.profiles_export))
            .onLast()
            .performScrollTo()
            .performClick()
        val title = context.getString(R.string.profiles_export_title, profile.name)
        compose.onNodeWithText(title).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(title).assertExists()
        compose.onNode(
            hasText(context.getString(R.string.profiles_save_file)) and hasAnyAncestor(isDialog()),
        ).performClick()
        compose.waitForIdle()
        org.junit.Assert.assertEquals(1, createLaunches)
        compose.onNodeWithText(title).assertDoesNotExist()
    }

    @Test
    fun theImportReportStaysOpenAndStillAppliesTheTweak() {
        val file = File.createTempFile("originos-profile-import-", ".json").apply {
            writeText(
                ProfileFileCodec.encode(
                    ProfileFile(
                        name = profile.name,
                        profileId = profile.id,
                        tweakIds = listOf(tweak.id),
                    ),
                ),
            )
            deleteOnExit()
        }
        val owner = FakeOwner(importFile = { file }, onCreate = {})
        val viewModel = mock(ToolkitViewModel::class.java)
        val restoration = StateRestorationTester(compose)
        mount(restoration, owner, viewModel)

        compose.onNodeWithText(context.getString(R.string.profiles_choose))
            .performScrollTo()
            .performClick()
        val title = context.getString(R.string.profiles_import_title, profile.name)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(title).assertExists()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(title).assertExists()
        compose.onNode(
            hasText(context.getString(R.string.profiles_import_apply, 1)) and
                hasAnyAncestor(isDialog()),
        ).performClick()
        verify(viewModel).applyIds(listOf(tweak.id))
    }
}

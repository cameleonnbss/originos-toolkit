package dev.cameleonnbss.originostoolkit.core

/** The three real states the first-steps page reports. */
data class FirstStepsProgress(
    val helperReady: Boolean,
    val permissionReady: Boolean,
    val firstTweakApplied: Boolean,
) {
    val complete: Boolean get() = helperReady && permissionReady && firstTweakApplied
    val doneCount: Int get() = listOf(helperReady, permissionReady, firstTweakApplied).count { it }
}

/**
 * The gate for the one-time first-steps page.
 *
 * The page is automatic until it is shown once, or until all three steps are
 * already true. About reopens it on demand after that, so the flags only control
 * the automatic visit.
 */
object FirstSteps {

    /**
     * `permissionReady` also accepts the shell: Shizuku can write every namespace
     * without the Settings grant, so asking for the grant as well would be a
     * step that is already satisfied by the helper.
     */
    fun progress(
        helperReady: Boolean,
        writeSettingsGranted: Boolean,
        shellReady: Boolean,
        firstTweakApplied: Boolean,
    ) = FirstStepsProgress(
        helperReady = helperReady,
        permissionReady = writeSettingsGranted || shellReady,
        firstTweakApplied = firstTweakApplied,
    )

    fun shouldAutoShow(
        autoShownBefore: Boolean,
        completedBefore: Boolean,
        progress: FirstStepsProgress,
    ): Boolean = !autoShownBefore && !completedBefore && !progress.complete
}

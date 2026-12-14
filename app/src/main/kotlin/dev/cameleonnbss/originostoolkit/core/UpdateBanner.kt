package dev.cameleonnbss.originostoolkit.core

/** The discreet update row, or `null` when the installed build is current. */
data class UpdateBanner(val version: String, val url: String) {
    companion object {
        /**
         * Only a readable newer release produces a banner. Offline, failed and
         * up-to-date checks stay silent: the rest of the app keeps working.
         */
        fun from(outcome: UpdateChecker.Outcome, installed: String): UpdateBanner? =
            when (outcome) {
                is UpdateChecker.Outcome.Available ->
                    if (UpdateChecker.isNewer(installed, outcome.version)) {
                        UpdateBanner(outcome.version, outcome.url)
                    } else {
                        null
                    }
                UpdateChecker.Outcome.UpToDate,
                UpdateChecker.Outcome.NoNetwork,
                UpdateChecker.Outcome.Failed,
                -> null
            }
    }
}

package dev.cameleonnbss.originostoolkit.core

/**
 * The order in which app lists are shown.
 *
 * Both lists used to be sorted by reverse-DNS package id, which puts every
 * `com.android.*` package together and hides the app names people actually
 * recognise. Sorting by the visible label fixes that; pinned refresh apps stay
 * on top so the rows the user set are still one glance away. Kept pure so the
 * rules run in the JVM suite without Android.
 */
object AppOrder {

    private fun labelOf(packageName: String, labels: Map<String, String>): String =
        labels[packageName]?.takeIf { it.isNotBlank() && it != packageName } ?: packageName

    /** Package ids sorted by the app name the user sees, then by id. */
    fun byLabel(packages: Collection<String>, labels: Map<String, String>): List<String> =
        packages.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { packageName: String ->
                labelOf(packageName, labels)
            }.thenBy { it },
        )

    /** The refresh picker: pinned apps first, then the visible label. */
    fun refreshApps(
        apps: List<AppEntry>,
        query: String,
        pinned: Set<String>,
    ): List<AppEntry> {
        val needle = SearchText.normalize(query)
        return apps
            .filter { app ->
                needle.isEmpty() ||
                    SearchText.normalize(app.label).contains(needle) ||
                    SearchText.normalize(app.packageName).contains(needle)
            }
            .sortedWith(
                compareBy<AppEntry> { if (it.packageName in pinned) 0 else 1 }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label.ifBlank { it.packageName } }
                    .thenBy { it.packageName },
            )
    }
}

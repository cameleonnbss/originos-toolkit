package dev.cameleonnbss.originostoolkit.core

/** What the post-restore notification says, without Android resources. */
data class RestoreNotice(
    val names: List<String>,
    val hiddenCount: Int,
) {
    val count: Int get() = names.size + hiddenCount

    companion object {
        /** At most [visible] names; the rest becomes a count. */
        fun from(snapshot: ConfigSnapshot, visible: Int = 3): RestoreNotice {
            val names = snapshot.entries.map { it.name.trim() }.filter { it.isNotEmpty() }
            return RestoreNotice(
                names = names.take(visible),
                hiddenCount = (names.size - visible).coerceAtLeast(0),
            )
        }
    }
}

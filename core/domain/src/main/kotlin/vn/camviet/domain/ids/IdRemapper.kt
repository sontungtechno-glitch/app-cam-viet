package vn.camviet.domain.ids

/**
 * Maps progress IDs to the current content IDs (TECH_DESIGN_PHASE1 §6.2).
 * Content DB tables `id_redirect(old_id, new_id)` and `id_tombstone(id, removed_in)`.
 */
class IdRemapper(
    redirects: Map<String, String>,
    private val tombstones: Set<String>,
) {
    private val redirects = redirects.toMap()

    sealed interface Result {
        data class Same(val id: String) : Result
        data class Moved(val from: String, val to: String) : Result
        /** Content removed: keep the progress row but hide it. Never delete. */
        data class Removed(val id: String) : Result
    }

    fun resolve(id: String): Result {
        var cur = id
        val seen = mutableSetOf(cur)
        while (true) {
            val next = redirects[cur] ?: break
            require(seen.add(next)) { "redirect cycle at $id" }
            cur = next
        }
        return when {
            cur in tombstones -> Result.Removed(cur)
            cur == id -> Result.Same(id)
            else -> Result.Moved(id, cur)
        }
    }
}

package dev.phoneserver

object AppLibraryCore {
    /** Library sections, ordered by what people look for first. Unknown categories go last. */
    val CATEGORY_ORDER = listOf("media", "home", "files", "dev", "security", "mail", "system", "network", "ai", "other")

    fun categoryRank(category: String): Int = CATEGORY_ORDER.indexOf(categoryKey(category))

    fun categoryKey(category: String): String = if (category in CATEGORY_ORDER) category else "other"

    fun matches(name: String, id: String, query: String, installed: Boolean, filter: Int): Boolean {
        val inGroup = when (filter) {
            1 -> installed
            2 -> !installed
            else -> true
        }
        return inGroup && (name.contains(query, ignoreCase = true) || id.contains(query, ignoreCase = true))
    }
}


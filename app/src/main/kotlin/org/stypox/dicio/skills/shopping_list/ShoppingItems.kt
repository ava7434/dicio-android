package org.stypox.dicio.skills.shopping_list

import org.stypox.dicio.util.StringUtils
import java.util.Locale

/**
 * Pure logic of the shopping list, kept apart from Android so that it can be unit tested:
 * splitting "latte, pane e due uova" into items and finding which item the user wants to remove.
 */
object ShoppingItems {
    /** "and" in the supported languages, used to split the dictated items */
    private val SEPARATORS = Regex("\\s*(?:,|;|\\be\\b|\\bed\\b|\\band\\b|\\bpoi\\b|\\banche\\b)\\s*", RegexOption.IGNORE_CASE)

    /** articles and partitives that shouldn't end up in the list: "il latte" -> "latte" */
    private val LEADING_WORDS = setOf(
        "il", "lo", "la", "l", "i", "gli", "le", "un", "uno", "una",
        "del", "dello", "della", "dell", "dei", "degli", "delle", "di",
        "the", "a", "an", "some",
    )

    fun split(dictated: String): List<String> {
        return dictated
            .replace('’', '\'')
            .split(SEPARATORS)
            .map { clean(it) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.ROOT) }
    }

    /** removes leading articles and punctuation, and capitalizes the first letter */
    fun clean(item: String): String {
        val words = item.trim()
            .split(Regex("[\\s']+"))
            .filter { it.isNotEmpty() }
            .dropWhile { it.lowercase(Locale.ROOT) in LEADING_WORDS }
        val joined = words.joinToString(" ").trim { it.isWhitespace() || it in ".,;:!?" }
        return joined.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }

    /** @return the items of [list] after adding [newItems], skipping the ones already there */
    fun add(list: List<String>, newItems: List<String>): Pair<List<String>, List<String>> {
        val added = newItems.filter { new -> list.none { it.equals(new, ignoreCase = true) } }
        return Pair(list + added, added)
    }

    /**
     * Finds the item in [list] that [spoken] refers to: the same word, or the closest one if it
     * differs by little (the recognizer may write "uova" as "uovo").
     */
    fun find(list: List<String>, spoken: String): String? {
        val target = clean(spoken)
        if (target.isEmpty()) return null
        list.firstOrNull { it.equals(target, ignoreCase = true) }?.let { return it }
        return list
            .map { it to StringUtils.levenshteinDistance(it, target) }
            .filter { (item, distance) -> distance <= maxOf(1, minOf(item.length, target.length) / 4) }
            .minByOrNull { it.second }
            ?.first
    }

    /** "latte, pane e uova" */
    fun join(items: List<String>, and: String): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        else -> items.dropLast(1).joinToString(", ") + " $and " + items.last()
    }
}

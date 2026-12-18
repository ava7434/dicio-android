package org.stypox.dicio.skills.shopping_list

import android.content.Context

/** The list is saved on the phone only, one item per line in the app's private preferences. */
class ShoppingListStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<String> =
        prefs.getString(KEY_ITEMS, "")!!.split('\n').filter { it.isNotBlank() }

    fun save(items: List<String>) {
        prefs.edit().putString(KEY_ITEMS, items.joinToString("\n")).apply()
    }

    companion object {
        private const val PREFS_NAME = "skill_shopping_list"
        private const val KEY_ITEMS = "items"
    }
}

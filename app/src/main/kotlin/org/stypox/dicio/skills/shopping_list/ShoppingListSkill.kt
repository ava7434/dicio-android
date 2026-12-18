package org.stypox.dicio.skills.shopping_list

import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.SkillInfo
import org.dicio.skill.skill.SkillOutput
import org.dicio.skill.standard.StandardRecognizerData
import org.dicio.skill.standard.StandardRecognizerSkill
import org.stypox.dicio.R
import org.stypox.dicio.sentences.Sentences.ShoppingList
import org.stypox.dicio.util.getString

class ShoppingListSkill(
    correspondingSkillInfo: SkillInfo,
    data: StandardRecognizerData<ShoppingList>,
) : StandardRecognizerSkill<ShoppingList>(correspondingSkillInfo, data) {

    override suspend fun generateOutput(ctx: SkillContext, inputData: ShoppingList): SkillOutput {
        val store = ShoppingListStore(ctx.android)
        val list = store.load()
        val and = ctx.getString(R.string.skill_shopping_list_and)
        fun join(items: List<String>) = ShoppingItems.join(items.map { it.lowercase() }, and)

        return when (inputData) {
            is ShoppingList.Add -> {
                val requested = ShoppingItems.split(inputData.items ?: "")
                if (requested.isEmpty()) {
                    return ShoppingListOutput(ctx.getString(R.string.skill_shopping_list_what_to_add), list)
                }
                val (newList, added) = ShoppingItems.add(list, requested)
                store.save(newList)
                ShoppingListOutput(
                    if (added.isEmpty())
                        ctx.getString(R.string.skill_shopping_list_already, join(requested))
                    else
                        ctx.getString(R.string.skill_shopping_list_added, join(added)),
                    newList,
                )
            }

            is ShoppingList.Remove -> {
                val requested = ShoppingItems.split(inputData.items ?: "")
                val found = requested.mapNotNull { ShoppingItems.find(list, it) }.distinct()
                if (found.isEmpty()) {
                    return ShoppingListOutput(
                        ctx.getString(R.string.skill_shopping_list_not_found, join(requested)),
                        list,
                    )
                }
                val newList = list - found.toSet()
                store.save(newList)
                ShoppingListOutput(ctx.getString(R.string.skill_shopping_list_removed, join(found)), newList)
            }

            is ShoppingList.Read -> ShoppingListOutput(
                if (list.isEmpty())
                    ctx.getString(R.string.skill_shopping_list_empty)
                else
                    ctx.getString(R.string.skill_shopping_list_content, join(list)),
                list,
            )

            is ShoppingList.Clear -> {
                store.save(listOf())
                ShoppingListOutput(ctx.getString(R.string.skill_shopping_list_cleared), listOf())
            }
        }
    }
}

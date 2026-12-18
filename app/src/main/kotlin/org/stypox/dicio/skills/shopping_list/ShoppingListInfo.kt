package org.stypox.dicio.skills.shopping_list

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.Skill
import org.dicio.skill.skill.SkillInfo
import org.stypox.dicio.R
import org.stypox.dicio.sentences.Sentences

/** Shopping list dictated by voice, saved only on the phone */
object ShoppingListInfo : SkillInfo("shopping_list") {
    override fun name(context: Context) =
        context.getString(R.string.skill_name_shopping_list)

    override fun sentenceExample(context: Context) =
        context.getString(R.string.skill_sentence_example_shopping_list)

    @Composable
    override fun icon() =
        rememberVectorPainter(Icons.Default.ShoppingCart)

    override fun build(ctx: SkillContext): Skill<*>? {
        val data = Sentences.ShoppingList[ctx.sentencesLanguage] ?: return null
        return ShoppingListSkill(ShoppingListInfo, data)
    }
}

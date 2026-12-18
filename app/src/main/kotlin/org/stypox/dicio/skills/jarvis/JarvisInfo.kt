package org.stypox.dicio.skills.jarvis

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.Skill
import org.dicio.skill.skill.SkillInfo
import org.stypox.dicio.R
import org.stypox.dicio.sentences.Sentences

/**
 * Small talk with Jarvis ("sei operativo?", "chi sei?", "grazie", "ehi Jarvis"), with fixed
 * answers chosen at random: no language model, everything stays on the phone.
 */
object JarvisInfo : SkillInfo("jarvis") {
    override fun name(context: Context) =
        context.getString(R.string.skill_name_jarvis)

    override fun sentenceExample(context: Context) =
        context.getString(R.string.skill_sentence_example_jarvis)

    @Composable
    override fun icon() =
        rememberVectorPainter(Icons.Default.SmartToy)

    override fun build(ctx: SkillContext): Skill<*>? {
        val data = Sentences.Jarvis[ctx.sentencesLanguage] ?: return null
        return JarvisSkill(JarvisInfo, data)
    }
}

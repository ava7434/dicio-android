package org.stypox.dicio.skills.jarvis

import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.InteractionPlan
import org.stypox.dicio.io.graphical.HeadlineSpeechSkillOutput

class JarvisOutput(
    private val text: String,
    private val reopenMicrophone: Boolean,
) : HeadlineSpeechSkillOutput {
    override fun getSpeechOutput(ctx: SkillContext): String = text

    override fun getInteractionPlan(ctx: SkillContext): InteractionPlan =
        if (reopenMicrophone) InteractionPlan.Continue(reopenMicrophone = true)
        else InteractionPlan.FinishInteraction
}

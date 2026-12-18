package org.stypox.dicio.skills.llm

import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.InteractionPlan
import org.stypox.dicio.io.graphical.HeadlineSpeechSkillOutput

/**
 * An answer written by the local language model. It keeps the last few exchanges, so that the
 * next question can refer to them ("e domani?").
 */
class LlmOutput(
    private val answer: String,
    val history: List<LlmPrompt.Turn>,
) : HeadlineSpeechSkillOutput {
    override fun getSpeechOutput(ctx: SkillContext): String = answer

    override fun getInteractionPlan(ctx: SkillContext): InteractionPlan =
        InteractionPlan.FinishInteraction
}

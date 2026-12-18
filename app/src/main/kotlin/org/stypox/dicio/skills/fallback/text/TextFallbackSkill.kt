package org.stypox.dicio.skills.fallback.text

import org.dicio.skill.context.SkillContext
import org.dicio.skill.skill.SkillInfo
import org.dicio.skill.skill.SkillOutput
import org.stypox.dicio.skills.llm.LlmAnswerer
import org.stypox.dicio.util.RecognizeEverythingSkill

class TextFallbackSkill(
    correspondingSkillInfo: SkillInfo,
    private val useLlm: Boolean = false,
) : RecognizeEverythingSkill(correspondingSkillInfo) {
    override suspend fun generateOutput(ctx: SkillContext, inputData: String): SkillOutput {
        // when the local language model is installed and enabled, it answers in place of
        // "non ho capito"
        if (useLlm) {
            LlmAnswerer.answer(ctx, inputData)?.let { return it }
        }

        return TextFallbackOutput(
            // we ask to repeat only if we have not asked already just in the previous interaction
            askToRepeat = (ctx.previousOutput as? TextFallbackOutput)?.let { !it.askToRepeat }
                ?: true
        )
    }
}

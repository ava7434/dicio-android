package org.stypox.dicio.skills.llm

import android.util.Log
import org.dicio.skill.context.SkillContext
import org.stypox.dicio.R
import org.stypox.dicio.util.getString
import java.text.DateFormat
import java.util.Date

/**
 * Asks the local model to answer a sentence that no other skill understood. Returns null when
 * there is no model or it fails, so that the usual "non ho capito" answer is used instead.
 */
object LlmAnswerer {
    private const val TAG = "LlmAnswerer"

    suspend fun answer(ctx: SkillContext, question: String): LlmOutput? {
        if (!LlmInfo.isSupported || question.isBlank() ||
            !LlmModelManager.isInstalled(ctx.android)
        ) {
            return null
        }

        val now = Date()
        val system = ctx.getString(
            R.string.skill_llm_system_prompt,
            DateFormat.getDateInstance(DateFormat.FULL, ctx.locale).format(now),
            DateFormat.getTimeInstance(DateFormat.SHORT, ctx.locale).format(now),
        )
        val history = (ctx.previousOutput as? LlmOutput)?.history ?: listOf()
        val template = LlmPrompt.templateFor(LlmModelManager.modelName(ctx.android))
        val prompt = LlmPrompt.build(template, system, history, question)

        return try {
            val answer = LlmPrompt.clean(LlmModelManager.generate(ctx.android, prompt))
            if (answer.isEmpty()) {
                null
            } else {
                LlmOutput(
                    answer = answer,
                    history = (history + LlmPrompt.Turn(question, answer))
                        .takeLast(LlmPrompt.MAX_HISTORY_TURNS),
                )
            }
        } catch (t: Throwable) {
            Log.e(TAG, "The local language model failed", t)
            null
        }
    }
}

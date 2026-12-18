package org.stypox.dicio.skills.llm

/**
 * Builds the text prompt for the local language model and cleans up what it answers. Pure
 * functions, so they can be tested without a phone.
 */
object LlmPrompt {
    data class Turn(val user: String, val assistant: String)

    enum class Template { CHATML, GEMMA }

    /** Qwen and most small instruct models use ChatML, Gemma uses its own turn markers. */
    fun templateFor(modelName: String): Template =
        if (modelName.contains("gemma", ignoreCase = true)) Template.GEMMA else Template.CHATML

    fun build(
        template: Template,
        system: String,
        history: List<Turn>,
        question: String,
    ): String = when (template) {
        Template.CHATML -> buildString {
            append("<|im_start|>system\n").append(system).append("<|im_end|>\n")
            for (turn in history) {
                append("<|im_start|>user\n").append(turn.user).append("<|im_end|>\n")
                append("<|im_start|>assistant\n").append(turn.assistant).append("<|im_end|>\n")
            }
            append("<|im_start|>user\n").append(question).append("<|im_end|>\n")
            append("<|im_start|>assistant\n")
        }

        Template.GEMMA -> buildString {
            // Gemma has no system role: the instructions go in front of the first user turn
            val turns = history.map { it.user to it.assistant } + (question to null)
            for ((i, pair) in turns.withIndex()) {
                append("<start_of_turn>user\n")
                if (i == 0) append(system).append("\n\n")
                append(pair.first).append("<end_of_turn>\n")
                append("<start_of_turn>model\n")
                pair.second?.let { append(it).append("<end_of_turn>\n") }
            }
        }
    }

    private val END_MARKERS = listOf("<|im_end|>", "<|im_start|>", "<end_of_turn>",
        "<start_of_turn>", "<|endoftext|>", "<eos>")

    /**
     * Cuts the answer at the first end marker, removes markdown symbols that the voice would read
     * out loud and limits the length, ending at a full sentence when possible.
     */
    fun clean(raw: String, maxChars: Int = MAX_ANSWER_CHARS): String {
        var text = raw
        for (marker in END_MARKERS) {
            val index = text.indexOf(marker)
            if (index >= 0) text = text.substring(0, index)
        }
        text = text
            .replace(Regex("""[*_#`]+"""), "")
            .replace(Regex("""(?m)^\s*[-•]\s+"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (text.length > maxChars) {
            val cut = text.substring(0, maxChars)
            val lastStop = cut.lastIndexOfAny(charArrayOf('.', '!', '?'))
            text = if (lastStop > maxChars / 3) cut.substring(0, lastStop + 1) else "$cut…"
        }
        return text
    }

    const val MAX_ANSWER_CHARS = 600
    const val MAX_HISTORY_TURNS = 3
}

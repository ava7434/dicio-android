package org.stypox.dicio.skills.llm

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldStartWith

class LlmPromptTest : StringSpec({
    "chooses the template from the model file name" {
        LlmPrompt.templateFor("Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task") shouldBe
            LlmPrompt.Template.CHATML
        LlmPrompt.templateFor("Gemma3-1B-IT_multi-prefill-seq_q4_ekv2048.task") shouldBe
            LlmPrompt.Template.GEMMA
    }

    "builds a ChatML prompt with history" {
        val prompt = LlmPrompt.build(
            LlmPrompt.Template.CHATML, "SYS",
            listOf(LlmPrompt.Turn("ciao", "salve")), "come stai",
        )
        prompt shouldBe "<|im_start|>system\nSYS<|im_end|>\n" +
            "<|im_start|>user\nciao<|im_end|>\n<|im_start|>assistant\nsalve<|im_end|>\n" +
            "<|im_start|>user\ncome stai<|im_end|>\n<|im_start|>assistant\n"
    }

    "puts the system text in the first Gemma user turn" {
        val prompt = LlmPrompt.build(LlmPrompt.Template.GEMMA, "SYS", listOf(), "ciao")
        prompt shouldBe "<start_of_turn>user\nSYS\n\nciao<end_of_turn>\n<start_of_turn>model\n"
    }

    "cleans markers and markdown" {
        LlmPrompt.clean("**Certo**, signore.<|im_end|>\n<|im_start|>user") shouldBe
            "Certo, signore."
        LlmPrompt.clean("- uno\n- due") shouldBe "uno due"
    }

    "cuts long answers at a sentence end" {
        val long = "Prima frase abbastanza lunga. " + "parola ".repeat(200)
        val cleaned = LlmPrompt.clean(long, maxChars = 100)
        cleaned shouldStartWith "Prima frase"
        cleaned shouldEndWith "…"
        LlmPrompt.clean("Uno due tre. Quattro cinque sei. Sette otto nove dieci", 40) shouldBe
            "Uno due tre. Quattro cinque sei."
    }
})

package org.stypox.dicio.eval

/**
 * People often say the wake word again before the command ("ehi Jarvis, apri WhatsApp"), and
 * the speech recognizer writes it in many ways ("e jarvis", "hey giarvis"). This removes it, so
 * that skills only see "apri WhatsApp". If nothing follows the name, the input is left as it is,
 * so that the Jarvis skill can answer the greeting.
 */
object WakePrefix {
    private val PREFIX = Regex(
        "^\\s*(?:(?:ehi|ehy|hey|hei|ei|ey|e|ok|okay|ciao)\\s+)?" +
            "(?:jarvis|giarvis|jarvi|jarves|garvis|giarvi|jervis)\\b[\\s,.:;!?]*",
        RegexOption.IGNORE_CASE,
    )

    fun strip(input: String): String {
        val match = PREFIX.find(input) ?: return input
        val rest = input.substring(match.range.last + 1).trim()
        return rest.ifEmpty { input }
    }
}

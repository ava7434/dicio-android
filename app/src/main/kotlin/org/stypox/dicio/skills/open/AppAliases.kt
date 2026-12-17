package org.stypox.dicio.skills.open

import org.stypox.dicio.util.StringUtils
import java.text.Normalizer

/**
 * Many app names are English brands, and the offline speech recognizer often writes them the way
 * they sound in Italian ("uozzap", "gi mail", "spotifai"), which is too far from the app label for
 * the fuzzy matching in [OpenSkill]. This table maps those spoken variants to package names, and is
 * checked before the fuzzy matching. If the app is not installed, the fuzzy matching still runs.
 */
object AppAliases {

    /** Package names in order of preference, then the variants that lead to them. */
    private val ALIASES: List<Pair<List<String>, List<String>>> = listOf(
        listOf("com.whatsapp", "com.whatsapp.w4b") to listOf(
            "whatsapp", "whatsap", "watsapp", "watsap", "wazzap", "wazap", "uozzap", "uozap",
            "uotsap", "uotsapp", "uazzap", "uazap", "uatsap", "uatsapp", "votsap", "wotsap",
            "whatsappbusiness",
        ),
        listOf("com.google.android.gm") to listOf(
            "gmail", "gimail", "gimeil", "gemail", "gmeil", "gemeil", "jimail", "jimeil",
            "geemail", "posta", "postagoogle", "googlemail",
        ),
        listOf("com.google.android.apps.maps") to listOf(
            "maps", "mapps", "meps", "mappe", "mappa", "googlemaps", "googlemappe",
            "gugolmaps", "gugolmeps", "googlemeps",
        ),
        listOf("com.microsoft.teams") to listOf(
            "teams", "tims", "tiims", "tim", "microsoftteams", "maicrosofttims", "maicrosoftteams",
        ),
        listOf("com.spotify.music") to listOf(
            "spotify", "spotifai", "spotifay", "spotifi", "spotfai", "spottifai", "spotyfai",
            "spotifaai", "spotafai",
        ),
    )

    /** Words that may stay in front of the app name, e.g. "apri il whatsapp", "apri l'app gmail" */
    private val LEADING_WORDS = setOf(
        "il", "lo", "la", "l", "i", "gli", "le", "un", "una", "the",
        "app", "applicazione", "applicazioni", "di", "del", "della",
    )

    private val NON_LETTERS = Regex("[^a-z0-9]+")
    private val DIACRITICS = Regex("\\p{Mn}+")

    /** Lowercase, no accents, no leading articles, no spaces: "L'app What's App" -> "whatsapp" */
    fun normalize(spoken: String): String {
        val words = Normalizer.normalize(spoken.lowercase(), Normalizer.Form.NFKD)
            .replace(DIACRITICS, "")
            .split(NON_LETTERS)
            .filter { it.isNotEmpty() }
            .dropWhile { it in LEADING_WORDS }
        return words.joinToString("")
    }

    /**
     * @return the package names that the spoken app name refers to, most preferred first, or an
     * empty list if it isn't one of the known aliases
     */
    fun packagesFor(spoken: String): List<String> {
        val normalized = normalize(spoken)
        if (normalized.isEmpty()) {
            return listOf()
        }

        ALIASES.firstOrNull { (_, variants) -> normalized in variants }
            ?.let { (packages, _) -> return packages }

        // tolerate one wrong letter, but only on longer words, otherwise e.g. "tom" would be "tim"
        if (normalized.length >= 5) {
            ALIASES.firstOrNull { (_, variants) ->
                variants.any { it.length >= 5 && StringUtils.levenshteinDistance(it, normalized) <= 1 }
            }?.let { (packages, _) -> return packages }
        }

        return listOf()
    }
}

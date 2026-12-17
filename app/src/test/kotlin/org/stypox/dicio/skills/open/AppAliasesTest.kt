package org.stypox.dicio.skills.open

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

private const val WHATSAPP = "com.whatsapp"
private const val GMAIL = "com.google.android.gm"
private const val MAPS = "com.google.android.apps.maps"
private const val TEAMS = "com.microsoft.teams"
private const val SPOTIFY = "com.spotify.music"

private fun firstPackage(spoken: String) = AppAliases.packagesFor(spoken).firstOrNull()

class AppAliasesTest : StringSpec({
    "normalize removes articles, accents, spaces and punctuation" {
        AppAliases.normalize("L'app What's App") shouldBe "whatsapp"
        AppAliases.normalize("il  WhatsApp") shouldBe "whatsapp"
        AppAliases.normalize("le mappe") shouldBe "mappe"
        AppAliases.normalize("Spotifài") shouldBe "spotifai"
        AppAliases.normalize("") shouldBe ""
    }

    "WhatsApp" {
        for (spoken in listOf("WhatsApp", "whats app", "what's app", "uozzap", "uotsap",
            "wazzap", "l'app whatsapp", "il whatsapp")) {
            firstPackage(spoken) shouldBe WHATSAPP
        }
    }

    "Gmail" {
        for (spoken in listOf("Gmail", "g mail", "gi mail", "gimeil", "la posta")) {
            firstPackage(spoken) shouldBe GMAIL
        }
    }

    "Maps" {
        for (spoken in listOf("Maps", "google maps", "le mappe", "mappa", "meps")) {
            firstPackage(spoken) shouldBe MAPS
        }
    }

    "Teams" {
        for (spoken in listOf("Teams", "tims", "microsoft teams")) {
            firstPackage(spoken) shouldBe TEAMS
        }
    }

    "Spotify" {
        for (spoken in listOf("Spotify", "spotifai", "spotify", "spoti fai", "spotifaj")) {
            firstPackage(spoken) shouldBe SPOTIFY
        }
    }

    "unknown names fall through to the fuzzy matching" {
        AppAliases.packagesFor("calcolatrice").shouldBeEmpty()
        AppAliases.packagesFor("tom").shouldBeEmpty()
        AppAliases.packagesFor("").shouldBeEmpty()
        AppAliases.packagesFor("la").shouldBeEmpty()
    }
})

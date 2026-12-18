package org.stypox.dicio.eval

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class WakePrefixTest : StringSpec({
    "removes the wake word before a command" {
        WakePrefix.strip("jarvis sei operativo") shouldBe "sei operativo"
        WakePrefix.strip("Ehi Jarvis, apri WhatsApp") shouldBe "apri WhatsApp"
        WakePrefix.strip("e jarvis apri gmail") shouldBe "apri gmail"
        WakePrefix.strip("hey giarvis che ore sono") shouldBe "che ore sono"
        WakePrefix.strip("ok jarvis timer 5 minuti") shouldBe "timer 5 minuti"
    }

    "keeps the input when only the wake word was said" {
        WakePrefix.strip("e jarvis") shouldBe "e jarvis"
        WakePrefix.strip("jarvis") shouldBe "jarvis"
    }

    "leaves other sentences alone" {
        WakePrefix.strip("apri WhatsApp") shouldBe "apri WhatsApp"
        WakePrefix.strip("che tempo fa a jarvis city") shouldBe "che tempo fa a jarvis city"
        WakePrefix.strip("jarvisland") shouldBe "jarvisland"
        WakePrefix.strip("") shouldBe ""
    }
})

package org.stypox.dicio.skills.shopping_list

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe

class ShoppingItemsTest : StringSpec({
    "split dictated items" {
        ShoppingItems.split("latte, pane e uova") shouldBe listOf("Latte", "Pane", "Uova")
        ShoppingItems.split("il latte e le uova") shouldBe listOf("Latte", "Uova")
        ShoppingItems.split("dell'olio ed il sale") shouldBe listOf("Olio", "Sale")
        ShoppingItems.split("carta igienica") shouldBe listOf("Carta igienica")
        ShoppingItems.split("milk and the eggs") shouldBe listOf("Milk", "Eggs")
        ShoppingItems.split("pane e pane") shouldBe listOf("Pane")
        ShoppingItems.split("  ") shouldBe listOf()
    }

    "add skips items already in the list" {
        val (list, added) = ShoppingItems.add(listOf("Latte"), listOf("latte", "Pane"))
        list shouldBe listOf("Latte", "Pane")
        added shouldBe listOf("Pane")
    }

    "find the item to remove" {
        val list = listOf("Latte", "Uova", "Carta igienica")
        ShoppingItems.find(list, "il latte") shouldBe "Latte"
        ShoppingItems.find(list, "uovo") shouldBe "Uova"
        ShoppingItems.find(list, "carta igienica") shouldBe "Carta igienica"
        ShoppingItems.find(list, "pomodori") shouldBe null
        ShoppingItems.find(list, "") shouldBe null
    }

    "join for speech" {
        ShoppingItems.join(listOf(), "e") shouldBe ""
        ShoppingItems.join(listOf("Latte"), "e") shouldBe "Latte"
        ShoppingItems.join(listOf("Latte", "Pane", "Uova"), "e") shouldBe "Latte, Pane e Uova"
    }
})

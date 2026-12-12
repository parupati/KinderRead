package app.sentencereader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DecksTest {

    @Test
    fun everyDeckHasCards() {
        assertTrue(Decks.all.isNotEmpty())
        Decks.all.forEach { assertTrue("${it.title} is empty", it.cards.isNotEmpty()) }
    }

    @Test
    fun noDuplicateWordsWithinADeck() {
        Decks.all.forEach { deck ->
            val texts = deck.cards.map { it.text.lowercase() }
            assertEquals("${deck.title} has duplicates", texts.size, texts.toSet().size)
        }
    }

    @Test
    fun phonicsPartsSpellTheWord() {
        Decks.all.flatMap { it.cards }.filter { it.kind == CardKind.PHONICS }.forEach { card ->
            assertEquals(card.text, card.parts.joinToString("") { it.display })
        }
    }

    @Test
    fun everyPhonicsSoundIsKnown() {
        Decks.all.flatMap { it.cards }.filter { it.kind == CardKind.PHONICS }
            .flatMap { it.parts }
            .forEach { part ->
                assertTrue(
                    "No sound mapped for '${part.display}'",
                    part.spoken != part.display || part.display == "ee" || part.display == "ng",
                )
            }
    }

    @Test
    fun everyCardHasAPicture() {
        Decks.all.flatMap { it.cards }.forEach { assertTrue(it.picture.isNotBlank()) }
    }
}

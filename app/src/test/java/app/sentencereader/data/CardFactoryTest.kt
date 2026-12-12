package app.sentencereader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardFactoryTest {

    @Test
    fun phonicsCard_splitsOnDashes_andJoinsText() {
        val card = phonicsCard("sh-i-p", "🚢")

        assertEquals("ship", card.text)
        assertEquals(CardKind.PHONICS, card.kind)
        assertEquals(listOf("sh", "i", "p"), card.parts.map { it.display })
    }

    @Test
    fun phonicsCard_usesLetterSoundsNotLetterNames() {
        val card = phonicsCard("c-a-t", "🐱")

        assertEquals(Phonics.soundOf("c"), card.parts[0].spoken)
        assertEquals(Phonics.soundOf("a"), card.parts[1].spoken)
    }

    @Test
    fun phonicsCard_marksVowelGroups() {
        val card = phonicsCard("f-ee-t", "🦶")

        assertFalse(card.parts[0].isVowel)
        assertTrue(card.parts[1].isVowel)
        assertFalse(card.parts[2].isVowel)
    }

    @Test(expected = IllegalArgumentException::class)
    fun phonicsCard_rejectsBlank() {
        phonicsCard(" - ", "❓")
    }

    @Test
    fun sightWordCard_spellsLetterByLetter() {
        val card = sightWordCard("the", "👉")

        assertEquals(CardKind.SIGHT_WORD, card.kind)
        assertEquals(listOf("t", "h", "e"), card.parts.map { it.spoken })
    }

    @Test
    fun sentenceCard_splitsWords_andStripsPunctuationForSpeech() {
        val card = sentenceCard("The cat sat.", "🐱")

        assertEquals(CardKind.SENTENCE, card.kind)
        assertEquals(listOf("The", "cat", "sat."), card.parts.map { it.display })
        assertEquals(listOf("The", "cat", "sat"), card.parts.map { it.spoken })
    }

    @Test
    fun phonics_unknownGrapheme_fallsBackToItself() {
        assertEquals("qu", Phonics.soundOf("qu"))
    }
}

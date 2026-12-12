package app.kinderread.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhonicsTest {

    @Test
    fun everySoundInTheDecks_hasARecordedClip() {
        val missing = Decks.all.flatMap { it.cards }
            .filter { it.kind == CardKind.PHONICS }
            .flatMap { it.parts }
            .filter { it.clip == null }
            .map { it.display }
        assertTrue("No recorded sound for: $missing", missing.isEmpty())
    }

    @Test
    fun lettersThatSoundTheSame_shareAClip() {
        assertEquals("c", Phonics.clipOf("k"))
        assertEquals("c", Phonics.clipOf("ck"))
        assertEquals("ai", Phonics.clipOf("ay"))
        assertEquals("l", Phonics.clipOf("ll"))
        assertEquals("sh", Phonics.clipOf("SH"))
    }

    @Test
    fun unknownLetterGroup_hasNoClip() {
        assertNull(Phonics.clipOf("qu"))
    }

    @Test
    fun sightWordsAndSentences_neverUseClips() {
        val parts = sightWordCard("the", "👉").parts + sentenceCard("I see a cat.", "🐱").parts
        assertTrue(parts.all { it.clip == null })
    }
}

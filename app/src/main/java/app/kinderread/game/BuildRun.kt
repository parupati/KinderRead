package app.kinderread.game

import app.kinderread.data.CardKind
import app.kinderread.data.Phonics
import app.kinderread.data.ReadingCard
import kotlin.random.Random

/** A letter tile the child can tap. [id] tells two tiles with the same letter apart. */
data class Tile(val id: Int, val letters: String)

/** One word to build: its letter groups go into the slots in order. */
data class BuildRound(val word: ReadingCard, val tiles: List<Tile>) {
    val slots: List<String> get() = word.parts.map { it.display }
}

/**
 * A fix-it mission being played: for each word, tap the letter tiles in order to spell it.
 * Immutable: every tap returns a new run.
 */
data class BuildRun(
    val mission: Mission,
    val rounds: List<BuildRound>,
    val roundIndex: Int = 0,
    /** How many slots of the current word are filled. */
    val filled: Int = 0,
    /** Tiles already placed in the current word. */
    val used: Set<Int> = emptySet(),
    /** Tiles tapped wrongly for the slot being filled; cleared once that slot is filled. */
    val wrongTaps: Set<Int> = emptySet(),
    val mistakes: Int = 0,
    /** Every wrong tap on the word being built, repeats included. Drives the hint, not the stars. */
    val wordWrongTaps: Int = 0,
    /** True once any hint has been shown in this run. */
    val hinted: Boolean = false,
) {
    val finished: Boolean get() = roundIndex >= rounds.size
    val current: BuildRound? get() = rounds.getOrNull(roundIndex)
    val wordComplete: Boolean get() = current?.let { filled >= it.slots.size } ?: false

    /** Planks laid so far, counting the word just completed. */
    val progress: Float get() =
        (roundIndex + if (wordComplete) 1 else 0).toFloat() / rounds.size

    /** Finishing with a hint earns 1 star; otherwise the usual stars for slips. */
    val stars: Int get() = if (hinted) 1 else starsFor(mistakes)

    /** True if [tile] is the letter group the next empty slot needs. */
    fun fits(tile: Tile): Boolean {
        val round = current ?: return false
        return !wordComplete && tile.id !in used && round.slots[filled] == tile.letters
    }

    /** After [HINT_AFTER] wrong taps on one word, the right tile glows so the child doesn't give up. */
    val showHint: Boolean get() = !finished && !wordComplete && wordWrongTaps >= HINT_AFTER

    /** The tile that fills the next slot, shown glowing while [showHint] is on. */
    val hintTile: Tile? get() = if (showHint) current?.tiles?.firstOrNull { fits(it) } else null

    /** Index of the slot that [tile] would fill, for playing that letter's sound. */
    val nextSlot: Int get() = filled

    fun place(tile: Tile): BuildRun =
        if (!fits(tile)) this else copy(filled = filled + 1, used = used + tile.id, wrongTaps = emptySet())

    /**
     * A wrong tile costs a star once per slot, so tapping the same wrong one again isn't punished.
     * Every wrong tap still counts towards the hint.
     */
    fun tapWrong(tile: Tile): BuildRun = when {
        finished || wordComplete || tile.id in used || fits(tile) -> this
        tile.id in wrongTaps -> withWrongTap()
        else -> copy(mistakes = mistakes + 1, wrongTaps = wrongTaps + tile.id).withWrongTap()
    }

    private fun withWrongTap(): BuildRun {
        val taps = wordWrongTaps + 1
        return copy(wordWrongTaps = taps, hinted = hinted || taps >= HINT_AFTER)
    }

    fun advance(): BuildRun =
        if (finished) this
        else copy(roundIndex = roundIndex + 1, filled = 0, used = emptySet(), wrongTaps = emptySet(), wordWrongTaps = 0)

    companion object {
        const val ROUNDS = 5
        const val EXTRA_TILES = 2
        /** Wrong taps on one word before the next letter is shown and spoken. */
        const val HINT_AFTER = 4

        private val SHORT_VOWELS = listOf("a", "e", "i", "o", "u")
        private val CONSONANTS = listOf("b", "c", "d", "f", "g", "h", "j", "l", "m", "n", "p", "r", "s", "t", "v", "w")

        fun start(mission: Mission, random: Random = Random.Default): BuildRun {
            val rounds = mission.words.shuffled(random).take(mission.rounds.coerceIn(1, ROUNDS)).map { roundFor(it, random) }
            return BuildRun(mission, rounds)
        }

        /**
         * The word's own letter groups plus two decoys: a different vowel (to practise
         * hearing the middle sound) and a consonant that isn't in the word.
         */
        fun roundFor(word: ReadingCard, random: Random): BuildRound {
            if (word.kind == CardKind.SENTENCE) return sentenceRound(word, random)
            val needed = word.parts.map { it.display }
            val vowel = SHORT_VOWELS.filter { it !in needed }.random(random)
            val consonant = CONSONANTS.filter { it !in needed }.random(random)
            val letters = (needed + vowel + consonant).shuffled(random)
            return BuildRound(word, letters.mapIndexed { i, l -> Tile(i, l) })
        }

        /** A sentence's words plus one word that isn't in it (G-9). */
        private fun sentenceRound(sentence: ReadingCard, random: Random): BuildRound {
            val needed = sentence.parts.map { it.display }
            val inSentence = sentence.parts.map { it.spoken.lowercase() }.toSet()
            val decoy = QuizContent.SENTENCE_DECOYS.filter { it !in inSentence }.random(random)
            val words = (needed + decoy).shuffled(random)
            return BuildRound(sentence, words.mapIndexed { i, w -> Tile(i, w) })
        }

        /** Whether [letters] is a vowel sound, for colouring the tile. */
        fun isVowel(letters: String) = Phonics.isVowel(letters)
    }
}

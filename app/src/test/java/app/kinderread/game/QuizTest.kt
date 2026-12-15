package app.kinderread.game

import app.kinderread.data.CardKind
import app.kinderread.data.Phonics
import app.kinderread.data.sentenceCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizTest {

    private fun rounds(topic: QuizTopic, n: Int = 200) = (0 until n).map { Quiz.round(topic, Random(it)) }

    /** The number on the right answer, for math questions. */
    private fun QuizRound.number(): Int = right.name.toInt()

    @Test
    fun everyTopicMakesGoodQuestions() {
        QuizTopic.entries.forEach { topic ->
            rounds(topic).forEach { r ->
                assertTrue("$topic: blank question", r.say.isNotBlank())
                assertTrue("$topic: too few answers", r.choices.size in 2..3)
                assertTrue("$topic: answer out of range", r.answer in r.choices.indices)
                assertEquals("$topic: answers must differ", r.choices.size, r.choices.map { it.look }.toSet().size)
                assertTrue("$topic: blank answer name", r.choices.all { it.name.isNotBlank() })
            }
        }
    }

    @Test
    fun smallSumsStayInRangeAndAreRight() {
        rounds(QuizTopic.ADD_10).forEach { r ->
            val p = r.picture as QuizPicture.Things
            assertEquals(p.groups.sum(), r.number())
            assertTrue(r.number() in 2..10)
            assertTrue(p.groups.all { it >= 1 })
        }
        rounds(QuizTopic.ADD_20).forEach { r -> assertTrue(r.number() in 11..20) }
        rounds(QuizTopic.TAKE_10).forEach { r ->
            val p = r.picture as QuizPicture.Things
            assertEquals(p.groups.single() - p.gone, r.number())
            assertTrue(r.number() >= 1 && p.groups.single() <= 10)
        }
        rounds(QuizTopic.TAKE_20).forEach { r ->
            val p = r.picture as QuizPicture.Things
            assertTrue(p.groups.single() in 11..20 && r.number() >= 1)
        }
    }

    @Test
    fun twoDigitSumsCarryOnlyWhenTheyShould() {
        fun check(topic: QuizTopic, plus: Boolean, regroup: Boolean) = rounds(topic).forEach { r ->
            val b = r.picture as QuizPicture.Blocks
            assertEquals(plus, b.plus)
            assertTrue(b.a in 10..99 && b.b in 10..99)
            val answer = if (plus) b.a + b.b else b.a - b.b
            assertEquals(answer, r.number())
            assertTrue(answer in 0..99)
            val crosses = if (plus) b.a % 10 + b.b % 10 >= 10 else b.b % 10 > b.a % 10
            assertEquals("$topic ${b.a} ${b.b}", regroup, crosses)
            r.choices.forEach { assertTrue(it.name.toInt() >= 0) }
        }
        check(QuizTopic.ADD_TENS, plus = true, regroup = false)
        check(QuizTopic.TAKE_TENS, plus = false, regroup = false)
        check(QuizTopic.ADD_CARRY, plus = true, regroup = true)
        check(QuizTopic.TAKE_BORROW, plus = false, regroup = true)
    }

    @Test
    fun timesTablesMatchTheirNeighbourhood() {
        rounds(QuizTopic.TIMES_EASY).forEach { r ->
            val g = r.picture as QuizPicture.Groups
            assertTrue(g.groups in 1..5 && g.each in listOf(1, 2, 5, 10))
            assertEquals(g.groups * g.each, r.number())
        }
        rounds(QuizTopic.TIMES_5).forEach { r ->
            val g = r.picture as QuizPicture.Groups
            assertTrue(g.groups in 1..5 && g.each in 1..5)
        }
        rounds(QuizTopic.TIMES_9).forEach { r ->
            val g = r.picture as QuizPicture.Groups
            assertTrue(g.groups in 2..9 && g.each in 2..9)
            assertEquals(g.groups * g.each, r.number())
        }
    }

    @Test
    fun numbersCountingAndMakingTen() {
        rounds(QuizTopic.COUNT_20).forEach { r ->
            assertEquals((r.picture as QuizPicture.Things).groups.single(), r.number())
        }
        rounds(QuizTopic.MAKE_10).forEach { r ->
            assertEquals(10, (r.picture as QuizPicture.TenFrame).filled + r.number())
        }
        rounds(QuizTopic.MORE_FEWER).forEach { r ->
            val counts = r.choices.map { (it.look as ChoiceLook.Count).n }
            val pick = counts[r.answer]
            if (r.say.contains("more")) assertEquals(counts.max(), pick) else assertEquals(counts.min(), pick)
        }
    }

    @Test
    fun theClockShowsTheRightTime() {
        rounds(QuizTopic.CLOCK).forEach { r ->
            val c = r.picture as QuizPicture.Clock
            assertTrue(c.hour in 1..12 && c.minute in listOf(0, 30))
            val want = if (c.minute == 0) "${c.hour} o'clock" else "half past ${c.hour}"
            assertEquals(want, r.right.name)
        }
    }

    @Test
    fun sightWordsComeFromTheirSetAndAreNeverShownInThePicture() {
        assertEquals(5, QuizContent.SIGHT_SETS.size)
        assertTrue(QuizContent.SIGHT_SETS.all { it.size == 8 })
        assertEquals(40, QuizContent.SIGHT_SETS.flatten().toSet().size)
        listOf(QuizTopic.SIGHT_1, QuizTopic.SIGHT_2, QuizTopic.SIGHT_3, QuizTopic.SIGHT_4, QuizTopic.SIGHT_5)
            .forEachIndexed { set, topic ->
                rounds(topic).forEach { r ->
                    val word = (r.picture as QuizPicture.Listen).word
                    assertTrue(word in QuizContent.SIGHT_SETS[set])
                    assertEquals(word, r.right.name)
                    assertTrue(r.show.isBlank())
                }
            }
    }

    @Test
    fun sentencesUseTheirOwnPicturesAndWords() {
        rounds(QuizTopic.READ_PICK).forEach { r ->
            val s = QuizContent.READ_PICK.first { it.text == (r.picture as QuizPicture.Sentence).text }
            assertEquals(s.right.emoji, (r.right.look as ChoiceLook.Emoji).emoji)
            assertEquals(s.text, r.readOnMiss)
        }
        QuizContent.MISSING.forEach { m ->
            assertTrue(m.text.contains("___"))
            assertFalse(m.answer in m.wrong)
        }
        QuizContent.BUILD_SENTENCES.forEach { (text, _) ->
            val card = sentenceCard(text, "🙂")
            assertEquals(CardKind.SENTENCE, card.kind)
            val round = BuildRun.roundFor(card, Random(3))
            // The sentence's own words plus exactly one word that isn't in it.
            assertEquals(card.parts.size + 1, round.tiles.size)
            val extra = round.tiles.map { it.letters } - card.parts.map { it.display }.toSet()
            assertEquals(1, extra.size)
        }
    }

    @Test
    fun soundsUseRecordedLettersAndRealRhymes() {
        QuizContent.FIRST_SOUNDS.forEach { (letter, things) ->
            assertTrue("$letter needs a recorded sound", Phonics.clipOf(letter) != null)
            things.forEach { assertTrue(it.name.startsWith(letter)) }
        }
        rounds(QuizTopic.FIRST_SOUND).forEach { r ->
            assertTrue(r.right.name.startsWith(r.sound!!))
            r.choices.filterIndexed { i, _ -> i != r.answer }.forEach { assertFalse(it.name.startsWith(r.sound!!)) }
        }
        rounds(QuizTopic.RHYME).forEach { r ->
            val family = QuizContent.RHYMES.first { f -> f.any { it.name == r.show } }
            assertTrue(family.any { it.name == r.right.name })
            assertNotEquals(r.show, r.right.name)
        }
    }

    @Test
    fun colourShapeAndPatternAnswersAreRight() {
        rounds(QuizTopic.COLOURS).forEach { r -> assertTrue(r.right.name in listOf("red", "blue", "yellow")) }
        rounds(QuizTopic.COLOUR_MIX).forEach { r ->
            val m = r.picture as QuizPicture.Mix
            val mix = QuizContent.MIXES.first { it.a.argb == m.a && it.b.argb == m.b }
            assertEquals(mix.makes.name, r.right.name)
        }
        rounds(QuizTopic.SHAPES).forEach { r -> assertEquals(r.show, r.right.name) }
        rounds(QuizTopic.PATTERNS).forEach { r ->
            assertTrue((r.picture as QuizPicture.Emoji).emoji.endsWith("❓"))
        }
    }

    @Test
    fun leftAndRightKeepTheirOrder() {
        rounds(QuizTopic.LEFT_RIGHT).forEach { r ->
            val want = when {
                r.say.contains("left") -> 0
                r.say.contains("middle") -> 1
                else -> 2
            }
            assertEquals(want, r.answer)
        }
    }

    @Test
    fun aRunGivesStarsLikeTheOtherGames() {
        var run = QuizRun.start("town-31", QuizTopic.ADD_10, 3, Random(7))
        assertEquals(3, run.rounds.size)
        assertEquals(3, run.rounds.map { it.say }.toSet().size)
        val wrong = run.current!!.choices.indices.first { it != run.current!!.answer }
        run = run.pickWrong(wrong).pickWrong(wrong) // the same wrong answer twice counts once
        assertEquals(1, run.mistakes)
        run = run.pickWrong(run.current!!.answer).pickWrong(-1).pickWrong(9) // right or bad taps cost nothing
        assertEquals(1, run.mistakes)
        repeat(3) { run = run.advance() }
        assertTrue(run.finished)
        assertEquals(2, run.stars)
        assertEquals(run, run.advance())
        assertEquals(run, run.pickWrong(0))
    }
}

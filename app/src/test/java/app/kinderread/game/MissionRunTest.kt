package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MissionRunTest {

    private val mission = Missions.all.first()

    @Test
    fun everyMissionHasEnoughWordsAndUniquePictures() {
        Missions.match.forEach { m ->
            assertTrue("${m.id} has too few words", m.words.size >= MissionRun.ROUNDS)
            assertEquals("${m.id} reuses a picture", m.words.size, m.words.map { it.picture }.toSet().size)
        }
        assertEquals(Missions.all.size, Missions.all.map { it.id }.toSet().size)
    }

    @Test
    fun roundsHaveThreeDistinctChoicesIncludingTheWord() {
        repeat(50) { seed ->
            Missions.match.forEach { m ->
                val run = MissionRun.start(m, Random(seed))
                assertEquals(MissionRun.ROUNDS, run.rounds.size)
                assertEquals(MissionRun.ROUNDS, run.rounds.map { it.word.text }.toSet().size)
                run.rounds.forEach { r ->
                    assertEquals(MissionRun.CHOICES, r.choices.map { it.picture }.toSet().size)
                    assertTrue(r.choices.any { it.text == r.word.text })
                }
            }
        }
    }

    @Test
    fun perfectRunEarnsThreeStars() {
        var run = MissionRun.start(mission, Random(1))
        while (!run.finished) {
            assertTrue(run.isCorrect(run.current!!.word))
            run = run.advance()
        }
        assertEquals(1f, run.progress)
        assertEquals(3, run.stars)
    }

    @Test
    fun wrongPicksCountOncePerPictureAndResetEachRound() {
        var run = MissionRun.start(mission, Random(2))
        val wrong = run.current!!.choices.first { !run.isCorrect(it) }
        assertFalse(run.isCorrect(wrong))
        run = run.pickWrong(wrong).pickWrong(wrong)
        assertEquals(1, run.mistakes)
        assertEquals(setOf(wrong.text), run.wrongPicks)
        run = run.advance()
        assertTrue(run.wrongPicks.isEmpty())
        assertEquals(1, run.mistakes)
    }

    @Test
    fun starsDropWithMistakes() {
        val run = MissionRun.start(mission, Random(3))
        assertEquals(2, run.copy(mistakes = 2).stars)
        assertEquals(1, run.copy(mistakes = 3).stars)
    }
}

package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BonusTest {

    @Test
    fun countingAndAddingStayBetweenOneAndTenWithThreeDifferentChoices() {
        repeat(200) { seed ->
            listOf(NumberRun.counting(Random(seed)), NumberRun.adding(Random(seed))).forEach { run ->
                assertEquals(NumberRun.ROUNDS, run.rounds.size)
                run.rounds.forEach { r ->
                    assertTrue(r.answer in 1..NumberRun.MAX)
                    assertTrue(r.a >= 1 && r.b >= 0)
                    assertEquals(NumberRun.CHOICES, r.choices.toSet().size)
                    assertTrue(r.answer in r.choices)
                    assertTrue(r.choices.all { it in 1..NumberRun.MAX })
                }
            }
            NumberRun.counting(Random(seed)).rounds.forEach { assertFalse(it.adding) }
            NumberRun.adding(Random(seed)).rounds.forEach { assertTrue(it.adding && it.b >= 1) }
        }
    }

    @Test
    fun numberRunCountsEachWrongNumberOnceAndFinishes() {
        var run = NumberRun.counting(Random(1))
        val wrong = run.current!!.choices.first { it != run.current!!.answer }
        run = run.pickWrong(wrong).pickWrong(wrong)
        assertEquals(1, run.mistakes)
        assertEquals(run, run.pickWrong(run.current!!.answer))
        while (!run.finished) run = run.advance()
        assertEquals(2, run.stars)
        assertEquals(run, run.advance())
    }

    @Test
    fun catchingFiveTargetLettersFinishes() {
        var run = CatchRun.start(stage = 0, random = Random(3))
        assertTrue(run.target in Missions.trace[0].letters)
        assertFalse(run.target in run.others)
        run = run.tap(run.others.first())
        assertEquals(1, run.mistakes)
        repeat(CatchRun.NEEDED) { run = run.tap(run.target) }
        assertTrue(run.finished)
        assertEquals(run, run.tap(run.target))
        assertEquals("one slip still earns 2 stars", 2, run.stars)
    }

    @Test
    fun theTargetKeepsFalling() {
        val run = CatchRun.start(stage = 2, random = Random(4))
        val random = Random(5)
        val drops = List(500) { run.nextLetter(random) }
        assertTrue(drops.count { it == run.target } > 120)
        assertTrue(drops.all { it == run.target || it in run.others })
        // An unknown stage falls back to the first letters instead of crashing.
        assertTrue(CatchRun.start(stage = 99, random = Random(1)).target in Missions.trace[0].letters)
    }

    @Test
    fun poppingTenBalloonsFinishesWithThreeStars() {
        var run = PopRun()
        repeat(PopRun.NEEDED - 1) { run = run.pop() }
        assertFalse(run.finished)
        run = run.pop()
        assertTrue(run.finished)
        assertEquals(run, run.pop())
        assertEquals(3, run.stars)
    }
}

package app.kinderread.game

import app.kinderread.data.Phonics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TraceTest {

    /** A 60x80 grid with a thick vertical bar, like the letter l. */
    private val bar: GlyphMask = run {
        val w = 60
        val h = 80
        GlyphMask(w, h, BooleanArray(w * h) { i -> (i % w) in 27..32 && (i / w) in 10..70 })
    }

    private fun line(x0: Float, y0: Float, x1: Float, y1: Float) = listOf(GridPoint(x0, y0), GridPoint(x1, y1))

    @Test
    fun tracingTheWholeLetterPasses() {
        val score = TraceGrader.score(bar, listOf(line(30f, 10f, 30f, 70f)))
        assertTrue("$score", score.passed)
        assertEquals(1f, score.accuracy, 0.001f)
    }

    @Test
    fun tracingOnlyHalfDoesNotPassYet() {
        val score = TraceGrader.score(bar, listOf(line(30f, 10f, 30f, 40f)))
        assertFalse("$score", score.passed)
        assertEquals(1f, score.accuracy, 0.001f)
    }

    @Test
    fun scribblingOverTheWholeBoxDoesNotPass() {
        val zigzag = (0..16).map { i -> GridPoint(if (i % 2 == 0) 2f else 58f, 5f + i * 4.5f) }
        val score = TraceGrader.score(bar, listOf(zigzag))
        assertTrue("covers the letter: $score", score.coverage > 0.5f)
        assertFalse("but mostly off it: $score", score.passed)
    }

    @Test
    fun nothingDrawnScoresZero() {
        val score = TraceGrader.score(bar, emptyList())
        assertEquals(0f, score.coverage, 0f)
        assertFalse(score.passed)
    }

    @Test
    fun fastSwipesAreFilledIn() {
        val pts = TraceGrader.resample(line(0f, 0f, 0f, 10f))
        assertTrue(pts.size >= 20)
    }

    @Test
    fun traceMissionsHaveFiveSoundableLetters() {
        Missions.trace.forEach { m ->
            assertEquals(MissionKind.TRACE, m.kind)
            assertEquals(5, m.letters.size)
            m.letters.forEach { assertTrue("${m.id}: no sound for $it", Phonics.clipOf(it) != null) }
        }
    }

    @Test
    fun neatTracingEarnsMoreStars() {
        val m = Missions.trace.first()
        var run = TraceRun(m)
        repeat(5) { run = run.complete(0.95f) }
        assertTrue(run.finished)
        assertEquals(3, run.stars)
        assertEquals(1, TraceRun(m, 5, List(5) { 0.8f }).stars)
    }
}

class PupHouseTest {

    private fun doneUpTo(n: Int, stars: Int) = TownMap.levels.take(n).associate { it.id to stars }

    @Test
    fun everyPupLivesInThePupHouse() {
        assertEquals(7, PupHouse.crew.size)
        assertEquals(Crew.all, PupHouse.crew)
    }

    @Test
    fun everyMissionPupIsInTheCrew() {
        Missions.all.forEach { assertTrue("${it.pup} isn't in the crew", it.crew in Crew.all) }
        assertEquals(Crew.all.size, Crew.all.map { it.name }.toSet().size)
    }

    @Test
    fun treatsUnlockWithLevelStarsAndAllAreReachable() {
        // Old saved mission and level-map stars don't count.
        val stars = doneUpTo(5, 3) + ("kitten-tree" to 3) + ("level-1" to 3)
        assertEquals(15, PupHouse.totalStars(stars))
        assertEquals(listOf("🦴", "🎾", "🥣"), PupHouse.unlockedTreats(stars).map { it.emoji })
        assertEquals("🧸", PupHouse.nextTreat(stars)?.emoji)
        val max = TownMap.TOTAL * 3
        assertEquals(258, max)
        // The first eight treats still fit the first 30 places (90 stars), as before the town grew.
        assertEquals(8, PupHouse.treats.count { it.starsNeeded <= 90 })
        assertEquals(13, PupHouse.treats.size)
        assertTrue(PupHouse.treats.all { it.starsNeeded <= max })
        assertEquals(PupHouse.treats.sortedBy { it.starsNeeded }, PupHouse.treats)
        assertEquals(null, PupHouse.nextTreat(doneUpTo(TownMap.TOTAL, 3)))
    }

    @Test
    fun missionIdsAndBadgesAreUnique() {
        assertEquals(Missions.all.size, Missions.all.map { it.id }.toSet().size)
        assertEquals(Missions.all.size, Missions.all.map { it.badge }.toSet().size)
    }
}

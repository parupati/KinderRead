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

    @Test
    fun pupsMoveInAfterAMissionWithThem() {
        assertTrue(PupHouse.pupsHome(emptyMap()).isEmpty())
        val stars = mapOf("kitten-tree" to 2, "leaky-boat" to 0)
        assertEquals(setOf("Bolt"), PupHouse.pupsHome(stars))
    }

    @Test
    fun everyMissionPupIsInTheCrew() {
        val crew = PupHouse.crew.map { it.name }.toSet()
        Missions.all.forEach { assertTrue("${it.pup} isn't in the crew", it.pup in crew) }
    }

    @Test
    fun treatsUnlockWithStarsAndAllAreReachable() {
        val stars = mapOf("kitten-tree" to 3, "fox-log" to 3)
        assertEquals(listOf("🦴", "🎾"), PupHouse.unlockedTreats(stars).map { it.emoji })
        assertEquals("🥣", PupHouse.nextTreat(stars)?.emoji)
        val max = Missions.all.size * 3
        assertTrue(PupHouse.treats.all { it.starsNeeded <= max })
        assertEquals(null, PupHouse.nextTreat(Missions.all.associate { it.id to 3 }))
    }

    @Test
    fun missionIdsAndBadgesAreUnique() {
        assertEquals(Missions.all.size, Missions.all.map { it.id }.toSet().size)
        assertEquals(Missions.all.size, Missions.all.map { it.badge }.toSet().size)
    }
}

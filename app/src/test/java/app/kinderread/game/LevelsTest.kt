package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LevelsTest {

    private val levels = LevelMap.levels

    /** Stars for the first [n] levels. */
    private fun doneUpTo(n: Int, stars: Int = 2): Map<String, Int> = levels.take(n).associate { it.id to stars }

    @Test
    fun theMapHasSixtyNumberedLevelsWithUniqueIds() {
        assertEquals(LevelMap.TOTAL, levels.size)
        assertEquals((1..LevelMap.TOTAL).toList(), levels.map { it.number })
        assertEquals(levels.size, levels.map { it.id }.toSet().size)
        levels.forEach { assertEquals(it, LevelMap.byId(it.id)) }
        assertNull(LevelMap.byNumber(0))
        assertNull(LevelMap.byNumber(LevelMap.TOTAL + 1))
    }

    @Test
    fun everyFifthLevelIsABonusAndTheFirstBonusIsBalloons() {
        levels.forEach { assertEquals(it.number % LevelMap.BONUS_EVERY == 0, it is BonusLevel) }
        assertEquals(BonusKind.BALLOONS, (levels[LevelMap.BONUS_EVERY - 1] as BonusLevel).kind)
    }

    @Test
    fun anySeedGivesVariedGamesAndSoundsThatOnlyGetHarder() {
        repeat(30) { seed ->
            val map = LevelMap.build(Random(seed))
            val challenges = map.filterIsInstance<ChallengeLevel>()
            challenges.zipWithNext().forEach { (a, b) ->
                assertNotEquals("same game twice in a row", a.mission.kind, b.mission.kind)
                assertTrue("sounds never get easier", b.stage >= a.stage)
            }
            map.filterIsInstance<BonusLevel>().zipWithNext().forEach { (a, b) -> assertNotEquals(a.kind, b.kind) }
            assertEquals(0, map.first().stage)
            assertEquals(Missions.match.size - 1, map.last().stage)
            // Every sound stage gets several levels of each kind of practice.
            (0 until Missions.match.size).forEach { s -> assertTrue(challenges.count { it.stage == s } >= 8) }
            // All three games appear.
            assertEquals(MissionKind.entries.toSet(), challenges.map { it.mission.kind }.toSet())
        }
    }

    @Test
    fun challengeMissionsUseTheLevelIdAndTheirStageSounds() {
        levels.filterIsInstance<ChallengeLevel>().forEach { level ->
            val m = level.mission
            assertEquals(level.id, m.id)
            when (m.kind) {
                MissionKind.TRACE -> {
                    assertEquals(LevelMap.TRACE_LETTERS, m.letters.size)
                    assertTrue(Missions.trace[level.stage].letters.containsAll(m.letters))
                }
                MissionKind.MATCH -> assertEquals(Missions.match[level.stage].words, m.words)
                MissionKind.BUILD -> assertEquals(Missions.build[level.stage].words, m.words)
            }
        }
    }

    @Test
    fun aNewChildStartsAtLevelOne() {
        assertEquals(levels.first(), LevelMap.current(emptyMap()))
        assertTrue(LevelMap.isUnlocked(levels[0], emptyMap()))
        assertFalse(LevelMap.isUnlocked(levels[1], emptyMap()))
        assertEquals(0, LevelMap.doneCount(emptyMap()))
    }

    @Test
    fun finishingALevelOpensTheNextOneAndDoneLevelsStayOpen() {
        val stars = doneUpTo(3)
        assertEquals(levels[3], LevelMap.current(stars))
        assertTrue(LevelMap.isUnlocked(levels[3], stars))
        assertFalse(LevelMap.isUnlocked(levels[4], stars))
        levels.take(3).forEach { assertTrue(LevelMap.isUnlocked(it, stars)) }
        assertEquals(3, LevelMap.doneCount(stars))
        assertEquals(levels[1], LevelMap.next(levels[0]))
        assertNull(LevelMap.next(levels.last()))
    }

    @Test
    fun zeroStarsAndUnknownIdsDoNotCount() {
        val stars = mapOf(levels[0].id to 0, "level-999" to 3, "kitten-tree" to 3)
        assertEquals(0, LevelMap.doneCount(stars))
        assertEquals(levels[0], LevelMap.current(stars))
    }

    @Test
    fun theWholeMapDone() {
        val all = doneUpTo(LevelMap.TOTAL, 3)
        assertNull(LevelMap.current(all))
        assertEquals(LevelMap.TOTAL, LevelMap.doneCount(all))
    }

    @Test
    fun onePupIsHomeAtTheStartAndAnotherMovesInEveryTenLevels() {
        assertEquals(listOf(Crew.all[0]), LevelMap.pupsHome(emptyMap()))
        assertEquals(1, LevelMap.pupsHome(doneUpTo(9)).size)
        assertEquals(2, LevelMap.pupsHome(doneUpTo(10)).size)
        assertEquals(Crew.all[1], LevelMap.newPup(doneUpTo(9), doneUpTo(10)))
        assertNull(LevelMap.newPup(doneUpTo(10), doneUpTo(11)))
        assertEquals(1, LevelMap.levelsToNextPup(doneUpTo(9)))
        assertEquals(10, LevelMap.levelsToNextPup(doneUpTo(10)))
        // Sixty levels bring six more pups: the whole crew of seven.
        assertEquals(Crew.all, LevelMap.pupsHome(doneUpTo(LevelMap.TOTAL)))
        assertNull(LevelMap.levelsToNextPup(doneUpTo(LevelMap.TOTAL)))
    }
}

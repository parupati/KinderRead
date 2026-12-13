package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TownTest {

    private val levels = TownMap.levels

    /** Stars for the first [n] places. */
    private fun doneUpTo(n: Int, stars: Int = 2): Map<String, Int> = levels.take(n).associate { it.id to stars }

    @Test
    fun theTownHasFiveNeighbourhoodsOfSixPlaces() {
        assertEquals(5, TownMap.hoods.size)
        assertEquals(30, TownMap.TOTAL)
        assertEquals((1..30).toList(), levels.map { it.number })
        assertEquals(levels.size, levels.map { it.id }.toSet().size)
        levels.forEach { assertEquals(it, TownMap.byId(it.id)) }
        assertNull(TownMap.byNumber(0))
        assertNull(TownMap.byNumber(31))
        TownMap.hoods.forEachIndexed { i, hood ->
            assertEquals(i, hood.index)
            assertEquals(TownMap.PLACES_PER_HOOD, hood.places.size)
            val inHood = TownMap.levelsIn(i)
            assertEquals((0 until 6).toList(), inHood.map { it.spot })
            assertTrue(inHood.all { it.hood == i && it.stage == i })
        }
    }

    @Test
    fun neighbourhoodsFollowTheSoundGroupsInOrder() {
        assertEquals(
            listOf("Town Square", "Sunny Farm", "Pebble Hills", "Rainy Woods", "Seaside"),
            TownMap.hoods.map { it.name },
        )
        assertEquals(Missions.match.size, TownMap.hoods.size)
        assertEquals(Building.HQ, TownMap.hoods[0].start.building)
    }

    @Test
    fun theLastPlaceOfEachNeighbourhoodIsTheBonusPartyAndTheFirstIsBalloons() {
        levels.forEach { assertEquals(it.spot == 5, it is BonusLevel) }
        assertEquals(BonusKind.BALLOONS, (levels[5] as BonusLevel).kind)
        levels.filterIsInstance<BonusLevel>().forEach { assertEquals(Building.PARK, it.place.building) }
    }

    @Test
    fun everyReadingPlaceHasItsOwnFriend() {
        val friends = levels.filterIsInstance<ChallengeLevel>().map { it.place.friend }
        assertEquals(25, friends.size)
        assertEquals(25, friends.map { it.emoji }.toSet().size)
        assertEquals(25, friends.map { it.name }.toSet().size)
    }

    @Test
    fun anySeedGivesVariedGamesWithTheRightSoundsAndShortStops() {
        repeat(30) { seed ->
            val town = TownMap.build(Random(seed))
            val challenges = town.filterIsInstance<ChallengeLevel>()
            challenges.zipWithNext().forEach { (a, b) ->
                assertNotEquals("same game twice in a row", a.mission.kind, b.mission.kind)
            }
            town.filterIsInstance<BonusLevel>().zipWithNext().forEach { (a, b) -> assertNotEquals(a.kind, b.kind) }
            challenges.forEach { level ->
                val m = level.mission
                assertEquals(TownMap.ROUNDS, m.rounds)
                assertEquals(level.id, m.id)
                when (m.kind) {
                    MissionKind.TRACE -> {
                        assertEquals(TownMap.ROUNDS, m.letters.size)
                        assertTrue(Missions.trace[level.stage].letters.containsAll(m.letters))
                    }
                    MissionKind.MATCH -> assertEquals(Missions.match[level.stage].words, m.words)
                    MissionKind.BUILD -> assertEquals(Missions.build[level.stage].words, m.words)
                }
            }
        }
    }

    @Test
    fun theTownIsTheSameEveryTime() {
        assertEquals(levels, TownMap.build(Random(2026)))
    }

    @Test
    fun aPlaceIsPlayedByThePickedPupWithItsFriendAndStory() {
        val level = levels.filterIsInstance<ChallengeLevel>().first()
        Crew.all.forEach { pup ->
            val m = TownMap.missionFor(level, pup)
            assertEquals(pup, m.crew)
            assertEquals(level.place.friend.emoji, m.victim)
            assertEquals(level.place.name, m.title)
            assertTrue(m.story.contains(pup.name))
            assertTrue(m.story.contains(level.place.friend.name))
            assertEquals(level.mission.kind, m.kind)
            assertEquals(level.mission.words, m.words)
        }
    }

    @Test
    fun shortStopsStartWithThreeWords() {
        val pup = Crew.all.first()
        levels.filterIsInstance<ChallengeLevel>().forEach { level ->
            val m = TownMap.missionFor(level, pup)
            when (m.kind) {
                MissionKind.MATCH -> assertEquals(3, MissionRun.start(m, Random(1)).rounds.size)
                MissionKind.BUILD -> assertEquals(3, BuildRun.start(m, Random(1)).rounds.size)
                MissionKind.TRACE -> assertEquals(3, m.letters.size)
            }
        }
    }

    @Test
    fun aFreshTownStartsAtTheBakeryInTownSquare() {
        val none = emptyMap<String, Int>()
        assertEquals(levels.first(), TownMap.current(none))
        assertEquals(0, TownMap.currentHood(none))
        assertEquals(0, TownMap.pupSpot(0, none))
        assertEquals(levels.first(), TownMap.nextIn(0, none))
        assertTrue(TownMap.isUnlocked(levels[0], none))
        assertFalse(TownMap.isUnlocked(levels[1], none))
        assertTrue(TownMap.isHoodOpen(0, none))
        assertFalse(TownMap.isHoodOpen(1, none))
        assertNull(TownMap.nextIn(1, none))
        assertTrue(TownMap.friendsHelped(none).isEmpty())
    }

    @Test
    fun placesOpenInOrderAndThePupMovesAlong() {
        val stars = doneUpTo(3)
        assertEquals(levels[3], TownMap.current(stars))
        assertEquals(3, TownMap.pupSpot(0, stars))
        assertTrue(TownMap.isUnlocked(levels[3], stars))
        assertFalse(TownMap.isUnlocked(levels[4], stars))
        assertEquals(3, TownMap.doneCount(stars))
        assertEquals(6, TownMap.hoodStars(0, stars))
        assertEquals(listOf("kitten", "chick", "bunny"), TownMap.friendsHelped(stars).map { it.name })
        assertEquals(levels[1], TownMap.next(levels[0]))
        assertNull(TownMap.next(levels.last()))
    }

    @Test
    fun finishingThePartyOpensTheNextNeighbourhood() {
        val beforeParty = doneUpTo(5)
        assertFalse(TownMap.isHoodOpen(1, beforeParty))
        assertTrue(TownMap.nextIn(0, beforeParty) is BonusLevel)
        val afterParty = doneUpTo(6)
        assertTrue(TownMap.isHoodOpen(1, afterParty))
        assertEquals(1, TownMap.currentHood(afterParty))
        assertNull(TownMap.nextIn(0, afterParty))
        assertEquals(6, TownMap.pupSpot(0, afterParty))
        assertEquals(0, TownMap.pupSpot(1, afterParty))
        assertEquals(levels[6], TownMap.nextIn(1, afterParty))
        // Parties don't add a friend sticker.
        assertEquals(5, TownMap.friendsHelped(afterParty).size)
    }

    @Test
    fun badOrOldSavedValuesAreIgnored() {
        val stars = mapOf("level-1" to 3, "kitten-tree" to 3, "town-99" to 3)
        assertEquals(0, TownMap.doneCount(stars))
        assertEquals(levels.first(), TownMap.current(stars))
        assertFalse(TownMap.isHoodOpen(-1, stars))
        assertFalse(TownMap.isHoodOpen(5, stars))
    }

    @Test
    fun theWholeTownCanBeFinished() {
        val all = doneUpTo(TownMap.TOTAL, 3)
        assertNull(TownMap.current(all))
        assertEquals(4, TownMap.currentHood(all))
        assertEquals(30, TownMap.doneCount(all))
        assertEquals(25, TownMap.friendsHelped(all).size)
        TownMap.hoods.indices.forEach { assertTrue(TownMap.isHoodOpen(it, all)) }
    }
}

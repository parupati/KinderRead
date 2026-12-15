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
    fun theTownHasFiveSoundNeighbourhoodsThenSevenBiggerOnes() {
        assertEquals(12, TownMap.hoods.size)
        assertEquals(86, TownMap.TOTAL)
        assertEquals((1..86).toList(), levels.map { it.number })
        assertEquals(levels.size, levels.map { it.id }.toSet().size)
        levels.forEach { assertEquals(it, TownMap.byId(it.id)) }
        assertNull(TownMap.byNumber(0))
        assertNull(TownMap.byNumber(87))
        TownMap.hoods.forEachIndexed { i, hood ->
            assertEquals(i, hood.index)
            val size = if (i < TownMap.SOUND_HOODS) TownMap.PLACES_PER_HOOD else TownMap.NEW_PLACES_PER_HOOD
            assertEquals(size, hood.places.size)
            assertEquals(i >= TownMap.SOUND_HOODS, hood.stops.isNotEmpty())
            val inHood = TownMap.levelsIn(i)
            assertEquals((0 until size).toList(), inHood.map { it.spot })
            assertTrue(inHood.all { it.hood == i && it.stage == minOf(i, TownMap.SOUND_HOODS - 1) })
        }
    }

    /** The child's saved stars must still match their places after the town grows (G-1). */
    @Test
    fun theFirstThirtyPlacesNeverChange() {
        val snapshot = levels.take(30).joinToString(";") { l ->
            when (l) {
                is ChallengeLevel -> "${l.number}:${l.mission.kind}:${l.mission.letters.joinToString(",")}"
                is BonusLevel -> "${l.number}:B:${l.kind}"
            }
        }
        assertEquals(
            "1:TRACE:t,a,h;2:BUILD:;3:MATCH:;4:TRACE:m,t,h;5:MATCH:;6:B:BALLOONS;7:BUILD:;8:MATCH:;9:TRACE:n,g,i;10:BUILD:;11:TRACE:n,g,s;12:B:CATCH;13:BUILD:;14:MATCH:;15:BUILD:;16:TRACE:d,f,l;17:BUILD:;18:B:ADD;19:MATCH:;20:TRACE:j,r,k;21:BUILD:;22:MATCH:;23:TRACE:u,e,k;24:B:BALLOONS;25:BUILD:;26:MATCH:;27:TRACE:y,z,w;28:BUILD:;29:MATCH:;30:B:ADD",
            snapshot,
        )
        assertEquals("town-30", levels[29].id)
        assertEquals("Seaside", TownMap.hoods[levels[29].hood].name)
    }

    @Test
    fun theNewNeighbourhoodsPlayTheirFixedGamesInOrder() {
        TownMap.hoods.drop(TownMap.SOUND_HOODS).forEach { hood ->
            val inHood = TownMap.levelsIn(hood.index)
            hood.stops.forEachIndexed { spot, stop ->
                val m = (inHood[spot] as ChallengeLevel).mission
                when (stop) {
                    is Stop.Ask -> { assertEquals(MissionKind.QUIZ, m.kind); assertEquals(stop.topic, m.quiz) }
                    is Stop.TraceNumbers -> { assertEquals(MissionKind.TRACE, m.kind); assertEquals(stop.digits, m.letters) }
                    Stop.BuildSentences -> {
                        assertEquals(MissionKind.BUILD, m.kind)
                        assertTrue(m.words.isNotEmpty() && m.words.all { it.kind == app.kinderread.data.CardKind.SENTENCE })
                    }
                }
            }
            assertTrue(inHood.last() is BonusLevel)
        }
        // Every number 0 to 9 is traced somewhere, and every topic is played somewhere.
        val traced = TownMap.hoods.flatMap { it.stops }.filterIsInstance<Stop.TraceNumbers>().flatMap { it.digits }
        assertEquals((0..9).map { "$it" }.toSet(), traced.toSet())
        val topics = TownMap.hoods.flatMap { it.stops }.filterIsInstance<Stop.Ask>().map { it.topic }.toSet()
        assertEquals(QuizTopic.entries.toSet(), topics)
        assertEquals(
            listOf("Rainbow Park", "Candy Lane", "Number Street", "Snowy Peaks", "Jungle", "Space Station", "Castle"),
            TownMap.hoods.drop(TownMap.SOUND_HOODS).map { it.name },
        )
    }

    @Test
    fun neighbourhoodsFollowTheSoundGroupsInOrder() {
        assertEquals(
            listOf("Town Square", "Sunny Farm", "Pebble Hills", "Rainy Woods", "Seaside"),
            TownMap.hoods.take(TownMap.SOUND_HOODS).map { it.name },
        )
        assertEquals(Missions.match.size, TownMap.SOUND_HOODS)
        assertEquals(Building.HQ, TownMap.hoods[0].start.building)
    }

    @Test
    fun theLastPlaceOfEachNeighbourhoodIsTheBonusPartyAndTheFirstIsBalloons() {
        levels.forEach { assertEquals(it.spot == TownMap.hoods[it.hood].places.lastIndex, it is BonusLevel) }
        assertEquals(BonusKind.BALLOONS, (levels[5] as BonusLevel).kind)
        levels.filterIsInstance<BonusLevel>().forEach { assertEquals(Building.PARK, it.place.building) }
    }

    @Test
    fun everyReadingPlaceHasItsOwnFriend() {
        val friends = levels.filterIsInstance<ChallengeLevel>().map { it.place.friend }
        assertEquals(74, friends.size)
        assertEquals(74, friends.map { it.emoji }.toSet().size)
        assertEquals(74, friends.map { it.name }.toSet().size)
    }

    @Test
    fun anySeedGivesVariedGamesWithTheRightSoundsAndShortStops() {
        repeat(30) { seed ->
            val town = TownMap.build(Random(seed))
            // Random games are only in the first five neighbourhoods; the later ones are fixed.
            val challenges = town.filterIsInstance<ChallengeLevel>().filter { it.hood < TownMap.SOUND_HOODS }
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
                    MissionKind.QUIZ -> error("no quiz in the first five neighbourhoods")
                }
            }
            // The first 30 places are the same whatever comes after them.
            assertEquals(town.take(30), TownMap.build(Random(seed)).take(30))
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
                MissionKind.TRACE -> assertTrue(m.letters.size in 3..4)
                MissionKind.QUIZ -> assertEquals(3, QuizRun.start(m.id, m.quiz!!, m.rounds, Random(1)).rounds.size)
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
        assertFalse(TownMap.isHoodOpen(12, stars))
    }

    @Test
    fun finishingSeasideOpensRainbowPark() {
        val stars = doneUpTo(30)
        assertTrue(TownMap.isHoodOpen(5, stars))
        assertEquals(5, TownMap.currentHood(stars))
        assertEquals(levels[30], TownMap.nextIn(5, stars))
        assertEquals("town-31", levels[30].id)
        assertFalse(TownMap.isHoodOpen(6, stars))
    }

    @Test
    fun quizPlacesTellAStoryAboutTheirTopic() {
        val level = levels.filterIsInstance<ChallengeLevel>().first { it.mission.kind == MissionKind.QUIZ }
        val m = TownMap.missionFor(level, Crew.all.first())
        assertTrue(m.story.contains(m.quiz!!.what))
        assertTrue(m.story.contains(Crew.all.first().name))
        val numbers = levels.filterIsInstance<ChallengeLevel>().first { it.mission.letters == listOf("1", "2", "3") }
        assertTrue(TownMap.missionFor(numbers, Crew.all.first()).story.contains("numbers"))
    }

    @Test
    fun theWholeTownCanBeFinished() {
        val all = doneUpTo(TownMap.TOTAL, 3)
        assertNull(TownMap.current(all))
        assertEquals(11, TownMap.currentHood(all))
        assertEquals(86, TownMap.doneCount(all))
        assertEquals(74, TownMap.friendsHelped(all).size)
        assertEquals(258, PupHouse.totalStars(all))
        TownMap.hoods.indices.forEach { assertTrue(TownMap.isHoodOpen(it, all)) }
    }
}

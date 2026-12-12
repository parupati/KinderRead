package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Test

class GameSectionsTest {

    @Test
    fun toggleOpensAClosedSection() {
        assertEquals(setOf(GameSection.Build), emptySet<GameSection>().toggle(GameSection.Build))
    }

    @Test
    fun toggleClosesAnOpenSectionAndLeavesTheOthers() {
        val open = setOf(GameSection.Match, GameSection.Trace)
        assertEquals(setOf(GameSection.Trace), open.toggle(GameSection.Match))
    }

    @Test
    fun toggleDoesNotChangeTheOriginalSet() {
        val open = setOf(GameSection.Match)
        open.toggle(GameSection.Match)
        assertEquals(setOf(GameSection.Match), open)
    }

    @Test
    fun doneCountCountsMissionsWithAnyStars() {
        val missions = Missions.match.take(3)
        val stars = mapOf(missions[0].id to 2, missions[1].id to 0)
        assertEquals(1, doneCount(missions, stars))
    }
}

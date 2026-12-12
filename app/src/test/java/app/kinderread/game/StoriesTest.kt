package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoriesTest {

    private val first = Stories.all.first()
    private val second = Stories.all[1]

    private fun done(vararg missions: Mission): Map<String, Int> = missions.associate { it.id to 1 }

    @Test
    fun everyMissionIsInExactlyOneStory() {
        val chapters = Stories.all.flatMap { it.chapters }
        assertEquals(Missions.all.size, chapters.size)
        assertEquals(Missions.all.toSet(), chapters.toSet())
        Missions.all.forEach { assertTrue(Stories.storyOf(it) != null) }
    }

    @Test
    fun eachStoryTracesThenReadsThenBuilds() {
        Stories.all.forEach { story ->
            assertEquals(
                listOf(MissionKind.TRACE, MissionKind.MATCH, MissionKind.BUILD),
                story.chapters.map { it.kind },
            )
            // Reading and building practise the same sounds.
            assertEquals(story.chapters[1].words.map { it.text }, story.chapters[2].words.map { it.text })
        }
    }

    @Test
    fun storyIdsAreUniqueAndFindable() {
        assertEquals(Stories.all.size, Stories.all.map { it.id }.toSet().size)
        Stories.all.forEach { assertEquals(it, Stories.byId(it.id)) }
        assertNull(Stories.byId("no-such-story"))
    }

    @Test
    fun aNewChildStartsAtChapterOneOfStoryOne() {
        val p = StoryProgress(first, emptyMap())
        assertEquals(first.chapters[0], p.nextChapter)
        assertTrue(p.isUnlocked(first.chapters[0]))
        assertFalse(p.isUnlocked(first.chapters[1]))
        assertFalse(p.complete)
        assertTrue(Stories.isUnlocked(first, emptyMap()))
        assertFalse(Stories.isUnlocked(second, emptyMap()))
    }

    @Test
    fun finishingAChapterOpensTheNextOne() {
        val p = StoryProgress(first, done(first.chapters[0]))
        assertEquals(1, p.doneCount)
        assertEquals(first.chapters[1], p.nextChapter)
        assertTrue(p.isUnlocked(first.chapters[1]))
        assertFalse(p.isUnlocked(first.chapters[2]))
    }

    @Test
    fun finishingEveryChapterCompletesTheStoryAndOpensTheNext() {
        val stars = done(*first.chapters.toTypedArray())
        val p = StoryProgress(first, stars)
        assertTrue(p.complete)
        assertNull(p.nextChapter)
        first.chapters.forEach { assertTrue("replay ${it.id}", p.isUnlocked(it)) }
        assertTrue(Stories.isUnlocked(second, stars))
        assertFalse(Stories.isUnlocked(Stories.all[2], stars))
    }

    @Test
    fun zeroStarsDoesNotCountAsDone() {
        val p = StoryProgress(first, mapOf(first.chapters[0].id to 0))
        assertEquals(0, p.doneCount)
    }

    @Test
    fun aMissionFromAnotherStoryIsNeverUnlockedHere() {
        assertFalse(StoryProgress(first, emptyMap()).isUnlocked(second.chapters[0]))
    }

    @Test
    fun chapterAndStoryAfter() {
        assertEquals(first.chapters[1], Stories.chapterAfter(first.chapters[0]))
        assertNull(Stories.chapterAfter(first.chapters.last()))
        assertEquals(second, Stories.storyAfter(first))
        assertNull(Stories.storyAfter(Stories.all.last()))
    }

    @Test
    fun theLastChapterEarnsTheBalloonParty() {
        val before = done(first.chapters[0], first.chapters[1])
        val after = done(*first.chapters.toTypedArray())
        assertTrue(Stories.earnsParty(first.chapters[2], before, after))
        // Replaying the last chapter of a finished story parties again.
        assertTrue(Stories.earnsParty(first.chapters[2], after, after))
    }

    @Test
    fun earlierChaptersDoNotParty() {
        assertFalse(Stories.earnsParty(first.chapters[0], emptyMap(), done(first.chapters[0])))
        val all = done(*first.chapters.toTypedArray())
        assertFalse("replaying chapter 1 of a done story", Stories.earnsParty(first.chapters[0], all, all))
    }

    @Test
    fun completingAStoryOutOfOrderStillParties() {
        // Played before story mode existed: chapters 2 and 3 done, chapter 1 finished last.
        val before = done(first.chapters[1], first.chapters[2])
        val after = done(*first.chapters.toTypedArray())
        assertTrue(Stories.earnsParty(first.chapters[0], before, after))
    }
}

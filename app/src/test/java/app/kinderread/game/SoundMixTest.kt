package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundMixTest {

    @Test
    fun musicIsSofterDuringGamesThanOnTheMap() {
        val map = SoundMix.musicVolume(MusicMood.CALM, talking = false, musicOn = true)
        val game = SoundMix.musicVolume(MusicMood.PLAY, talking = false, musicOn = true)
        assertTrue(game < map)
        assertTrue(map <= 0.3f) // soft, never loud
    }

    @Test
    fun musicDucksUnderEveryWord() {
        for (mood in MusicMood.entries) {
            val quiet = SoundMix.musicVolume(mood, talking = true, musicOn = true)
            val normal = SoundMix.musicVolume(mood, talking = false, musicOn = true)
            assertTrue(quiet < normal)
            assertTrue(quiet > 0f) // dips, doesn't stop and restart
        }
    }

    @Test
    fun musicSwitchedOffIsSilentEverywhere() {
        for (mood in MusicMood.entries) for (talking in listOf(true, false)) {
            assertEquals(0f, SoundMix.musicVolume(mood, talking, musicOn = false), 0f)
        }
    }

    @Test
    fun aPlaceGetsTenBalloonsAndAPartyTwenty() {
        assertEquals(10, BalloonRun.forPlace(party = false).total)
        assertEquals(20, BalloonRun.forPlace(party = true).total)
    }

    @Test
    fun poppedBalloonsStayPoppedUntilAllAreGone() {
        var run = BalloonRun(3)
        run = run.pop(1).pop(1) // a second tap on the same balloon counts once
        assertEquals(2, run.left)
        assertTrue(run.isPopped(1))
        assertFalse(run.allPopped)
        run = run.pop(0).pop(2)
        assertTrue(run.allPopped)
        assertEquals(run, run.pop(2))
    }

    @Test
    fun unknownBalloonsAreIgnored() {
        val run = BalloonRun(2)
        assertEquals(run, run.pop(-1))
        assertEquals(run, run.pop(2))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aPartyNeedsAtLeastOneBalloon() {
        BalloonRun(0)
    }

    @Test
    fun theBalloonBonusHasExactlyEnoughBalloons() {
        // The bonus round shows PopRun.NEEDED balloons that never come back once popped.
        var run = BalloonRun(PopRun.NEEDED)
        var pop = PopRun()
        repeat(PopRun.NEEDED) { run = run.pop(it); pop = pop.pop() }
        assertTrue(run.allPopped)
        assertTrue(pop.finished)
    }
}

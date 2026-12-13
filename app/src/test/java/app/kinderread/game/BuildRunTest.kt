package app.kinderread.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BuildRunTest {

    private val mission = Missions.build.first()

    @Test
    fun buildMissionsAreBuildKindWithEnoughWords() {
        Missions.build.forEach {
            assertEquals(MissionKind.BUILD, it.kind)
            assertTrue(it.words.size >= BuildRun.ROUNDS)
        }
        Missions.match.forEach { assertEquals(MissionKind.MATCH, it.kind) }
    }

    @Test
    fun tilesHoldTheWordPlusTwoDecoysThatAreNotInIt() {
        repeat(50) { seed ->
            Missions.build.forEach { m ->
                BuildRun.start(m, Random(seed)).rounds.forEach { round ->
                    val letters = round.tiles.map { it.letters }
                    assertEquals(round.slots.size + BuildRun.EXTRA_TILES, letters.size)
                    val decoys = letters.toMutableList().apply { round.slots.forEach { remove(it) } }
                    assertEquals(BuildRun.EXTRA_TILES, decoys.size)
                    decoys.forEach { assertFalse("$it is in ${round.word.text}", it in round.slots) }
                    assertEquals(letters.size, round.tiles.map { it.id }.toSet().size)
                }
            }
        }
    }

    @Test
    fun spellingInOrderCompletesEveryWordWithThreeStars() {
        var run = BuildRun.start(mission, Random(4))
        while (!run.finished) {
            val round = run.current!!
            round.slots.forEach { needed ->
                val tile = round.tiles.first { it.letters == needed && it.id !in run.used }
                assertTrue(run.fits(tile))
                run = run.place(tile)
            }
            assertTrue(run.wordComplete)
            run = run.advance()
        }
        assertEquals(1f, run.progress)
        assertEquals(3, run.stars)
    }

    @Test
    fun wrongTileDoesNotFillAndCountsOncePerSlot() {
        var run = BuildRun.start(mission, Random(5))
        val round = run.current!!
        val wrong = round.tiles.first { it.letters != round.slots[0] }
        assertFalse(run.fits(wrong))
        assertEquals(run, run.place(wrong))
        run = run.tapWrong(wrong).tapWrong(wrong)
        assertEquals(1, run.mistakes)
        assertEquals(0, run.filled)
        val right = round.tiles.first { it.letters == round.slots[0] }
        run = run.place(right)
        assertEquals(1, run.filled)
        assertTrue(run.wrongTaps.isEmpty())
        assertFalse("a placed tile can't be used again", run.fits(right))
    }

    private fun wrongTile(run: BuildRun): Tile {
        val round = run.current!!
        return round.tiles.first { it.letters != round.slots[run.filled] && it.id !in run.used }
    }

    @Test
    fun noHintBeforeFourWrongTaps() {
        var run = BuildRun.start(mission, Random(6))
        repeat(BuildRun.HINT_AFTER - 1) { run = run.tapWrong(wrongTile(run)) }
        assertFalse(run.showHint)
        assertFalse(run.hinted)
        assertNull(run.hintTile)
    }

    @Test
    fun fourWrongTapsShowTheNextRightTile() {
        var run = BuildRun.start(mission, Random(7))
        // Tapping the same wrong tile again still counts towards the hint, but only one star mistake.
        val wrong = wrongTile(run)
        repeat(BuildRun.HINT_AFTER) { run = run.tapWrong(wrong) }
        assertTrue(run.showHint)
        assertEquals(1, run.mistakes)
        val hint = run.hintTile!!
        assertTrue(run.fits(hint))
        assertTrue(run.hinted)
        assertEquals("finishing with a hint earns 1 star", 1, run.stars)
        assertEquals(run.current!!.slots[0], hint.letters)
    }

    @Test
    fun hintFollowsTheNextSlotUntilTheWordIsBuilt() {
        var run = BuildRun.start(mission, Random(8))
        repeat(BuildRun.HINT_AFTER) { run = run.tapWrong(wrongTile(run)) }
        val slots = run.current!!.slots
        slots.indices.forEach { i ->
            val hint = run.hintTile!!
            assertEquals(slots[i], hint.letters)
            run = run.place(hint)
        }
        assertTrue(run.wordComplete)
        assertFalse(run.showHint)
        assertNull(run.hintTile)
    }

    @Test
    fun nextWordStartsWithoutAHint() {
        var run = BuildRun.start(mission, Random(9))
        repeat(BuildRun.HINT_AFTER) { run = run.tapWrong(wrongTile(run)) }
        while (!run.wordComplete) run = run.place(run.hintTile!!)
        run = run.advance()
        assertEquals(0, run.wordWrongTaps)
        assertFalse(run.showHint)
    }

    @Test
    fun rightOrUsedTilesAndFinishedRunsDoNotCountAsWrong() {
        var run = BuildRun.start(mission, Random(10))
        val round = run.current!!
        val right = round.tiles.first { it.letters == round.slots[0] }
        assertEquals(run, run.tapWrong(right))
        run = run.place(right)
        assertEquals(run, run.tapWrong(right))
        val done = BuildRun(mission, rounds = emptyList())
        assertTrue(done.finished)
        assertEquals(done, done.tapWrong(right))
        assertNull(done.hintTile)
    }
}

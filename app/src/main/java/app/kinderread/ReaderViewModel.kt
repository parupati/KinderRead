package app.kinderread

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kinderread.data.Deck
import app.kinderread.data.Decks
import app.kinderread.data.ReadingCard
import app.kinderread.data.phonicsCard
import app.kinderread.game.BonusKind
import app.kinderread.game.BonusLevel
import app.kinderread.game.BuildRun
import app.kinderread.game.CatchRun
import app.kinderread.game.ChallengeLevel
import app.kinderread.game.Level
import app.kinderread.game.LevelMap
import app.kinderread.game.Mission
import app.kinderread.game.MissionKind
import app.kinderread.game.MissionRun
import app.kinderread.game.NumberRun
import app.kinderread.game.PopRun
import app.kinderread.game.ProgressStore
import app.kinderread.game.Pup
import app.kinderread.game.Tile
import app.kinderread.game.TraceRun
import app.kinderread.speech.Speaker
import app.kinderread.speech.SpeechState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Which screen is showing. Kept here so rotation doesn't throw the child out of a level. */
sealed interface Screen {
    /** Rescue HQ: the level map. */
    data object Home : Screen
    data object Practice : Screen
    data object PupHouse : Screen
    data class Briefing(val mission: Mission) : Screen
    data object Playing : Screen
    data object Building : Screen
    data object Tracing : Screen
    data class Bonus(val level: BonusLevel) : Screen
    /** A level is done: stars, balloons, maybe a new pup, and the way to the next level. */
    data class LevelComplete(val level: Level, val stars: Int, val next: Level?, val newPup: Pup?) : Screen
}

/** Survives screen rotation so speech isn't restarted and the chosen deck is kept. */
class ReaderViewModel(app: Application) : AndroidViewModel(app) {

    val decks: List<Deck> = Decks.all
    val levels: List<Level> = LevelMap.levels

    private val speaker = Speaker(app)
    val speech: StateFlow<SpeechState> = speaker.state

    private val progress = ProgressStore(app)

    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _deckIndex = MutableStateFlow(0)
    val deckIndex: StateFlow<Int> = _deckIndex.asStateFlow()

    private val _stars = MutableStateFlow(progress.allStars())
    /** Best stars per level id; 0 means not done yet. */
    val stars: StateFlow<Map<String, Int>> = _stars.asStateFlow()

    private val _run = MutableStateFlow<MissionRun?>(null)
    val run: StateFlow<MissionRun?> = _run.asStateFlow()

    private val _buildRun = MutableStateFlow<BuildRun?>(null)
    val buildRun: StateFlow<BuildRun?> = _buildRun.asStateFlow()

    private val _traceRun = MutableStateFlow<TraceRun?>(null)
    val traceRun: StateFlow<TraceRun?> = _traceRun.asStateFlow()

    private val _numberRun = MutableStateFlow<NumberRun?>(null)
    val numberRun: StateFlow<NumberRun?> = _numberRun.asStateFlow()

    private val _catchRun = MutableStateFlow<CatchRun?>(null)
    val catchRun: StateFlow<CatchRun?> = _catchRun.asStateFlow()

    private val _popRun = MutableStateFlow<PopRun?>(null)
    val popRun: StateFlow<PopRun?> = _popRun.asStateFlow()

    /** True while the "Yes!" cheer plays, before the next question appears. Taps are ignored then. */
    private val _cheering = MutableStateFlow(false)
    val cheering: StateFlow<Boolean> = _cheering.asStateFlow()
    private var cheerJob: Job? = null

    // ---- Navigation ----

    /** Back always returns to the level map; leaving mid-level discards that run. */
    fun goHome() {
        endRun()
        _screen.value = Screen.Home
    }

    fun goBack() = goHome()

    private fun endRun() {
        cheerJob?.cancel()
        _cheering.value = false
        speaker.stop()
        _run.value = null
        _buildRun.value = null
        _traceRun.value = null
        _numberRun.value = null
        _catchRun.value = null
        _popRun.value = null
    }

    fun openPractice() {
        speaker.stop()
        _screen.value = Screen.Practice
    }

    fun openPupHouse() {
        speaker.stop()
        _screen.value = Screen.PupHouse
    }

    /** Opens a level from the map. A locked level stays shut and says kindly what to do. */
    fun openLevel(level: Level) {
        if (!LevelMap.isUnlocked(level, _stars.value)) {
            val current = LevelMap.current(_stars.value)
            speaker.sayText(current?.let { "Play level ${it.number} first! It's the bouncing one." } ?: "Keep going!")
            return
        }
        when (level) {
            is ChallengeLevel -> openMission(level.mission)
            is BonusLevel -> startBonus(level)
        }
    }

    /** Says what to do on the map. */
    fun sayMapHelp() {
        val current = LevelMap.current(_stars.value)
        speaker.sayText(current?.let { "Tap the bouncing level ${it.number} to play!" } ?: "You finished every level! Hooray!")
    }

    fun openMission(mission: Mission) {
        endRun()
        _screen.value = Screen.Briefing(mission)
        speaker.sayText(mission.story)
    }

    /** "Play again" from the level done screen. */
    fun replay(level: Level) = when (level) {
        is ChallengeLevel -> startMission(level.mission)
        is BonusLevel -> startBonus(level)
    }

    // ---- Practice ----

    fun selectDeck(index: Int) {
        if (index !in decks.indices) return
        speaker.stop()
        _deckIndex.value = index
    }

    fun sayWhole(card: ReadingCard) = speaker.sayWhole(card)
    fun sayPart(card: ReadingCard, index: Int) = speaker.sayPart(card, index)
    fun followPart(card: ReadingCard, index: Int) = speaker.followPart(card, index)
    fun soundOut(card: ReadingCard) = speaker.soundOut(card)
    fun stop() = speaker.stop()

    // ---- Reading games ----

    fun startMission(mission: Mission) {
        endRun()
        when (mission.kind) {
            MissionKind.MATCH -> {
                _run.value = MissionRun.start(mission)
                _screen.value = Screen.Playing
            }
            MissionKind.BUILD -> {
                _buildRun.value = BuildRun.start(mission)
                _screen.value = Screen.Building
            }
            MissionKind.TRACE -> {
                _traceRun.value = TraceRun(mission)
                _screen.value = Screen.Tracing
            }
        }
    }

    fun pick(choice: ReadingCard) {
        val run = _run.value ?: return
        if (_cheering.value || run.finished) return
        if (!run.isCorrect(choice)) {
            _run.value = run.pickWrong(choice)
            speaker.sayText("Try again!")
            return
        }
        cheer("Yes! ${choice.text}!", CHEER_MS) {
            val next = run.advance()
            _run.value = next
            if (next.finished) finish(next.mission.id, next.stars)
        }
    }

    /** Tap a letter tile in build-a-word. The right tile flies into the next slot and says its sound. */
    fun tapTile(tile: Tile) {
        val run = _buildRun.value ?: return
        if (_cheering.value || run.finished) return
        val round = run.current ?: return
        if (!run.fits(tile)) {
            if (tile.id !in run.used) {
                val next = run.tapWrong(tile)
                _buildRun.value = next
                // The hint starts on the 4th wrong tap; later wrong taps repeat it.
                if (next.showHint) speaker.sayHint(round.word, next.nextSlot) else speaker.sayText("Try again!")
            }
            return
        }
        val slot = run.nextSlot
        val placed = run.place(tile)
        _buildRun.value = placed
        if (!placed.wordComplete) {
            speaker.sayPart(round.word, slot)
            return
        }
        _cheering.value = true
        speaker.soundOut(round.word)
        cheerJob = viewModelScope.launch {
            delay(BUILD_CHEER_MS)
            val next = placed.advance()
            _buildRun.value = next
            _cheering.value = false
            if (next.finished) finish(next.mission.id, next.stars)
        }
    }

    /** Plays the letter's sound, e.g. "mmm" for m, so the child hears what they're writing. */
    fun sayLetter(letter: String) = speaker.sayPart(phonicsCard(letter, "✏️"), 0)

    /** A celebration balloon popped. */
    fun popBalloon() = speaker.sayText("Pop!")

    /** A pup says hello in the pup house. */
    fun sayLine(text: String) = speaker.sayText(text)

    /** The child traced the current letter well enough: charge up and move on. */
    fun traceDone(accuracy: Float) {
        val run = _traceRun.value ?: return
        if (_cheering.value || run.finished) return
        cheer("Powered up!", CHEER_MS) {
            val next = run.complete(accuracy)
            _traceRun.value = next
            if (next.finished) finish(next.mission.id, next.stars)
        }
    }

    // ---- Bonus rounds ----

    private fun startBonus(level: BonusLevel) {
        endRun()
        _screen.value = Screen.Bonus(level)
        when (level.kind) {
            BonusKind.BALLOONS -> {
                _popRun.value = PopRun()
                speaker.sayText("Bonus round! Pop ${PopRun.NEEDED} balloons!")
            }
            BonusKind.COUNT -> {
                _numberRun.value = NumberRun.counting()
                askNumber(intro = "Bonus round! Count them, then tap the number.")
            }
            BonusKind.ADD -> {
                _numberRun.value = NumberRun.adding()
                askNumber(intro = "Bonus round! Add them up!")
            }
            BonusKind.CATCH -> {
                val run = CatchRun.start(level.stage)
                _catchRun.value = run
                sayCatchTarget(run, intro = "Bonus round! Catch the letters that say")
            }
        }
    }

    /** Reads the counting or adding question aloud. */
    fun askNumber(intro: String? = null) {
        val round = _numberRun.value?.current ?: return
        val question = if (round.adding) "${round.a} plus ${round.b} makes how many?" else "How many?"
        speaker.sayText(listOfNotNull(intro, question).joinToString(" "))
    }

    fun pickNumber(choice: Int) {
        val run = _numberRun.value ?: return
        if (_cheering.value || run.finished) return
        if (!run.isCorrect(choice)) {
            _numberRun.value = run.pickWrong(choice)
            speaker.sayText("Try again!")
            return
        }
        cheer("Yes! $choice!", CHEER_MS) {
            val next = run.advance()
            _numberRun.value = next
            if (next.finished) bonusDone(next.stars) else askNumber()
        }
    }

    fun hearCatchTarget() {
        _catchRun.value?.let { sayCatchTarget(it, intro = "Catch") }
    }

    private fun sayCatchTarget(run: CatchRun, intro: String) =
        speaker.sayThenSound(intro, phonicsCard(run.target, "🧺"), 0)

    /** A falling letter was tapped. Right ones go in the basket; wrong ones just say "Oops". */
    fun catchLetter(letter: String) {
        val run = _catchRun.value ?: return
        if (run.finished) return
        val next = run.tap(letter)
        _catchRun.value = next
        when {
            next.finished -> cheer("You caught them all!", CHEER_MS) { bonusDone(next.stars) }
            letter == run.target -> sayLetter(letter)
            else -> speaker.sayText("Oops! Not that one.")
        }
    }

    fun popBonusBalloon() {
        val run = _popRun.value ?: return
        if (run.finished) return
        val next = run.pop()
        _popRun.value = next
        if (next.finished) cheer("${next.popped}! You popped them all!", CHEER_MS) { bonusDone(next.stars) }
        else speaker.sayText("${next.popped}!")
    }

    private fun bonusDone(stars: Int) {
        val level = (_screen.value as? Screen.Bonus)?.level ?: return
        finish(level.id, stars)
    }

    // ---- Finishing ----

    private fun cheer(line: String, millis: Long, then: () -> Unit) {
        _cheering.value = true
        speaker.sayText(line)
        cheerJob = viewModelScope.launch {
            delay(millis)
            _cheering.value = false
            then()
        }
    }

    private fun finish(levelId: String, stars: Int) {
        val level = LevelMap.byId(levelId) ?: return goHome()
        val before = _stars.value
        progress.record(level.id, stars)
        _stars.value = progress.allStars()
        val newPup = LevelMap.newPup(before, _stars.value)
        _screen.value = Screen.LevelComplete(level, stars, LevelMap.next(level), newPup)
        speaker.sayText(
            newPup?.let { "Level ${level.number} done! ${it.name} moved into the pup house!" }
                ?: "Level ${level.number} done! Great job!",
        )
    }

    override fun onCleared() {
        speaker.shutdown()
    }

    private companion object {
        const val CHEER_MS = 1400L
        /** Long enough for "c… a… t… cat" to play before the next word. */
        const val BUILD_CHEER_MS = 3200L
    }
}

package app.kinderread

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kinderread.data.Deck
import app.kinderread.data.Decks
import app.kinderread.data.ReadingCard
import app.kinderread.data.phonicsCard
import app.kinderread.game.BuildRun
import app.kinderread.game.Mission
import app.kinderread.game.MissionKind
import app.kinderread.game.MissionRun
import app.kinderread.game.Missions
import app.kinderread.game.ProgressStore
import app.kinderread.game.Stories
import app.kinderread.game.Story
import app.kinderread.game.StoryProgress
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

/** Which screen is showing. Kept here so rotation doesn't throw the child out of a mission. */
sealed interface Screen {
    /** Rescue HQ: the story map. */
    data object Home : Screen
    data class StoryPage(val story: Story) : Screen
    data object Practice : Screen
    data class Briefing(val mission: Mission) : Screen
    data object Playing : Screen
    data object Building : Screen
    data object Tracing : Screen
    data object PupHouse : Screen
    /** A chapter is done. [nextChapter] is where "Next" goes, or null at the end of the story. */
    data class Complete(
        val mission: Mission,
        val stars: Int,
        val newBadge: Boolean,
        val nextChapter: Mission? = null,
    ) : Screen
    /** The last chapter of [story] is done: balloon party. */
    data class StoryComplete(val story: Story, val stars: Int, val nextStory: Story?) : Screen
}

/** Survives screen rotation so speech isn't restarted and the chosen deck is kept. */
class ReaderViewModel(app: Application) : AndroidViewModel(app) {

    val decks: List<Deck> = Decks.all
    val missions: List<Mission> = Missions.all

    private val speaker = Speaker(app)
    val speech: StateFlow<SpeechState> = speaker.state

    private val progress = ProgressStore(app)

    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _deckIndex = MutableStateFlow(0)
    val deckIndex: StateFlow<Int> = _deckIndex.asStateFlow()

    private val _stars = MutableStateFlow(progress.allStars())
    /** Best stars per mission id; 0 means no badge yet. */
    val stars: StateFlow<Map<String, Int>> = _stars.asStateFlow()

    val stories: List<Story> = Stories.all

    /** The story the child is playing, so Back from a chapter returns to its story page. */
    private var currentStory: Story? = null

    private val _run = MutableStateFlow<MissionRun?>(null)
    val run: StateFlow<MissionRun?> = _run.asStateFlow()

    private val _buildRun = MutableStateFlow<BuildRun?>(null)
    val buildRun: StateFlow<BuildRun?> = _buildRun.asStateFlow()

    private val _traceRun = MutableStateFlow<TraceRun?>(null)
    val traceRun: StateFlow<TraceRun?> = _traceRun.asStateFlow()

    /** True while the "Yes!" cheer plays, before the next word appears. Picks are ignored then. */
    private val _cheering = MutableStateFlow(false)
    val cheering: StateFlow<Boolean> = _cheering.asStateFlow()
    private var cheerJob: Job? = null

    // ---- Navigation ----

    fun goHome() {
        endRun()
        currentStory = null
        _screen.value = Screen.Home
    }

    /** Back from a chapter goes to its story page; from anywhere else, to Rescue HQ. */
    fun goBack() {
        val story = currentStory
        when (_screen.value) {
            Screen.Home -> Unit
            is Screen.StoryPage, Screen.Practice, Screen.PupHouse, is Screen.StoryComplete -> goHome()
            else -> if (story != null) openStory(story, speakIntro = false) else goHome()
        }
    }

    private fun endRun() {
        cheerJob?.cancel()
        _cheering.value = false
        speaker.stop()
        _run.value = null
        _buildRun.value = null
        _traceRun.value = null
    }

    /** Opens a story page. A locked story stays shut and says why, kindly. */
    fun openStory(story: Story, speakIntro: Boolean = true) {
        if (!Stories.isUnlocked(story, _stars.value)) {
            speaker.sayText("Finish the story before it to open this one!")
            return
        }
        endRun()
        currentStory = story
        _screen.value = Screen.StoryPage(story)
        if (speakIntro) speaker.sayText(story.intro) else speaker.sayText("Pick a chapter!")
    }

    /** Opens a chapter from its story page, if the chapters before it are done. */
    fun openChapter(story: Story, mission: Mission) {
        if (!StoryProgress(story, _stars.value).isUnlocked(mission)) {
            speaker.sayText("Finish the chapter before it first!")
            return
        }
        openMission(mission)
    }

    fun hearStoryIntro(story: Story) = speaker.sayText(story.intro)

    fun openPractice() {
        speaker.stop()
        _screen.value = Screen.Practice
    }

    fun openPupHouse() {
        speaker.stop()
        _screen.value = Screen.PupHouse
    }

    fun openMission(mission: Mission) {
        endRun()
        currentStory = Stories.storyOf(mission)
        _screen.value = Screen.Briefing(mission)
        speaker.sayText(mission.story)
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

    // ---- Missions ----

    fun startMission(mission: Mission) {
        speaker.stop()
        cheerJob?.cancel()
        _cheering.value = false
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
        _cheering.value = true
        speaker.sayText("Yes! ${choice.text}!")
        cheerJob = viewModelScope.launch {
            delay(CHEER_MS)
            val next = run.advance()
            _run.value = next
            _cheering.value = false
            if (next.finished) finish(next.mission, next.stars)
        }
    }

    /** Tap a letter tile in a fix-it mission. The right tile flies into the next slot and says its sound. */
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
            if (next.finished) finish(next.mission, next.stars)
        }
    }

    /** Plays the letter's sound, e.g. "mmm" for m, so the child hears what they're writing. */
    fun sayLetter(letter: String) = speaker.sayPart(phonicsCard(letter, "✏️"), 0)

    /** A balloon popped at the story party. */
    fun popBalloon() = speaker.sayText("Pop!")

    /** A pup says hello in the pup house. */
    fun sayLine(text: String) = speaker.sayText(text)

    /** The child traced the current letter well enough: charge up and move on. */
    fun traceDone(accuracy: Float) {
        val run = _traceRun.value ?: return
        if (_cheering.value || run.finished) return
        _cheering.value = true
        speaker.sayText("Powered up!")
        cheerJob = viewModelScope.launch {
            delay(CHEER_MS)
            val next = run.complete(accuracy)
            _traceRun.value = next
            _cheering.value = false
            if (next.finished) finish(next.mission, next.stars)
        }
    }

    private fun finish(mission: Mission, stars: Int) {
        val before = _stars.value[mission.id] ?: 0
        val starsBefore = _stars.value
        progress.record(mission.id, stars)
        _stars.value = progress.allStars()
        val story = Stories.storyOf(mission)
        if (story != null && Stories.earnsParty(mission, starsBefore, _stars.value)) {
            _screen.value = Screen.StoryComplete(story, stars, Stories.storyAfter(story))
            speaker.sayText(story.ending)
            return
        }
        val next = story?.let { StoryProgress(it, _stars.value).nextChapter } ?: Stories.chapterAfter(mission)
        _screen.value = Screen.Complete(mission, stars, newBadge = before == 0, nextChapter = next)
        speaker.sayText("Chapter done! You helped ${mission.pup} save the day!")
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

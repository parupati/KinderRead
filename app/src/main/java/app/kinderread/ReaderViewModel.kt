package app.kinderread

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kinderread.data.Deck
import app.kinderread.data.Decks
import app.kinderread.data.ReadingCard
import app.kinderread.game.Mission
import app.kinderread.game.MissionRun
import app.kinderread.game.Missions
import app.kinderread.game.ProgressStore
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
    data object Home : Screen
    data object Practice : Screen
    data class Briefing(val mission: Mission) : Screen
    data object Playing : Screen
    data class Complete(val run: MissionRun, val newBadge: Boolean) : Screen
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

    private val _run = MutableStateFlow<MissionRun?>(null)
    val run: StateFlow<MissionRun?> = _run.asStateFlow()

    /** True while the "Yes!" cheer plays, before the next word appears. Picks are ignored then. */
    private val _cheering = MutableStateFlow(false)
    val cheering: StateFlow<Boolean> = _cheering.asStateFlow()
    private var cheerJob: Job? = null

    // ---- Navigation ----

    fun goHome() {
        cheerJob?.cancel()
        _cheering.value = false
        speaker.stop()
        _run.value = null
        _screen.value = Screen.Home
    }

    fun openPractice() {
        speaker.stop()
        _screen.value = Screen.Practice
    }

    fun openMission(mission: Mission) {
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
        _run.value = MissionRun.start(mission)
        _cheering.value = false
        _screen.value = Screen.Playing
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
            if (next.finished) finish(next)
        }
    }

    private fun finish(run: MissionRun) {
        val before = _stars.value[run.mission.id] ?: 0
        progress.record(run.mission.id, run.stars)
        _stars.value = progress.allStars()
        _screen.value = Screen.Complete(run, newBadge = before == 0)
        speaker.sayText("Mission complete! You helped ${run.mission.pup} save the day!")
    }

    override fun onCleared() {
        speaker.shutdown()
    }

    private companion object {
        const val CHEER_MS = 1400L
    }
}

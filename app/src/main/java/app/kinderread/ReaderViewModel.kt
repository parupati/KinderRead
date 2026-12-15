package app.kinderread

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kinderread.data.CardKind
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
import app.kinderread.game.Mission
import app.kinderread.game.MusicMood
import app.kinderread.game.MissionKind
import app.kinderread.game.MissionRun
import app.kinderread.game.NumberRun
import app.kinderread.game.PopRun
import app.kinderread.game.ProgressStore
import app.kinderread.game.PupHouse
import app.kinderread.game.QuizRun
import app.kinderread.game.SoundMix
import app.kinderread.game.Crew
import app.kinderread.game.Pup
import app.kinderread.game.Tile
import app.kinderread.game.TownMap
import app.kinderread.game.TraceRun
import app.kinderread.speech.Sounds
import app.kinderread.speech.Speaker
import app.kinderread.speech.SpeechState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Which screen is showing. Kept here so rotation doesn't throw the child out of a place. */
sealed interface Screen {
    /** "Who will help today?" The first screen until a pup is picked. */
    data object PickPup : Screen
    /**
     * The town map, showing neighbourhood [hood]. With [autoGo] the pup drives on to the next
     * place by itself ("Next stop" from the place done screen).
     */
    data class Map(val hood: Int, val autoGo: Boolean = false) : Screen
    data object TownBook : Screen
    data object Practice : Screen
    data object PupHouse : Screen
    data class Briefing(val level: ChallengeLevel, val mission: Mission) : Screen
    data object Playing : Screen
    data object Building : Screen
    data object Tracing : Screen
    /** The question game (`game/Quiz.kt`). */
    data object Quizzing : Screen
    data class Bonus(val level: BonusLevel) : Screen
    /** A place is done: stars, balloons, and the way to the next place. */
    data class LevelComplete(val level: Level, val stars: Int, val next: Level?) : Screen
}

/** Survives screen rotation so speech isn't restarted and the chosen deck is kept. */
class ReaderViewModel(app: Application) : AndroidViewModel(app) {

    val decks: List<Deck> = Decks.all
    val levels: List<Level> = TownMap.levels

    private val speaker = Speaker(app)
    val speech: StateFlow<SpeechState> = speaker.state

    private val progress = ProgressStore(app)

    private val sounds = Sounds(app)

    private val _musicOn = MutableStateFlow(progress.musicOn())
    /** The grown-up music switch in the town book. */
    val musicOn: StateFlow<Boolean> = _musicOn.asStateFlow()

    /** True while the success tune plays, so the music dips under it. */
    private val _tunePlaying = MutableStateFlow(false)
    private var successJob: Job? = null

    private val _pup = MutableStateFlow(progress.pup())
    /** The pup the child plays as, or null before one is picked. */
    val pup: StateFlow<Pup?> = _pup.asStateFlow()

    /** The pup shown big on the picker; saved only when the child taps "Let's go!". */
    private val _pickerPup = MutableStateFlow(progress.pup() ?: Crew.all.first())
    val pickerPup: StateFlow<Pup> = _pickerPup.asStateFlow()

    private val _deckIndex = MutableStateFlow(0)
    val deckIndex: StateFlow<Int> = _deckIndex.asStateFlow()

    private val _stars = MutableStateFlow(progress.allStars())
    /** Best stars per place id; 0 means not done yet. */
    val stars: StateFlow<Map<String, Int>> = _stars.asStateFlow()

    private val _screen = MutableStateFlow<Screen>(
        if (_pup.value == null) Screen.PickPup else Screen.Map(TownMap.currentHood(_stars.value)),
    )
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _run = MutableStateFlow<MissionRun?>(null)
    val run: StateFlow<MissionRun?> = _run.asStateFlow()

    private val _buildRun = MutableStateFlow<BuildRun?>(null)
    val buildRun: StateFlow<BuildRun?> = _buildRun.asStateFlow()

    private val _traceRun = MutableStateFlow<TraceRun?>(null)
    val traceRun: StateFlow<TraceRun?> = _traceRun.asStateFlow()

    private val _quizRun = MutableStateFlow<QuizRun?>(null)
    val quizRun: StateFlow<QuizRun?> = _quizRun.asStateFlow()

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

    init {
        // The music follows the screen, dips under every word and tune, and obeys the switch.
        viewModelScope.launch {
            combine(_screen, speaker.state.map { it.talking }.distinctUntilChanged(), _tunePlaying, _musicOn) {
                    screen, talking, tune, on ->
                SoundMix.musicVolume(moodOf(screen), talking || tune, on)
            }.distinctUntilChanged().collect(sounds::setMusicVolume)
        }
    }

    private fun moodOf(screen: Screen): MusicMood = when (screen) {
        Screen.Playing, Screen.Building, Screen.Tracing, Screen.Quizzing, Screen.Practice, is Screen.Bonus -> MusicMood.PLAY
        else -> MusicMood.CALM
    }

    // ---- Navigation ----

    /** Back returns to the town map from anywhere; leaving mid-game discards that run. */
    fun goHome() {
        endRun()
        if (_pup.value == null) {
            _screen.value = Screen.PickPup
            return
        }
        _screen.value = Screen.Map(TownMap.currentHood(_stars.value))
    }

    fun goBack() = goHome()

    private fun endRun() {
        cheerJob?.cancel()
        successJob?.cancel()
        _tunePlaying.value = false
        _cheering.value = false
        speaker.stop()
        _run.value = null
        _buildRun.value = null
        _traceRun.value = null
        _quizRun.value = null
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

    fun openTownBook() {
        speaker.stop()
        _screen.value = Screen.TownBook
        sayBookHelp()
    }

    fun sayBookHelp() {
        val total = PupHouse.totalStars(_stars.value)
        speaker.sayText("Your town book! You have $total stars. Tap a neighbourhood to see its map.")
    }

    // ---- Pick your pup ----

    fun openPicker() {
        endRun()
        _pickerPup.value = _pup.value ?: Crew.all.first()
        _screen.value = Screen.PickPup
        sayPickerHelp()
    }

    fun sayPickerHelp() = speaker.sayText("Who will help today? Tap a pup!")

    /** Shows [pup] big on the picker and plays its hello line. */
    fun previewPup(pup: Pup) {
        if (pup !in Crew.all) return
        _pickerPup.value = pup
        speaker.sayText(pup.hello)
    }

    /** "Let's go!" on the picker: saves the pup and opens the map. */
    fun confirmPup() {
        val pup = _pickerPup.value
        progress.savePup(pup)
        _pup.value = pup
        val hood = TownMap.currentHood(_stars.value)
        _screen.value = Screen.Map(hood)
    }

    // ---- Town map ----

    /** Shows another neighbourhood's map, if it is open. */
    fun showHood(hood: Int) {
        if (!TownMap.isHoodOpen(hood, _stars.value)) {
            speaker.sayText("That part of town isn't open yet. Keep helping!")
            return
        }
        speaker.stop()
        _screen.value = Screen.Map(hood)
    }

    /** Says where we are and what to do on the map. */
    fun sayMapHelp(hood: Int) {
        val name = TownMap.hoods.getOrNull(hood)?.name ?: return
        val next = TownMap.nextIn(hood, _stars.value)
        speaker.sayText(
            when {
                next is ChallengeLevel -> "$name! The ${next.place.friend.name} at the ${next.place.name.lowercase()} needs help. Tap Go!"
                next is BonusLevel -> "$name! Tap Go for the ${next.place.name.lowercase()}!"
                TownMap.current(_stars.value) == null -> "You helped everyone in town! Tap any place to play again."
                else -> "$name! Tap Go to visit the next part of town!"
            },
        )
    }

    /** The child tapped a place on the map. Returns true if the pup should drive there first. */
    fun tapPlace(level: Level): Boolean {
        val stars = _stars.value
        return when {
            TownMap.isDone(level, stars) -> { openLevel(level); false }
            TownMap.isUnlocked(level, stars) -> { sayTravel(level); true }
            else -> {
                val next = TownMap.current(stars)
                speaker.sayText(
                    if (next is ChallengeLevel) "Let's help the ${next.place.friend.name} first!" else "Let's go to the next place first!",
                )
                false
            }
        }
    }

    /** Go was tapped: say where the pup is driving. */
    fun sayTravel(level: Level) {
        speaker.sayText(if (level is BonusLevel) "Party time! Let's go!" else "Let's go to the ${level.place.name.lowercase()}!")
    }

    /** The pup drove to [level]: open it. */
    fun arrive(level: Level) = openLevel(level)

    /** Opens a place. A place that isn't open yet stays shut and says kindly what to do. */
    fun openLevel(level: Level) {
        if (!TownMap.isUnlocked(level, _stars.value)) {
            tapPlace(level)
            return
        }
        when (level) {
            is ChallengeLevel -> openMission(level)
            is BonusLevel -> startBonus(level)
        }
    }

    private fun openMission(level: ChallengeLevel) {
        val pup = _pup.value ?: Crew.all.first()
        val mission = TownMap.missionFor(level, pup)
        endRun()
        _screen.value = Screen.Briefing(level, mission)
        speaker.sayText(mission.story)
    }

    /** Hear the briefing story again. */
    fun sayStory(mission: Mission) = speaker.sayText(mission.story)

    /** "Play again" from the place done screen. */
    fun replay(level: Level) = when (level) {
        is ChallengeLevel -> startMission(TownMap.missionFor(level, _pup.value ?: Crew.all.first()))
        is BonusLevel -> startBonus(level)
    }

    /** "Next stop" from the place done screen: back to the map, where the pup drives on by itself. */
    fun nextStop(next: Level) {
        endRun()
        _screen.value = Screen.Map(next.hood, autoGo = true)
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
            MissionKind.QUIZ -> {
                val topic = mission.quiz ?: return goHome()
                _quizRun.value = QuizRun.start(mission.id, topic, mission.rounds, title = mission.title)
                _screen.value = Screen.Quizzing
                askQuiz()
            }
        }
    }

    // ---- The question game ----

    /** Reads the current question aloud; for first sounds the letter's recorded sound ends it. */
    fun askQuiz() {
        val round = _quizRun.value?.current ?: return
        val sound = round.sound
        if (sound != null) speaker.sayThenSound(round.say, phonicsCard(sound, "🔤"), 0) else speaker.sayText(round.say)
    }

    /** Says a word on its own, e.g. the sight word to find. */
    fun sayWord(word: String) = speaker.sayText(word)

    fun pickAnswer(index: Int) {
        val run = _quizRun.value ?: return
        if (_cheering.value || run.finished) return
        val round = run.current ?: return
        if (index !in round.choices.indices) return
        if (!run.isCorrect(index)) {
            _quizRun.value = run.pickWrong(index)
            val sound = round.sound
            when {
                sound != null -> speaker.sayThenSound("Try again! Which one starts with", phonicsCard(sound, "🔤"), 0)
                round.readOnMiss != null -> speaker.sayText("Try again! ${round.readOnMiss}")
                else -> speaker.sayText("Try again!")
            }
            return
        }
        cheer("Yes! ${round.right.name}!", CHEER_MS) {
            val next = run.advance()
            _quizRun.value = next
            if (next.finished) finish(next.id, next.stars) else askQuiz()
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
        // A sentence takes longer to read back than a word.
        val wait = if (round.word.kind == CardKind.SENTENCE) BUILD_CHEER_MS + SENTENCE_WORD_MS * round.slots.size else BUILD_CHEER_MS
        cheerJob = viewModelScope.launch {
            delay(wait)
            val next = placed.advance()
            _buildRun.value = next
            _cheering.value = false
            if (next.finished) finish(next.mission.id, next.stars)
        }
    }

    /** Plays the letter's sound, e.g. "mmm" for m, so the child hears what they're writing. Numbers are said by name. */
    fun sayLetter(letter: String) =
        if (letter.isNotEmpty() && letter.all(Char::isDigit)) speaker.sayText(letter)
        else speaker.sayPart(phonicsCard(letter, "✏️"), 0)

    /** A celebration balloon popped. */
    fun popBalloon() = sounds.pop()

    /** The last celebration balloon popped. */
    fun allPopped() = speaker.sayText("All popped!")

    // ---- Sound and the app's lifecycle ----

    /** The grown-up music switch in the town book. Saved, so it stays off after a restart. */
    fun setMusicOn(on: Boolean) {
        progress.saveMusicOn(on)
        _musicOn.value = on
    }

    /** The app is on screen again: the music carries on. */
    fun appShown() = sounds.appShown()

    /** The app went to the background: no talking, no music. */
    fun appHidden() {
        speaker.stop()
        sounds.appHidden()
    }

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
        sounds.pop()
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
        val level = TownMap.byId(levelId) ?: return goHome()
        progress.record(level.id, stars)
        _stars.value = progress.allStars()
        val next = TownMap.next(level)
        val done = Screen.LevelComplete(level, stars, next)
        _screen.value = done
        val line = when {
            level is ChallengeLevel -> "Hooray! You helped the ${level.place.friend.name}!"
            next != null -> "What a party! ${TownMap.hoods[next.hood].name} is open!"
            else -> "What a party! You helped everyone in town!"
        }
        // The success tune first, then the cheer once its run of notes has played.
        speaker.stop()
        sounds.success()
        successJob?.cancel()
        _tunePlaying.value = true
        successJob = viewModelScope.launch {
            delay(SUCCESS_LEAD_MS)
            if (_screen.value == done) speaker.sayText(line)
            delay(SUCCESS_TUNE_MS - SUCCESS_LEAD_MS)
            _tunePlaying.value = false
        }
    }

    override fun onCleared() {
        speaker.shutdown()
        sounds.release()
    }

    private companion object {
        const val CHEER_MS = 1400L
        /** The success tune's notes run for about a second before its bells ring out. */
        const val SUCCESS_LEAD_MS = 1100L
        const val SUCCESS_TUNE_MS = 3600L
        /** Long enough for "c… a… t… cat" to play before the next word. */
        const val BUILD_CHEER_MS = 3200L
        const val SENTENCE_WORD_MS = 700L
    }
}

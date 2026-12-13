package app.kinderread.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import app.kinderread.data.CardKind
import app.kinderread.data.Part
import app.kinderread.data.ReadingCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/** What part of the card is lit up while it is being spoken. */
sealed interface Highlight {
    data object None : Highlight
    data class PartAt(val index: Int) : Highlight
    data object Whole : Highlight
}

enum class SpeakerStatus { LOADING, READY, NEEDS_VOICE_DATA, UNAVAILABLE }

data class SpeechState(
    val status: SpeakerStatus = SpeakerStatus.LOADING,
    val highlight: Highlight = Highlight.None,
    /** True from a request until its last word or sound has played (the music ducks under it). */
    val talking: Boolean = false,
)

/**
 * Wraps Android's built-in TextToSpeech (works offline once a voice is installed).
 * Every request gets a new "generation" so callbacks from an interrupted request
 * can never light up the wrong letter.
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val generation = AtomicInteger(0)
    private val _state = MutableStateFlow(SpeechState())
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    @Volatile private var plan: Map<String, Highlight> = emptyMap()
    private val followCount = AtomicInteger(0)
    @Volatile private var lastId: String? = null
    @Volatile private var loadedClips: Set<String> = emptySet()

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) {
            plan[utteranceId]?.let { setHighlight(it) }
        }

        override fun onDone(utteranceId: String) {
            if (utteranceId == lastId) quiet()
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) {
            Log.w(TAG, "Speech failed for $utteranceId")
            if (utteranceId == lastId) quiet() else setHighlight(Highlight.None)
        }

        override fun onStop(utteranceId: String, interrupted: Boolean) {
            // A new request flushes the old one; only the newest request's end means "quiet".
            if (utteranceId == lastId) quiet() else setHighlight(Highlight.None)
        }
    }

    private val appContext = context.applicationContext
    private val tts = TextToSpeech(appContext, this)

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            Log.e(TAG, "TextToSpeech init failed: $status")
            _state.update { it.copy(status = SpeakerStatus.UNAVAILABLE) }
            return
        }
        val langResult = tts.setLanguage(Locale.US)
        val ready = langResult != TextToSpeech.LANG_MISSING_DATA &&
            langResult != TextToSpeech.LANG_NOT_SUPPORTED
        tts.setSpeechRate(SPEECH_RATE)
        tts.setOnUtteranceProgressListener(listener)
        loadClips()
        _state.update {
            it.copy(status = if (ready) SpeakerStatus.READY else SpeakerStatus.NEEDS_VOICE_DATA)
        }
    }

    /** Say the whole word or sentence once. */
    fun sayWhole(card: ReadingCard) = speak(listOf(Step.Say(card.text, Highlight.Whole)))

    /** Say a line that isn't on a card, such as a mission story or a cheer. */
    fun sayText(text: String) = speak(listOf(Step.Say(text, Highlight.None)))

    /** Say one letter group / word of the card. */
    fun sayPart(card: ReadingCard, index: Int) {
        val part = card.parts.getOrNull(index) ?: return
        speak(listOf(say(part, Highlight.PartAt(index))))
    }

    /** A gentle hint in the spelling game: "Here's a hint! Find…" then the next letter's sound. */
    fun sayHint(card: ReadingCard, index: Int) = sayThenSound("Here's a hint! Find", card, index)

    /** Says [text], then plays one letter group's sound, e.g. "Catch the letters that say" + "mmm". */
    fun sayThenSound(text: String, card: ReadingCard, index: Int) {
        val part = card.parts.getOrNull(index) ?: return
        speak(listOf(Step.Say(text, Highlight.None), say(part, Highlight.PartAt(index))))
    }

    /**
     * Queue one word after whatever is already playing, without cutting it off.
     * Used while the child slides a finger along a sentence: the first word goes
     * through [sayPart] (which interrupts), every next word under the finger comes here,
     * so each word is heard in full and the sentence sounds natural.
     */
    fun followPart(card: ReadingCard, index: Int) {
        if (_state.value.status != SpeakerStatus.READY) return
        val part = card.parts.getOrNull(index) ?: return
        val id = "g${generation.get()}-f${followCount.incrementAndGet()}"
        plan = plan + (id to Highlight.PartAt(index))
        lastId = id
        setTalking()
        tts.speak(part.spoken, TextToSpeech.QUEUE_ADD, null, id)
    }

    /** Sound it out: each part with a pause, then the whole thing ("c… a… t… cat"). */
    fun soundOut(card: ReadingCard) {
        val gap = if (card.kind == CardKind.SENTENCE) WORD_GAP_MS else SOUND_GAP_MS
        val steps = card.parts.flatMapIndexed { i, part ->
            listOf(say(part, Highlight.PartAt(i)), Step.Pause(gap))
        } + Step.Pause(BEFORE_WHOLE_MS) + Step.Say(card.text, Highlight.Whole)
        speak(steps)
    }

    fun stop() {
        generation.incrementAndGet()
        tts.stop()
        quiet()
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }

    private fun speak(steps: List<Step>) {
        if (_state.value.status != SpeakerStatus.READY) return
        val gen = generation.incrementAndGet()
        val ids = steps.indices.map { "g$gen-$it" }
        plan = steps.zip(ids)
            .mapNotNull { (step, id) -> (step as? Step.Say)?.let { id to it.highlight } }
            .toMap()
        lastId = ids.last()
        setTalking()

        steps.zip(ids).forEachIndexed { i, (step, id) ->
            val mode = if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            when (step) {
                is Step.Say -> if (step.clip != null) {
                    tts.playEarcon(earconName(step.clip), mode, null, id)
                } else {
                    tts.speak(step.text, mode, null, id)
                }
                is Step.Pause -> tts.playSilentUtterance(step.millis, mode, id)
            }
        }
    }

    /**
     * Registers the recorded letter sounds with the speech engine, so they play in the same
     * queue as speech and report start/done like any other utterance.
     */
    private fun loadClips() {
        loadedClips = PhonicsClips.byKey.filter { (key, resId) ->
            tts.addEarcon(earconName(key), appContext.packageName, resId) == TextToSpeech.SUCCESS
        }.keys
        if (loadedClips.size < PhonicsClips.byKey.size) {
            Log.w(TAG, "Only ${loadedClips.size} of ${PhonicsClips.byKey.size} phonics clips loaded")
        }
    }

    /** Play the part's recorded sound when there is one, otherwise speak its text. */
    private fun say(part: Part, highlight: Highlight) =
        Step.Say(part.spoken, highlight, clip = part.clip?.takeIf { it in loadedClips })

    private fun earconName(key: String) = "[phonics_$key]"

    private fun setHighlight(h: Highlight) {
        mainHandler.post { _state.update { it.copy(highlight = h) } }
    }

    private fun setTalking() {
        mainHandler.post { _state.update { it.copy(talking = true) } }
    }

    /** Nothing is playing any more: clear the highlight and let the music back up. */
    private fun quiet() {
        mainHandler.post { _state.update { it.copy(highlight = Highlight.None, talking = false) } }
    }

    private sealed interface Step {
        data class Say(val text: String, val highlight: Highlight, val clip: String? = null) : Step
        data class Pause(val millis: Long) : Step
    }

    private companion object {
        const val TAG = "Speaker"
        const val SPEECH_RATE = 0.75f
        const val SOUND_GAP_MS = 350L
        const val WORD_GAP_MS = 250L
        const val BEFORE_WHOLE_MS = 500L
    }
}

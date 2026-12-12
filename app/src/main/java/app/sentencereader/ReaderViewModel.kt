package app.sentencereader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import app.sentencereader.data.Deck
import app.sentencereader.data.Decks
import app.sentencereader.data.ReadingCard
import app.sentencereader.speech.Speaker
import app.sentencereader.speech.SpeechState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Survives screen rotation so speech isn't restarted and the chosen deck is kept. */
class ReaderViewModel(app: Application) : AndroidViewModel(app) {

    val decks: List<Deck> = Decks.all

    private val speaker = Speaker(app)
    val speech: StateFlow<SpeechState> = speaker.state

    private val _deckIndex = MutableStateFlow(0)
    val deckIndex: StateFlow<Int> = _deckIndex.asStateFlow()

    fun selectDeck(index: Int) {
        if (index !in decks.indices) return
        speaker.stop()
        _deckIndex.value = index
    }

    fun sayWhole(card: ReadingCard) = speaker.sayWhole(card)
    fun sayPart(card: ReadingCard, index: Int) = speaker.sayPart(card, index)
    fun soundOut(card: ReadingCard) = speaker.soundOut(card)
    fun stop() = speaker.stop()

    override fun onCleared() {
        speaker.shutdown()
    }
}

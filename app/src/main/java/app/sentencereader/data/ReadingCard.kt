package app.sentencereader.data

/**
 * One tappable piece of a card.
 * [display] is what the child sees; [spoken] is what the speech engine is asked to say.
 * For phonics cards a part is a letter group ("sh"), for sentences it is a whole word.
 */
data class Part(val display: String, val spoken: String, val isVowel: Boolean = false)

enum class CardKind { PHONICS, SIGHT_WORD, SENTENCE }

data class ReadingCard(
    val text: String,
    val picture: String,
    val kind: CardKind,
    val parts: List<Part>,
)

data class Deck(val title: String, val emoji: String, val cards: List<ReadingCard>)

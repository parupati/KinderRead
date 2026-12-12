package app.kinderread.data

private val PUNCTUATION = Regex("[^\\p{L}\\p{N}']")

/** "c-a-t" → a card whose parts are sounded out c / a / t. */
fun phonicsCard(spelled: String, picture: String): ReadingCard {
    val graphemes = spelled.split("-").map { it.trim() }.filter { it.isNotEmpty() }
    require(graphemes.isNotEmpty()) { "Phonics card needs at least one letter: '$spelled'" }
    return ReadingCard(
        text = graphemes.joinToString(""),
        picture = picture,
        kind = CardKind.PHONICS,
        parts = graphemes.map { Part(it, Phonics.soundOf(it), Phonics.isVowel(it), Phonics.clipOf(it)) },
    )
}

/** Sight words are learned by shape, so tapping a letter says its name: t-h-e. */
fun sightWordCard(word: String, picture: String): ReadingCard {
    val clean = word.trim()
    require(clean.isNotEmpty()) { "Sight word must not be blank" }
    return ReadingCard(
        text = clean,
        picture = picture,
        kind = CardKind.SIGHT_WORD,
        parts = clean.map { Part(it.toString(), it.toString(), Phonics.isVowel(it.toString())) },
    )
}

/** Each word of the sentence is a part, so the child can tap any word to hear it. */
fun sentenceCard(sentence: String, picture: String): ReadingCard {
    val words = sentence.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    require(words.isNotEmpty()) { "Sentence must not be blank" }
    return ReadingCard(
        text = words.joinToString(" "),
        picture = picture,
        kind = CardKind.SENTENCE,
        parts = words.map { Part(it, it.replace(PUNCTUATION, "")) },
    )
}

package app.kinderread.data

import app.kinderread.game.QuizContent

/**
 * Built-in word lists, ordered roughly the way early readers learn:
 * short-vowel CVC words → digraphs → sight words → little sentences.
 * To add words, add a line here; "-" separates the sounds of a phonics word.
 */
object Decks {

    private val shortA = Deck(
        "Short a", "🐱", listOf(
            phonicsCard("c-a-t", "🐱"), phonicsCard("b-a-t", "🦇"), phonicsCard("h-a-t", "👒"),
            phonicsCard("m-a-p", "🗺️"), phonicsCard("v-a-n", "🚐"), phonicsCard("j-a-m", "🍓"),
            phonicsCard("b-a-g", "👜"), phonicsCard("r-a-t", "🐀"),
        ),
    )

    private val shortI = Deck(
        "Short i", "🐷", listOf(
            phonicsCard("p-i-g", "🐷"), phonicsCard("p-i-n", "📌"), phonicsCard("l-i-p", "👄"),
            phonicsCard("s-i-t", "🪑"), phonicsCard("w-i-g", "💇"), phonicsCard("b-i-b", "👶"),
            phonicsCard("k-i-d", "🧒"), phonicsCard("s-i-x", "6️⃣"),
        ),
    )

    private val shortO = Deck(
        "Short o", "🐶", listOf(
            phonicsCard("d-o-g", "🐶"), phonicsCard("p-o-t", "🍲"), phonicsCard("f-o-x", "🦊"),
            phonicsCard("b-o-x", "📦"), phonicsCard("t-o-p", "🔝"), phonicsCard("m-o-p", "🧹"),
            phonicsCard("l-o-g", "🪵"), phonicsCard("h-o-t", "🔥"),
        ),
    )

    private val shortUE = Deck(
        "Short u & e", "☀️", listOf(
            phonicsCard("s-u-n", "☀️"), phonicsCard("b-u-s", "🚌"), phonicsCard("c-u-p", "🥤"),
            phonicsCard("b-u-g", "🐛"), phonicsCard("b-e-d", "🛏️"), phonicsCard("h-e-n", "🐔"),
            phonicsCard("n-e-t", "🥅"), phonicsCard("t-e-n", "🔟"),
        ),
    )

    private val teams = Deck(
        "sh ch th ee", "🚢", listOf(
            phonicsCard("sh-i-p", "🚢"), phonicsCard("f-i-sh", "🐟"), phonicsCard("ch-i-p", "🍟"),
            phonicsCard("th-i-n", "📏"), phonicsCard("b-a-th", "🛁"), phonicsCard("d-u-ck", "🦆"),
            phonicsCard("b-ee", "🐝"), phonicsCard("f-ee-t", "🦶"), phonicsCard("m-oo-n", "🌙"),
        ),
    )

    private val sight = Deck(
        "Sight words", "👀", listOf(
            sightWordCard("the", "👉"), sightWordCard("I", "🙋"), sightWordCard("a", "☝️"),
            sightWordCard("and", "➕"), sightWordCard("is", "✅"), sightWordCard("you", "🫵"),
            sightWordCard("we", "👫"), sightWordCard("see", "👀"), sightWordCard("go", "🏃"),
            sightWordCard("my", "🙂"),
        ),
    )

    private val sentences = Deck(
        "Sentences", "📖", listOf(
            sentenceCard("I see a cat.", "🐱"), sentenceCard("The dog is hot.", "🐶"),
            sentenceCard("A pig can sit.", "🐷"), sentenceCard("I am in the bus.", "🚌"),
            sentenceCard("The sun is up.", "☀️"), sentenceCard("We go to bed.", "🛏️"),
            sentenceCard("A fish can swim.", "🐟"), sentenceCard("My hat is red.", "👒"),
        ),
    )

    /** Sight word sets 2 to 5 of the town (G-8); set 1 is mostly the deck above. */
    private val moreSight = Deck(
        "More sight words", "🔎",
        QuizContent.SIGHT_SETS.drop(1).flatten().map { sightWordCard(it, "👀") },
    )

    /** The read-and-pick sentences of the town (G-9). */
    private val moreSentences = Deck(
        "More sentences", "📚",
        QuizContent.READ_PICK.map { sentenceCard(it.text, it.right.emoji) },
    )

    val all: List<Deck> = listOf(shortA, shortI, shortO, shortUE, teams, sight, sentences, moreSight, moreSentences)
}

package app.kinderread.game

import app.kinderread.data.Decks
import app.kinderread.data.ReadingCard

/**
 * One rescue mission: a pup from our own Rescue Crew, a little story, and the words the
 * child reads to finish it. Each mission practises one deck.
 */
data class Mission(
    val id: String,
    val pup: String,
    val pupEmoji: String,
    val vehicle: String,
    val title: String,
    val story: String,
    val victim: String,
    val goal: String,
    val badge: String,
    val words: List<ReadingCard>,
)

object Missions {

    /** Words whose picture a child can't guess from the emoji alone. They stay in Practice. */
    private val HARD_TO_PICTURE = setOf("top", "thin", "sit", "kid", "bib")

    private fun wordsOf(deckTitle: String): List<ReadingCard> =
        Decks.all.first { it.title == deckTitle }.cards.filterNot { it.text in HARD_TO_PICTURE }

    val all: List<Mission> = listOf(
        Mission(
            id = "kitten-tree", pup = "Bolt", pupEmoji = "🐕", vehicle = "🚒",
            title = "Kitten in a tree",
            story = "Oh no! A kitten is stuck up a tall tree. Read the words to help Bolt race the fire truck there!",
            victim = "🐱", goal = "🌳", badge = "🧯", words = wordsOf("Short a"),
        ),
        Mission(
            id = "piglets-loose", pup = "Pepper", pupEmoji = "🐩", vehicle = "🚜",
            title = "Piglets on the loose",
            story = "The piglets ran out of the farm! Read the words to help Pepper drive the tractor and bring them home.",
            victim = "🐷", goal = "🏡", badge = "🌾", words = wordsOf("Short i"),
        ),
        Mission(
            id = "fox-log", pup = "Tank", pupEmoji = "🐶", vehicle = "🚧",
            title = "Fox stuck in a log",
            story = "A little fox is stuck inside a hollow log! Read the words so Tank can dig it free.",
            victim = "🦊", goal = "🪵", badge = "⛏️", words = wordsOf("Short o"),
        ),
        Mission(
            id = "hen-storm", pup = "Ziggy", pupEmoji = "🐕", vehicle = "🚁",
            title = "Hen lost in the storm",
            story = "A hen got blown away in a big storm! Read the words to help Ziggy fly the helicopter and find her.",
            victim = "🐔", goal = "⛈️", badge = "🪂", words = wordsOf("Short u & e"),
        ),
        Mission(
            id = "duck-net", pup = "Pip", pupEmoji = "🦮", vehicle = "🚤",
            title = "Duck caught in a net",
            story = "A duck is tangled in a fishing net out at sea! Read the words to help Pip zoom over in the boat.",
            victim = "🦆", goal = "🌊", badge = "⚓", words = wordsOf("sh ch th ee"),
        ),
    )

    fun byId(id: String): Mission? = all.firstOrNull { it.id == id }
}

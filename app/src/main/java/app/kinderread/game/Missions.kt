package app.kinderread.game

import app.kinderread.data.Decks
import app.kinderread.data.ReadingCard

/**
 * Rescue missions are read-and-match, fix-it missions build words from letter tiles,
 * and power-up missions trace letters.
 */
enum class MissionKind { MATCH, BUILD, TRACE }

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
    val kind: MissionKind = MissionKind.MATCH,
    /** For power-up missions: the letters to trace, in order. */
    val letters: List<String> = emptyList(),
)

object Missions {

    /** Words whose picture a child can't guess from the emoji alone. They stay in Practice. */
    private val HARD_TO_PICTURE = setOf("top", "thin", "sit", "kid", "bib")

    private fun wordsOf(deckTitle: String): List<ReadingCard> =
        Decks.all.first { it.title == deckTitle }.cards.filterNot { it.text in HARD_TO_PICTURE }

    val match: List<Mission> = listOf(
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

    val build: List<Mission> = listOf(
        Mission(
            id = "broken-bridge", pup = "Tank", pupEmoji = "🐶", vehicle = "🚧",
            title = "Broken bridge",
            story = "The bridge to the sheep farm fell down! Build the words to put a new plank on the bridge.",
            victim = "🐑", goal = "🌉", badge = "🔨", words = wordsOf("Short a"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "leaky-boat", pup = "Pip", pupEmoji = "🦮", vehicle = "🚤",
            title = "Leaky boat",
            story = "Pip's boat has holes and a seal needs help! Build the words to patch the boat.",
            victim = "🦭", goal = "🌊", badge = "🛟", words = wordsOf("Short i"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "fallen-fence", pup = "Pepper", pupEmoji = "🐩", vehicle = "🚜",
            title = "Fallen fence",
            story = "The farm fence blew down and the cow is wandering off! Build the words to fix the fence.",
            victim = "🐮", goal = "🏡", badge = "🔧", words = wordsOf("Short o"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "broken-ladder", pup = "Bolt", pupEmoji = "🐕", vehicle = "🚒",
            title = "Broken ladder",
            story = "The fire truck ladder snapped and an owl is stuck on the roof! Build the words to fix the ladder.",
            victim = "🦉", goal = "🏠", badge = "🧰", words = wordsOf("Short u & e"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "landing-pad", pup = "Ziggy", pupEmoji = "🐕", vehicle = "🚁",
            title = "Bumpy landing pad",
            story = "The helicopter landing pad is full of holes and a hurt eagle needs a ride! Build the words to fill the holes.",
            victim = "🦅", goal = "🏥", badge = "🛠️", words = wordsOf("sh ch th ee"), kind = MissionKind.BUILD,
        ),
    )

    val trace: List<Mission> = listOf(
        Mission(
            id = "power-hose", pup = "Bolt", pupEmoji = "🐕", vehicle = "🚒",
            title = "Power the water hose",
            story = "There's a fire at the bakery! Trace the letters to power up Bolt's water hose.",
            victim = "💦", goal = "🔥", badge = "💧", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("c", "a", "t", "m", "h"),
        ),
        Mission(
            id = "power-tractor", pup = "Pepper", pupEmoji = "🐩", vehicle = "🚜",
            title = "Start the tractor",
            story = "The tractor won't start and the hay is getting wet! Trace the letters to power up Pepper's tractor.",
            victim = "🌾", goal = "🌧️", badge = "🔋", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("p", "i", "g", "n", "s"),
        ),
        Mission(
            id = "power-claw", pup = "Tank", pupEmoji = "🐶", vehicle = "🚧",
            title = "Charge the digger claw",
            story = "Rocks are blocking the road! Trace the letters to charge Tank's digger claw.",
            victim = "🪨", goal = "🛣️", badge = "🦾", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("d", "o", "f", "l", "b"),
        ),
        Mission(
            id = "power-light", pup = "Ziggy", pupEmoji = "🐕", vehicle = "🚁",
            title = "Light up the spotlight",
            story = "A puppy is lost in the dark woods! Trace the letters to light up Ziggy's spotlight.",
            victim = "🐾", goal = "🌲", badge = "🔦", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("u", "e", "r", "j", "k"),
        ),
        Mission(
            id = "power-motor", pup = "Pip", pupEmoji = "🦮", vehicle = "🚤",
            title = "Rev the boat motor",
            story = "A turtle is drifting out to sea! Trace the letters to rev up Pip's boat motor.",
            victim = "🐢", goal = "🌊", badge = "⚙️", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("w", "v", "y", "z", "x"),
        ),
    )

    val all: List<Mission> = match + build + trace

    fun byId(id: String): Mission? = all.firstOrNull { it.id == id }
}

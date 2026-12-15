package app.kinderread.game

import app.kinderread.data.Decks
import app.kinderread.data.ReadingCard

/**
 * Rescue missions are read-and-match, fix-it missions build words from letter tiles,
 * power-up missions trace letters, and quiz places ask questions (`Quiz.kt`).
 */
enum class MissionKind {
    MATCH, BUILD, TRACE, QUIZ;

    companion object {
        /** The reading games the first five neighbourhoods pick from at random. */
        val READING: List<MissionKind> = listOf(MATCH, BUILD, TRACE)
    }
}

/**
 * One rescue mission: a pup from the crew (`Crew.kt`), a little story, and the words the
 * child reads to finish it. Each mission practises one deck.
 */
data class Mission(
    val id: String,
    val crew: Pup,
    val title: String,
    val story: String,
    val victim: String,
    val goal: String,
    val badge: String,
    val words: List<ReadingCard>,
    val kind: MissionKind = MissionKind.MATCH,
    /** For power-up missions: the letters to trace, in order. */
    val letters: List<String> = emptyList(),
    /** Words to read or build before the mission is done. */
    val rounds: Int = 5,
    /** For quiz places: what the questions are about. */
    val quiz: QuizTopic? = null,
) {
    val pup: String get() = crew.name
    val pupEmoji: String get() = crew.emoji
    val vehicle: String get() = crew.vehicle
}

object Missions {

    /** Words whose picture a child can't guess from the emoji alone. They stay in Practice. */
    private val HARD_TO_PICTURE = setOf("top", "thin", "sit", "kid", "bib")

    private fun wordsOf(deckTitle: String): List<ReadingCard> =
        Decks.all.first { it.title == deckTitle }.cards.filterNot { it.text in HARD_TO_PICTURE }

    val match: List<Mission> = listOf(
        Mission(
            id = "kitten-tree", crew = Crew.FIRE,
            title = "Kitten in a tree",
            story = "Oh no! A kitten is stuck up a tall tree. Read the words to help ${Crew.FIRE.name} race the fire truck there!",
            victim = "🐱", goal = "🌳", badge = "🧯", words = wordsOf("Short a"),
        ),
        Mission(
            id = "piglets-loose", crew = Crew.POLICE,
            title = "Piglets on the loose",
            story = "The piglets ran out of the farm! Read the words to help ${Crew.POLICE.name} round them up and bring them home.",
            victim = "🐷", goal = "🏡", badge = "🌾", words = wordsOf("Short i"),
        ),
        Mission(
            id = "fox-log", crew = Crew.DIGGER,
            title = "Fox stuck in a log",
            story = "A little fox is stuck inside a hollow log! Read the words so ${Crew.DIGGER.name} can dig it free.",
            victim = "🦊", goal = "🪵", badge = "⛏️", words = wordsOf("Short o"),
        ),
        Mission(
            id = "hen-storm", crew = Crew.SKY,
            title = "Hen lost in the storm",
            story = "A hen got blown away in a big storm! Read the words to help ${Crew.SKY.name} fly the helicopter and find her.",
            victim = "🐔", goal = "⛈️", badge = "🪂", words = wordsOf("Short u & e"),
        ),
        Mission(
            id = "duck-net", crew = Crew.SEA,
            title = "Duck caught in a net",
            story = "A duck is tangled in a fishing net out at sea! Read the words to help ${Crew.SEA.name} zoom over in the boat.",
            victim = "🦆", goal = "🌊", badge = "⚓", words = wordsOf("sh ch th ee"),
        ),
    )

    val build: List<Mission> = listOf(
        Mission(
            id = "broken-bridge", crew = Crew.DIGGER,
            title = "Broken bridge",
            story = "The bridge to the sheep farm fell down! Build the words to put a new plank on the bridge.",
            victim = "🐑", goal = "🌉", badge = "🔨", words = wordsOf("Short a"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "leaky-boat", crew = Crew.SEA,
            title = "Leaky boat",
            story = "${Crew.SEA.name}'s boat has holes and a seal needs help! Build the words to patch the boat.",
            victim = "🦭", goal = "🌊", badge = "🛟", words = wordsOf("Short i"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "fallen-fence", crew = Crew.POLICE,
            title = "Fallen fence",
            story = "The farm fence blew down and the cow is wandering off! Build the words to fix the fence.",
            victim = "🐮", goal = "🏡", badge = "🔧", words = wordsOf("Short o"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "broken-ladder", crew = Crew.FIRE,
            title = "Broken ladder",
            story = "The fire truck ladder snapped and an owl is stuck on the roof! Build the words to fix the ladder.",
            victim = "🦉", goal = "🏠", badge = "🧰", words = wordsOf("Short u & e"), kind = MissionKind.BUILD,
        ),
        Mission(
            id = "landing-pad", crew = Crew.SKY,
            title = "Bumpy landing pad",
            story = "The helicopter landing pad is full of holes and a hurt eagle needs a ride! Build the words to fill the holes.",
            victim = "🦅", goal = "🏥", badge = "🛠️", words = wordsOf("sh ch th ee"), kind = MissionKind.BUILD,
        ),
    )

    val trace: List<Mission> = listOf(
        Mission(
            id = "power-hose", crew = Crew.FIRE,
            title = "Power the water hose",
            story = "There's a fire at the bakery! Trace the letters to power up ${Crew.FIRE.name}'s water hose.",
            victim = "💦", goal = "🔥", badge = "💧", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("c", "a", "t", "m", "h"),
        ),
        Mission(
            id = "power-tractor", crew = Crew.POLICE,
            title = "Start the tractor",
            story = "The tractor won't start and the hay is getting wet! Trace the letters so ${Crew.POLICE.name} can start the farmer's tractor.",
            victim = "🌾", goal = "🌧️", badge = "🔋", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("p", "i", "g", "n", "s"),
        ),
        Mission(
            id = "power-claw", crew = Crew.DIGGER,
            title = "Charge the digger claw",
            story = "Rocks are blocking the road! Trace the letters to charge ${Crew.DIGGER.name}'s digger claw.",
            victim = "🪨", goal = "🛣️", badge = "🦾", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("d", "o", "f", "l", "b"),
        ),
        Mission(
            id = "power-light", crew = Crew.SKY,
            title = "Light up the spotlight",
            story = "A puppy is lost in the dark woods! Trace the letters to light up ${Crew.SKY.name}'s spotlight.",
            victim = "🐾", goal = "🌲", badge = "🔦", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("u", "e", "r", "j", "k"),
        ),
        Mission(
            id = "power-motor", crew = Crew.SEA,
            title = "Rev the boat motor",
            story = "A turtle is drifting out to sea! Trace the letters to rev up ${Crew.SEA.name}'s boat motor.",
            victim = "🐢", goal = "🌊", badge = "⚙️", words = emptyList(), kind = MissionKind.TRACE,
            letters = listOf("w", "v", "y", "z", "x"),
        ),
    )

    val all: List<Mission> = match + build + trace

    fun byId(id: String): Mission? = all.firstOrNull { it.id == id }
}

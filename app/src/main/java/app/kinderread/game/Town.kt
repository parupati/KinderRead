package app.kinderread.game

import app.kinderread.data.CardKind
import app.kinderread.data.sentenceCard
import kotlin.random.Random

/** The fun extra rounds at the party place that ends each neighbourhood. */
enum class BonusKind { BALLOONS, COUNT, ADD, CATCH }

/** The kinds of building drawn on the town map (`ui/Buildings.kt`). [emoji] is used where only text fits. */
enum class Building(val emoji: String) {
    HQ("🏠"), SIGN("🪧"), BAKERY("🧁"), BARN("🌾"), SCHOOL("🏫"), LIBRARY("📚"),
    TOYS("🧸"), COTTAGE("🏡"), LIGHTHOUSE("🗼"), PARK("🎈"),
}

/** An animal that needs help at a place. */
data class Friend(val emoji: String, val name: String)

/** One place on the map. */
data class Place(val name: String, val building: Building, val friend: Friend)

/** What a place in the new neighbourhoods plays (REQUIREMENTS G-2). */
sealed interface Stop {
    data class Ask(val topic: QuizTopic) : Stop
    /** Trace these numbers. */
    data class TraceNumbers(val digits: List<String>) : Stop
    data object BuildSentences : Stop
}

/**
 * One neighbourhood of the town: a start point and its places, the last of which is the bonus
 * party. The first five have one sound group each ([stage] indexes [Missions.match] and friends)
 * and random reading games; the later ones play their fixed [stops], one per place before the party.
 */
data class Neighbourhood(
    val index: Int,
    val name: String,
    val sounds: String,
    val start: Place,
    val places: List<Place>,
    /** ARGB colour of the grass. */
    val ground: Long,
    val stops: List<Stop> = emptyList(),
) {
    init {
        require(stops.isEmpty() || stops.size == places.size - 1) { "$name needs one stop per place before the party" }
    }

    /** Sound stage for the letters games; the later neighbourhoods use the last one. */
    val stage: Int get() = index.coerceAtMost(TownMap.SOUND_HOODS - 1)
}

/** One stop on the road: a reading game or the bonus party. */
sealed interface Level {
    /** 1 to [TownMap.TOTAL], in the order the pup travels. */
    val number: Int
    /** Which neighbourhood, 0 to 11. */
    val hood: Int
    /** Which place in the neighbourhood, from 0; the last one is the party. */
    val spot: Int
    val place: Place
    /** Sound stage: the neighbourhood's, or the last sound group in the later neighbourhoods. */
    val stage: Int get() = hood.coerceAtMost(TownMap.SOUND_HOODS - 1)
    /** Key for the saved stars. */
    val id: String get() = "town-$number"
}

/** A place that plays a reading game. [mission] is a template: [TownMap.missionFor] fills in the pup and story. */
data class ChallengeLevel(
    override val number: Int,
    override val hood: Int,
    override val spot: Int,
    override val place: Place,
    val mission: Mission,
) : Level

/** The party place at the end of a neighbourhood. */
data class BonusLevel(
    override val number: Int,
    override val hood: Int,
    override val spot: Int,
    override val place: Place,
    val kind: BonusKind,
) : Level

/**
 * The town: 5 neighbourhoods of 6 places, one per sound group, where each place gets a random
 * reading game, never the same twice in a row; then 7 neighbourhoods of 8 places with fixed games
 * (G-1). The town is built from a fixed seed, so it is the same every time the app opens and saved
 * stars always match their place. New neighbourhoods are only ever added at the end, so the
 * places before them never change.
 */
object TownMap {
    /** Places in each of the first five neighbourhoods, the party included. */
    const val PLACES_PER_HOOD = 6
    /** Places in each later neighbourhood, the party included. */
    const val NEW_PLACES_PER_HOOD = 8
    /** The first neighbourhoods follow the five sound groups. */
    const val SOUND_HOODS = 5
    /** Words (or letters) per place, so one stop takes about two minutes. */
    const val ROUNDS = 3
    private const val SEED = 2026

    private fun f(emoji: String, name: String) = Friend(emoji, name)
    private fun p(name: String, building: Building, friend: Friend) = Place(name, building, friend)
    private val party = f("🎉", "party")

    val hoods: List<Neighbourhood> = listOf(
        Neighbourhood(
            0, "Town Square", "short a", p("Pup HQ", Building.HQ, party),
            listOf(
                p("Bakery", Building.BAKERY, f("🐱", "kitten")),
                p("Farm", Building.BARN, f("🐥", "chick")),
                p("School", Building.SCHOOL, f("🐰", "bunny")),
                p("Library", Building.LIBRARY, f("🦉", "owl")),
                p("Toy shop", Building.TOYS, f("🐹", "hamster")),
                p("Park party", Building.PARK, party),
            ),
            ground = 0xFFA8DC84,
        ),
        Neighbourhood(
            1, "Sunny Farm", "short i", p("Welcome", Building.SIGN, party),
            listOf(
                p("Big barn", Building.BARN, f("🐷", "piglet")),
                p("Hen house", Building.COTTAGE, f("🐔", "hen")),
                p("Pie shop", Building.BAKERY, f("🐭", "mouse")),
                p("Farm school", Building.SCHOOL, f("🐑", "lamb")),
                p("Pet shop", Building.TOYS, f("🐮", "calf")),
                p("Picnic party", Building.PARK, party),
            ),
            ground = 0xFFCFE58A,
        ),
        Neighbourhood(
            2, "Pebble Hills", "short o", p("Welcome", Building.SIGN, party),
            listOf(
                p("Log cabin", Building.COTTAGE, f("🦊", "fox")),
                p("Ranger hut", Building.LIBRARY, f("🐻", "bear cub")),
                p("Old mine", Building.BARN, f("🐿️", "chipmunk")),
                p("Hill school", Building.SCHOOL, f("🐐", "goat")),
                p("Camp shop", Building.TOYS, f("🦌", "deer")),
                p("Fun fair", Building.PARK, party),
            ),
            ground = 0xFFE2CDA8,
        ),
        Neighbourhood(
            3, "Rainy Woods", "short u and e", p("Welcome", Building.SIGN, party),
            listOf(
                p("Pond house", Building.COTTAGE, f("🐸", "frog")),
                p("Boat shed", Building.BARN, f("🦆", "duckling")),
                p("Tea room", Building.BAKERY, f("🐢", "turtle")),
                p("Nature hut", Building.LIBRARY, f("🐌", "snail")),
                p("Garden shop", Building.TOYS, f("🐞", "ladybug")),
                p("Puddle party", Building.PARK, party),
            ),
            ground = 0xFFB9DDC8,
        ),
        Neighbourhood(
            4, "Seaside", "sh, ch, th and ee", p("Welcome", Building.SIGN, party),
            listOf(
                p("Lighthouse", Building.LIGHTHOUSE, f("🦀", "crab")),
                p("Ice cream shop", Building.BAKERY, f("🐧", "penguin")),
                p("Boat dock", Building.BARN, f("🐬", "dolphin")),
                p("Aquarium", Building.LIBRARY, f("🐙", "octopus")),
                p("Beach hut", Building.COTTAGE, f("🐳", "whale")),
                p("Beach party", Building.PARK, party),
            ),
            ground = 0xFFBFE3F5,
        ),
        Neighbourhood(
            5, "Rainbow Park", "colours, sight words and adding", p("Welcome", Building.SIGN, party),
            listOf(
                p("Paint shop", Building.TOYS, f("🦜", "parrot")),
                p("Word library", Building.LIBRARY, f("🐼", "panda")),
                p("Fruit stand", Building.BAKERY, f("🐒", "monkey")),
                p("Shape school", Building.SCHOOL, f("🦒", "giraffe")),
                p("Number barn", Building.BARN, f("🐨", "koala")),
                p("Kite house", Building.COTTAGE, f("🦩", "flamingo")),
                p("Writing room", Building.SCHOOL, f("🦔", "hedgehog")),
                p("Rainbow party", Building.PARK, party),
            ),
            ground = 0xFFE3DAF5,
            stops = listOf(
                Stop.Ask(QuizTopic.COLOURS), Stop.Ask(QuizTopic.SIGHT_1), Stop.Ask(QuizTopic.ADD_10),
                Stop.Ask(QuizTopic.SHAPES), Stop.Ask(QuizTopic.COUNT_20), Stop.Ask(QuizTopic.FEELINGS),
                Stop.TraceNumbers(listOf("1", "2", "3")),
            ),
        ),
        Neighbourhood(
            6, "Candy Lane", "sight words, taking away and patterns", p("Welcome", Building.SIGN, party),
            listOf(
                p("Sweet shop", Building.BAKERY, f("🦝", "raccoon")),
                p("Story nook", Building.LIBRARY, f("🦙", "llama")),
                p("Jelly barn", Building.BARN, f("🐝", "bee")),
                p("Lolly school", Building.SCHOOL, f("🦋", "butterfly")),
                p("Toy shop", Building.TOYS, f("🦄", "unicorn")),
                p("Gum cottage", Building.COTTAGE, f("🐛", "caterpillar")),
                p("Number den", Building.SCHOOL, f("🦘", "kangaroo")),
                p("Candy party", Building.PARK, party),
            ),
            ground = 0xFFF8D7E6,
            stops = listOf(
                Stop.Ask(QuizTopic.SIGHT_2), Stop.Ask(QuizTopic.TAKE_10), Stop.Ask(QuizTopic.PATTERNS),
                Stop.Ask(QuizTopic.READ_PICK), Stop.Ask(QuizTopic.MAKE_10), Stop.Ask(QuizTopic.OPPOSITES),
                Stop.TraceNumbers(listOf("4", "5", "6")),
            ),
        ),
        Neighbourhood(
            7, "Number Street", "numbers to 20 and sentences", p("Welcome", Building.SIGN, party),
            listOf(
                p("Post office", Building.LIBRARY, f("🐩", "poodle")),
                p("Corner shop", Building.TOYS, f("🦫", "beaver")),
                p("Bus garage", Building.BARN, f("🦦", "otter")),
                p("Big school", Building.SCHOOL, f("🐓", "rooster")),
                p("Book shop", Building.LIBRARY, f("🦥", "sloth")),
                p("Cake shop", Building.BAKERY, f("🦃", "turkey")),
                p("Tall house", Building.COTTAGE, f("🦨", "skunk")),
                p("Street party", Building.PARK, party),
            ),
            ground = 0xFFDDE3EC,
            stops = listOf(
                Stop.Ask(QuizTopic.ADD_20), Stop.Ask(QuizTopic.SIGHT_3), Stop.Ask(QuizTopic.TAKE_20),
                Stop.Ask(QuizTopic.MORE_FEWER), Stop.BuildSentences, Stop.Ask(QuizTopic.RHYME),
                Stop.TraceNumbers(listOf("7", "8", "9", "0")),
            ),
        ),
        Neighbourhood(
            8, "Snowy Peaks", "big numbers and times tables", p("Welcome", Building.SIGN, party),
            listOf(
                p("Ski hut", Building.COTTAGE, f("🐻‍❄️", "polar bear")),
                p("Ice school", Building.SCHOOL, f("🦭", "seal")),
                p("Snow library", Building.LIBRARY, f("🐺", "wolf pup")),
                p("Cocoa shop", Building.BAKERY, f("🐇", "snow hare")),
                p("Sled barn", Building.BARN, f("🐂", "yak")),
                p("Mitten shop", Building.TOYS, f("🦅", "eagle")),
                p("Clock tower", Building.LIGHTHOUSE, f("🐁", "snow mouse")),
                p("Snow party", Building.PARK, party),
            ),
            ground = 0xFFEAF3FA,
            stops = listOf(
                Stop.Ask(QuizTopic.ADD_TENS), Stop.Ask(QuizTopic.TIMES_EASY), Stop.Ask(QuizTopic.SIGHT_4),
                Stop.Ask(QuizTopic.TAKE_TENS), Stop.Ask(QuizTopic.WEATHER), Stop.Ask(QuizTopic.MISSING_WORD),
                Stop.Ask(QuizTopic.CLOCK),
            ),
        ),
        Neighbourhood(
            9, "Jungle", "carrying, times tables and sounds", p("Welcome", Building.SIGN, party),
            listOf(
                p("Tree house", Building.COTTAGE, f("🐯", "tiger cub")),
                p("River dock", Building.BARN, f("🐘", "elephant")),
                p("Vine library", Building.LIBRARY, f("🦍", "gorilla")),
                p("Banana shop", Building.BAKERY, f("🦛", "hippo")),
                p("Leaf school", Building.SCHOOL, f("🐆", "leopard")),
                p("Seed shop", Building.TOYS, f("🦎", "lizard")),
                p("Lookout", Building.LIGHTHOUSE, f("🐊", "crocodile")),
                p("Jungle party", Building.PARK, party),
            ),
            ground = 0xFFB8E0A0,
            stops = listOf(
                Stop.Ask(QuizTopic.ADD_CARRY), Stop.Ask(QuizTopic.TIMES_5), Stop.Ask(QuizTopic.READ_PICK),
                Stop.Ask(QuizTopic.FIRST_SOUND), Stop.Ask(QuizTopic.TAKE_BORROW), Stop.Ask(QuizTopic.STORY_ORDER),
                Stop.Ask(QuizTopic.LEFT_RIGHT),
            ),
        ),
        Neighbourhood(
            10, "Space Station", "times tables to 9 and mixing colours", p("Welcome", Building.SIGN, party),
            listOf(
                p("Robot lab", Building.SCHOOL, f("🤖", "robot")),
                p("Paint dome", Building.TOYS, f("👽", "little alien")),
                p("Star library", Building.LIBRARY, f("🦖", "dino")),
                p("Moon base", Building.COTTAGE, f("🦕", "long-neck dino")),
                p("Space diner", Building.BAKERY, f("🐵", "space monkey")),
                p("Rocket shed", Building.BARN, f("🌟", "little star")),
                p("Space tower", Building.LIGHTHOUSE, f("👾", "space critter")),
                p("Space party", Building.PARK, party),
            ),
            ground = 0xFFD4D8F0,
            stops = listOf(
                Stop.Ask(QuizTopic.TIMES_9), Stop.Ask(QuizTopic.COLOUR_MIX), Stop.Ask(QuizTopic.SIGHT_5),
                Stop.BuildSentences, Stop.Ask(QuizTopic.SEASONS), Stop.Ask(QuizTopic.ODD_ONE_OUT),
                Stop.Ask(QuizTopic.ADD_CARRY),
            ),
        ),
        Neighbourhood(
            11, "Castle", "a bit of everything", p("Welcome", Building.SIGN, party),
            listOf(
                p("Stable", Building.BARN, f("🐴", "pony")),
                p("Moat house", Building.COTTAGE, f("🦢", "swan")),
                p("Royal kitchen", Building.BAKERY, f("🐲", "baby dragon")),
                p("Clock room", Building.LIGHTHOUSE, f("🦚", "peacock")),
                p("Royal library", Building.LIBRARY, f("🐈‍⬛", "castle cat")),
                p("Castle school", Building.SCHOOL, f("🕊️", "dove")),
                p("Toy tower", Building.TOYS, f("🦗", "cricket")),
                p("Royal party", Building.PARK, party),
            ),
            ground = 0xFFF2E6C9,
            stops = listOf(
                Stop.Ask(QuizTopic.TIMES_9), Stop.Ask(QuizTopic.MISSING_WORD), Stop.Ask(QuizTopic.TAKE_BORROW),
                Stop.Ask(QuizTopic.CLOCK), Stop.Ask(QuizTopic.READ_PICK), Stop.BuildSentences,
                Stop.Ask(QuizTopic.ANIMAL_HOMES),
            ),
        ),
    )

    val TOTAL: Int = hoods.sumOf { it.places.size }

    val levels: List<Level> = build(Random(SEED))

    /** Builds a town. Public so tests can check that any seed gives a good town. */
    fun build(random: Random): List<Level> {
        var lastKind: MissionKind? = null
        var lastBonus: BonusKind? = null
        var number = 0
        return hoods.flatMap { hood ->
            hood.places.mapIndexed { spot, place ->
                number++
                if (spot == hood.places.lastIndex) {
                    // The first party is always balloons; after that, never the same bonus twice in a row.
                    val kind = if (lastBonus == null) BonusKind.BALLOONS
                    else BonusKind.entries.filter { it != lastBonus }.random(random)
                    lastBonus = kind
                    BonusLevel(number, hood.index, spot, place, kind)
                } else if (hood.stops.isNotEmpty()) {
                    // The later neighbourhoods play fixed games, so they use no randomness here
                    // and the places before them can never change.
                    ChallengeLevel(number, hood.index, spot, place, stopTemplate(number, hood.stops[spot]))
                } else {
                    // Never the same game twice in a row, so the road feels varied.
                    val kind = MissionKind.READING.filter { it != lastKind }.random(random)
                    lastKind = kind
                    ChallengeLevel(number, hood.index, spot, place, template(number, kind, hood.stage, random))
                }
            }
        }
    }

    /** Reuses the words (or letters) of the mission for this game and sound stage, cut to [ROUNDS]. */
    private fun template(number: Int, kind: MissionKind, stage: Int, random: Random): Mission {
        val base = when (kind) {
            MissionKind.MATCH -> Missions.match[stage]
            MissionKind.BUILD -> Missions.build[stage]
            MissionKind.TRACE -> Missions.trace[stage]
            MissionKind.QUIZ -> error("quiz places come from stops")
        }
        val letters = if (kind == MissionKind.TRACE) base.letters.shuffled(random).take(ROUNDS) else base.letters
        return base.copy(id = "town-$number", letters = letters, rounds = ROUNDS)
    }

    /** The mission for a place in a later neighbourhood. Pup, title and story are filled in by [missionFor]. */
    private fun stopTemplate(number: Int, stop: Stop): Mission {
        val base = Mission(
            id = "town-$number", crew = Crew.all.first(), title = "", story = "",
            victim = "", goal = "", badge = "", words = emptyList(), rounds = ROUNDS,
        )
        return when (stop) {
            is Stop.Ask -> base.copy(kind = MissionKind.QUIZ, quiz = stop.topic)
            is Stop.TraceNumbers -> base.copy(kind = MissionKind.TRACE, letters = stop.digits, rounds = stop.digits.size)
            Stop.BuildSentences -> base.copy(
                kind = MissionKind.BUILD,
                words = QuizContent.BUILD_SENTENCES.map { (text, emoji) -> sentenceCard(text, emoji) },
            )
        }
    }

    /** The mission for [level] played by [pup]: the place's friend, its name and a story naming the pup. */
    fun missionFor(level: ChallengeLevel, pup: Pup): Mission {
        val place = level.place
        val friend = place.friend.name
        val where = place.name.lowercase()
        val mission = level.mission
        val sentences = mission.words.any { it.kind == CardKind.SENTENCE }
        val numbers = mission.letters.isNotEmpty() && mission.letters.all { it.all(Char::isDigit) }
        val story = when (mission.kind) {
            MissionKind.MATCH -> "Oh no! The $friend at the $where needs help! Read the words so ${pup.name} can race over!"
            MissionKind.BUILD ->
                if (sentences) "The $friend at the $where mixed up some words! Put them in order to help ${pup.name}!"
                else "Oh no! The road to the $friend at the $where is broken! Build the words to fix it for ${pup.name}!"
            MissionKind.TRACE ->
                if (numbers) "The $friend at the $where needs help! Trace the numbers to power up ${pup.name}!"
                else "The $friend at the $where needs help! Trace the letters to power up ${pup.name}!"
            MissionKind.QUIZ ->
                "The $friend at the $where needs help with ${mission.quiz?.what ?: "a puzzle"}! Can you help ${pup.name}?"
        }
        return level.mission.copy(
            crew = pup,
            title = place.name,
            story = story,
            victim = place.friend.emoji,
            goal = place.building.emoji,
            badge = place.friend.emoji,
        )
    }

    fun byNumber(number: Int): Level? = levels.getOrNull(number - 1)
    fun byId(id: String): Level? = levels.firstOrNull { it.id == id }
    fun levelsIn(hood: Int): List<Level> = levels.filter { it.hood == hood }

    fun stars(level: Level, stars: Map<String, Int>): Int = stars[level.id] ?: 0
    fun isDone(level: Level, stars: Map<String, Int>): Boolean = stars(level, stars) > 0

    /** The first place is always open; each next place opens when the one before it is done. */
    fun isUnlocked(level: Level, stars: Map<String, Int>): Boolean {
        val before = byNumber(level.number - 1) ?: return level.number == 1
        return isDone(before, stars)
    }

    /** A neighbourhood is open once the party that ends the one before it is done. */
    fun isHoodOpen(hood: Int, stars: Map<String, Int>): Boolean {
        if (hood !in hoods.indices) return false
        val first = levelsIn(hood).first()
        return isUnlocked(first, stars)
    }

    /** The place to go next, or null once the whole town is done. */
    fun current(stars: Map<String, Int>): Level? = levels.firstOrNull { !isDone(it, stars) }

    /** The neighbourhood the child is in now: the one holding the next place, or the last one at the end. */
    fun currentHood(stars: Map<String, Int>): Int = current(stars)?.hood ?: hoods.lastIndex

    /**
     * Where the pup stands in [hood]: 0 at the start, k after the k-th place. Places finish in
     * order, so this is how many places in a row from the start are done.
     */
    fun pupSpot(hood: Int, stars: Map<String, Int>): Int = levelsIn(hood).takeWhile { isDone(it, stars) }.size

    /** The next place to go to in [hood], or null if the neighbourhood is done or not open yet. */
    fun nextIn(hood: Int, stars: Map<String, Int>): Level? =
        levelsIn(hood).firstOrNull { !isDone(it, stars) }?.takeIf { isUnlocked(it, stars) }

    fun doneCount(stars: Map<String, Int>): Int = levels.count { isDone(it, stars) }

    fun next(level: Level): Level? = byNumber(level.number + 1)

    /** One sticker per finished reading place, in travel order. */
    fun friendsHelped(stars: Map<String, Int>): List<Friend> =
        levels.filterIsInstance<ChallengeLevel>().filter { isDone(it, stars) }.map { it.place.friend }

    fun hoodStars(hood: Int, stars: Map<String, Int>): Int = levelsIn(hood).sumOf { stars(it, stars) }
}

package app.kinderread.game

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

/**
 * One neighbourhood of the town: a start point and [TownMap.PLACES_PER_HOOD] places, the last of
 * which is the bonus party. [stage] is its sound group: the index into [Missions.match] and friends.
 */
data class Neighbourhood(
    val index: Int,
    val name: String,
    val sounds: String,
    val start: Place,
    val places: List<Place>,
    /** ARGB colour of the grass. */
    val ground: Long,
) {
    val stage: Int get() = index
}

/** One stop on the road: a reading game or the bonus party. */
sealed interface Level {
    /** 1 to [TownMap.TOTAL], in the order the pup travels. */
    val number: Int
    /** Which neighbourhood, 0 to 4. */
    val hood: Int
    /** Which place in the neighbourhood, 0 to 5 (5 is the party). */
    val spot: Int
    val place: Place
    /** Sound stage, the same as the neighbourhood. */
    val stage: Int get() = hood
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
 * The town: 5 neighbourhoods of 6 places, one neighbourhood per sound group. Each place gets a
 * random game, never the same twice in a row. The town is built from a fixed seed, so it is the
 * same every time the app opens and saved stars always match their place.
 */
object TownMap {
    const val PLACES_PER_HOOD = 6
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
    )

    val TOTAL: Int = hoods.size * PLACES_PER_HOOD

    val levels: List<Level> = build(Random(SEED))

    /** Builds a town. Public so tests can check that any seed gives a good town. */
    fun build(random: Random): List<Level> {
        var lastKind: MissionKind? = null
        var lastBonus: BonusKind? = null
        return hoods.flatMap { hood ->
            hood.places.mapIndexed { spot, place ->
                val number = hood.index * PLACES_PER_HOOD + spot + 1
                if (spot == PLACES_PER_HOOD - 1) {
                    // The first party is always balloons; after that, never the same bonus twice in a row.
                    val kind = if (lastBonus == null) BonusKind.BALLOONS
                    else BonusKind.entries.filter { it != lastBonus }.random(random)
                    lastBonus = kind
                    BonusLevel(number, hood.index, spot, place, kind)
                } else {
                    // Never the same game twice in a row, so the road feels varied.
                    val kind = MissionKind.entries.filter { it != lastKind }.random(random)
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
        }
        val letters = if (kind == MissionKind.TRACE) base.letters.shuffled(random).take(ROUNDS) else base.letters
        return base.copy(id = "town-$number", letters = letters, rounds = ROUNDS)
    }

    /** The mission for [level] played by [pup]: the place's friend, its name and a story naming the pup. */
    fun missionFor(level: ChallengeLevel, pup: Pup): Mission {
        val place = level.place
        val friend = place.friend.name
        val where = place.name.lowercase()
        val story = when (level.mission.kind) {
            MissionKind.MATCH -> "Oh no! The $friend at the $where needs help! Read the words so ${pup.name} can race over!"
            MissionKind.BUILD -> "Oh no! The road to the $friend at the $where is broken! Build the words to fix it for ${pup.name}!"
            MissionKind.TRACE -> "The $friend at the $where needs help! Trace the letters to power up ${pup.name}!"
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

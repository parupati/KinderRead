package app.kinderread.game

import kotlin.random.Random

/** The fun extra rounds on gift-box levels. */
enum class BonusKind { BALLOONS, COUNT, ADD, CATCH }

/** One dot on the level map. */
sealed interface Level {
    val number: Int
    /** Sound stage 0..4: short a, short i, short o, short u & e, then sh ch th ee. */
    val stage: Int
    /** Key for the saved stars. */
    val id: String get() = "level-$number"
}

/** A level that plays one of the reading games: trace, match or build. */
data class ChallengeLevel(override val number: Int, override val stage: Int, val mission: Mission) : Level

/** Every [LevelMap.BONUS_EVERY]th level: a gift box with a bonus round. */
data class BonusLevel(override val number: Int, override val stage: Int, val kind: BonusKind) : Level

/**
 * The level map: one path of [TOTAL] levels. Each challenge level gets a random game at the
 * current sound stage, and the sounds get harder along the path. The map is built from a fixed
 * seed, so it is the same every time the app opens and saved stars always match their level.
 */
object LevelMap {
    const val TOTAL = 60
    const val BONUS_EVERY = 5
    const val PUP_EVERY = 10
    const val TRACE_LETTERS = 3
    private const val SEED = 2026

    private val stageCount = Missions.match.size

    val levels: List<Level> = build(Random(SEED))

    /** Builds a map. Public so tests can check that any seed gives a good map. */
    fun build(random: Random): List<Level> {
        val challengeTotal = TOTAL - TOTAL / BONUS_EVERY
        var challengeIndex = 0
        var lastKind: MissionKind? = null
        var lastBonus: BonusKind? = null
        return (1..TOTAL).map { n ->
            val stage = minOf(challengeIndex * stageCount / challengeTotal, stageCount - 1)
            if (n % BONUS_EVERY == 0) {
                // The first gift is always balloons; after that, never the same bonus twice in a row.
                val kind = if (lastBonus == null) BonusKind.BALLOONS
                else BonusKind.entries.filter { it != lastBonus }.random(random)
                lastBonus = kind
                BonusLevel(n, stage, kind)
            } else {
                // Never the same game twice in a row, so the path feels varied.
                val kind = MissionKind.entries.filter { it != lastKind }.random(random)
                lastKind = kind
                challengeIndex++
                ChallengeLevel(n, stage, missionFor(n, kind, stage, random))
            }
        }
    }

    /** Reuses the scenario (pup, story, picture) of the mission for this game and sound stage. */
    private fun missionFor(number: Int, kind: MissionKind, stage: Int, random: Random): Mission {
        val base = when (kind) {
            MissionKind.MATCH -> Missions.match[stage]
            MissionKind.BUILD -> Missions.build[stage]
            MissionKind.TRACE -> Missions.trace[stage]
        }
        val letters = if (kind == MissionKind.TRACE) base.letters.shuffled(random).take(TRACE_LETTERS) else base.letters
        return base.copy(id = "level-$number", letters = letters)
    }

    fun byNumber(number: Int): Level? = levels.getOrNull(number - 1)
    fun byId(id: String): Level? = levels.firstOrNull { it.id == id }

    fun stars(level: Level, stars: Map<String, Int>): Int = stars[level.id] ?: 0
    fun isDone(level: Level, stars: Map<String, Int>): Boolean = stars(level, stars) > 0

    /** Level 1 is always open; each next level opens when the one before it is done. */
    fun isUnlocked(level: Level, stars: Map<String, Int>): Boolean {
        val before = byNumber(level.number - 1) ?: return level.number == 1
        return isDone(before, stars)
    }

    /** The level to play next (the bouncing one), or null when the whole map is done. */
    fun current(stars: Map<String, Int>): Level? = levels.firstOrNull { !isDone(it, stars) }

    fun doneCount(stars: Map<String, Int>): Int = levels.count { isDone(it, stars) }

    fun next(level: Level): Level? = byNumber(level.number + 1)

    /** One pup is home from the start, then another moves in every [PUP_EVERY] levels done. */
    fun pupsHome(stars: Map<String, Int>): List<Pup> =
        Crew.all.take(minOf(Crew.all.size, 1 + doneCount(stars) / PUP_EVERY))

    /** The pup who just moved in because of the level finished between [before] and [after]. */
    fun newPup(before: Map<String, Int>, after: Map<String, Int>): Pup? {
        val had = pupsHome(before)
        return pupsHome(after).firstOrNull { it !in had }
    }

    /** Levels done until the next pup moves in, or null once every pup is home. */
    fun levelsToNextPup(stars: Map<String, Int>): Int? {
        if (pupsHome(stars).size >= Crew.all.size) return null
        return PUP_EVERY - doneCount(stars) % PUP_EVERY
    }
}

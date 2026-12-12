package app.kinderread.game

/** The games listed on Rescue HQ. Each one is a section the child can open or close. */
enum class GameSection { Match, Build, Trace }

/** Returns a new set with [section] opened if it was closed, or closed if it was open. */
fun Set<GameSection>.toggle(section: GameSection): Set<GameSection> =
    if (section in this) this - section else this + section

/** How many of [missions] have at least one star, for the "2 of 5 done" line on a closed game. */
fun doneCount(missions: List<Mission>, stars: Map<String, Int>): Int =
    missions.count { (stars[it.id] ?: 0) > 0 }

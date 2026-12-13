package app.kinderread.game

import android.content.Context

/**
 * Remembers the best stars earned at each town place and which pup the child picked, across
 * app restarts. Neither is personal data (see docs/ARCHITECTURE.md 5.1).
 */
class ProgressStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("rescue_progress", Context.MODE_PRIVATE)

    fun allStars(): Map<String, Int> =
        TownMap.levels.associate { it.id to prefs.getInt(key(it.id), 0).coerceIn(0, 3) }

    /** Saves [stars] only if it beats the previous best. Returns the new best. */
    fun record(levelId: String, stars: Int): Int {
        val best = maxOf(prefs.getInt(key(levelId), 0), stars.coerceIn(0, 3))
        prefs.edit().putInt(key(levelId), best).apply()
        return best
    }

    /** The picked pup, or null before the child has picked one (or if the saved value is unknown). */
    fun pup(): Pup? = Crew.all.getOrNull(prefs.getInt(PUP_KEY, -1))

    /** Saves the pup by its place in [Crew.all], so no name is stored. */
    fun savePup(pup: Pup) {
        val index = Crew.all.indexOf(pup)
        if (index >= 0) prefs.edit().putInt(PUP_KEY, index).apply()
    }

    private fun key(id: String) = "stars_$id"

    private companion object {
        const val PUP_KEY = "pup_index"
    }
}

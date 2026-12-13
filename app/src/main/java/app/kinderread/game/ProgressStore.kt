package app.kinderread.game

import android.content.Context

/** Remembers the best number of stars earned on each level of the map, across app restarts. */
class ProgressStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("rescue_progress", Context.MODE_PRIVATE)

    fun allStars(): Map<String, Int> =
        LevelMap.levels.associate { it.id to prefs.getInt(key(it.id), 0) }

    /** Saves [stars] only if it beats the previous best. Returns the new best. */
    fun record(levelId: String, stars: Int): Int {
        val best = maxOf(prefs.getInt(key(levelId), 0), stars)
        prefs.edit().putInt(key(levelId), best).apply()
        return best
    }

    private fun key(id: String) = "stars_$id"
}

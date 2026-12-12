package app.kinderread.game

import android.content.Context

/** Remembers the best number of stars earned on each mission, across app restarts. */
class ProgressStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("rescue_progress", Context.MODE_PRIVATE)

    fun allStars(): Map<String, Int> =
        Missions.all.associate { it.id to prefs.getInt(key(it.id), 0) }

    /** Saves [stars] only if it beats the previous best. Returns the new best. */
    fun record(missionId: String, stars: Int): Int {
        val best = maxOf(prefs.getInt(key(missionId), 0), stars)
        prefs.edit().putInt(key(missionId), best).apply()
        return best
    }

    private fun key(id: String) = "stars_$id"
}

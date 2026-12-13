package app.kinderread.game

/** How loud the background music should be on a screen. */
enum class MusicMood {
    /** Map, pup picker, town book, pup house, place finished: soft music. */
    CALM,

    /** Games, bonus rounds and Practice: music almost out of the way of the words. */
    PLAY,
}

/**
 * The background music volume rules (REQUIREMENTS SND-3). Plain Kotlin so they are unit-tested;
 * the app's sound player only fades to whatever [musicVolume] says.
 */
object SoundMix {
    const val CALM_VOLUME = 0.25f
    const val PLAY_VOLUME = 0.08f

    /** While a word, letter sound or the success tune plays, music drops to this share of its level. */
    const val DUCK_SHARE = 0.3f

    fun musicVolume(mood: MusicMood, talking: Boolean, musicOn: Boolean): Float {
        if (!musicOn) return 0f
        val base = when (mood) {
            MusicMood.CALM -> CALM_VOLUME
            MusicMood.PLAY -> PLAY_VOLUME
        }
        return if (talking) base * DUCK_SHARE else base
    }
}

/**
 * The celebration balloons (REQUIREMENTS SND-4): a fixed number to pop, and a popped balloon never
 * comes back. Unpopped balloons that float off the top come round again, so every one can be popped.
 */
data class BalloonRun(val total: Int, val popped: Set<Int> = emptySet()) {
    init {
        require(total > 0) { "need at least one balloon" }
    }

    val left: Int get() = total - popped.size
    val allPopped: Boolean get() = left == 0

    fun isPopped(balloon: Int): Boolean = balloon in popped

    /** Pops [balloon]. Unknown or already-popped balloons change nothing. */
    fun pop(balloon: Int): BalloonRun =
        if (balloon !in 0 until total || balloon in popped) this else copy(popped = popped + balloon)

    companion object {
        const val PLACE = 10
        const val PARTY = 20

        fun forPlace(party: Boolean) = BalloonRun(if (party) PARTY else PLACE)
    }
}

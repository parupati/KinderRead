package app.kinderread.game

/**
 * A member of the rescue crew. [fur], [ear] and [gear] are ARGB colours for the pup's
 * hand-drawn face (`ui/PupFace.kt`); there is no copied artwork anywhere in the app.
 */
data class Pup(
    val name: String,
    val job: String,
    val vehicle: String,
    val hello: String,
    val fur: Long,
    val ear: Long,
    val gear: Long,
    /** A small picture on the pup's collar tag. */
    val tag: String,
) {
    /** Used where only text fits, such as the rescue track. */
    val emoji: String get() = "🐶"
}

/**
 * THE ONLY PLACE PUP NAMES LIVE.
 *
 * The family asked for the TV-show pup names in this private, family-only build. Before any
 * store or public release, swap the names (and hello lines) below back to our own crew
 * (Bolt, Pepper, Tank, Ziggy, Pip): nothing else in the app needs to change. Health check 6
 * in docs/ARCHITECTURE.md makes sure the names don't leak into any other file.
 */
object Crew {
    val FIRE = Pup(
        "Marshall", "fire pup", "🚒", "Hi, I'm Marshall! I'm fired up to help!",
        fur = 0xFFF5F5F5, ear = 0xFF5D4037, gear = 0xFFE53935, tag = "🔥",
    )
    val POLICE = Pup(
        "Chase", "police pup", "🚓", "Hi, I'm Chase! Chase is on the case!",
        fur = 0xFFB07A4A, ear = 0xFF6D4C41, gear = 0xFF1E5AA8, tag = "⭐",
    )
    val DIGGER = Pup(
        "Rubble", "digger pup", "🚧", "Hi, I'm Rubble! Let's dig it!",
        fur = 0xFFE0B97A, ear = 0xFFC49A5A, gear = 0xFFFDD835, tag = "🔧",
    )
    val SKY = Pup(
        "Skye", "sky pup", "🚁", "Hi, I'm Skye! Let's take to the sky!",
        fur = 0xFFEED9B5, ear = 0xFFD7B98E, gear = 0xFFEC407A, tag = "🪽",
    )
    val SEA = Pup(
        "Zuma", "sea pup", "🚤", "Hi, I'm Zuma! Let's dive in!",
        fur = 0xFF6D4C41, ear = 0xFF4E342E, gear = 0xFFFB8C00, tag = "⚓",
    )
    val RECYCLE = Pup(
        "Rocky", "recycling pup", "🚛", "Hi, I'm Rocky! Don't lose it, reuse it!",
        fur = 0xFF9E9E9E, ear = 0xFF757575, gear = 0xFF43A047, tag = "♻️",
    )
    val SNOW = Pup(
        "Everest", "snow pup", "🏔️", "Hi, I'm Everest! Ice or snow, I'm ready to go!",
        fur = 0xFFCFD8DC, ear = 0xFF546E7A, gear = 0xFF00ACC1, tag = "❄️",
    )

    /** In the order they move into the pup house: one at the start, then one every 10 levels. */
    val all: List<Pup> = listOf(POLICE, FIRE, DIGGER, SKY, SEA, RECYCLE, SNOW)
}

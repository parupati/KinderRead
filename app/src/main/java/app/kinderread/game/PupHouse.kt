package app.kinderread.game

/** Something for the pup house, unlocked by collecting stars. */
data class Treat(val emoji: String, val name: String, val starsNeeded: Int)

/** Every pup lives in the pup house from the start; stars from the town unlock treats. */
object PupHouse {

    val crew: List<Pup> get() = Crew.all

    /** The first eight fit the first 30 places (90 stars); the rest run on to the 258 of the whole town (G-12). */
    val treats: List<Treat> = listOf(
        Treat("🦴", "bone", 3),
        Treat("🎾", "ball", 8),
        Treat("🥣", "food bowl", 15),
        Treat("🧸", "teddy", 25),
        Treat("🛏️", "comfy bed", 35),
        Treat("🎀", "bow", 50),
        Treat("👑", "crown", 65),
        Treat("🏆", "trophy", 80),
        Treat("🪁", "kite", 110),
        Treat("🎨", "paint set", 140),
        Treat("🚀", "rocket", 170),
        Treat("🏰", "castle", 200),
        Treat("🌈", "rainbow", 230),
    )

    /** Stars from the town only, so stars saved by older versions don't count twice. */
    fun totalStars(stars: Map<String, Int>): Int = TownMap.levels.sumOf { TownMap.stars(it, stars) }

    fun unlockedTreats(stars: Map<String, Int>): List<Treat> {
        val total = totalStars(stars)
        return treats.filter { total >= it.starsNeeded }
    }

    /** The next treat to work towards, or null once every treat is unlocked. */
    fun nextTreat(stars: Map<String, Int>): Treat? {
        val total = totalStars(stars)
        return treats.firstOrNull { total < it.starsNeeded }
    }
}

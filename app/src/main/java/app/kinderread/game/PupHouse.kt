package app.kinderread.game

/** Something for the pup house, unlocked by collecting stars. */
data class Treat(val emoji: String, val name: String, val starsNeeded: Int)

/** Pups move in as the child goes along the level map (see [LevelMap.pupsHome]); stars unlock treats. */
object PupHouse {

    val crew: List<Pup> get() = Crew.all

    val treats: List<Treat> = listOf(
        Treat("🦴", "bone", 5),
        Treat("🎾", "ball", 15),
        Treat("🥣", "food bowl", 30),
        Treat("🧸", "teddy", 50),
        Treat("🛏️", "comfy bed", 75),
        Treat("🎀", "bow", 100),
        Treat("👑", "crown", 135),
        Treat("🏆", "trophy", 170),
    )

    /** Stars on the level map only, so old saved mission stars don't count twice. */
    fun totalStars(stars: Map<String, Int>): Int = LevelMap.levels.sumOf { LevelMap.stars(it, stars) }

    /** Names of the pups living in the house. */
    fun pupsHome(stars: Map<String, Int>): Set<String> = LevelMap.pupsHome(stars).map { it.name }.toSet()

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

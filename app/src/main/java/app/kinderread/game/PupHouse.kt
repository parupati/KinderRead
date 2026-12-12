package app.kinderread.game

/** A member of our own Rescue Crew. */
data class Pup(val name: String, val emoji: String, val vehicle: String, val job: String, val hello: String)

/** Something for the pup house, unlocked by collecting stars. */
data class Treat(val emoji: String, val name: String, val starsNeeded: Int)

/** Pups move into the house once the child finishes a mission with them; stars unlock treats. */
object PupHouse {

    val crew: List<Pup> = listOf(
        Pup("Bolt", "🐕", "🚒", "fire pup", "Hi, I'm Bolt! Thanks for helping me put out fires!"),
        Pup("Pepper", "🐩", "🚜", "farm pup", "Hi, I'm Pepper! The farm animals say thank you!"),
        Pup("Tank", "🐶", "🚧", "digger pup", "Hi, I'm Tank! Let's dig and build together!"),
        Pup("Ziggy", "🐕", "🚁", "sky pup", "Hi, I'm Ziggy! You make me want to fly!"),
        Pup("Pip", "🦮", "🚤", "sea pup", "Hi, I'm Pip! Splash! You're a great reader!"),
    )

    val treats: List<Treat> = listOf(
        Treat("🦴", "bone", 3),
        Treat("🎾", "ball", 6),
        Treat("🥣", "food bowl", 10),
        Treat("🧸", "teddy", 15),
        Treat("🛏️", "comfy bed", 20),
        Treat("🎀", "bow", 26),
        Treat("👑", "crown", 33),
        Treat("🏆", "trophy", 40),
    )

    fun totalStars(stars: Map<String, Int>): Int = stars.values.sum()

    /** Names of pups who have finished at least one mission with the child. */
    fun pupsHome(stars: Map<String, Int>): Set<String> =
        Missions.all.filter { (stars[it.id] ?: 0) > 0 }.map { it.pup }.toSet()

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

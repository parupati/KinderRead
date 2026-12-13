package app.kinderread.game

import kotlin.random.Random

/** One counting or adding question: [a] things, plus [b] more when adding (b is 0 when counting). */
data class NumberRound(val a: Int, val b: Int, val emoji: String, val choices: List<Int>) {
    val answer: Int get() = a + b
    val adding: Boolean get() = b > 0
}

/** A counting or adding bonus round being played. Immutable, like the other runs. */
data class NumberRun(
    val rounds: List<NumberRound>,
    val roundIndex: Int = 0,
    val mistakes: Int = 0,
    val wrongPicks: Set<Int> = emptySet(),
) {
    val finished: Boolean get() = roundIndex >= rounds.size
    val current: NumberRound? get() = rounds.getOrNull(roundIndex)
    val stars: Int get() = starsFor(mistakes)

    fun isCorrect(choice: Int): Boolean = current?.answer == choice

    /** A wrong number counts once, so tapping it again isn't punished. */
    fun pickWrong(choice: Int): NumberRun =
        if (finished || isCorrect(choice) || choice in wrongPicks) this
        else copy(mistakes = mistakes + 1, wrongPicks = wrongPicks + choice)

    fun advance(): NumberRun = if (finished) this else copy(roundIndex = roundIndex + 1, wrongPicks = emptySet())

    companion object {
        const val ROUNDS = 5
        const val MAX = 10
        const val CHOICES = 3
        private val THINGS = listOf("🍎", "🦴", "⭐", "🐟", "🎾", "🌸", "🐞", "🍪")

        fun counting(random: Random = Random.Default): NumberRun =
            NumberRun(List(ROUNDS) { roundOf(random.nextInt(2, MAX + 1), 0, random) })

        /** Sums up to [MAX], each part at least 1. */
        fun adding(random: Random = Random.Default): NumberRun = NumberRun(
            List(ROUNDS) {
                val a = random.nextInt(1, MAX)
                val b = random.nextInt(1, MAX - a + 1)
                roundOf(a, b, random)
            },
        )

        /** The answer plus two different numbers close to it, all between 1 and [MAX]. */
        internal fun roundOf(a: Int, b: Int, random: Random): NumberRound {
            val answer = a + b
            val near = (1..MAX).filter { it != answer && kotlin.math.abs(it - answer) <= 3 }
            val choices = (near.shuffled(random).take(CHOICES - 1) + answer).shuffled(random)
            return NumberRound(a, b, THINGS.random(random), choices)
        }
    }
}

/** Catch the falling letters: tap every letter that makes the [target] sound. */
data class CatchRun(
    val target: String,
    /** Other letters that fall too. */
    val others: List<String>,
    val caught: Int = 0,
    val mistakes: Int = 0,
) {
    val finished: Boolean get() = caught >= NEEDED
    val stars: Int get() = starsFor(mistakes)

    fun tap(letter: String): CatchRun = when {
        finished -> this
        letter == target -> copy(caught = caught + 1)
        else -> copy(mistakes = mistakes + 1)
    }

    /** The next letter to drop: the target about 4 times in 10, so there is always one to catch. */
    fun nextLetter(random: Random): String =
        if (others.isEmpty() || random.nextFloat() < TARGET_CHANCE) target else others.random(random)

    companion object {
        const val NEEDED = 5
        const val TARGET_CHANCE = 0.4f

        /** Uses the letters of the current sound stage, so the bonus still practises sounds. */
        fun start(stage: Int, random: Random = Random.Default): CatchRun {
            val pool = Missions.trace.getOrElse(stage) { Missions.trace.first() }.letters
            val target = pool.random(random)
            return CatchRun(target, pool.filter { it != target })
        }
    }
}

/** Pop the balloons: every pop counts, and [NEEDED] pops finish the round with 3 stars. */
data class PopRun(val popped: Int = 0) {
    val finished: Boolean get() = popped >= NEEDED
    val stars: Int get() = 3
    fun pop(): PopRun = if (finished) this else copy(popped = popped + 1)

    companion object {
        const val NEEDED = 10
    }
}

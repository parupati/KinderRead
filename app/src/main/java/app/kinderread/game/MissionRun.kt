package app.kinderread.game

import app.kinderread.data.ReadingCard
import kotlin.random.Random

/** 3 stars with no slips, 2 with a couple, 1 for finishing at all. */
fun starsFor(mistakes: Int): Int = when {
    mistakes == 0 -> 3
    mistakes <= 2 -> 2
    else -> 1
}

/** One step of a mission: read [word], then tap its picture among [choices]. */
data class Round(val word: ReadingCard, val choices: List<ReadingCard>)

/** A mission being played. Immutable: every pick returns a new run. */
data class MissionRun(
    val mission: Mission,
    val rounds: List<Round>,
    val roundIndex: Int = 0,
    val mistakes: Int = 0,
    /** Pictures already tapped wrongly in this round, so they can be greyed out. */
    val wrongPicks: Set<String> = emptySet(),
) {
    val finished: Boolean get() = roundIndex >= rounds.size
    val current: Round? get() = rounds.getOrNull(roundIndex)

    /** How far the rescue vehicle has driven, 0..1. */
    val progress: Float get() = roundIndex.toFloat() / rounds.size

    val stars: Int get() = starsFor(mistakes)

    fun isCorrect(choice: ReadingCard): Boolean = current?.word?.text == choice.text

    /** A wrong pick counts once per picture, so tapping the same wrong one twice isn't punished. */
    fun pickWrong(choice: ReadingCard): MissionRun =
        if (choice.text in wrongPicks) this
        else copy(mistakes = mistakes + 1, wrongPicks = wrongPicks + choice.text)

    fun advance(): MissionRun =
        if (finished) this else copy(roundIndex = roundIndex + 1, wrongPicks = emptySet())

    companion object {
        const val ROUNDS = 5
        const val CHOICES = 3

        fun start(mission: Mission, random: Random = Random.Default): MissionRun {
            val pool = mission.words
            require(pool.size >= CHOICES) { "${mission.id} needs at least $CHOICES words" }
            val targets = pool.shuffled(random).take(mission.rounds.coerceIn(1, ROUNDS))
            val rounds = targets.map { word ->
                val others = pool.filter { it.text != word.text && it.picture != word.picture }
                val choices = (others.shuffled(random).take(CHOICES - 1) + word).shuffled(random)
                Round(word, choices)
            }
            return MissionRun(mission, rounds)
        }
    }
}

package app.kinderread.game

import kotlin.math.abs
import kotlin.random.Random

/**
 * The topics of the question game (REQUIREMENTS G-3 to G-11). Each makes its own questions;
 * [what] finishes the story line "needs help with ...".
 */
enum class QuizTopic(val what: String) {
    ADD_10("adding"), TAKE_10("taking away"), ADD_20("adding"), TAKE_20("taking away"),
    ADD_TENS("big adding"), TAKE_TENS("big taking away"), ADD_CARRY("big adding"), TAKE_BORROW("big taking away"),
    TIMES_EASY("times tables"), TIMES_5("times tables"), TIMES_9("times tables"),
    COUNT_20("counting"), MAKE_10("making ten"), MORE_FEWER("more and fewer"), CLOCK("telling the time"),
    SIGHT_1("words"), SIGHT_2("words"), SIGHT_3("words"), SIGHT_4("words"), SIGHT_5("words"),
    READ_PICK("reading"), MISSING_WORD("reading"), RHYME("rhyming"), FIRST_SOUND("sounds"),
    COLOURS("colours"), COLOUR_MIX("mixing paint"), SHAPES("shapes"), PATTERNS("patterns"),
    OPPOSITES("opposites"), FEELINGS("feelings"), ANIMAL_HOMES("animal homes"), WEATHER("the weather"),
    SEASONS("the seasons"), LEFT_RIGHT("left and right"), STORY_ORDER("what comes next"), ODD_ONE_OUT("sorting"),
}

enum class ShapeKind { CIRCLE, SQUARE, TRIANGLE, RECTANGLE, STAR, HEART }

/** How an answer looks. [QuizChoice.name] is what it is called aloud. */
sealed interface ChoiceLook {
    data class Text(val text: String) : ChoiceLook
    data class Emoji(val emoji: String) : ChoiceLook
    data class Paint(val argb: Long) : ChoiceLook
    data class Shape(val kind: ShapeKind) : ChoiceLook
    data class Count(val emoji: String, val n: Int) : ChoiceLook
}

data class QuizChoice(val name: String, val look: ChoiceLook)

/** What the question shows above the answers. */
sealed interface QuizPicture {
    data object None : QuizPicture
    /** One or more emoji, big. */
    data class Emoji(val emoji: String) : QuizPicture
    /** Groups of things for adding (several groups) or taking away (one group, the last [gone] fade). */
    data class Things(val emoji: String, val groups: List<Int>, val gone: Int = 0) : QuizPicture
    /** Two numbers as tens sticks and ones cubes. */
    data class Blocks(val a: Int, val b: Int, val plus: Boolean) : QuizPicture
    /** [groups] boxes with [each] things in each. */
    data class Groups(val groups: Int, val each: Int, val emoji: String) : QuizPicture
    data class Clock(val hour: Int, val minute: Int) : QuizPicture
    data class Mix(val a: Long, val b: Long) : QuizPicture
    data class TenFrame(val filled: Int) : QuizPicture
    /** A big "hear the word" button. */
    data class Listen(val word: String) : QuizPicture
    /** A sentence to read, with a picture beside it when [emoji] isn't blank. */
    data class Sentence(val text: String, val emoji: String = "") : QuizPicture
}

/**
 * One question. [say] is read aloud; [show] is a short line shown big (a sum, a word), or blank.
 * [sound] is a letter whose recorded sound ends the question (first sounds).
 * [readOnMiss] is read aloud after a wrong answer instead of a plain "Try again!".
 */
data class QuizRound(
    val say: String,
    val show: String,
    val picture: QuizPicture,
    val choices: List<QuizChoice>,
    val answer: Int,
    val sound: String? = null,
    val readOnMiss: String? = null,
) {
    init {
        require(answer in choices.indices) { "answer out of range" }
        require(choices.map { it.name }.toSet().size == choices.size) { "answers must differ: $choices" }
    }
    val right: QuizChoice get() = choices[answer]
}

/** A question game being played at the place [id]. Immutable, like the other runs. */
data class QuizRun(
    val id: String,
    val topic: QuizTopic,
    val rounds: List<QuizRound>,
    val roundIndex: Int = 0,
    val mistakes: Int = 0,
    val wrongPicks: Set<Int> = emptySet(),
    /** The place's name, shown at the top. */
    val title: String = "",
) {
    val finished: Boolean get() = roundIndex >= rounds.size
    val current: QuizRound? get() = rounds.getOrNull(roundIndex)
    val stars: Int get() = starsFor(mistakes)
    val progress: Float get() = roundIndex.toFloat() / rounds.size.coerceAtLeast(1)

    fun isCorrect(index: Int): Boolean = current?.answer == index

    /** A wrong answer counts once, so tapping it again isn't punished. */
    fun pickWrong(index: Int): QuizRun {
        val round = current ?: return this
        return if (index !in round.choices.indices || isCorrect(index) || index in wrongPicks) this
        else copy(mistakes = mistakes + 1, wrongPicks = wrongPicks + index)
    }

    fun advance(): QuizRun = if (finished) this else copy(roundIndex = roundIndex + 1, wrongPicks = emptySet())

    companion object {
        /** [rounds] questions of [topic], none asked twice when the topic has enough. */
        fun start(id: String, topic: QuizTopic, rounds: Int, random: Random = Random.Default, title: String = ""): QuizRun {
            val out = mutableListOf<QuizRound>()
            var tries = 0
            while (out.size < rounds.coerceAtLeast(1)) {
                val r = Quiz.round(topic, random)
                tries++
                if (out.none { it.say == r.say && it.show == r.show } || tries > 50) out += r
            }
            return QuizRun(id, topic, out, title = title)
        }
    }
}

/** Makes the questions. Plain Kotlin, so every topic is unit-tested on the JVM. */
object Quiz {

    private val THINGS = listOf("🍎", "🦴", "⭐", "🐟", "🎾", "🌸", "🐞", "🍪", "🧁", "🍓")

    fun round(topic: QuizTopic, random: Random): QuizRound = when (topic) {
        QuizTopic.ADD_10 -> small(random, plus = true, max = 10)
        QuizTopic.TAKE_10 -> small(random, plus = false, max = 10)
        QuizTopic.ADD_20 -> small(random, plus = true, max = 20)
        QuizTopic.TAKE_20 -> small(random, plus = false, max = 20)
        QuizTopic.ADD_TENS -> big(random, plus = true, regroup = false)
        QuizTopic.TAKE_TENS -> big(random, plus = false, regroup = false)
        QuizTopic.ADD_CARRY -> big(random, plus = true, regroup = true)
        QuizTopic.TAKE_BORROW -> big(random, plus = false, regroup = true)
        QuizTopic.TIMES_EASY -> times(random.nextInt(1, 6), listOf(1, 2, 5, 10).random(random), random)
        QuizTopic.TIMES_5 -> times(random.nextInt(1, 6), random.nextInt(1, 6), random)
        QuizTopic.TIMES_9 -> times(random.nextInt(2, 10), random.nextInt(2, 10), random)
        QuizTopic.COUNT_20 -> count(random)
        QuizTopic.MAKE_10 -> makeTen(random)
        QuizTopic.MORE_FEWER -> moreFewer(random)
        QuizTopic.CLOCK -> clock(random)
        QuizTopic.SIGHT_1 -> sight(0, random)
        QuizTopic.SIGHT_2 -> sight(1, random)
        QuizTopic.SIGHT_3 -> sight(2, random)
        QuizTopic.SIGHT_4 -> sight(3, random)
        QuizTopic.SIGHT_5 -> sight(4, random)
        QuizTopic.READ_PICK -> readPick(random)
        QuizTopic.MISSING_WORD -> missingWord(random)
        QuizTopic.RHYME -> rhyme(random)
        QuizTopic.FIRST_SOUND -> firstSound(random)
        QuizTopic.COLOURS -> colour(random)
        QuizTopic.COLOUR_MIX -> colourMix(random)
        QuizTopic.SHAPES -> shape(random)
        QuizTopic.PATTERNS -> pattern(random)
        QuizTopic.OPPOSITES -> opposite(random)
        QuizTopic.FEELINGS -> feeling(random)
        QuizTopic.ANIMAL_HOMES -> pairQuestion(QuizContent.HOMES, random) { "Where does the $it live?" }
        QuizTopic.WEATHER -> weather(random)
        QuizTopic.SEASONS -> season(random)
        QuizTopic.LEFT_RIGHT -> leftRight(random)
        QuizTopic.STORY_ORDER -> storyOrder(random)
        QuizTopic.ODD_ONE_OUT -> oddOneOut(random)
    }

    // ---- Shared helpers ----

    /** Puts [right] among [wrong] in a random order. */
    private fun choose(right: QuizChoice, wrong: List<QuizChoice>, random: Random): Pair<List<QuizChoice>, Int> {
        val all = (wrong + right).shuffled(random)
        return all to all.indexOf(right)
    }

    private fun number(n: Int) = QuizChoice("$n", ChoiceLook.Text("$n"))

    /** The answer and two other numbers from [near], all different and at least [min]. */
    private fun numberRound(
        answer: Int, near: List<Int>, min: Int, say: String, show: String, picture: QuizPicture, random: Random,
    ): QuizRound {
        val others = near.distinct().filter { it != answer && it >= min }.shuffled(random).take(2).toMutableList()
        var step = 1
        while (others.size < 2) { // a fallback that can't run dry
            val n = answer + step
            if (n != answer && n >= min && n !in others) others += n
            step = if (step > 0) -step else -step + 1
        }
        val (choices, index) = choose(number(answer), others.map(::number), random)
        return QuizRound(say, show, picture, choices, index)
    }

    // ---- Math ----

    /** Adding or taking away up to [max], drawn as pictures. Answers are at least 1. */
    internal fun small(random: Random, plus: Boolean, max: Int): QuizRound {
        val emoji = THINGS.random(random)
        return if (plus) {
            val low = if (max > 10) 11 else 2
            val sum = random.nextInt(low, max + 1)
            val a = random.nextInt(1, sum)
            val b = sum - a
            numberRound(
                sum, listOf(sum - 2, sum - 1, sum + 1, sum + 2), 1,
                "$a plus $b makes how many?", "$a + $b = ?", QuizPicture.Things(emoji, listOf(a, b)), random,
            )
        } else {
            val a = random.nextInt(if (max > 10) 11 else 3, max + 1)
            val b = random.nextInt(1, a)
            val left = a - b
            numberRound(
                left, listOf(left - 1, left + 1, left + 2, a), 1,
                "$a take away $b leaves how many?", "$a − $b = ?", QuizPicture.Things(emoji, listOf(a), gone = b), random,
            )
        }
    }

    /**
     * Two-digit sums up to 99. Without [regroup] the ones never carry or borrow (23 + 14);
     * with it they always do (38 + 25). A wrong answer is the "forgot to carry" number.
     */
    internal fun big(random: Random, plus: Boolean, regroup: Boolean): QuizRound {
        var a: Int
        var b: Int
        while (true) {
            if (plus) {
                a = random.nextInt(11, 90)
                b = random.nextInt(11, 90)
                val carries = a % 10 + b % 10 >= 10
                if (a + b <= 99 && carries == regroup) break
            } else {
                a = random.nextInt(21, 100)
                b = random.nextInt(11, a)
                val borrows = b % 10 > a % 10
                if (a - b >= 1 && borrows == regroup) break
            }
        }
        val answer = if (plus) a + b else a - b
        val op = if (plus) "+" else "−"
        val words = if (plus) "plus" else "take away"
        return numberRound(
            answer, listOf(answer - 10, answer + 10, answer - 1, answer + 1), 0,
            "What is $a $words $b?", "$a $op $b = ?", QuizPicture.Blocks(a, b, plus), random,
        )
    }

    /** [groups] boxes with [each] in each: how many in all? */
    internal fun times(groups: Int, each: Int, random: Random): QuizRound {
        val answer = groups * each
        val emoji = THINGS.random(random)
        val word = if (groups == 1) "group" else "groups"
        return numberRound(
            answer, listOf(answer - each, answer + each, answer - 1, answer + 1, groups + each), 1,
            "$groups $word of $each. How many in all?", "$groups × $each = ?", QuizPicture.Groups(groups, each, emoji), random,
        )
    }

    private fun count(random: Random): QuizRound {
        val n = random.nextInt(11, 21)
        return numberRound(
            n, listOf(n - 2, n - 1, n + 1, n + 2), 1,
            "How many? Count them!", "", QuizPicture.Things(THINGS.random(random), listOf(n)), random,
        )
    }

    private fun makeTen(random: Random): QuizRound {
        val filled = random.nextInt(1, 10)
        val answer = 10 - filled
        return numberRound(
            answer, listOf(answer - 1, answer + 1, answer + 2, filled), 1,
            "$filled and how many more make 10?", "$filled + ? = 10", QuizPicture.TenFrame(filled), random,
        )
    }

    private fun moreFewer(random: Random): QuizRound {
        val emoji = THINGS.random(random)
        val a = random.nextInt(1, 10)
        var b = random.nextInt(1, 10)
        while (b == a || abs(a - b) < 2) b = random.nextInt(1, 10)
        val more = random.nextBoolean()
        val choices = listOf(QuizChoice("$a", ChoiceLook.Count(emoji, a)), QuizChoice("$b", ChoiceLook.Count(emoji, b)))
        val answer = if (more == (a > b)) 0 else 1
        return QuizRound(if (more) "Which has more?" else "Which has fewer?", if (more) "More?" else "Fewer?", QuizPicture.None, choices, answer)
    }

    private fun timeName(hour: Int, minute: Int) = if (minute == 0) "$hour o'clock" else "half past $hour"
    private fun timeText(hour: Int, minute: Int) = "$hour:${if (minute == 0) "00" else "30"}"

    internal fun clock(random: Random): QuizRound {
        val hour = random.nextInt(1, 13)
        val minute = if (random.nextInt(3) == 0) 30 else 0
        val right = QuizChoice(timeName(hour, minute), ChoiceLook.Text(timeText(hour, minute)))
        val otherHours = (1..12).filter { it != hour }.shuffled(random)
        val wrong = listOf(
            QuizChoice(timeName(otherHours[0], minute), ChoiceLook.Text(timeText(otherHours[0], minute))),
            QuizChoice(timeName(otherHours[1], 30 - minute), ChoiceLook.Text(timeText(otherHours[1], 30 - minute))),
        )
        val (choices, index) = choose(right, wrong, random)
        return QuizRound("What time is it?", "", QuizPicture.Clock(hour, minute), choices, index)
    }

    // ---- Reading ----

    private fun word(w: String) = QuizChoice(w, ChoiceLook.Text(w))

    internal fun sight(set: Int, random: Random): QuizRound {
        val words = QuizContent.SIGHT_SETS[set]
        val target = words.random(random)
        val pool = QuizContent.SIGHT_SETS.take(set + 1).flatten().filter { it != target }
        // Look-alikes first (same first letter or same length), so the child has to really look.
        val alike = pool.filter { it.first() == target.first() || it.length == target.length }.shuffled(random)
        val wrong = (alike + pool.shuffled(random)).distinct().take(2)
        val (choices, index) = choose(word(target), wrong.map(::word), random)
        return QuizRound("Find the word: $target.", "", QuizPicture.Listen(target), choices, index)
    }

    internal fun readPick(random: Random): QuizRound {
        val s = QuizContent.READ_PICK.random(random)
        val right = emojiChoice(s.right)
        val wrong = s.wrong.map { emojiChoice(it) }
        val (choices, index) = choose(right, wrong, random)
        return QuizRound(
            "Read the sentence, then tap its picture.", "", QuizPicture.Sentence(s.text), choices, index,
            readOnMiss = s.text,
        )
    }

    internal fun missingWord(random: Random): QuizRound {
        val m = QuizContent.MISSING.random(random)
        val (choices, index) = choose(word(m.answer), m.wrong.map(::word), random)
        return QuizRound("Which word is missing?", "", QuizPicture.Sentence(m.text, m.emoji), choices, index)
    }

    private fun emojiChoice(item: QuizContent.Named) = QuizChoice(item.name, ChoiceLook.Emoji(item.emoji))

    internal fun rhyme(random: Random): QuizRound {
        val family = QuizContent.RHYMES.random(random)
        val (target, match) = family.shuffled(random).take(2)
        val wrong = QuizContent.RHYMES.filter { it !== family }.shuffled(random).take(2).map { it.random(random) }
        val (choices, index) = choose(emojiChoice(match), wrong.map(::emojiChoice), random)
        return QuizRound(
            "Which one rhymes with ${target.name}?", target.name, QuizPicture.Emoji(target.emoji), choices, index,
            readOnMiss = "Which one rhymes with ${target.name}? ${choices.joinToString(", ") { it.name }}?",
        )
    }

    internal fun firstSound(random: Random): QuizRound {
        val letters = QuizContent.FIRST_SOUNDS.keys.shuffled(random)
        val target = letters[0]
        val right = QuizContent.FIRST_SOUNDS.getValue(target).random(random)
        val wrong = letters.drop(1).take(2).map { QuizContent.FIRST_SOUNDS.getValue(it).random(random) }
        val (choices, index) = choose(emojiChoice(right), wrong.map(::emojiChoice), random)
        return QuizRound(
            "Which one starts with", "", QuizPicture.None, choices, index, sound = target,
            readOnMiss = choices.joinToString(", ") { it.name } + "?",
        )
    }

    // ---- Colours, shapes and patterns ----

    private fun paint(c: QuizContent.Colour) = QuizChoice(c.name, ChoiceLook.Paint(c.argb))

    internal fun colour(random: Random): QuizRound {
        val target = QuizContent.PRIMARY.random(random)
        val wrong = QuizContent.COLOURS.filter { it != target }.shuffled(random).take(2)
        val (choices, index) = choose(paint(target), wrong.map(::paint), random)
        return QuizRound("Tap the ${target.name} paint!", target.name, QuizPicture.None, choices, index)
    }

    internal fun colourMix(random: Random): QuizRound {
        val mix = QuizContent.MIXES.random(random)
        val (choices, index) = choose(paint(mix.makes), QuizContent.MIXES.filter { it != mix }.map { paint(it.makes) }, random)
        return QuizRound(
            "${mix.a.name.replaceFirstChar { it.uppercase() }} and ${mix.b.name} make what colour?", "",
            QuizPicture.Mix(mix.a.argb, mix.b.argb), choices, index,
        )
    }

    private fun shapeName(k: ShapeKind) = k.name.lowercase()

    internal fun shape(random: Random): QuizRound {
        val kinds = ShapeKind.entries.shuffled(random)
        val target = kinds[0]
        val (choices, index) = choose(
            QuizChoice(shapeName(target), ChoiceLook.Shape(target)),
            kinds.drop(1).take(2).map { QuizChoice(shapeName(it), ChoiceLook.Shape(it)) }, random,
        )
        return QuizRound("Tap the ${shapeName(target)}!", shapeName(target), QuizPicture.None, choices, index)
    }

    internal fun pattern(random: Random): QuizRound {
        val items = QuizContent.PATTERN_ITEMS.shuffled(random).take(4)
        val unit = when (random.nextInt(3)) {
            0 -> listOf(items[0], items[1])
            1 -> listOf(items[0], items[0], items[1])
            else -> listOf(items[0], items[1], items[2])
        }
        val shown = List(5) { unit[it % unit.size] }
        val next = unit[shown.size % unit.size]
        val decoys = items.filter { it != next }.take(2)
        val (choices, index) = choose(emojiChoice(next), decoys.map(::emojiChoice), random)
        return QuizRound(
            "What comes next?", "", QuizPicture.Emoji(shown.joinToString("") { it.emoji } + "❓"), choices, index,
        )
    }

    // ---- More fun to learn ----

    internal fun opposite(random: Random): QuizRound {
        val pair = QuizContent.OPPOSITES.random(random)
        val (shown, answer) = if (random.nextBoolean()) pair.first to pair.second else pair.second to pair.first
        val wrong = QuizContent.OPPOSITES.filter { it != pair }.shuffled(random).take(2).map { if (random.nextBoolean()) it.first else it.second }
        val (choices, index) = choose(emojiChoice(answer), wrong.map(::emojiChoice), random)
        return QuizRound("What is the opposite of ${shown.name}?", shown.name, QuizPicture.Emoji(shown.emoji), choices, index)
    }

    internal fun feeling(random: Random): QuizRound {
        val story = QuizContent.FEELING_STORIES.random(random)
        val right = QuizContent.FEELINGS.first { it.name == story.feeling }
        val wrong = QuizContent.FEELINGS.filter { it != right }.shuffled(random).take(2)
        val (choices, index) = choose(emojiChoice(right), wrong.map(::emojiChoice), random)
        return QuizRound("${story.text} How does the ${story.who} feel?", "", QuizPicture.Emoji(story.emoji), choices, index)
    }

    /** "Where does the bee live?": the thing named on the left, its partner as the answer. */
    private fun pairQuestion(pairs: List<Pair<QuizContent.Named, QuizContent.Named>>, random: Random, say: (String) -> String): QuizRound {
        val pair = pairs.random(random)
        val wrong = pairs.filter { it != pair }.shuffled(random).take(2).map { emojiChoice(it.second) }
        val (choices, index) = choose(emojiChoice(pair.second), wrong, random)
        return QuizRound(say(pair.first.name), pair.first.name, QuizPicture.Emoji(pair.first.emoji), choices, index)
    }

    internal fun weather(random: Random): QuizRound {
        val w = QuizContent.WEATHER.random(random)
        val right = w.things.random(random)
        val wrong = QuizContent.WEATHER.filter { it != w }.shuffled(random).take(2).map { it.things.random(random) }
        val (choices, index) = choose(emojiChoice(right), wrong.map(::emojiChoice), random)
        return QuizRound("It's ${w.name}! What should we take?", w.name, QuizPicture.Emoji(w.emoji), choices, index)
    }

    internal fun season(random: Random): QuizRound {
        val seasons = QuizContent.SEASONS
        val i = random.nextInt(seasons.size)
        val now = seasons[i]
        val next = seasons[(i + 1) % seasons.size]
        val wrong = seasons.filter { it != next && it != now }.shuffled(random).take(2)
        val (choices, index) = choose(emojiChoice(next), wrong.map(::emojiChoice), random)
        return QuizRound("After ${now.name} comes which season?", now.name, QuizPicture.Emoji(now.emoji), choices, index)
    }

    /** Three animals in a row; the order on screen is the order here, so it is never shuffled. */
    internal fun leftRight(random: Random): QuizRound {
        val row = QuizContent.ANIMALS.shuffled(random).take(3)
        val side = random.nextInt(3)
        val where = listOf("on the left", "in the middle", "on the right")[side]
        val choices = row.map(::emojiChoice)
        return QuizRound("Tap the animal $where!", where, QuizPicture.None, choices, side)
    }

    internal fun storyOrder(random: Random): QuizRound {
        val story = QuizContent.STORIES.random(random)
        val wrong = QuizContent.STORIES.filter { it !== story }.shuffled(random).take(2).map { it.last() }
        val (choices, index) = choose(emojiChoice(story.last()), wrong.map(::emojiChoice), random)
        return QuizRound(
            "What happens next?", "", QuizPicture.Emoji(story.dropLast(1).joinToString(" ➜ ") { it.emoji } + " ➜ ❓"), choices, index,
        )
    }

    internal fun oddOneOut(random: Random): QuizRound {
        val sets = QuizContent.GROUPS.shuffled(random)
        val same = sets[0].items.shuffled(random).take(2)
        val odd = sets[1].items.random(random)
        val (choices, index) = choose(emojiChoice(odd), same.map(::emojiChoice), random)
        return QuizRound("Which one does not belong?", "", QuizPicture.None, choices, index)
    }
}

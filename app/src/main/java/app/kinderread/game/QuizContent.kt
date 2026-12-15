package app.kinderread.game

/**
 * The words, sentences and pictures of the question game. To add some, add a line here;
 * `QuizTest` checks every entry is usable (no blank names, enough answers, no repeats).
 */
object QuizContent {

    /** Something with a picture and the word said aloud for it. */
    data class Named(val emoji: String, val name: String)

    private fun n(emoji: String, name: String) = Named(emoji, name)

    // ---- Sight words (G-8): 40 kindergarten words in 5 sets of 8 ----

    val SIGHT_SETS: List<List<String>> = listOf(
        listOf("the", "a", "I", "is", "see", "go", "my", "we"),
        listOf("and", "you", "can", "to", "in", "it", "like", "me"),
        listOf("he", "she", "said", "was", "look", "come", "here", "for"),
        listOf("they", "have", "are", "do", "what", "this", "play", "with"),
        listOf("where", "there", "one", "two", "three", "little", "big", "down"),
    )

    // ---- Sentences (G-9): short-vowel words and sight words only ----

    /** A sentence, its picture, and pictures that differ by one word. */
    data class ReadPick(val text: String, val right: Named, val wrong: List<Named>)

    val READ_PICK: List<ReadPick> = listOf(
        ReadPick("The cat is on the bed.", n("🐱🛏️", "a cat on a bed"), listOf(n("🐶🛏️", "a dog on a bed"), n("🐱📦", "a cat in a box"))),
        ReadPick("The dog has a hat.", n("🐶👒", "a dog with a hat"), listOf(n("🐱👒", "a cat with a hat"), n("🐶👜", "a dog with a bag"))),
        ReadPick("A fish is in a cup.", n("🐟🥤", "a fish in a cup"), listOf(n("🐟📦", "a fish in a box"), n("🐛🥤", "a bug in a cup"))),
        ReadPick("A bug is on a log.", n("🐛🪵", "a bug on a log"), listOf(n("🐸🪵", "a frog on a log"), n("🐛🛏️", "a bug on a bed"))),
        ReadPick("A fox is in the box.", n("🦊📦", "a fox in a box"), listOf(n("🐶📦", "a dog in a box"), n("🦊🛏️", "a fox on a bed"))),
        ReadPick("The bat has a bag.", n("🦇👜", "a bat with a bag"), listOf(n("🐀👜", "a rat with a bag"), n("🦇👒", "a bat with a hat"))),
        ReadPick("I see a red bus.", n("🚌", "a red bus"), listOf(n("🚐", "a van"), n("🚢", "a ship"))),
        ReadPick("The duck is in the van.", n("🦆🚐", "a duck in a van"), listOf(n("🐔🚐", "a hen in a van"), n("🦆🚌", "a duck in a bus"))),
        ReadPick("A pig can sit.", n("🐷🪑", "a pig on a chair"), listOf(n("🐷🏃", "a pig that runs"), n("🐱🪑", "a cat on a chair"))),
    )

    data class Missing(val text: String, val emoji: String, val answer: String, val wrong: List<String>)

    val MISSING: List<Missing> = listOf(
        Missing("The cat sat on the ___.", "🐱🛏️", "bed", listOf("sun", "pig")),
        Missing("I can see the ___.", "☀️", "sun", listOf("hat", "mop")),
        Missing("A ___ is in the net.", "🐟", "fish", listOf("bed", "hat")),
        Missing("We go on the ___.", "🚌", "bus", listOf("log", "pin")),
        Missing("My ___ is red.", "👒", "hat", listOf("sun", "dog")),
        Missing("The ___ can run.", "🐶", "dog", listOf("cup", "bed")),
        Missing("I have a big ___.", "📦", "box", listOf("hen", "lip")),
        Missing("The ___ is in the box.", "🦊📦", "fox", listOf("bus", "jam")),
    )

    /** Build-the-sentence sentences, with the picture shown above the slots. */
    val BUILD_SENTENCES: List<Pair<String, String>> = listOf(
        "I see a cat." to "🐱",
        "The dog can run." to "🐶",
        "A pig is big." to "🐷",
        "We like the sun." to "☀️",
        "The bus is red." to "🚌",
        "My hat is red." to "👒",
        "Look at the fish." to "🐟",
        "The hen can sit." to "🐔",
    )

    /** Extra word tiles for build the sentence: one is added that isn't in the sentence. */
    val SENTENCE_DECOYS: List<String> = listOf("dog", "sun", "big", "go", "see", "cat", "hop", "bed")

    // ---- Sounds (G-11) ----

    val RHYMES: List<List<Named>> = listOf(
        listOf(n("🐱", "cat"), n("👒", "hat"), n("🦇", "bat")),
        listOf(n("🐶", "dog"), n("🪵", "log"), n("🐸", "frog")),
        listOf(n("🐝", "bee"), n("🌳", "tree"), n("🔑", "key")),
        listOf(n("🌙", "moon"), n("🥄", "spoon")),
        listOf(n("🐻", "bear"), n("🍐", "pear"), n("🪑", "chair")),
        listOf(n("🚗", "car"), n("⭐", "star"), n("🫙", "jar")),
        listOf(n("🐭", "mouse"), n("🏠", "house")),
        listOf(n("⛵", "boat"), n("🐐", "goat"), n("🧥", "coat")),
    )

    /** Pictures by the letter they start with; the keys are letters with recorded sounds. */
    val FIRST_SOUNDS: Map<String, List<Named>> = mapOf(
        "b" to listOf(n("🐝", "bee"), n("🍌", "banana"), n("🚌", "bus")),
        "d" to listOf(n("🐶", "dog"), n("🦆", "duck"), n("🥁", "drum")),
        "f" to listOf(n("🐟", "fish"), n("🦊", "fox"), n("🐸", "frog")),
        "h" to listOf(n("👒", "hat"), n("🐔", "hen"), n("🏠", "house")),
        "m" to listOf(n("🌙", "moon"), n("🐭", "mouse"), n("🐵", "monkey")),
        "p" to listOf(n("🐷", "pig"), n("🍐", "pear"), n("🍕", "pizza")),
        "s" to listOf(n("☀️", "sun"), n("🐍", "snake"), n("🧦", "sock")),
        "t" to listOf(n("🐯", "tiger"), n("🌳", "tree"), n("🍅", "tomato")),
    )

    // ---- Colours, shapes and patterns (G-10) ----

    data class Colour(val name: String, val argb: Long)

    val RED = Colour("red", 0xFFE53935)
    val BLUE = Colour("blue", 0xFF1E6FD9)
    val YELLOW = Colour("yellow", 0xFFFFC21A)
    val GREEN = Colour("green", 0xFF2E9E4F)
    val ORANGE = Colour("orange", 0xFFFF8A00)
    val PURPLE = Colour("purple", 0xFF8E3BC9)

    val PRIMARY: List<Colour> = listOf(RED, BLUE, YELLOW)
    val COLOURS: List<Colour> = listOf(RED, BLUE, YELLOW, GREEN, ORANGE, PURPLE)

    data class ColourMix(val a: Colour, val b: Colour, val makes: Colour)

    val MIXES: List<ColourMix> = listOf(
        ColourMix(RED, YELLOW, ORANGE),
        ColourMix(BLUE, YELLOW, GREEN),
        ColourMix(RED, BLUE, PURPLE),
    )

    val PATTERN_ITEMS: List<Named> = listOf(
        n("🍓", "strawberry"), n("🍌", "banana"), n("🍇", "grapes"), n("🍊", "orange"),
        n("⭐", "star"), n("🌙", "moon"), n("🐟", "fish"), n("🌸", "flower"),
    )

    // ---- More fun to learn (G-11) ----

    val OPPOSITES: List<Pair<Named, Named>> = listOf(
        n("🔥", "hot") to n("🧊", "cold"),
        n("🐘", "big") to n("🐭", "small"),
        n("⬆️", "up") to n("⬇️", "down"),
        n("☀️", "day") to n("🌙", "night"),
        n("🐆", "fast") to n("🐢", "slow"),
        n("😀", "happy") to n("😢", "sad"),
    )

    val FEELINGS: List<Named> = listOf(
        n("😀", "happy"), n("😢", "sad"), n("😠", "cross"), n("😨", "scared"), n("😴", "sleepy"), n("😮", "surprised"),
    )

    data class FeelingStory(val text: String, val who: String, val emoji: String, val feeling: String)

    val FEELING_STORIES: List<FeelingStory> = listOf(
        FeelingStory("The bunny got a big hug.", "bunny", "🐰🤗", "happy"),
        FeelingStory("The kitten lost its ball.", "kitten", "🐱🎾", "sad"),
        FeelingStory("Thunder went boom!", "puppy", "🐶⛈️", "scared"),
        FeelingStory("It's bedtime and the owl yawns.", "owl", "🦉🌙", "sleepy"),
        FeelingStory("Someone took the fox's toy.", "fox", "🦊🧸", "cross"),
        FeelingStory("A balloon popped next to the duck!", "duck", "🦆🎈", "surprised"),
    )

    val HOMES: List<Pair<Named, Named>> = listOf(
        n("🐦", "bird") to n("🪹", "nest"),
        n("🕷️", "spider") to n("🕸️", "web"),
        n("🐟", "fish") to n("🌊", "sea"),
        n("🐧", "penguin") to n("🧊", "ice"),
        n("🐪", "camel") to n("🏜️", "desert"),
        n("🐒", "monkey") to n("🌳", "tree"),
    )

    data class Weather(val name: String, val emoji: String, val things: List<Named>)

    val WEATHER: List<Weather> = listOf(
        Weather("rainy", "🌧️", listOf(n("☂️", "umbrella"), n("🥾", "boots"))),
        Weather("sunny", "☀️", listOf(n("🕶️", "sunglasses"), n("🧢", "cap"))),
        Weather("snowy", "❄️", listOf(n("🧤", "mittens"), n("🧣", "scarf"))),
        Weather("windy", "💨", listOf(n("🪁", "kite"))),
    )

    /** In order: after the last comes the first. */
    val SEASONS: List<Named> = listOf(n("🌸", "spring"), n("☀️", "summer"), n("🍂", "autumn"), n("❄️", "winter"))

    val ANIMALS: List<Named> = listOf(
        n("🐶", "dog"), n("🐱", "cat"), n("🐰", "bunny"), n("🐷", "pig"), n("🐮", "cow"), n("🦆", "duck"), n("🐸", "frog"), n("🐵", "monkey"),
    )

    /** Things that happen in order; the child picks the last one. */
    val STORIES: List<List<Named>> = listOf(
        listOf(n("🥚", "egg"), n("🐣", "hatching chick"), n("🐥", "chick")),
        listOf(n("🌰", "seed"), n("🌱", "sprout"), n("🌳", "tree")),
        listOf(n("☁️", "cloud"), n("🌧️", "rain"), n("🌈", "rainbow")),
        listOf(n("🌅", "morning"), n("☀️", "day"), n("🌙", "night")),
        listOf(n("❄️", "snow"), n("⛄", "snowman"), n("💧", "melted snowman")),
        listOf(n("🥣", "mixing"), n("🔥", "baking"), n("🎂", "cake")),
    )

    data class Group(val name: String, val items: List<Named>)

    val GROUPS: List<Group> = listOf(
        Group("fruit", listOf(n("🍎", "apple"), n("🍌", "banana"), n("🍇", "grapes"), n("🍐", "pear"))),
        Group("animals", listOf(n("🐶", "dog"), n("🐱", "cat"), n("🐰", "bunny"), n("🐮", "cow"))),
        Group("things that go", listOf(n("🚗", "car"), n("🚌", "bus"), n("🚲", "bike"), n("🚂", "train"))),
        Group("sea animals", listOf(n("🐙", "octopus"), n("🐬", "dolphin"), n("🦀", "crab"), n("🐳", "whale"))),
        Group("clothes", listOf(n("👕", "shirt"), n("👖", "trousers"), n("🧦", "socks"), n("🧢", "cap"))),
    )
}

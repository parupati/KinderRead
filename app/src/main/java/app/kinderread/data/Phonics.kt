package app.kinderread.data

/**
 * What a letter group sounds like when a child sounds a word out: its *sound*, not its *name*.
 *
 * Each sound has a recorded clip (res/raw/phonics_<key>.ogg, made by tools/phonics/generate_clips.py),
 * because a text-to-speech voice can't say a sound on its own: asked for "mmm" it says "em",
 * and "ih" comes out spelled as letters. The text in [FALLBACK_TEXT] is only used if a clip
 * can't be played.
 */
object Phonics {

    private val VOWELS = setOf("a", "e", "i", "o", "u", "ee", "oo", "ai", "oa", "ay")

    /** Keys of the recorded clips. */
    val CLIP_KEYS: Set<String> = setOf(
        "a", "e", "i", "o", "u", "ee", "oo", "ai", "oa",
        "b", "c", "d", "f", "g", "h", "j", "l", "m", "n", "p", "r", "s", "t", "v", "w", "x", "y", "z",
        "sh", "ch", "th", "ng",
    )

    /** Letter groups that make the same sound as another clip. */
    private val SAME_SOUND = mapOf("k" to "c", "ck" to "c", "ay" to "ai", "ll" to "l", "ss" to "s", "ff" to "f")

    private val FALLBACK_TEXT: Map<String, String> = mapOf(
        "a" to "ah", "e" to "eh", "i" to "ih", "o" to "aw", "u" to "uh",
        "ee" to "ee", "oo" to "ooo", "ai" to "ay", "ay" to "ay", "oa" to "oh",
        "b" to "buh", "c" to "kuh", "d" to "duh", "f" to "fff", "g" to "guh",
        "h" to "huh", "j" to "juh", "k" to "kuh", "l" to "lll", "m" to "mmm",
        "n" to "nnn", "p" to "puh", "r" to "rrr", "s" to "sss", "t" to "tuh",
        "v" to "vvv", "w" to "wuh", "x" to "ks", "y" to "yuh", "z" to "zzz",
        "sh" to "shh", "ch" to "chuh", "th" to "thh", "ck" to "kuh",
        "ll" to "lll", "ss" to "sss", "ff" to "fff", "ng" to "ng",
    )

    /** The recorded clip for this letter group, or null if there isn't one. */
    fun clipOf(grapheme: String): String? {
        val g = grapheme.lowercase()
        return (SAME_SOUND[g] ?: g).takeIf { it in CLIP_KEYS }
    }

    /** Text for the speech engine when no clip can be played. */
    fun soundOf(grapheme: String): String = FALLBACK_TEXT[grapheme.lowercase()] ?: grapheme

    fun isVowel(grapheme: String): Boolean = grapheme.lowercase() in VOWELS
}

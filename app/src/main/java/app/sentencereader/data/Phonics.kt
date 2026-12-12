package app.sentencereader.data

/**
 * Maps a letter group to text the speech engine pronounces like the letter's *sound*
 * (what a child says when sounding out), not the letter's *name*.
 * These are approximations tuned for the default Google TTS voice; adjust to taste.
 */
object Phonics {

    private val VOWELS = setOf("a", "e", "i", "o", "u", "ee", "oo", "ai", "oa", "ay")

    private val SOUNDS: Map<String, String> = mapOf(
        // short vowels
        "a" to "ah", "e" to "eh", "i" to "ih", "o" to "aw", "u" to "uh",
        // long / team vowels
        "ee" to "ee", "oo" to "ooo", "ai" to "ay", "ay" to "ay", "oa" to "oh",
        // consonants (short, clipped where the sound can't be held)
        "b" to "buh", "c" to "kuh", "d" to "duh", "f" to "fff", "g" to "guh",
        "h" to "huh", "j" to "juh", "k" to "kuh", "l" to "lll", "m" to "mmm",
        "n" to "nnn", "p" to "puh", "r" to "rrr", "s" to "sss", "t" to "tuh",
        "v" to "vvv", "w" to "wuh", "x" to "ks", "y" to "yuh", "z" to "zzz",
        // digraphs and doubles
        "sh" to "shh", "ch" to "chuh", "th" to "thh", "ck" to "kuh",
        "ll" to "lll", "ss" to "sss", "ff" to "fff", "ng" to "ng",
    )

    fun soundOf(grapheme: String): String = SOUNDS[grapheme.lowercase()] ?: grapheme

    fun isVowel(grapheme: String): Boolean = grapheme.lowercase() in VOWELS
}

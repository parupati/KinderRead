package app.kinderread.speech

import app.kinderread.data.Phonics
import org.junit.Assert.assertEquals
import org.junit.Test

class PhonicsClipsTest {

    @Test
    fun everyClipKey_hasASoundFile() {
        assertEquals(Phonics.CLIP_KEYS, PhonicsClips.byKey.keys)
    }
}

package app.kinderread.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.util.Log
import app.kinderread.R

/**
 * The app's own sounds: the bubble pop, the success tune, and the looping background music.
 * All three are bundled files (res/raw), played offline. Only ReaderViewModel calls this.
 *
 * Every failure is logged and ignored: a missing or broken sound never stops a game.
 */
class Sounds(context: Context) {

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build()
    private val loaded = mutableSetOf<Int>()

    init {
        // Set before loading, so no "loaded" call can be missed.
        pool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) loaded += id else Log.w(TAG, "Sound $id failed to load: $status")
        }
    }

    private val popId = pool.load(appContext, R.raw.sfx_pop, 1)
    private val successId = pool.load(appContext, R.raw.sfx_success, 1)

    private var music: MediaPlayer? = null
    private var visible = false
    private var current = 0f
    private var target = 0f

    fun pop() = play(popId, POP_VOLUME)

    fun success() = play(successId, SUCCESS_VOLUME)

    /** Fades the music to [volume] (0 to 1). 0 pauses it, so it costs nothing when switched off. */
    fun setMusicVolume(volume: Float) {
        target = volume.coerceIn(0f, 1f)
        if (visible) fade()
    }

    /** The app came to the front: carry on with the music where it left off. */
    fun appShown() {
        visible = true
        fade()
    }

    /** The app went to the background: silence at once. */
    fun appHidden() {
        visible = false
        main.removeCallbacks(fadeStep)
        current = 0f
        music?.let { runCatching { it.setVolume(0f, 0f); if (it.isPlaying) it.pause() } }
    }

    fun release() {
        main.removeCallbacks(fadeStep)
        music?.release()
        music = null
        pool.release()
    }

    private fun play(id: Int, volume: Float) {
        if (id in loaded) pool.play(id, volume, volume, 1, 0, 1f)
    }

    private fun fade() {
        main.removeCallbacks(fadeStep)
        main.post(fadeStep)
    }

    private val fadeStep: Runnable = object : Runnable {
        override fun run() {
            if (!visible) return
            val player = music ?: if (target > 0f) createMusic() ?: return else return
            current = when {
                current < target -> minOf(target, current + FADE_STEP)
                else -> maxOf(target, current - FADE_STEP)
            }
            runCatching {
                player.setVolume(current, current)
                if (current > 0f && !player.isPlaying) player.start()
                if (current == 0f && player.isPlaying) player.pause()
            }.onFailure { Log.w(TAG, "Music volume change failed", it) }
            if (current != target) main.postDelayed(this, FADE_TICK_MS)
        }
    }

    private fun createMusic(): MediaPlayer? =
        runCatching {
            MediaPlayer.create(appContext, R.raw.music_town, attributes, 0)?.apply {
                isLooping = true
                setVolume(0f, 0f)
            }
        }.onFailure { Log.w(TAG, "Music failed to load", it) }.getOrNull()
            .also { music = it }

    private companion object {
        const val TAG = "Sounds"
        const val POP_VOLUME = 0.9f
        const val SUCCESS_VOLUME = 0.8f
        /** About a third of a second from silent to the map level, and the same back down. */
        const val FADE_STEP = 0.02f
        const val FADE_TICK_MS = 25L
    }
}

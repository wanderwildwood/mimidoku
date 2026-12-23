package com.wanderwildwood.mimidoku.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.wanderwildwood.mimidoku.R

/**
 * One soft chime, rung when the sleep timer goes back to full from inside its fade.
 *
 * The book's own volume comes back at the same moment, but late in a fade it is coming back
 * from nothing, and in the dark there is no other way to know the press or the shake was taken.
 * It plays as media, so it is heard where the book is heard: in the earphones if the book is.
 * Quiet on purpose; the reader is trying to fall asleep.
 */
class Chime(context: Context) {

    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private var loaded = false
    private val sound = pool.load(context, R.raw.sleep_chime, 1)

    init {
        pool.setOnLoadCompleteListener { _, id, status -> if (id == sound && status == 0) loaded = true }
    }

    fun ring() {
        if (loaded) pool.play(sound, VOLUME, VOLUME, 1, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val VOLUME = 0.5f
    }
}

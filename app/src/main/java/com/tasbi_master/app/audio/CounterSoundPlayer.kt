package com.tasbi_master.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.tasbi_master.app.R

/**
 * Short, low-latency feedback sounds for the counter.
 *
 * Sounds are pre-loaded once into a [SoundPool] instead of constructing a
 * [android.media.ToneGenerator] for every tap. That makes playback reliable and
 * lets the UI stay responsive even when the user counts quickly.
 */
class CounterSoundPlayer(context: Context) {

    private val soundPool: SoundPool

    @Volatile
    private var countReady = false

    @Volatile
    private var roundReady = false

    @Volatile
    private var pendingCount = false

    @Volatile
    private var pendingRound = false

    private var countSoundId = 0
    private var roundSoundId = 0

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(attributes)
            .build()

        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status != 0) return@setOnLoadCompleteListener
            when (sampleId) {
                countSoundId -> {
                    countReady = true
                    if (pendingCount) {
                        pendingCount = false
                        playCount()
                    }
                }

                roundSoundId -> {
                    roundReady = true
                    if (pendingRound) {
                        pendingRound = false
                        playRound()
                    }
                }
            }
        }

        countSoundId = soundPool.load(context, R.raw.count_tick, 1)
        roundSoundId = soundPool.load(context, R.raw.round_chime, 1)
    }

    /** Plays the short tick used for every counted tap. */
    fun playCount() {
        if (countReady) {
            soundPool.play(countSoundId, 1f, 1f, 1, 0, 1f)
        } else {
            pendingCount = true
        }
    }

    /** Plays the two-tone chime used when a round completes. */
    fun playRound() {
        if (roundReady) {
            soundPool.play(roundSoundId, 1f, 1f, 1, 0, 1f)
        } else {
            pendingRound = true
        }
    }

    fun release() {
        soundPool.release()
    }
}

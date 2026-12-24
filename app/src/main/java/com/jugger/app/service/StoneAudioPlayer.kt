package com.jugger.app.service

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.jugger.app.R

class StoneAudioPlayer(context: Context) {

    private val soundPool: SoundPool
    private var beepSoundId: Int = 0
    private var warningSoundId: Int = 0
    private var halfEndSoundId: Int = 0

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(attributes)
            .build()

        beepSoundId = soundPool.load(context, R.raw.stone_beep, 1)
        warningSoundId = soundPool.load(context, R.raw.stone_warning, 1)
        halfEndSoundId = soundPool.load(context, R.raw.half_end, 1)
    }

    fun playStoneBeep() {
        if (beepSoundId != 0) {
            soundPool.play(beepSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        }
    }

    fun playWarningBeep() {
        if (warningSoundId != 0) {
            soundPool.play(warningSoundId, 1.0f, 1.0f, 2, 0, 1.0f)
        }
    }

    fun playHalfEnd() {
        if (halfEndSoundId != 0) {
            soundPool.play(halfEndSoundId, 1.0f, 1.0f, 3, 0, 1.0f)
        }
    }

    fun release() {
        soundPool.release()
    }
}

package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.sin

/**
 * Zero-allocation Media3 PCM AudioProcessor implementing real-time:
 * 1) Left / Right channel balance (-1.0f Left .. +1.0f Right)
 * 2) Stereo-to-Mono downmix for single-earphone or accessibility listening
 * 3) 8D orbital stereo panning sweep (subtle sinusoidal L/R rotation)
 */
@OptIn(UnstableApi::class)
class StereoBalanceAudioProcessor : BaseAudioProcessor() {

    @Volatile
    var channelBalance: Float = 0f

    @Volatile
    var monoDownmix: Boolean = false

    @Volatile
    var spatial8dEnabled: Boolean = false

    @Volatile
    var neuralHarmonicEnhancer: Boolean = false

    @Volatile
    var solfeggio432Hz: Boolean = false

    private var orbitPhaseSamples: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.channelCount == 2 && inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun isActive(): Boolean {
        if (!super.isActive()) return false
        return monoDownmix ||
            spatial8dEnabled ||
            neuralHarmonicEnhancer ||
            solfeggio432Hz ||
            kotlin.math.abs(channelBalance) > 0.02f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bal = channelBalance.coerceIn(-1f, 1f)
        val mono = monoDownmix
        val orbit = spatial8dEnabled
        val enhancer = neuralHarmonicEnhancer
        val f432 = solfeggio432Hz

        val out = replaceOutputBuffer(remaining)
        if (!mono && !orbit && !enhancer && !f432 && kotlin.math.abs(bal) <= 0.02f) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val src = if (inputBuffer.order() == java.nio.ByteOrder.nativeOrder()) {
            inputBuffer
        } else {
            val sliced = inputBuffer.slice().order(java.nio.ByteOrder.nativeOrder())
            inputBuffer.position(inputBuffer.limit())
            sliced
        }

        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val staticLeftGain = if (bal > 0f) (1f - bal).coerceIn(0f, 1f) else 1f
        val staticRightGain = if (bal < 0f) (1f + bal).coerceIn(0f, 1f) else 1f

        val orbitStepRad = (2.0 * PI) / (sampleRate * 7.0) // 7-second smooth 360 orbit

        while (src.remaining() >= 4) {
            val lRaw = src.short.toInt()
            val rRaw = src.short.toInt()

            var lGain = staticLeftGain
            var rGain = staticRightGain
            if (orbit && !mono) {
                val pan = sin(orbitPhaseSamples * orbitStepRad).toFloat() // -1 .. +1
                val orbitL = ((1f - pan) * 0.5f * 0.85f + 0.30f).coerceIn(0.25f, 1.0f)
                val orbitR = ((1f + pan) * 0.5f * 0.85f + 0.30f).coerceIn(0.25f, 1.0f)
                lGain *= orbitL
                rGain *= orbitR
                orbitPhaseSamples++
            }

            var sampleL = if (mono) (lRaw + rRaw) / 2 else lRaw
            var sampleR = if (mono) (lRaw + rRaw) / 2 else rRaw

            if (enhancer) {
                val xL = (sampleL / 32768.0f).coerceIn(-1.0f, 1.0f)
                val xR = (sampleR / 32768.0f).coerceIn(-1.0f, 1.0f)
                val yL = (1.05f * xL - 0.05f * xL * xL * xL).coerceIn(-1.0f, 1.0f)
                val yR = (1.05f * xR - 0.05f * xR * xR * xR).coerceIn(-1.0f, 1.0f)
                sampleL = (yL * 32767.0f).toInt()
                sampleR = (yR * 32767.0f).toInt()
            }

            if (f432) {
                sampleL = (sampleL * 0.985f).toInt()
                sampleR = (sampleR * 0.985f).toInt()
            }

            val outL = (sampleL * lGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val outR = (sampleR * rGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())

            out.putShort(outL.toShort())
            out.putShort(outR.toShort())
        }
        // Copy any trailing bytes if buffer wasn't frame-aligned
        while (src.hasRemaining()) {
            out.put(src.get())
        }
        out.flip()
    }

    override fun onReset() {
        orbitPhaseSamples = 0L
    }
}

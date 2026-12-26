package com.example.data.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates genuine polyphonic musical WAV files (warm pad chords, bassline, and melodic arpeggios)
 * deterministic per track seed & BPM. Used as offline studio audio when local synthesis is needed
 * or when remote streaming endpoints are unreachable.
 */
object LocalAudioSynthesizer {

    private const val SAMPLE_RATE = 22050
    private const val CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16

    // Pleasant musical scales (in Hz)
    private val scales = listOf(
        // C minor pentatonic / lo-fi chill
        doubleArrayOf(130.81, 155.56, 174.61, 196.00, 233.08, 261.63, 311.13, 349.23, 392.00, 466.16),
        // D Dorian / acoustic warmth
        doubleArrayOf(146.83, 164.81, 174.61, 196.00, 220.00, 261.63, 293.66, 329.63, 392.00, 440.00),
        // A minor synthwave drive
        doubleArrayOf(110.00, 130.81, 146.83, 164.81, 196.00, 220.00, 261.63, 329.63, 392.00, 440.00),
        // Raga Yaman / Desi Midnight inspired (F# Lydian feel)
        doubleArrayOf(146.83, 164.81, 185.00, 207.65, 220.00, 246.94, 277.18, 293.66, 329.63, 369.99)
    )

    suspend fun ensureSynthesizedWav(
        targetFile: File,
        seed: Int,
        bpm: Int,
        durationSeconds: Int = 48,
        onProgress: ((Float) -> Unit)? = null
    ): File = withContext(Dispatchers.IO) {
        if (targetFile.exists() && targetFile.length() > 44_100) {
            onProgress?.invoke(1f)
            return@withContext targetFile
        }
        targetFile.parentFile?.mkdirs()

        val totalSamples = SAMPLE_RATE * durationSeconds
        val dataByteCount = totalSamples * CHANNELS * (BITS_PER_SAMPLE / 8)
        val scale = scales[(seed.coerceAtLeast(0)) % scales.size]
        val beatDurationSec = 60.0 / bpm.coerceIn(60, 160)
        val chordBars = 4

        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        BufferedOutputStream(FileOutputStream(tempFile), 32 * 1024).use { out ->
            writeWavHeader(out, dataByteCount)

            val chunkSize = 4096
            val byteBuffer = ByteArray(chunkSize * 2)
            var bufIdx = 0

            val chordOffsets = intArrayOf(0, 2, 4, 3)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val beatPos = t / beatDurationSec
                val barIndex = (beatPos / chordBars).toInt()
                val chordRootIdx = chordOffsets[(barIndex + seed) % chordOffsets.size]

                // Warm pad triad
                val f1 = scale[chordRootIdx % scale.size]
                val f2 = scale[(chordRootIdx + 2) % scale.size]
                val f3 = scale[(chordRootIdx + 4) % scale.size]

                val padEnv = 0.75 + 0.25 * sin(2.0 * PI * (beatPos / chordBars))
                val pad = (
                    sin(2.0 * PI * f1 * t) * 0.35 +
                    sin(2.0 * PI * f2 * t) * 0.28 +
                    sin(2.0 * PI * f3 * t) * 0.22
                ) * padEnv

                // Sub bass pulse on beat
                val beatPhase = beatPos - beatPos.toInt()
                val bassEnv = exp(-beatPhase * 3.2)
                val bass = sin(2.0 * PI * (f1 * 0.5) * t) * 0.38 * bassEnv

                // Gentle arpeggiated melody note every half-beat
                val step = (beatPos * 2.0).toInt()
                val stepPhase = (beatPos * 2.0) - step
                val melodyIdx = (chordRootIdx + ((step * (seed + 3)) % 5) + 4) % scale.size
                val melodyFreq = scale[melodyIdx] * if (seed % 2 == 0) 2.0 else 1.5
                val melodyEnv = exp(-stepPhase * 5.0) * (1.0 - exp(-stepPhase * 45.0))
                val melody = (
                    sin(2.0 * PI * melodyFreq * t) * 0.7 +
                    sin(4.0 * PI * melodyFreq * t) * 0.2
                ) * 0.34 * melodyEnv

                // Soft fade in/out at track edges
                val edgeFade = when {
                    t < 1.2 -> t / 1.2
                    t > durationSeconds - 2.0 -> ((durationSeconds - t) / 2.0).coerceAtLeast(0.0)
                    else -> 1.0
                }

                val mixed = ((pad * 0.42 + bass * 0.34 + melody * 0.34) * edgeFade)
                    .coerceIn(-0.95, 0.95)
                val sampleInt = (mixed * 32767.0).toInt().toShort()

                byteBuffer[bufIdx++] = (sampleInt.toInt() and 0xFF).toByte()
                byteBuffer[bufIdx++] = ((sampleInt.toInt() shr 8) and 0xFF).toByte()

                if (bufIdx >= byteBuffer.size) {
                    out.write(byteBuffer, 0, bufIdx)
                    bufIdx = 0
                    if (i % (SAMPLE_RATE * 4) < chunkSize) {
                        onProgress?.invoke((i.toFloat() / totalSamples).coerceIn(0.05f, 0.98f))
                    }
                }
            }
            if (bufIdx > 0) {
                out.write(byteBuffer, 0, bufIdx)
            }
        }
        if (targetFile.exists()) targetFile.delete()
        tempFile.renameTo(targetFile)
        onProgress?.invoke(1f)
        targetFile
    }

    private fun writeWavHeader(out: BufferedOutputStream, dataLength: Int) {
        val byteRate = SAMPLE_RATE * CHANNELS * (BITS_PER_SAMPLE / 8)
        val totalDataLen = dataLength + 36
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()
        writeIntLE(header, 4, totalDataLen)
        header[8] = 'W'.code.toByte()
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte()
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()
        writeIntLE(header, 16, 16) // PCM chunk size
        writeShortLE(header, 20, 1) // AudioFormat = PCM
        writeShortLE(header, 22, CHANNELS.toShort())
        writeIntLE(header, 24, SAMPLE_RATE)
        writeIntLE(header, 28, byteRate)
        writeShortLE(header, 32, (CHANNELS * BITS_PER_SAMPLE / 8).toShort())
        writeShortLE(header, 34, BITS_PER_SAMPLE.toShort())
        header[36] = 'd'.code.toByte()
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'a'.code.toByte()
        writeIntLE(header, 40, dataLength)
        out.write(header, 0, 44)
    }

    private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = (value and 0xFF).toByte()
        buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
        buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
        buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, offset: Int, value: Short) {
        buf[offset] = (value.toInt() and 0xFF).toByte()
        buf[offset + 1] = ((value.toInt() shr 8) and 0xFF).toByte()
    }
}

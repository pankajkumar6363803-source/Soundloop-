package com.example.player

import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Attaches Android native Equalizer, BassBoost, Virtualizer, PresetReverb, LoudnessEnhancer,
 * and smooth DynamicsProcessing volume leveling strictly on demand.
 *
 * When DSP effects are disabled (default pure original playback) or when running on an emulator
 * Audio HAL that rejects AudioFlinger insert effects (status -38 / ENOSYS), no native AudioEffect
 * handles are allocated.
 */
object AudioEffectsController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var currentSessionId: Int = 0

    private var desiredEnabled: Boolean = false
    private var desiredBandsDb: List<Int> = listOf(0, 0, 0, 0, 0)
    private var desiredBassStrength: Int = 0
    private var desiredVirtualizerStrength: Int = 0
    private var desiredReverbPreset: Int = 0
    private var desiredHiResClarity: Boolean = false
    private var desiredPreampGainMb: Int = 280
    private var desiredVolumeLeveling: Boolean = false
    private var desiredLimiterPreset: com.example.data.model.LimiterPreset = com.example.data.model.LimiterPreset.BALANCED
    private var activeNativeSessionId: Int = 0

    private val stateLock = Any()
    private val effectExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AudioFxWorker").apply { isDaemon = true }
    }
    private val failedEffectTypes = mutableSetOf<UUID>()

    private val descriptors: Array<AudioEffect.Descriptor> by lazy {
        try {
            AudioEffect.queryEffects() ?: emptyArray()
        } catch (_: Throwable) {
            emptyArray()
        }
    }

    private data class EffectStateSnapshot(
        val sessionId: Int,
        val enabled: Boolean,
        val bandsDb: List<Int>,
        val bassStrength: Int,
        val virtualizerStrength: Int,
        val reverbPreset: Int,
        val hiResClarity: Boolean,
        val volumeLeveling: Boolean,
        val preampGainMb: Int,
        val limiterPreset: com.example.data.model.LimiterPreset
    )

    private fun isAudioHalEffectUnsupported(): Boolean {
        val hw = Build.HARDWARE.lowercase()
        val product = Build.PRODUCT.lowercase()
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val device = Build.DEVICE.lowercase()
        return hw.contains("ranchu") ||
            hw.contains("goldfish") ||
            hw.contains("cuttlefish") ||
            product.startsWith("sdk_gphone") ||
            product.contains("emulator") ||
            product.contains("vsoc") ||
            device.startsWith("emu") ||
            device.startsWith("vsoc") ||
            fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator") ||
            model.contains("sdk_gphone") ||
            model.contains("emulator")
    }

    private fun canCreateEffect(typeUuid: UUID): Boolean {
        if (isAudioHalEffectUnsupported()) return false
        if (typeUuid in failedEffectTypes) return false
        return try {
            descriptors.any { it.type == typeUuid }
        } catch (_: Throwable) {
            false
        }
    }

    private fun hasInsertEffect(typeUuid: UUID): Boolean = try {
        descriptors.any { it.type == typeUuid && it.connectMode == AudioEffect.EFFECT_INSERT }
    } catch (_: Throwable) {
        false
    }

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        val changed = synchronized(stateLock) {
            if (audioSessionId == currentSessionId) {
                false
            } else {
                currentSessionId = audioSessionId
                true
            }
        }
        if (!changed) return
        try {
            effectExecutor.execute {
                try {
                    syncEffectsForCurrentState()
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun updateSettings(
        enabled: Boolean,
        bandsDb: List<Int>,
        bassStrength: Int,
        virtualizerStrength: Int,
        reverbPreset: Int? = null,
        hiResClarity: Boolean? = null,
        volumeLeveling: Boolean? = null,
        preampGainMb: Int? = null,
        limiterPreset: com.example.data.model.LimiterPreset? = null
    ) {
        val clampedBass = bassStrength.coerceIn(0, 1000)
        val clampedVirt = virtualizerStrength.coerceIn(0, 1000)
        val safeBands = bandsDb.toList()
        val changed = synchronized(stateLock) {
            val targetReverb = (reverbPreset ?: desiredReverbPreset).coerceIn(0, 4)
            val targetClarity = hiResClarity ?: desiredHiResClarity
            val targetLeveling = volumeLeveling ?: desiredVolumeLeveling
            val targetPreamp = (preampGainMb ?: desiredPreampGainMb).coerceIn(0, 1000)
            val targetLimiter = limiterPreset ?: desiredLimiterPreset
            if (desiredEnabled == enabled &&
                desiredBandsDb == safeBands &&
                desiredBassStrength == clampedBass &&
                desiredVirtualizerStrength == clampedVirt &&
                desiredReverbPreset == targetReverb &&
                desiredHiResClarity == targetClarity &&
                desiredVolumeLeveling == targetLeveling &&
                desiredPreampGainMb == targetPreamp &&
                desiredLimiterPreset == targetLimiter
            ) {
                false
            } else {
                desiredEnabled = enabled
                desiredBandsDb = safeBands
                desiredBassStrength = clampedBass
                desiredVirtualizerStrength = clampedVirt
                desiredReverbPreset = targetReverb
                desiredHiResClarity = targetClarity
                desiredVolumeLeveling = targetLeveling
                desiredPreampGainMb = targetPreamp
                desiredLimiterPreset = targetLimiter
                true
            }
        }
        if (!changed) return
        effectExecutor.execute {
            runCatching { syncEffectsForCurrentState() }
        }
    }

    private fun syncEffectsForCurrentState() {
        val snap = synchronized(stateLock) {
            EffectStateSnapshot(
                sessionId = currentSessionId,
                enabled = desiredEnabled,
                bandsDb = desiredBandsDb,
                bassStrength = desiredBassStrength,
                virtualizerStrength = desiredVirtualizerStrength,
                reverbPreset = desiredReverbPreset,
                hiResClarity = desiredHiResClarity,
                volumeLeveling = desiredVolumeLeveling,
                preampGainMb = desiredPreampGainMb,
                limiterPreset = desiredLimiterPreset
            )
        }
        val sessionId = snap.sessionId
        if (sessionId <= 0) {
            if (activeNativeSessionId != 0) {
                releaseEffectsOnly()
                activeNativeSessionId = 0
            }
            return
        }
        if (activeNativeSessionId != sessionId) {
            releaseEffectsOnly()
            activeNativeSessionId = sessionId
        }
        val desiredEnabled = snap.enabled
        val desiredBandsDb = snap.bandsDb
        val desiredBassStrength = snap.bassStrength
        val desiredVirtualizerStrength = snap.virtualizerStrength
        val desiredReverbPreset = snap.reverbPreset
        val desiredHiResClarity = snap.hiResClarity
        val desiredVolumeLeveling = snap.volumeLeveling
        val desiredPreampGainMb = snap.preampGainMb
        val desiredLimiterPreset = snap.limiterPreset

        // 1. Equalizer
        if (desiredEnabled && canCreateEffect(AudioEffect.EFFECT_TYPE_EQUALIZER)) {
            if (equalizer == null) {
                runCatching {
                    equalizer = Equalizer(0, sessionId)
                }.onFailure {
                    failedEffectTypes += AudioEffect.EFFECT_TYPE_EQUALIZER
                    equalizer = null
                }
            }
            runCatching {
                equalizer?.let { eq ->
                    eq.enabled = true
                    val bandCount = eq.numberOfBands.toInt()
                    val levelRange = eq.bandLevelRange
                    val minLevel = levelRange[0].toInt()
                    val maxLevel = levelRange[1].toInt()
                    for (i in 0 until minOf(bandCount, desiredBandsDb.size)) {
                        val targetMb = (desiredBandsDb[i] * 100).coerceIn(minLevel, maxLevel)
                        eq.setBandLevel(i.toShort(), targetMb.toShort())
                    }
                }
            }
        } else {
            runCatching { equalizer?.enabled = false }
            runCatching { equalizer?.release() }
            equalizer = null
        }

        // 2. BassBoost
        if (desiredEnabled && desiredBassStrength > 0 && canCreateEffect(AudioEffect.EFFECT_TYPE_BASS_BOOST)) {
            if (bassBoost == null) {
                runCatching {
                    bassBoost = BassBoost(0, sessionId)
                }.onFailure {
                    failedEffectTypes += AudioEffect.EFFECT_TYPE_BASS_BOOST
                    bassBoost = null
                }
            }
            runCatching {
                bassBoost?.let { bb ->
                    if (bb.strengthSupported) {
                        bb.setStrength(desiredBassStrength.toShort())
                    }
                    bb.enabled = true
                }
            }
        } else {
            runCatching { bassBoost?.enabled = false }
            runCatching { bassBoost?.release() }
            bassBoost = null
        }

        // 3. Virtualizer
        if (desiredEnabled && desiredVirtualizerStrength > 0 && canCreateEffect(AudioEffect.EFFECT_TYPE_VIRTUALIZER)) {
            if (virtualizer == null) {
                runCatching {
                    virtualizer = Virtualizer(0, sessionId)
                }.onFailure {
                    failedEffectTypes += AudioEffect.EFFECT_TYPE_VIRTUALIZER
                    virtualizer = null
                }
            }
            runCatching {
                virtualizer?.let { vz ->
                    if (vz.strengthSupported) {
                        vz.setStrength(desiredVirtualizerStrength.toShort())
                    }
                    vz.enabled = true
                }
            }
        } else {
            runCatching { virtualizer?.enabled = false }
            runCatching { virtualizer?.release() }
            virtualizer = null
        }

        // 4. PresetReverb
        if (desiredEnabled && desiredReverbPreset > 0 && canCreateEffect(AudioEffect.EFFECT_TYPE_PRESET_REVERB)) {
            if (presetReverb == null) {
                val targetSession = if (hasInsertEffect(AudioEffect.EFFECT_TYPE_PRESET_REVERB)) {
                    sessionId
                } else {
                    0
                }
                runCatching {
                    presetReverb = PresetReverb(0, targetSession)
                }.onFailure {
                    failedEffectTypes += AudioEffect.EFFECT_TYPE_PRESET_REVERB
                    presetReverb = null
                }
            }
            runCatching {
                presetReverb?.let { rv ->
                    val nativePreset = when (desiredReverbPreset) {
                        1 -> PresetReverb.PRESET_SMALLROOM
                        2 -> PresetReverb.PRESET_MEDIUMHALL
                        3 -> PresetReverb.PRESET_LARGEHALL
                        4 -> PresetReverb.PRESET_PLATE
                        else -> PresetReverb.PRESET_NONE
                    }
                    rv.preset = nativePreset
                    rv.enabled = true
                }
            }
        } else {
            runCatching { presetReverb?.enabled = false }
            runCatching { presetReverb?.release() }
            presetReverb = null
        }

        // 5. LoudnessEnhancer (Hi-Res Studio Clarity & Preamp Gain headroom)
        if ((desiredHiResClarity || (desiredEnabled && desiredPreampGainMb > 0)) &&
            canCreateEffect(AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER)
        ) {
            if (loudnessEnhancer == null) {
                runCatching {
                    loudnessEnhancer = LoudnessEnhancer(sessionId)
                }.onFailure {
                    failedEffectTypes += AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER
                    loudnessEnhancer = null
                }
            }
            runCatching {
                loudnessEnhancer?.let { le ->
                    le.setTargetGain(desiredPreampGainMb)
                    le.enabled = true
                }
            }
        } else {
            runCatching { loudnessEnhancer?.enabled = false }
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
        }

        // 6. DynamicsProcessing Smooth Limiter & Volume Leveling (API 28+, real hardware HAL only)
        if (desiredVolumeLeveling &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            canCreateEffect(AudioEffect.EFFECT_TYPE_DYNAMICS_PROCESSING)
        ) {
            if (dynamicsProcessing == null) {
                runCatching {
                    val config = DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        2,
                        false,
                        0,
                        false,
                        0,
                        false,
                        0,
                        true
                    ).build()
                    dynamicsProcessing = DynamicsProcessing(0, sessionId, config)
                }.onFailure {
                    failedEffectTypes += AudioEffect.EFFECT_TYPE_DYNAMICS_PROCESSING
                    dynamicsProcessing = null
                }
            }
            runCatching {
                dynamicsProcessing?.let { dp ->
                    val limiter = DynamicsProcessing.Limiter(
                        true,
                        true,
                        0,
                        desiredLimiterPreset.attackMs,
                        desiredLimiterPreset.releaseMs,
                        desiredLimiterPreset.ratio,
                        desiredLimiterPreset.thresholdDb,
                        1.0f
                    )
                    dp.setLimiterAllChannelsTo(limiter)
                    dp.enabled = true
                }
            }
        } else {
            runCatching { dynamicsProcessing?.enabled = false }
            runCatching { dynamicsProcessing?.release() }
            dynamicsProcessing = null
        }
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { dynamicsProcessing?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        loudnessEnhancer = null
        dynamicsProcessing = null
    }

    fun release() {
        synchronized(stateLock) {
            currentSessionId = 0
        }
        effectExecutor.execute {
            runCatching {
                releaseEffectsOnly()
                activeNativeSessionId = 0
            }
        }
    }
}

package com.example.player

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioOutputDeviceState(
    val activeDeviceName: String = "This phone",
    val routeTypeLabel: String = "Speaker",
    val isUsbDacConnected: Boolean = false,
    val usbDacName: String? = null,
    val isWiredHeadsetConnected: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val maxSampleRateHz: Int = 48_000,
    val supports24Bit: Boolean = true,
    val supportsFloat32: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
    val hasHardwareVolumeControl: Boolean = true
) {
    val sampleRateKhzFormatted: String
        get() = "%.1f kHz".format(maxSampleRateHz / 1000.0)
}

class AudioOutputMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _state = MutableStateFlow(AudioOutputDeviceState())
    val state: StateFlow<AudioOutputDeviceState> = _state.asStateFlow()

    @Volatile
    var preferredUsbDeviceInfo: AudioDeviceInfo? = null
        private set

    private var deviceCallback: AudioDeviceCallback? = null

    init {
        refreshNow()
        registerCallback()
    }

    private fun registerCallback() {
        val am = audioManager ?: return
        if (deviceCallback != null) return
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                refreshNow()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                refreshNow()
            }
        }
        deviceCallback = cb
        runCatching { am.registerAudioDeviceCallback(cb, null) }
    }

    fun release() {
        val am = audioManager ?: return
        val cb = deviceCallback ?: return
        runCatching { am.unregisterAudioDeviceCallback(cb) }
        deviceCallback = null
    }

    fun refreshNow() {
        val am = audioManager ?: return
        val outputs = runCatching {
            am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        }.getOrDefault(emptyList())

        val usbDac = outputs.firstOrNull { info ->
            info.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                info.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                info.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        }
        preferredUsbDeviceInfo = usbDac

        val wired = outputs.firstOrNull { info ->
            info.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                info.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        val bluetooth = outputs.firstOrNull { info ->
            info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    info.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        }
        val speaker = outputs.firstOrNull { info ->
            info.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        }

        val activeDevice = usbDac ?: wired ?: bluetooth ?: speaker
        val activeName = when {
            usbDac != null -> usbDac.productName?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "USB DAC"
            wired != null -> wired.productName?.toString()?.trim()?.takeIf { it.isNotBlank() && !it.equals(Build.MODEL, true) } ?: "Wired Headphones / IEM"
            bluetooth != null -> bluetooth.productName?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
            else -> "This phone"
        }
        val routeLabel = when {
            usbDac != null -> "USB DAC (direct driver)"
            wired != null -> "3.5mm / Wired Output"
            bluetooth != null -> "Bluetooth Audio"
            else -> "This phone"
        }

        val rates = activeDevice?.sampleRates ?: intArrayOf(48_000)
        val bestRate = rates.filter { it in 44_100..384_000 }.maxOrNull() ?: 48_000
        val encodings = activeDevice?.encodings ?: intArrayOf()
        val has24BitEncoding = encodings.any { enc ->
            enc == AudioFormat.ENCODING_PCM_24BIT_PACKED ||
                enc == AudioFormat.ENCODING_PCM_32BIT ||
                enc == AudioFormat.ENCODING_PCM_FLOAT
        }
        val hasFloatEncoding = encodings.any { it == AudioFormat.ENCODING_PCM_FLOAT } ||
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

        val usbName = usbDac?.productName?.toString()?.trim()?.takeIf { it.isNotBlank() }
            ?: if (usbDac != null) "USB Hi-Res DAC" else null

        _state.value = AudioOutputDeviceState(
            activeDeviceName = activeName,
            routeTypeLabel = routeLabel,
            isUsbDacConnected = usbDac != null,
            usbDacName = usbName,
            isWiredHeadsetConnected = wired != null,
            isBluetoothConnected = bluetooth != null,
            maxSampleRateHz = bestRate,
            supports24Bit = has24BitEncoding || Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
            supportsFloat32 = hasFloatEncoding,
            hasHardwareVolumeControl = usbDac == null || !am.isVolumeFixed
        )
    }

    fun getCurrentStreamVolumeFraction(): Float {
        val am = audioManager ?: return 0.7f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    fun setStreamVolumeFraction(fraction: Float) {
        val am = audioManager ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = kotlin.math.round(clamped * max).toInt().coerceIn(0, max)
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }
}

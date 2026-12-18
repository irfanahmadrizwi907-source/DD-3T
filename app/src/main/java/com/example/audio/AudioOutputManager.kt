package com.example.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import com.example.R
import com.example.model.AudioOutputOption

/**
 * Queries connected audio output devices (Bluetooth A2DP, wired headphones, USB, speaker, earpiece)
 * and registers live add/remove callbacks so the Output menu always reflects real hardware.
 */
class AudioOutputManager(
    private val context: Context,
    private val onDevicesChanged: (List<AudioOutputOption>) -> Unit,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var deviceCallback: AudioDeviceCallback? = null

    fun startListening() {
        refreshDevices()
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                refreshDevices()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                refreshDevices()
            }
        }
        deviceCallback = callback
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
    }

    fun stopListening() {
        deviceCallback?.let { audioManager.unregisterAudioDeviceCallback(it) }
        deviceCallback = null
    }

    fun refreshDevices(): List<AudioOutputOption> {
        val options = mutableListOf(
            AudioOutputOption(
                id = null,
                label = context.getString(R.string.output_default),
                typeTag = "AUTO",
            ),
        )
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val seenKeys = mutableSetOf<String>()
        for (info in outputs) {
            if (!isUserFacingOutput(info.type)) continue
            val baseLabel = formatDeviceLabel(info)
            val dedupeKey = "${info.type}_$baseLabel"
            if (!seenKeys.add(dedupeKey)) continue
            options.add(
                AudioOutputOption(
                    id = info.id,
                    label = baseLabel,
                    typeTag = formatTypeTag(info.type),
                ),
            )
        }
        onDevicesChanged(options)
        return options
    }

    fun findDeviceInfoById(id: Int?): AudioDeviceInfo? {
        if (id == null) return null
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.id == id }
    }

    private fun isUserFacingOutput(type: Int): Boolean = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_HEARING_AID,
        -> true
        else -> false
    }

    private fun formatTypeTag(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER,
        -> "BT"
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        -> "WIRED"
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        -> "USB"
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "EAR"
        else -> "SPK"
    }

    private fun formatDeviceLabel(info: AudioDeviceInfo): String {
        val product = info.productName?.toString()?.trim().orEmpty()
        return when (info.type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> context.getString(R.string.output_speaker)
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> context.getString(R.string.output_earpiece)
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            -> if (product.isNotEmpty() && !product.equals("Android", ignoreCase = true)) {
                product
            } else {
                context.getString(R.string.output_wired)
            }
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            -> if (product.isNotEmpty()) product else context.getString(R.string.output_bluetooth)
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            -> if (product.isNotEmpty()) product else context.getString(R.string.output_usb)
            else -> product.ifEmpty { context.getString(R.string.output_default) }
        }
    }
}

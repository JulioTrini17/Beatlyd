package com.beatlyd.presentation.library

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext

@Immutable
data class AudioOutputDeviceInfo(
    val label: String,
    val icon: ImageVector,
    val isExternal: Boolean,
)

/**
 * Observes the currently active audio output device (Chromecast, Bluetooth A2DP/BLE,
 * wired/USB headphones, or built-in speaker) for the Now Playing bottom bar indicator.
 */
@Composable
fun rememberAudioOutputDevice(): AudioOutputDeviceInfo {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    var localDevice by remember(audioManager) {
        mutableStateOf(resolveLocalOutputDevice(audioManager))
    }

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                localDevice = resolveLocalOutputDevice(audioManager)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                localDevice = resolveLocalOutputDevice(audioManager)
            }
        }
        audioManager.registerAudioDeviceCallback(callback, null)
        onDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    // Do not initialize Cast's route-button Compose machinery just to render the player
    // header. It is loaded only when the user opens the Cast sheet.
    return localDevice
}

private fun resolveLocalOutputDevice(audioManager: AudioManager): AudioOutputDeviceInfo {
    val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

    val bluetooth = outputs.firstOrNull { device ->
        device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
    }
    if (bluetooth != null) {
        val name = bluetooth.productName?.toString()?.trim()?.takeIf(String::isNotBlank)
            ?: "Bluetooth"
        return AudioOutputDeviceInfo(name, Icons.Outlined.Headphones, isExternal = true)
    }

    val wired = outputs.firstOrNull { device ->
        device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            device.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            device.type == AudioDeviceInfo.TYPE_USB_DEVICE
    }
    if (wired != null) {
        val name = wired.productName?.toString()?.trim()?.takeIf(String::isNotBlank)
            ?: "Auriculares"
        return AudioOutputDeviceInfo(name, Icons.Outlined.Headphones, isExternal = true)
    }

    val externalSpeaker = outputs.firstOrNull { device ->
        device.type == AudioDeviceInfo.TYPE_HDMI ||
            device.type == AudioDeviceInfo.TYPE_LINE_ANALOG ||
            device.type == AudioDeviceInfo.TYPE_AUX_LINE
    }
    if (externalSpeaker != null) {
        return AudioOutputDeviceInfo("Altavoz externo", Icons.Outlined.Speaker, isExternal = true)
    }

    return AudioOutputDeviceInfo("Altavoz del teléfono", Icons.Outlined.PhoneAndroid, isExternal = false)
}

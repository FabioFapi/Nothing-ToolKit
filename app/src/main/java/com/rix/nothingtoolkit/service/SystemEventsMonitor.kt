/**
 * Short system events shown by the capsule: charger connected/disconnected with battery level, ringer
 * mode changes and headphones (Bluetooth, USB, wired) connected or disconnected. Device names come from
 * AudioDeviceInfo, so no Bluetooth permission is needed; devices present at start-up are ignored.
 */
package com.rix.nothingtoolkit.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.rix.nothingtoolkit.capsule.CapsuleStore
import com.rix.nothingtoolkit.capsule.SystemEvent

class SystemEventsMonitor(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var audioReady = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (isInitialStickyBroadcast) return
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> post(SystemEvent.Charging(true, batteryLevel(), id()))
                Intent.ACTION_POWER_DISCONNECTED -> post(SystemEvent.Charging(false, batteryLevel(), id()))
                AudioManager.RINGER_MODE_CHANGED_ACTION ->
                    post(SystemEvent.Ringer(intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, audio.ringerMode), id()))
            }
        }
    }

    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            if (!audioReady) return
            addedDevices.firstOrNull(::isHeadset)?.let { post(SystemEvent.AudioDevice(it.productName.toString(), true, id())) }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            removedDevices.firstOrNull(::isHeadset)?.let { post(SystemEvent.AudioDevice(it.productName.toString(), false, id())) }
        }
    }

    fun start() {
        context.registerReceiver(
            receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            },
            Context.RECEIVER_NOT_EXPORTED,
        )
        audio.registerAudioDeviceCallback(audioCallback, handler)
        handler.postDelayed({ audioReady = true }, 1_500)
    }

    fun stop() {
        runCatching { context.unregisterReceiver(receiver) }
        audio.unregisterAudioDeviceCallback(audioCallback)
        handler.removeCallbacksAndMessages(null)
    }

    private fun post(event: SystemEvent) = CapsuleStore.showEvent(event)

    private fun id() = SystemClock.elapsedRealtimeNanos()

    private fun batteryLevel(): Int =
        context.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

    private fun isHeadset(d: AudioDeviceInfo) = d.isSink && d.type in HEADSET_TYPES

    private companion object {
        val HEADSET_TYPES = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET,
        )
    }
}

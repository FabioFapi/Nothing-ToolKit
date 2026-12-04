/**
 * Executes a [KeyAction] for the Essential Key on behalf of the accessibility service: global actions,
 * media keys, volume, opening apps and the flashlight. The flashlight state is tracked with a
 * [android.hardware.camera2.CameraManager.TorchCallback] so it stays correct when toggled elsewhere.
 */
package com.rix.nothingtoolkit.essential

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent

class ActionExecutor(private val service: AccessibilityService) {
    private val cameraManager = service.getSystemService(CameraManager::class.java)
    private val audioManager = service.getSystemService(AudioManager::class.java)
    private val torchCameraId: String? by lazy {
        runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    private var torchOn = false
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) torchOn = enabled
        }
    }

    fun start() {
        cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
    }

    fun stop() {
        cameraManager.unregisterTorchCallback(torchCallback)
    }

    fun execute(action: KeyAction) {
        when (action) {
            KeyAction.Disabled -> Unit
            KeyAction.ToggleFlashlight -> toggleFlashlight()
            KeyAction.LockScreen -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            KeyAction.TakeScreenshot -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            KeyAction.GoHome -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            KeyAction.GoBack -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            KeyAction.OpenRecents -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            KeyAction.OpenNotifications -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            KeyAction.OpenQuickSettings -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            KeyAction.MediaPlayPause -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            KeyAction.MediaNext -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            KeyAction.MediaPrevious -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            KeyAction.VolumeUp -> volume(AudioManager.ADJUST_RAISE)
            KeyAction.VolumeDown -> volume(AudioManager.ADJUST_LOWER)
            is KeyAction.OpenApp -> openApp(action.packageName)
        }
    }

    private fun toggleFlashlight() {
        val id = torchCameraId ?: return
        runCatching { cameraManager.setTorchMode(id, !torchOn) }
            .onFailure { Log.w(TAG, "flashlight toggle failed", it) }
    }

    private fun mediaKey(keyCode: Int) {
        val t = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, keyCode, 0))
        }.onFailure { Log.w(TAG, "media key $keyCode failed", it) }
    }

    private fun volume(direction: Int) {
        runCatching { audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI) }
    }

    private fun openApp(packageName: String) {
        val intent = service.packageManager.getLaunchIntentForPackage(packageName) ?: return
        runCatching { service.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Log.w(TAG, "cannot open $packageName", it) }
    }

    private companion object {
        const val TAG = "EssentialAction"
    }
}

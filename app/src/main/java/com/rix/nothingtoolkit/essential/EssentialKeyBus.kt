/**
 * In-process channel between the UI and [EssentialKeyHandler]: key identification ("learning") mode,
 * the detected scan code, whether the service is running and the last recognised gesture.
 */
package com.rix.nothingtoolkit.essential

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object EssentialKeyBus {
    private val _isLearning = MutableStateFlow(false)
    val isLearning = _isLearning.asStateFlow()

    private val _detectedScanCode = MutableStateFlow<Int?>(null)
    val detectedScanCode = _detectedScanCode.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning = _isServiceRunning.asStateFlow()

    private val _lastGesture = MutableStateFlow<Pair<GestureType, Long>?>(null)
    val lastGesture = _lastGesture.asStateFlow()

    fun startLearning() {
        _detectedScanCode.value = null
        _isLearning.value = true
    }

    fun cancelLearning() {
        _isLearning.value = false
    }

    fun reportServiceState(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun reportDetectedScanCode(scanCode: Int) {
        _detectedScanCode.value = scanCode
        _isLearning.value = false
    }

    fun reportGesture(gesture: GestureType) {
        _lastGesture.value = gesture to System.nanoTime()
    }
}

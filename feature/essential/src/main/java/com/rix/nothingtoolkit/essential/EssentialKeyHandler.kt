/**
 * Essential Key support inside the single accessibility service. Turns raw key events of the learned
 * scan code into [GestureType]s and runs the mapped [KeyAction].
 *
 * The key is only intercepted when the module is enabled and at least one gesture has an action;
 * otherwise every event is passed through and the key keeps its stock Nothing OS behaviour.
 * Once intercepted, all gestures belong to the app (an event cannot be handed back to the system).
 */
package com.rix.nothingtoolkit.essential

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class EssentialKeyHandler(
    service: AccessibilityService,
    private val scope: CoroutineScope,
    private val repository: KeyMappingRepository,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val classifier = GestureClassifier()
    private val executor = ActionExecutor(service)
    private var timeout: Runnable? = null

    var scanCode: Int? = null
    var enabled: Boolean = false

    var hasMappings: Boolean = false

    fun start() {
        executor.start()
        EssentialKeyBus.reportServiceState(true)
    }

    fun stop() {
        cancelTimeout()
        executor.stop()
        EssentialKeyBus.reportServiceState(false)
    }

    fun onKeyEvent(event: KeyEvent): Boolean {
        if (EssentialKeyBus.isLearning.value) {
            if (event.action == KeyEvent.ACTION_DOWN) EssentialKeyBus.reportDetectedScanCode(event.scanCode)
            return true
        }
        val code = scanCode ?: return false

        if (!enabled || !hasMappings || event.scanCode != code) return false

        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) {
                cancelTimeout()
                classifier.onKeyDown(event.eventTime)
            }
            KeyEvent.ACTION_UP -> {
                val gesture = classifier.onKeyUp(event.eventTime)
                if (gesture != null) dispatch(gesture) else scheduleTimeout()
            }
        }
        return true
    }

    private fun scheduleTimeout() {
        cancelTimeout()
        val r = Runnable { classifier.onMultiPressTimeout()?.let(::dispatch) }
        timeout = r
        handler.postDelayed(r, classifier.multiPressTimeoutMillis)
    }

    private fun cancelTimeout() {
        timeout?.let(handler::removeCallbacks)
        timeout = null
    }

    private fun dispatch(gesture: GestureType) {
        EssentialKeyBus.reportGesture(gesture)
        scope.launch { executor.execute(repository.snapshotMapping(gesture)) }
    }
}

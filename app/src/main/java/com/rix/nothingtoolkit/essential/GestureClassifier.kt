/**
 * Pure state machine turning key down/up timestamps into single, double, triple or long presses.
 * The caller owns the clock and must call [GestureClassifier.onMultiPressTimeout] after
 * [GestureClassifier.multiPressTimeoutMillis] when [GestureClassifier.onKeyUp] returns null.
 */
package com.rix.nothingtoolkit.essential

class GestureClassifier(
    private val longPressThresholdMs: Long = 500L,
    private val multiPressTimeoutMs: Long = 350L
) {
    val multiPressTimeoutMillis: Long get() = multiPressTimeoutMs

    private var keyDownAt: Long = 0L
    private var tapCount: Int = 0

    fun onKeyDown(timestampMs: Long) {
        keyDownAt = timestampMs
    }

    fun onKeyUp(timestampMs: Long): GestureType? {
        val heldFor = timestampMs - keyDownAt
        if (heldFor >= longPressThresholdMs) {
            tapCount = 0
            return GestureType.LONG_PRESS
        }

        tapCount += 1
        if (tapCount >= MAX_TAPS) {
            tapCount = 0
            return GestureType.TRIPLE_PRESS
        }
        return null
    }

    fun onMultiPressTimeout(): GestureType? {
        val result = when (tapCount) {
            1 -> GestureType.SINGLE_PRESS
            2 -> GestureType.DOUBLE_PRESS
            else -> null
        }
        tapCount = 0
        return result
    }

    private companion object {
        const val MAX_TAPS = 3
    }
}

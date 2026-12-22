package com.example.service

import android.view.KeyEvent
import com.example.core.GestureType

fun interface GestureTask {
    fun cancel()
}

fun interface GestureScheduler {
    fun schedule(delayMs: Long, action: () -> Unit): GestureTask
}

/**
 * Classifies physical hardware button sequences into SINGLE, DOUBLE, TRIPLE, or LONG gestures.
 * Keeps zero Android Handler coupling inside the state machine for deterministic behavior.
 */
class GestureClassifier(
    private val scheduler: GestureScheduler,
    @Volatile var multiTapWindowMs: Long = 300L,
    @Volatile var longPressMs: Long = 500L,
    private val onGesture: (GestureType) -> Unit
) {
    private var tapCount = 0
    private var isDown = false
    private var longFired = false
    private var lastDownTime = -1L
    private var longTask: GestureTask? = null
    private var multiTapTask: GestureTask? = null

    fun process(event: KeyEvent) {
        process(event.action, event.repeatCount, event.downTime, event.eventTime)
    }

    fun process(action: Int, repeatCount: Int, downTime: Long, eventTime: Long) {
        when (action) {
            KeyEvent.ACTION_DOWN -> {
                if (repeatCount > 0 || isDown) return
                isDown = true
                longFired = false
                lastDownTime = downTime
                multiTapTask?.cancel()
                multiTapTask = null
                longTask?.cancel()
                longTask = scheduler.schedule(longPressMs.coerceAtLeast(150L)) {
                    if (isDown && !longFired) {
                        longFired = true
                        tapCount = 0
                        onGesture(GestureType.LONG)
                    }
                }
            }
            KeyEvent.ACTION_UP -> {
                longTask?.cancel()
                longTask = null
                val heldMs = if (downTime > 0 && eventTime >= downTime) eventTime - downTime else 0L
                val hadDown = isDown
                isDown = false

                if (longFired) {
                    longFired = false
                    tapCount = 0
                    return
                }
                if (!hadDown && heldMs >= longPressMs) {
                    tapCount = 0
                    onGesture(GestureType.LONG)
                    return
                }
                if (heldMs >= longPressMs && tapCount == 0 && downTime == lastDownTime) {
                    tapCount = 0
                    onGesture(GestureType.LONG)
                    return
                }

                tapCount += 1
                if (tapCount >= 3) {
                    multiTapTask?.cancel()
                    multiTapTask = null
                    tapCount = 0
                    onGesture(GestureType.TRIPLE)
                } else {
                    multiTapTask?.cancel()
                    val pending = tapCount
                    multiTapTask = scheduler.schedule(multiTapWindowMs.coerceAtLeast(100L)) {
                        tapCount = 0
                        when (pending) {
                            1 -> onGesture(GestureType.SINGLE)
                            2 -> onGesture(GestureType.DOUBLE)
                        }
                    }
                }
            }
        }
    }

    fun reset() {
        longTask?.cancel()
        multiTapTask?.cancel()
        longTask = null
        multiTapTask = null
        tapCount = 0
        isDown = false
        longFired = false
    }
}

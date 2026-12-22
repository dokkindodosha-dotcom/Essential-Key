package com.example.service

import com.example.core.FreedomConfiguration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class KeyCaptureEvent(
    val scanCode: Int,
    val keyCode: Int,
    val action: Int,
    val timestampMs: Long
)

/**
 * In-process state & event bridge between KeyAccessibilityService and Compose UI.
 * Avoids BroadcastReceiver boilerplate and keeps live service state reactive.
 */
object KeyServiceBridge {
    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

    private val _learningMode = MutableStateFlow(false)
    val learningMode: StateFlow<Boolean> = _learningMode.asStateFlow()

    private val _foregroundPackage = MutableStateFlow<String?>(null)
    val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

    private val _lastKeyEvent = MutableSharedFlow<KeyCaptureEvent>(extraBufferCapacity = 8)
    val lastKeyEvent: SharedFlow<KeyCaptureEvent> = _lastKeyEvent.asSharedFlow()

    private val _learnedScanCode = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val learnedScanCode: SharedFlow<Int> = _learnedScanCode.asSharedFlow()

    @Volatile var liveConfig: FreedomConfiguration = FreedomConfiguration()

    fun setConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    fun setLearningMode(active: Boolean) {
        _learningMode.value = active
    }

    fun setForegroundPackage(pkg: String?) {
        _foregroundPackage.value = pkg
    }

    fun emitKey(event: KeyCaptureEvent) {
        _lastKeyEvent.tryEmit(event)
    }

    fun emitLearned(scanCode: Int) {
        _learningMode.value = false
        _learnedScanCode.tryEmit(scanCode)
    }
}

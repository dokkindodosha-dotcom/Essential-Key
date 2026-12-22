package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.example.core.ActionCatalog
import com.example.core.ActionSpec
import com.example.core.AppLanguage
import com.example.core.FreedomConfiguration
import com.example.core.GestureType
import com.example.core.HudPalette
import com.example.core.HudTheme
import com.example.core.MacroDefinition
import com.example.core.MacroStep
import com.example.core.ProfileResolver
import com.example.data.DeviceSnapshotCollector
import com.example.data.FreedomRepository
import com.example.data.SafeActionExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full hardware key remapping AccessibilityService (outside Google Play Creator Program).
 * Intercepts configured Linux scan code, resolves contextual profiles & macros,
 * executes global actions + safe system actions, and renders SystemEdgeHudOverlay.
 */
class KeyAccessibilityService : AccessibilityService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var repository: FreedomRepository
    private lateinit var snapshotCollector: DeviceSnapshotCollector
    private lateinit var actionExecutor: SafeActionExecutor
    private lateinit var edgeHud: SystemEdgeHudOverlay
    private lateinit var classifier: GestureClassifier

    private var macroJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        repository = FreedomRepository(this)
        snapshotCollector = DeviceSnapshotCollector(this)
        actionExecutor = SafeActionExecutor(this)
        edgeHud = SystemEdgeHudOverlay(this)

        serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }

        val scheduler = GestureScheduler { delayMs, action ->
            val runnable = Runnable { action() }
            mainHandler.postDelayed(runnable, delayMs)
            GestureTask { mainHandler.removeCallbacks(runnable) }
        }
        classifier = GestureClassifier(
            scheduler = scheduler,
            multiTapWindowMs = KeyServiceBridge.liveConfig.timing.multiTapWindowMs.toLong(),
            longPressMs = KeyServiceBridge.liveConfig.timing.longPressMs.toLong(),
            onGesture = { gesture -> handleGesture(gesture) }
        )

        serviceScope.launch {
            KeyServiceBridge.liveConfig = repository.load()
        }
        KeyServiceBridge.setConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (!pkg.isNullOrBlank() && pkg != "android" && pkg != "com.android.systemui") {
                KeyServiceBridge.setForegroundPackage(pkg)
            }
        }
    }

    override fun onInterrupt() {
        if (::classifier.isInitialized) classifier.reset()
        macroJob?.cancel()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val cfg = KeyServiceBridge.liveConfig

        // Key learning mode captures the next physical hardware key scan code
        if (KeyServiceBridge.learningMode.value && event.action == KeyEvent.ACTION_DOWN && event.scanCode > 0) {
            KeyServiceBridge.emitKey(KeyCaptureEvent(event.scanCode, event.keyCode, event.action, event.eventTime))
            KeyServiceBridge.emitLearned(event.scanCode)
            return true
        }

        if (event.scanCode != cfg.timing.scanCode) return false

        KeyServiceBridge.emitKey(KeyCaptureEvent(event.scanCode, event.keyCode, event.action, event.eventTime))

        if (cfg.timing.unlockedOnly && isScreenLocked()) {
            return false
        }

        if (::classifier.isInitialized) {
            classifier.multiTapWindowMs = cfg.timing.multiTapWindowMs.toLong()
            classifier.longPressMs = cfg.timing.longPressMs.toLong()
            classifier.process(event)
        }
        return cfg.timing.consumeEvent
    }

    private fun handleGesture(gesture: GestureType) {
        val cfg = KeyServiceBridge.liveConfig
        val snapshot = snapshotCollector.capture(actionExecutor.isTorchOn()).copy(
            foregroundPackage = KeyServiceBridge.foregroundPackage.value
        )
        val matchedProfile = ProfileResolver.resolve(cfg.profiles, snapshot)

        // Single-press in a matched profile can launch a linked macro directly
        if (gesture == GestureType.SINGLE && matchedProfile?.macroId != null) {
            val macro = cfg.macros.firstOrNull { it.id == matchedProfile.macroId && it.enabled }
            if (macro != null) {
                runMacro(macro, cfg)
                return
            }
        }

        val actionId = when {
            gesture == GestureType.SINGLE && !matchedProfile?.singleActionId.isNullOrBlank() ->
                matchedProfile!!.singleActionId!!
            else -> cfg.bindings[gesture] ?: "none"
        }

        if (actionId == "none") return
        val (ok, msg) = executeAnyAction(ActionSpec(actionId), cfg)
        if (cfg.timing.hudEnabled) {
            edgeHud.show(msg, resolveHudTheme(cfg), cfg.hud, isError = !ok)
        }
    }

    private fun runMacro(macro: MacroDefinition, cfg: FreedomConfiguration) {
        macroJob?.cancel()
        macroJob = serviceScope.launch {
            val theme = resolveHudTheme(cfg)
            if (cfg.timing.hudEnabled) {
                edgeHud.show(macro.name, theme, cfg.hud, isError = false)
            }
            for (step in macro.steps) {
                when (step) {
                    is MacroStep.Delay -> delay(step.millis.coerceIn(10L, 15_000L))
                    is MacroStep.Action -> {
                        val (ok, msg) = executeAnyAction(step.spec, cfg)
                        if (cfg.timing.hudEnabled) {
                            edgeHud.show(msg, theme, cfg.hud, isError = !ok)
                        }
                        if (!ok && macro.stopOnError) return@launch
                        delay(200L)
                    }
                }
            }
        }
    }

    private fun executeAnyAction(spec: ActionSpec, cfg: FreedomConfiguration): Pair<Boolean, String> {
        val lang = cfg.language
        val globalAction = when (spec.id) {
            "global_back" -> GLOBAL_ACTION_BACK
            "global_home" -> GLOBAL_ACTION_HOME
            "global_recents" -> GLOBAL_ACTION_RECENTS
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS
            "quick_settings" -> GLOBAL_ACTION_QUICK_SETTINGS
            "power_dialog" -> GLOBAL_ACTION_POWER_DIALOG
            "split_screen" -> GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN
            "lock_screen" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_LOCK_SCREEN else null
            "take_screenshot" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_TAKE_SCREENSHOT else null
            "accessibility_button" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) GLOBAL_ACTION_ACCESSIBILITY_BUTTON else null
            else -> null
        }
        if (globalAction != null) {
            val ok = performGlobalAction(globalAction)
            val title = ActionCatalog.find(spec.id)?.title(lang) ?: spec.id
            if (ok && cfg.timing.vibrationStrengthPct > 0) {
                actionExecutor.vibratePulse(lang, cfg.timing.vibrationStrengthPct)
            }
            return ok to if (ok) title else (if (lang == AppLanguage.RU) "Недоступно" else "Unavailable")
        }

        val res = actionExecutor.execute(spec, lang, cfg.timing.vibrationStrengthPct)
        return res.success to res.message
    }

    private fun resolveHudTheme(cfg: FreedomConfiguration): HudTheme {
        val base = cfg.selectedTheme()
        return if ((cfg.hud.useSystemColor || cfg.hud.adaptiveColors) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val accent = runCatching { getColor(android.R.color.system_accent1_400) }.getOrNull()
                ?: base.accentArgb.toInt()
            HudPalette.adapt(base, accent)
        } else {
            base
        }
    }

    private fun isScreenLocked(): Boolean =
        (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked ?: false

    override fun onDestroy() {
        KeyServiceBridge.setConnected(false)
        KeyServiceBridge.setLearningMode(false)
        macroJob?.cancel()
        if (::classifier.isInitialized) classifier.reset()
        if (::edgeHud.isInitialized) edgeHud.hide()
        serviceScope.cancel()
        super.onDestroy()
    }
}

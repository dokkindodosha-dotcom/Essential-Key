package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ActionBindingCodec
import com.example.core.ActionCatalog
import com.example.core.ActionSpec
import com.example.core.AppLanguage
import com.example.core.AppearanceSettings
import com.example.core.DeviceSnapshot
import com.example.core.FreedomConfiguration
import com.example.core.FreedomThemePresets
import com.example.core.GestureTimingSettings
import com.example.core.GestureType
import com.example.core.HudPalette
import com.example.core.HudSettings
import com.example.core.HudTheme
import com.example.core.MacroDefinition
import com.example.core.MacroStep
import com.example.core.MacroValidator
import com.example.core.ProfileDefinition
import com.example.core.ProfileResolver
import com.example.data.DeviceSnapshotCollector
import com.example.data.FreedomRepository
import com.example.data.SafeActionExecutor
import com.example.freezer.EssentialKeyPresets
import com.example.freezer.FreezerEnvironment
import com.example.freezer.PackageFreezeState
import com.example.freezer.PackageFreezerEngine
import com.example.service.KeyServiceBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class HudOverlayEvent(
    val id: Long,
    val actionId: String,
    val label: String,
    val isError: Boolean = false
)

@Immutable
data class MacroRunState(
    val macroId: String? = null,
    val currentStepIndex: Int = -1,
    val statusText: String = "",
    val isRunning: Boolean = false
)

@Immutable
data class StudioUiState(
    val isLoading: Boolean = true,
    val config: FreedomConfiguration = FreedomConfiguration(),
    val snapshot: DeviceSnapshot = DeviceSnapshot(),
    val resolvedProfile: ProfileDefinition? = null,
    val selectedMacroId: String = "",
    val overlayEvent: HudOverlayEvent? = null,
    val macroRun: MacroRunState = MacroRunState(),
    val statusBanner: String? = null,
    val lastSystemAccentArgb: Int? = null,
    val serviceConnected: Boolean = false,
    val learningMode: Boolean = false,
    val dndAccessGranted: Boolean = false,
    val freezerEnv: FreezerEnvironment = FreezerEnvironment()
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FreedomRepository(application)
    private val snapshotCollector = DeviceSnapshotCollector(application)
    private val executor = SafeActionExecutor(application)
    private val freezer = PackageFreezerEngine(application)

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null
    private var dismissOverlayJob: Job? = null
    private var macroJob: Job? = null
    private var overlaySeq = 0L

    init {
        freezer.register()
        viewModelScope.launch {
            freezer.shizukuReady.collect {
                refreshFreezer()
            }
        }
        viewModelScope.launch {
            val loaded = repository.load()
            KeyServiceBridge.liveConfig = loaded
            val snapshot = snapshotCollector.capture(executor.isTorchOn())
            val resolved = ProfileResolver.resolve(loaded.profiles, snapshot)
            val accent = resolveSystemAccent()
            _uiState.value = StudioUiState(
                isLoading = false,
                config = loaded,
                snapshot = snapshot,
                resolvedProfile = resolved,
                selectedMacroId = loaded.macros.firstOrNull()?.id.orEmpty(),
                lastSystemAccentArgb = accent,
                serviceConnected = KeyServiceBridge.serviceConnected.value,
                learningMode = KeyServiceBridge.learningMode.value,
                dndAccessGranted = executor.hasDndAccess()
            )
            refreshFreezer()
        }
        viewModelScope.launch {
            KeyServiceBridge.serviceConnected.collect { connected ->
                _uiState.update { it.copy(serviceConnected = connected) }
            }
        }
        viewModelScope.launch {
            KeyServiceBridge.learningMode.collect { learning ->
                _uiState.update { it.copy(learningMode = learning) }
            }
        }
        viewModelScope.launch {
            KeyServiceBridge.learnedScanCode.collect { code ->
                updateTiming { it.copy(scanCode = code) }
                postBanner(
                    if (lang() == AppLanguage.RU) "Кнопка запомнена: scan code $code"
                    else "Learned scan code: $code"
                )
            }
        }
    }

    override fun onCleared() {
        freezer.unregister()
        super.onCleared()
    }

    fun refreshSnapshot() {
        val snapshot = snapshotCollector.capture(executor.isTorchOn())
        val dnd = executor.hasDndAccess()
        _uiState.update { state ->
            state.copy(
                snapshot = snapshot,
                dndAccessGranted = dnd,
                resolvedProfile = ProfileResolver.resolve(state.config.profiles, snapshot)
            )
        }
    }

    fun effectiveTheme(): HudTheme {
        val state = _uiState.value
        val base = state.config.selectedTheme()
        val hud = state.config.hud
        return if (hud.useSystemColor || hud.adaptiveColors) {
            val accent = state.lastSystemAccentArgb ?: base.accentArgb.toInt()
            HudPalette.adapt(base, accent)
        } else {
            base
        }
    }

    fun toggleLanguage() {
        updateConfig { cfg ->
            cfg.copy(language = if (cfg.language == AppLanguage.RU) AppLanguage.EN else AppLanguage.RU)
        }
    }

    fun updateHud(transform: (HudSettings) -> HudSettings) {
        updateConfig { cfg -> cfg.copy(hud = transform(cfg.hud)) }
    }

    fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        updateConfig { cfg -> cfg.copy(appearance = transform(cfg.appearance)) }
    }

    fun toggleLearningMode() {
        val next = !KeyServiceBridge.learningMode.value
        KeyServiceBridge.setLearningMode(next)
        if (next) {
            postBanner(
                if (lang() == AppLanguage.RU) "Нажмите физическую кнопку..."
                else "Press your hardware button now..."
            )
        }
    }

    fun updateTiming(transform: (GestureTimingSettings) -> GestureTimingSettings) {
        updateConfig { cfg -> cfg.copy(timing = transform(cfg.timing)) }
    }

    fun selectTheme(theme: HudTheme) {
        updateConfig { cfg ->
            val exists = cfg.themes.any { it.id == theme.id }
            val nextThemes = if (exists) {
                cfg.themes.map { if (it.id == theme.id) theme else it }
            } else {
                cfg.themes + theme
            }
            val nextHud = if (theme.id == "custom") {
                cfg.hud.copy(adaptiveColors = false, useSystemColor = false)
            } else {
                cfg.hud
            }
            cfg.copy(themes = nextThemes, selectedThemeId = theme.id, hud = nextHud)
        }
    }

    fun resetHudDefaults() {
        updateConfig { cfg ->
            cfg.copy(
                hud = HudSettings(),
                selectedThemeId = FreedomThemePresets.default.id
            )
        }
        postBanner(if (lang() == AppLanguage.RU) "HUD сброшен к эталону" else "HUD reset to defaults")
    }

    fun setBinding(gesture: GestureType, actionId: String) {
        updateConfig { cfg ->
            cfg.copy(bindings = cfg.bindings + (gesture to actionId))
        }
        triggerOverlay(actionId, actionTitle(actionId))
    }

    fun selectMacro(macroId: String) {
        _uiState.update { it.copy(selectedMacroId = macroId) }
    }

    fun createMacro() {
        val id = UUID.randomUUID().toString()
        val count = _uiState.value.config.macros.size + 1
        val name = if (lang() == AppLanguage.RU) "Новый макрос $count" else "New Macro $count"
        val created = MacroDefinition(id = id, name = name, steps = emptyList())
        updateConfig { cfg -> cfg.copy(macros = cfg.macros + created) }
        _uiState.update { it.copy(selectedMacroId = id) }
        postBanner(if (lang() == AppLanguage.RU) "Макрос создан" else "Macro created")
    }

    fun createMacroFromTemplate(template: MacroDefinition) {
        val id = UUID.randomUUID().toString()
        val created = template.copy(
            id = id,
            steps = template.steps.map { step ->
                when (step) {
                    is MacroStep.Action -> step.copy(uid = UUID.randomUUID().toString())
                    is MacroStep.Delay -> step.copy(uid = UUID.randomUUID().toString())
                }
            }
        )
        updateConfig { cfg -> cfg.copy(macros = cfg.macros + created) }
        _uiState.update { it.copy(selectedMacroId = id) }
        postBanner(
            if (lang() == AppLanguage.RU) "Создан шаблон «${created.name}»"
            else "Created \"${created.name}\""
        )
    }

    fun duplicateMacro(macroId: String) {
        val source = _uiState.value.config.macros.firstOrNull { it.id == macroId } ?: return
        val newId = UUID.randomUUID().toString()
        val copy = source.copy(
            id = newId,
            name = "${source.name} (copy)",
            steps = source.steps.map { step ->
                when (step) {
                    is MacroStep.Action -> step.copy(uid = UUID.randomUUID().toString())
                    is MacroStep.Delay -> step.copy(uid = UUID.randomUUID().toString())
                }
            }
        )
        updateConfig { cfg -> cfg.copy(macros = cfg.macros + copy) }
        _uiState.update { it.copy(selectedMacroId = newId) }
    }

    fun deleteMacro(macroId: String) {
        updateConfig { cfg ->
            val remaining = cfg.macros.filterNot { it.id == macroId }
            val nextProfiles = cfg.profiles.map { p -> if (p.macroId == macroId) p.copy(macroId = null) else p }
            cfg.copy(macros = remaining, profiles = nextProfiles)
        }
        _uiState.update { state ->
            state.copy(selectedMacroId = state.config.macros.firstOrNull()?.id.orEmpty())
        }
    }

    fun renameMacro(macroId: String, name: String) {
        updateConfig { cfg ->
            cfg.copy(macros = cfg.macros.map { if (it.id == macroId) it.copy(name = name) else it })
        }
    }

    fun updateMacroFlags(macroId: String, enabled: Boolean, stopOnError: Boolean) {
        updateConfig { cfg ->
            cfg.copy(macros = cfg.macros.map {
                if (it.id == macroId) it.copy(enabled = enabled, stopOnError = stopOnError) else it
            })
        }
    }

    fun addActionToSelectedMacro(spec: ActionSpec) {
        val state = _uiState.value
        val existing = state.config.macros.firstOrNull { it.id == state.selectedMacroId }
            ?: state.config.macros.firstOrNull()
        val macro = existing ?: MacroDefinition(
            id = UUID.randomUUID().toString(),
            name = if (lang() == AppLanguage.RU) "Новый макрос" else "New Macro",
            steps = emptyList()
        )
        val updated = macro.copy(steps = macro.steps + MacroStep.Action(UUID.randomUUID().toString(), spec))
        updateConfig { cfg ->
            val nextList = if (cfg.macros.any { it.id == macro.id }) {
                cfg.macros.map { if (it.id == macro.id) updated else it }
            } else {
                cfg.macros + updated
            }
            cfg.copy(macros = nextList)
        }
        _uiState.update { it.copy(selectedMacroId = macro.id) }
        postBanner(
            if (lang() == AppLanguage.RU) "Добавлено в «${macro.name}»"
            else "Added to \"${macro.name}\""
        )
    }

    fun addDelayToMacro(macroId: String, millis: Long) {
        val clamped = millis.coerceIn(MacroValidator.MIN_DELAY_MS, MacroValidator.MAX_DELAY_MS)
        updateConfig { cfg ->
            cfg.copy(macros = cfg.macros.map {
                if (it.id == macroId) {
                    it.copy(steps = it.steps + MacroStep.Delay(UUID.randomUUID().toString(), clamped))
                } else it
            })
        }
    }

    fun moveMacroStep(macroId: String, index: Int, delta: Int) {
        updateConfig { cfg ->
            cfg.copy(macros = cfg.macros.map { macro ->
                if (macro.id != macroId) macro
                else {
                    val target = index + delta
                    if (index in macro.steps.indices && target in macro.steps.indices) {
                        val mutable = macro.steps.toMutableList()
                        val item = mutable.removeAt(index)
                        mutable.add(target, item)
                        macro.copy(steps = mutable)
                    } else macro
                }
            })
        }
    }

    fun removeMacroStep(macroId: String, index: Int) {
        updateConfig { cfg ->
            cfg.copy(macros = cfg.macros.map { macro ->
                if (macro.id != macroId) macro
                else macro.copy(steps = macro.steps.filterIndexed { i, _ -> i != index })
            })
        }
    }

    fun runMacro(macro: MacroDefinition) {
        val currentLang = lang()
        val errors = MacroValidator.validate(macro, currentLang)
        if (errors.isNotEmpty()) {
            triggerOverlay("macro", errors.first(), isError = true)
            postBanner(errors.first())
            return
        }
        macroJob?.cancel()
        macroJob = viewModelScope.launch {
            _uiState.update {
                it.copy(macroRun = MacroRunState(macro.id, 0, macro.name, isRunning = true))
            }
            var failed = false
            macro.steps.forEachIndexed { idx, step ->
                _uiState.update {
                    it.copy(
                        macroRun = MacroRunState(
                            macroId = macro.id,
                            currentStepIndex = idx,
                            statusText = "${idx + 1}/${macro.steps.size}",
                            isRunning = true
                        )
                    )
                }
                when (step) {
                    is MacroStep.Delay -> {
                        triggerOverlay("macro", "${step.millis} ms")
                        delay(step.millis)
                    }
                    is MacroStep.Action -> {
                        val timing = _uiState.value.config.timing
                        val result = executor.execute(
                            step.spec,
                            currentLang,
                            timing.vibrationStrengthPct,
                            timing
                        )
                        triggerOverlay(result.resolvedIconId ?: step.spec.id, result.message, isError = !result.success)
                        if (result.torchState != null || step.spec.id.startsWith("sound_")) refreshSnapshot()
                        if (!result.success && macro.stopOnError) {
                            failed = true
                            _uiState.update { it.copy(macroRun = MacroRunState()) }
                            postBanner(result.message)
                            return@launch
                        }
                        delay(260L)
                    }
                }
            }
            _uiState.update { it.copy(macroRun = MacroRunState()) }
            refreshSnapshot()
            postBanner(
                when {
                    failed -> if (currentLang == AppLanguage.RU) "Макрос остановлен с ошибкой" else "Macro stopped with error"
                    currentLang == AppLanguage.RU -> "Макрос «${macro.name}» завершён"
                    else -> "Macro \"${macro.name}\" completed"
                }
            )
        }
    }

    fun cancelMacro() {
        macroJob?.cancel()
        macroJob = null
        _uiState.update { it.copy(macroRun = MacroRunState()) }
        postBanner(if (lang() == AppLanguage.RU) "Выполнение отменено" else "Sequence cancelled")
    }

    fun testAction(spec: ActionSpec) {
        val currentLang = lang()
        val timing = _uiState.value.config.timing
        val result = executor.execute(spec, currentLang, timing.vibrationStrengthPct, timing)
        triggerOverlay(result.resolvedIconId ?: spec.id, result.message, isError = !result.success)
        if (result.torchState != null || spec.id.startsWith("volume_") || spec.id.startsWith("sound_")) {
            refreshSnapshot()
        }
        postBanner(result.message)
    }

    fun testHapticSettings() {
        val timing = _uiState.value.config.timing
        val res = executor.vibratePulse(lang(), timing.vibrationStrengthPct, timing.hapticDurationMs, timing.hapticPattern)
        triggerOverlay("vibrate", res.message, isError = false)
        postBanner(res.message)
    }

    fun pulseTestHud(actionId: String = "torch_toggle") {
        val timing = _uiState.value.config.timing
        val label = actionTitle(actionId)
        if (timing.hapticOnAllActions && timing.vibrationStrengthPct > 0) {
            executor.vibratePulse(lang(), timing.vibrationStrengthPct, timing.hapticDurationMs, timing.hapticPattern)
        }
        triggerOverlay(actionId, label, isError = false)
    }

    fun upsertProfile(profile: ProfileDefinition) {
        updateConfig { cfg ->
            val exists = cfg.profiles.any { it.id == profile.id }
            val next = if (exists) {
                cfg.profiles.map { if (it.id == profile.id) profile else it }
            } else {
                cfg.profiles + profile
            }
            cfg.copy(profiles = next)
        }
        postBanner(if (lang() == AppLanguage.RU) "Профиль сохранён" else "Profile saved")
    }

    fun toggleProfileEnabled(profileId: String, enabled: Boolean) {
        updateConfig { cfg ->
            cfg.copy(profiles = cfg.profiles.map {
                if (it.id == profileId) it.copy(enabled = enabled) else it
            })
        }
    }

    fun deleteProfile(profileId: String) {
        updateConfig { cfg ->
            cfg.copy(profiles = cfg.profiles.filterNot { it.id == profileId })
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = repository.exportToUri(uri, _uiState.value.config)
            postBanner(
                result.fold(
                    onSuccess = { if (lang() == AppLanguage.RU) "Бэкап экспортирован" else "Backup exported" },
                    onFailure = { it.localizedMessage ?: "Export error" }
                )
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = repository.importFromUri(uri)
            result.fold(
                onSuccess = { imported ->
                    KeyServiceBridge.liveConfig = imported
                    _uiState.update { state ->
                        state.copy(
                            config = imported,
                            selectedMacroId = imported.macros.firstOrNull()?.id.orEmpty(),
                            resolvedProfile = ProfileResolver.resolve(imported.profiles, state.snapshot)
                        )
                    }
                    repository.save(imported)
                    postBanner(if (lang() == AppLanguage.RU) "Конфигурация импортирована" else "Config imported")
                },
                onFailure = { err ->
                    postBanner(err.localizedMessage ?: "Import error")
                }
            )
        }
    }

    fun refreshFreezer() {
        viewModelScope.launch {
            val env = freezer.inspectEnvironment(_uiState.value.config.customFreezePackages)
            _uiState.update { it.copy(freezerEnv = env) }
        }
    }

    fun requestShizukuPermission() {
        val alreadyGranted = freezer.requestShizukuPermission()
        if (alreadyGranted) {
            refreshFreezer()
            postBanner(if (lang() == AppLanguage.RU) "Shizuku уже подключён" else "Shizuku already connected")
        } else if (!_uiState.value.freezerEnv.shizukuRunning) {
            postBanner(
                if (lang() == AppLanguage.RU) "Сначала запустите службу Shizuku"
                else "Start Shizuku service first"
            )
        }
    }

    fun setPackageFrozen(packageName: String, freeze: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(freezerEnv = it.freezerEnv.copy(isBusy = true)) }
            val result = freezer.setPackageFrozen(packageName, freeze)
            val env = freezer.inspectEnvironment(_uiState.value.config.customFreezePackages)
            _uiState.update { it.copy(freezerEnv = env.copy(isBusy = false)) }
            postBanner(if (lang() == AppLanguage.RU) result.messageRu else result.messageEn)
            if (result.success) {
                triggerOverlay(
                    actionId = "none",
                    label = if (freeze) (if (lang() == AppLanguage.RU) "Заморожено" else "Frozen")
                    else (if (lang() == AppLanguage.RU) "Восстановлено" else "Restored")
                )
            }
        }
    }

    fun freezeAllEssentialPackages() {
        val env = _uiState.value.freezerEnv
        val targets = env.packages
            .filter { it.state != PackageFreezeState.NOT_INSTALLED && it.state != PackageFreezeState.FROZEN }
            .map { it.packageName }
            .ifEmpty {
                listOf("com.nothing.ntessentialspace", "com.nothing.ntessentialrecorder")
            }
        runBatchFreeze(targets, freeze = true)
    }

    fun restoreAllEssentialPackages() {
        val env = _uiState.value.freezerEnv
        val targets = env.packages
            .filter { it.state == PackageFreezeState.FROZEN }
            .map { it.packageName }
            .ifEmpty {
                listOf("com.nothing.ntessentialspace", "com.nothing.ntessentialrecorder")
            }
        runBatchFreeze(targets, freeze = false)
    }

    private fun runBatchFreeze(targets: List<String>, freeze: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(freezerEnv = it.freezerEnv.copy(isBusy = true)) }
            val result = freezer.setBatchFrozen(targets, freeze)
            val nextEnv = freezer.inspectEnvironment(_uiState.value.config.customFreezePackages)
            _uiState.update { it.copy(freezerEnv = nextEnv.copy(isBusy = false)) }
            postBanner(if (lang() == AppLanguage.RU) result.messageRu else result.messageEn)
        }
    }

    fun addCustomFreezePackage(rawName: String) {
        val cleaned = rawName.trim()
        if (!EssentialKeyPresets.isValidPackageName(cleaned)) {
            postBanner(
                if (lang() == AppLanguage.RU) "Формат: com.vendor.package"
                else "Format: com.vendor.package"
            )
            return
        }
        updateConfig { cfg ->
            if (cleaned in cfg.customFreezePackages) cfg
            else cfg.copy(customFreezePackages = cfg.customFreezePackages + cleaned)
        }
        refreshFreezer()
        postBanner(if (lang() == AppLanguage.RU) "Пакет добавлен: $cleaned" else "Added package: $cleaned")
    }

    fun removeCustomFreezePackage(packageName: String) {
        updateConfig { cfg ->
            cfg.copy(customFreezePackages = cfg.customFreezePackages.filterNot { it == packageName })
        }
        refreshFreezer()
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun clearOverlay() {
        dismissOverlayJob?.cancel()
        _uiState.update { it.copy(overlayEvent = null) }
    }

    fun triggerOverlay(actionId: String, label: String, isError: Boolean = false) {
        overlaySeq += 1
        val event = HudOverlayEvent(overlaySeq, actionId, label, isError)
        _uiState.update { it.copy(overlayEvent = event) }
        dismissOverlayJob?.cancel()
        val duration = _uiState.value.config.hud.durationMs.toLong().coerceIn(300L, 4500L)
        dismissOverlayJob = viewModelScope.launch {
            delay(duration)
            _uiState.update { state ->
                if (state.overlayEvent?.id == event.id) state.copy(overlayEvent = null) else state
            }
        }
    }

    private fun updateConfig(transform: (FreedomConfiguration) -> FreedomConfiguration) {
        var nextConfig: FreedomConfiguration? = null
        _uiState.update { state ->
            val updated = transform(state.config)
            nextConfig = updated
            state.copy(
                config = updated,
                resolvedProfile = ProfileResolver.resolve(updated.profiles, state.snapshot)
            )
        }
        val toSave = nextConfig ?: return
        KeyServiceBridge.liveConfig = toSave
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(180L)
            repository.save(toSave)
        }
    }

    private fun postBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    private fun lang(): AppLanguage = _uiState.value.config.language

    private fun actionTitle(actionId: String): String {
        val pkg = ActionBindingCodec.extractLaunchPackage(actionId)
        if (pkg != null) {
            return runCatching {
                val pm = getApplication<Application>().packageManager
                val info = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(info).toString()
            }.getOrDefault(pkg.substringAfterLast('.'))
        }
        return ActionCatalog.find(actionId)?.title(lang()) ?: actionId
    }

    private fun resolveSystemAccent(): Int? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                getApplication<Application>().getColor(android.R.color.system_accent1_400)
            }.getOrNull()
        } else null
    }
}

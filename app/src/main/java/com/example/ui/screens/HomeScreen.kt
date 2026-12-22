package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ActionBindingCodec
import com.example.core.ActionCatalog
import com.example.core.ActionSpec
import com.example.core.AppLanguage
import com.example.core.AppearanceSettings
import com.example.core.DeviceSnapshot
import com.example.core.FreedomConfiguration
import com.example.core.GestureTimingSettings
import com.example.core.GestureType
import com.example.core.HapticPattern
import com.example.core.HudTheme
import com.example.core.ProfileDefinition
import com.example.core.ProfileResolver
import com.example.core.ThemeMode
import com.example.freezer.FreezerBackend
import com.example.freezer.FreezerEnvironment
import com.example.freezer.PackageFreezeState
import com.example.ui.components.ActionPickerSheet
import com.example.ui.components.ChoiceChipGrid
import com.example.ui.components.DottedEMark
import com.example.ui.components.EssentialFreezerSheet
import com.example.ui.components.NothingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.SyncedIntSlider
import com.example.ui.components.actionIconFor
import com.example.ui.components.rememberAppIconBitmap
import com.example.ui.components.resolveAppLabel
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalGreen
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    config: FreedomConfiguration,
    activeTheme: HudTheme,
    snapshot: DeviceSnapshot,
    resolvedProfile: ProfileDefinition?,
    serviceConnected: Boolean,
    learningMode: Boolean,
    dndAccessGranted: Boolean,
    freezerEnv: FreezerEnvironment,
    onOpenAccessibilitySettings: () -> Unit,
    onToggleLearnKey: () -> Unit,
    onRefreshFreezer: () -> Unit,
    onRequestShizuku: () -> Unit,
    onTogglePackageFrozen: (String, Boolean) -> Unit,
    onFreezeAllPackages: () -> Unit,
    onRestoreAllPackages: () -> Unit,
    onAddCustomPackage: (String) -> Unit,
    onRemoveCustomPackage: (String) -> Unit,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    onOpenHudStudio: () -> Unit,
    onSetBinding: (GestureType, String) -> Unit,
    onUpdateTiming: ((GestureTimingSettings) -> GestureTimingSettings) -> Unit,
    onTestHaptics: () -> Unit,
    onTestAction: (ActionSpec) -> Unit,
    onPulseHud: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRefreshSnapshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isRu = config.language == AppLanguage.RU
    var editingGesture by remember { mutableStateOf<GestureType?>(null) }
    var showFreezerSheet by remember { mutableStateOf(false) }
    var expandTiming by remember { mutableStateOf(false) }
    var expandTelemetry by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Flagship Hero Header
            item(key = "hero_card") {
                val accent = cs.primary
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                                    center = Offset(size.width * 0.9f, size.height * 0.15f),
                                    radius = size.width * 0.65f
                                )
                            )
                        }
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cs.surfaceContainerHighest)
                                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        DottedEMark(
                                            modifier = Modifier.size(24.dp),
                                            dotColor = cs.onSurface,
                                            accentDotColor = cs.primary
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Essential Key",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = "SCAN ${config.timing.scanCode} · ${config.hud.widthDp}×${config.hud.heightDp} dp",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusPill(
                                    label = if (serviceConnected) (if (isRu) "АКТИВНА" else "READY")
                                    else (if (isRu) "ВЫКЛ" else "SETUP"),
                                    active = serviceConnected,
                                    activeColor = SignalGreen,
                                    activeBg = SignalGreen.copy(alpha = 0.16f)
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onPulseHud(config.bindings[GestureType.SINGLE] ?: "torch_toggle") },
                                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("home_test_pulse_button")
                                ) {
                                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isRu) "Пульс HUD" else "Test Pulse", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onOpenHudStudio,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("home_open_hud_button")
                                ) {
                                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isRu) "HUD Студия" else "HUD Studio", maxLines = 1)
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenAccessibilitySettings,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("open_accessibility_settings_button")
                                ) {
                                    Icon(Icons.Filled.AccessibilityNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (serviceConnected) (if (isRu) "Служба" else "Service")
                                        else (if (isRu) "Включить" else "Enable"),
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onToggleLearnKey,
                                    shape = RoundedCornerShape(12.dp),
                                    border = if (learningMode) BorderStroke(1.5.dp, SignalAmber) else null,
                                    modifier = Modifier.weight(1f).testTag("learn_key_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Key,
                                        contentDescription = null,
                                        tint = if (learningMode) SignalAmber else cs.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (learningMode) (if (isRu) "Жду..." else "Listening")
                                        else (if (isRu) "Обучить" else "Learn Key"),
                                        color = if (learningMode) SignalAmber else cs.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Visual 2×2 Gesture Matrix Card
            item(key = "gesture_matrix") {
                NothingCard {
                    SectionHeader(
                        title = if (isRu) "Жесты кнопки" else "Button Gestures",
                        trailing = if (isRu) "НАЖМИ ДЛЯ НАСТРОЙКИ" else "TAP TO CHANGE"
                    )
                    Spacer(Modifier.height(12.dp))
                    val rows = listOf(
                        listOf(GestureType.SINGLE, GestureType.DOUBLE),
                        listOf(GestureType.TRIPLE, GestureType.LONG)
                    )
                    rows.forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { gesture ->
                                GestureTile(
                                    gesture = gesture,
                                    actionId = config.bindings[gesture] ?: "none",
                                    lang = config.language,
                                    onClick = { editingGesture = gesture },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (rowIdx == 0) Spacer(Modifier.height(10.dp))
                    }
                }
            }

            // Sound Profile / Alert Slider Control Card
            item(key = "sound_profile_card") {
                val ringer = snapshot.ringerModeLabel
                val singleIsCycle = config.bindings[GestureType.SINGLE] == "sound_cycle_3"
                NothingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = if (isRu) "Звуковые профили" else "Sound Profiles",
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = when (ringer) {
                                "VIBRATE" -> if (isRu) "ВИБРО" else "VIBRATE"
                                "SILENT" -> if (isRu) "ТИШИНА" else "SILENT"
                                else -> if (isRu) "ЗВУК" else "RING"
                            },
                            active = ringer != "RING",
                            activeColor = if (ringer == "SILENT") cs.primary else SignalAmber,
                            activeBg = if (ringer == "SILENT") cs.primary.copy(alpha = 0.16f) else SignalAmber.copy(alpha = 0.16f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UtilityTile(
                            icon = Icons.Filled.NotificationsActive,
                            label = if (isRu) "Звук" else "Ring",
                            highlighted = ringer == "RING",
                            onClick = { onTestAction(ActionSpec("sound_mode_normal")) },
                            tag = "sound_mode_ring_button",
                            modifier = Modifier.weight(1f)
                        )
                        UtilityTile(
                            icon = Icons.Filled.Vibration,
                            label = if (isRu) "Вибро" else "Vibrate",
                            highlighted = ringer == "VIBRATE",
                            onClick = { onTestAction(ActionSpec("sound_mode_vibrate")) },
                            tag = "sound_mode_vibrate_button",
                            modifier = Modifier.weight(1f)
                        )
                        UtilityTile(
                            icon = Icons.Filled.NotificationsOff,
                            label = if (isRu) "Тишина" else "Silent",
                            highlighted = ringer == "SILENT",
                            onClick = { onTestAction(ActionSpec("sound_mode_silent_keep_media")) },
                            tag = "sound_mode_silent_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onTestAction(ActionSpec("sound_cycle_3")) },
                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("sound_cycle_test_button")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRu) "Цикл 3 режима" else "Cycle 3 Modes", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (!dndAccessGranted) {
                                    onTestAction(ActionSpec("open_dnd_settings"))
                                } else {
                                    onSetBinding(GestureType.SINGLE, "sound_cycle_3")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("sound_bind_or_dnd_button")
                        ) {
                            Text(
                                text = when {
                                    !dndAccessGranted -> if (isRu) "Доступ DND" else "Grant DND"
                                    singleIsCycle -> if (isRu) "На 1× ✓" else "On 1× ✓"
                                    else -> if (isRu) "На 1× нажатие" else "Set to 1×"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Integrated Hail-style Factory Action Freezer Card
            item(key = "freezer_card") {
                val frozenCount = freezerEnv.packages.count { it.state == PackageFreezeState.FROZEN }
                val installedCount = freezerEnv.packages.count { it.state != PackageFreezeState.NOT_INSTALLED }
                val backendReady = freezerEnv.activeBackend != FreezerBackend.NONE
                val allFrozen = installedCount > 0 && frozenCount >= installedCount

                NothingCard(
                    modifier = Modifier
                        .clickable {
                            onRefreshFreezer()
                            showFreezerSheet = true
                        }
                        .testTag("home_freezer_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (frozenCount > 0) cs.primaryContainer else cs.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AcUnit,
                                    contentDescription = if (isRu) "Заморозка" else "Freezer",
                                    tint = if (frozenCount > 0) cs.onPrimaryContainer else cs.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isRu) "Заморозка завода (Hail)" else "Factory Freezer (Hail)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        allFrozen -> if (isRu) "Essential Space отключён ($frozenCount)" else "Essential Space frozen ($frozenCount)"
                                        frozenCount > 0 -> if (isRu) "Заморожено: $frozenCount из $installedCount" else "Frozen: $frozenCount of $installedCount"
                                        backendReady -> if (isRu) "Готово · ${freezerEnv.activeBackend.name}" else "Ready · ${freezerEnv.activeBackend.name}"
                                        freezerEnv.shizukuRunning -> if (isRu) "Нужно разрешение Shizuku" else "Grant Shizuku access"
                                        else -> if (isRu) "Настроить Shizuku / ADB" else "Setup Shizuku / ADB"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            label = when {
                                allFrozen -> if (isRu) "ЗАМОРОЖЕНО" else "FROZEN"
                                backendReady -> freezerEnv.activeBackend.name
                                else -> if (isRu) "ОТКРЫТЬ" else "OPEN"
                            },
                            active = frozenCount > 0 || backendReady,
                            activeColor = if (frozenCount > 0) cs.primary else SignalGreen,
                            activeBg = if (frozenCount > 0) cs.primary.copy(alpha = 0.16f) else SignalGreen.copy(alpha = 0.16f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (backendReady) {
                                    if (allFrozen) onRestoreAllPackages() else onFreezeAllPackages()
                                } else {
                                    onRefreshFreezer()
                                    showFreezerSheet = true
                                }
                            },
                            enabled = !freezerEnv.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("home_quick_freeze_button")
                        ) {
                            Text(
                                text = when {
                                    !backendReady -> if (isRu) "Подключить" else "Connect"
                                    allFrozen -> if (isRu) "Разморозить" else "Restore"
                                    else -> if (isRu) "Заморозить" else "Freeze Key"
                                },
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onRefreshFreezer()
                                showFreezerSheet = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("home_manage_freezer_button")
                        ) {
                            Text(if (isRu) "Пакеты" else "Packages", maxLines = 1)
                        }
                    }
                }
            }

            // Compact 4-Tile Bento Utility Bar
            item(key = "utility_bento") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UtilityTile(
                        icon = Icons.Filled.FlashlightOn,
                        label = if (snapshot.torchOn) (if (isRu) "Выкл" else "OFF") else (if (isRu) "Свет" else "Torch"),
                        highlighted = snapshot.torchOn,
                        onClick = { onTestAction(ActionSpec("torch_toggle")) },
                        tag = "quick_torch_button",
                        modifier = Modifier.weight(1f)
                    )
                    UtilityTile(
                        icon = Icons.Filled.Vibration,
                        label = if (isRu) "Вибро" else "Haptic",
                        highlighted = false,
                        onClick = { onTestAction(ActionSpec("vibrate")) },
                        tag = "quick_haptic_button",
                        modifier = Modifier.weight(1f)
                    )
                    UtilityTile(
                        icon = Icons.Filled.Upload,
                        label = if (isRu) "Экспорт" else "Export",
                        highlighted = false,
                        onClick = onExportBackup,
                        tag = "export_backup_button",
                        modifier = Modifier.weight(1f)
                    )
                    UtilityTile(
                        icon = Icons.Filled.Download,
                        label = if (isRu) "Импорт" else "Import",
                        highlighted = false,
                        onClick = onImportBackup,
                        tag = "import_backup_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Material You Dynamic Appearance Card
            item(key = "theme_card") {
                val appearance = config.appearance
                NothingCard {
                    SectionHeader(if (isRu) "Оформление приложения" else "App Appearance")
                    Spacer(Modifier.height(8.dp))
                    SettingToggleRow(
                        label = if (isRu) "Динамическая тема Material You" else "Material You dynamic color",
                        subtitle = if (isRu) "Автоцвета по обоям Android 12+" else "Follows Android 12+ wallpaper palette",
                        checked = appearance.useDynamicColor,
                        onCheckedChange = { enabled ->
                            onUpdateAppearance { it.copy(useDynamicColor = enabled) }
                        },
                        tag = "theme_dynamic_switch"
                    )
                    Spacer(Modifier.height(8.dp))
                    ChoiceChipGrid(
                        selected = appearance.themeMode,
                        options = listOf(
                            ThemeMode.SYSTEM to (if (isRu) "Система" else "System"),
                            ThemeMode.DARK to (if (isRu) "Тёмная" else "Dark"),
                            ThemeMode.LIGHT to (if (isRu) "Светлая" else "Light")
                        ),
                        onSelect = { mode -> onUpdateAppearance { it.copy(themeMode = mode) } }
                    )
                    AnimatedVisibility(visible = appearance.themeMode != ThemeMode.LIGHT) {
                        Column {
                            Spacer(Modifier.height(6.dp))
                            SettingToggleRow(
                                label = if (isRu) "Чистый OLED-чёрный фон" else "Pure OLED black",
                                checked = appearance.pureOledBlack,
                                onCheckedChange = { enabled ->
                                    onUpdateAppearance { it.copy(pureOledBlack = enabled) }
                                },
                                tag = "theme_oled_switch"
                            )
                        }
                    }
                }
            }

            // Dedicated Haptic Feedback Settings Card
            item(key = "haptics_card") {
                val timing = config.timing
                NothingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = if (isRu) "Виброотклик" else "Haptic Feedback",
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = if (timing.hapticOnAllActions) {
                                "${timing.vibrationStrengthPct}% · ${timing.hapticDurationMs} ms"
                            } else {
                                if (isRu) "ВЫКЛ" else "OFF"
                            },
                            active = timing.hapticOnAllActions,
                            activeColor = cs.primary,
                            activeBg = cs.primary.copy(alpha = 0.16f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    SettingToggleRow(
                        label = if (isRu) "Виброотклик на все действия" else "Haptic on all actions",
                        subtitle = if (isRu) "Срабатывает при любом жесте, звуке и запуске" else "Buzzes on every gesture, sound switch, and action",
                        checked = timing.hapticOnAllActions,
                        onCheckedChange = { enabled ->
                            onUpdateTiming { it.copy(hapticOnAllActions = enabled) }
                        },
                        tag = "haptic_all_actions_switch"
                    )
                    AnimatedVisibility(visible = timing.hapticOnAllActions) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isRu) "Паттерн вибрации" else "Vibration pattern",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            ChoiceChipGrid(
                                selected = timing.hapticPattern,
                                options = HapticPattern.entries.map { p ->
                                    p to if (isRu) p.labelRu else p.labelEn
                                },
                                onSelect = { p -> onUpdateTiming { it.copy(hapticPattern = p) } }
                            )
                            Spacer(Modifier.height(10.dp))
                            SyncedIntSlider(
                                label = if (isRu) "Сила вибрации" else "Strength",
                                value = timing.vibrationStrengthPct,
                                min = 0,
                                max = 100,
                                unit = "%",
                                onValueChange = { v -> onUpdateTiming { it.copy(vibrationStrengthPct = v) } },
                                tag = "timing_haptic"
                            )
                            SyncedIntSlider(
                                label = if (isRu) "Длительность импульса" else "Pulse duration",
                                value = timing.hapticDurationMs,
                                min = 10,
                                max = 120,
                                unit = "ms",
                                onValueChange = { v -> onUpdateTiming { it.copy(hapticDurationMs = v) } },
                                tag = "timing_haptic_duration"
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = onTestHaptics,
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("test_haptic_settings_button")
                            ) {
                                Icon(Icons.Filled.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isRu) "Проверить вибро" else "Test Haptic", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Collapsible Hardware Timing & Scan Code Card
            item(key = "timing_card") {
                NothingCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandTiming = !expandTiming }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = if (isRu) "Тайминги кнопки" else "Button Timings",
                            trailing = "${config.timing.multiTapWindowMs} / ${config.timing.longPressMs} ms",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (expandTiming) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = expandTiming) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            SyncedIntSlider("Linux scan code", config.timing.scanCode, 1, 999, "", { v -> onUpdateTiming { it.copy(scanCode = v) } }, tag = "timing_scancode")
                            SyncedIntSlider(if (isRu) "Окно мульти-нажатия" else "Multi-tap window", config.timing.multiTapWindowMs, 120, 700, "ms", { v -> onUpdateTiming { it.copy(multiTapWindowMs = v) } }, tag = "timing_multitap")
                            SyncedIntSlider(if (isRu) "Порог удержания" else "Long-press threshold", config.timing.longPressMs, 250, 1500, "ms", { v -> onUpdateTiming { it.copy(longPressMs = v) } }, tag = "timing_longpress")
                            SettingToggleRow(if (isRu) "Системный Edge HUD" else "System Edge HUD", config.timing.hudEnabled, { v -> onUpdateTiming { it.copy(hudEnabled = v) } }, tag = "timing_hud_enabled")
                            SettingToggleRow(if (isRu) "Только при разблокированном экране" else "Unlocked screen only", config.timing.unlockedOnly, { v -> onUpdateTiming { it.copy(unlockedOnly = v) } }, tag = "timing_unlocked_only")
                            SettingToggleRow(if (isRu) "Поглощать исходное нажатие" else "Consume original key event", config.timing.consumeEvent, { v -> onUpdateTiming { it.copy(consumeEvent = v) } }, tag = "timing_consume_event")
                        }
                    }
                }
            }

            // Collapsible Live Telemetry Card
            item(key = "telemetry_card") {
                NothingCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandTelemetry = !expandTelemetry }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = if (isRu) "Телеметрия" else "Telemetry",
                            trailing = "${snapshot.batteryPercent}% · ${ProfileResolver.formatClock(snapshot.minutesOfDay)}",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (expandTelemetry) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = expandTelemetry) {
                        Column {
                            Spacer(Modifier.height(10.dp))
                            DiagnosticRow(if (isRu) "Батарея" else "Battery", "${snapshot.batteryPercent}%" + if (snapshot.charging) " ⚡" else "")
                            HorizontalDivider(color = cs.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))
                            DiagnosticRow(if (isRu) "Звук / громкость" else "Ringer / Volume", "${snapshot.ringerModeLabel} · ${snapshot.mediaVolume}%")
                            HorizontalDivider(color = cs.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))
                            DiagnosticRow(if (isRu) "Гарнитура" else "Headset", if (snapshot.headsetConnected) "ON" else "OFF")
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onRefreshSnapshot, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(if (isRu) "Обновить показатели" else "Refresh Snapshot")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    editingGesture?.let { gesture ->
        val title = when (gesture) {
            GestureType.SINGLE -> if (isRu) "Одиночное нажатие" else "Single Press"
            GestureType.DOUBLE -> if (isRu) "Двойное нажатие" else "Double Press"
            GestureType.TRIPLE -> if (isRu) "Тройное нажатие" else "Triple Press"
            GestureType.LONG -> if (isRu) "Длительное нажатие" else "Long Press"
        }
        ActionPickerSheet(
            title = title,
            currentActionId = config.bindings[gesture],
            lang = config.language,
            onSelect = { actionId -> onSetBinding(gesture, actionId) },
            onDismiss = { editingGesture = null }
        )
    }

    if (showFreezerSheet) {
        EssentialFreezerSheet(
            env = freezerEnv,
            lang = config.language,
            onRefresh = onRefreshFreezer,
            onRequestShizuku = onRequestShizuku,
            onTogglePackage = onTogglePackageFrozen,
            onFreezeAll = onFreezeAllPackages,
            onRestoreAll = onRestoreAllPackages,
            onAddCustomPackage = onAddCustomPackage,
            onRemoveCustomPackage = onRemoveCustomPackage,
            onDismiss = { showFreezerSheet = false }
        )
    }
}

@Composable
private fun GestureTile(
    gesture: GestureType,
    actionId: String,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isRu = lang == AppLanguage.RU
    val pm = LocalContext.current.packageManager
    val launchPkg = remember(actionId) { ActionBindingCodec.extractLaunchPackage(actionId) }
    val baseId = remember(actionId) { ActionBindingCodec.baseActionId(actionId) }
    val def = remember(baseId) { ActionCatalog.find(baseId) }
    val appIcon = remember(launchPkg) { launchPkg?.let { rememberAppIconBitmap(pm, it, 96) } }
    val appLabel = remember(launchPkg) { launchPkg?.let { resolveAppLabel(pm, it) } }
    var pulsed by remember(actionId) { mutableStateOf(false) }
    LaunchedEffect(actionId) {
        pulsed = true
        delay(140L)
        pulsed = false
    }
    val scale by animateFloatAsState(
        targetValue = if (pulsed) 1.035f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tile_scale"
    )
    val badge = when (gesture) {
        GestureType.SINGLE -> if (isRu) "1× НАЖАТИЕ" else "1× PRESS"
        GestureType.DOUBLE -> if (isRu) "2× НАЖАТИЕ" else "2× PRESS"
        GestureType.TRIPLE -> if (isRu) "3× НАЖАТИЕ" else "3× PRESS"
        GestureType.LONG -> if (isRu) "УДЕРЖАНИЕ" else "LONG PRESS"
    }
    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerHigh)
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("binding_${gesture.key}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = appLabel ?: badge,
                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(7.dp))
                    )
                } else {
                    Icon(
                        imageVector = actionIconFor(baseId),
                        contentDescription = badge,
                        tint = cs.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = cs.onSurfaceVariant
            )
        }
        Text(
            text = when {
                actionId == "none" -> if (isRu) "Не назначено" else "Unassigned"
                appLabel != null -> appLabel
                def != null -> def.title(lang)
                else -> actionId
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UtilityTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (highlighted) cs.primaryContainer else cs.surfaceContainer)
            .border(1.dp, if (highlighted) cs.primary else cs.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) cs.onPrimaryContainer else cs.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) cs.onPrimaryContainer else cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = cs.onSurface
        )
    }
}

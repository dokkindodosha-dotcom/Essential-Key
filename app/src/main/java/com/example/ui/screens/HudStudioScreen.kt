package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.FreedomConfiguration
import com.example.core.FreedomThemePresets
import com.example.core.HudAnimationStyle
import com.example.core.HudGlyphStyle
import com.example.core.HudPlacement
import com.example.core.HudSettings
import com.example.core.HudTheme
import com.example.ui.components.ChoiceChipGrid
import com.example.ui.components.FreedomHudPreviewCard
import com.example.ui.components.HsvColorChannelEditor
import com.example.ui.components.NothingCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.SyncedFloatSlider
import com.example.ui.components.SyncedIntSlider

private enum class ColorTarget { FILL, GLOW, ACCENT, TEXT }

private data class HudQuickLayout(
    val id: String,
    val labelRu: String,
    val labelEn: String,
    val previewW: Int,
    val previewH: Int,
    val previewR: Int,
    val edgeHug: Boolean = false,
    val apply: (HudSettings) -> HudSettings
)

private val QuickLayouts = listOf(
    HudQuickLayout("edge_oval", "Овал у грани", "Edge Oval", 11, 24, 6, edgeHug = true) {
        it.copy(widthDp = 32, heightDp = 96, edgeOffsetDp = 2, cornerRadiusDp = 48, glowRadiusDp = 64, glowIntensityPct = 82, gooeySoftness = 0.55f, opacityPct = 90, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.DOTTED_E, iconScale = 0.9f, particleTrail = false)
    },
    HudQuickLayout("edge_blade", "Световая грань", "Light Blade", 6, 26, 3, edgeHug = true) {
        it.copy(widthDp = 18, heightDp = 112, edgeOffsetDp = 0, cornerRadiusDp = 9, glowRadiusDp = 76, glowIntensityPct = 92, gooeySoftness = 0.72f, opacityPct = 94, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.MINIMAL_DOT, iconScale = 0.85f, particleTrail = false)
    },
    HudQuickLayout("drop", "Капля-овал", "Drop Oval", 13, 22, 7, edgeHug = true) {
        it.copy(widthDp = 38, heightDp = 68, edgeOffsetDp = 4, cornerRadiusDp = 34, glowRadiusDp = 58, glowIntensityPct = 78, gooeySoftness = 0.5f, opacityPct = 88, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.MATERIAL, iconScale = 0.95f, particleTrail = false)
    },
    HudQuickLayout("essential", "Эталон 54×48", "Default 54×48", 18, 16, 5) {
        it.copy(widthDp = 54, heightDp = 48, edgeOffsetDp = 14, cornerRadiusDp = 15, glowRadiusDp = 55, glowIntensityPct = 72, opacityPct = 92, durationMs = 1150, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.DOTTED_E, iconScale = 1.0f, particleTrail = true)
    },
    HudQuickLayout("micro", "Микро-точка", "Micro Dot", 14, 14, 7) {
        it.copy(widthDp = 36, heightDp = 36, edgeOffsetDp = 10, cornerRadiusDp = 18, glowRadiusDp = 44, opacityPct = 90, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.MINIMAL_DOT, particleTrail = false)
    },
    HudQuickLayout("glass_chip", "Стекло-чип", "Glass Chip", 16, 16, 5) {
        it.copy(widthDp = 46, heightDp = 46, edgeOffsetDp = 12, cornerRadiusDp = 14, glowRadiusDp = 68, glowIntensityPct = 85, opacityPct = 78, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.MATERIAL, particleTrail = false)
    },
    HudQuickLayout("mini_pill", "Мини-пилюля", "Mini Pill", 22, 12, 6) {
        it.copy(widthDp = 74, heightDp = 36, edgeOffsetDp = 10, cornerRadiusDp = 18, glowRadiusDp = 48, opacityPct = 88, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.MATERIAL, particleTrail = true)
    },
    HudQuickLayout("pill", "Пилюля + текст", "Labeled Pill", 28, 12, 6) {
        it.copy(widthDp = 156, heightDp = 44, edgeOffsetDp = 12, cornerRadiusDp = 22, glowRadiusDp = 38, opacityPct = 90, showActionLabel = true, showActionIcon = true, glyphStyle = HudGlyphStyle.MATERIAL, particleTrail = false)
    },
    HudQuickLayout("ribbon", "Тонкая лента", "Slim Ribbon", 30, 9, 5) {
        it.copy(widthDp = 168, heightDp = 32, edgeOffsetDp = 8, cornerRadiusDp = 16, glowRadiusDp = 42, opacityPct = 84, showActionLabel = true, showActionIcon = true, glyphStyle = HudGlyphStyle.MINIMAL_DOT, particleTrail = false)
    },
    HudQuickLayout("halo", "Широкое сияние", "Wide Halo", 20, 17, 6) {
        it.copy(widthDp = 58, heightDp = 52, edgeOffsetDp = 16, cornerRadiusDp = 18, glowRadiusDp = 96, glowIntensityPct = 95, gooeySoftness = 0.65f, opacityPct = 88, showActionLabel = false, showActionIcon = true, glyphStyle = HudGlyphStyle.DOTTED_E, particleTrail = true)
    }
)

/**
 * Flagship HUD Studio:
 * - Pinned live Edge HUD stage stays visible at the top while scrolling any control
 * - 1-tap layout presets for instant customization
 * - ALL HUD controls remain directly reachable on one vertically scrollable screen (AGENTS.md)
 */
@Composable
fun HudStudioScreen(
    config: FreedomConfiguration,
    activeTheme: HudTheme,
    onUpdateHud: ((HudSettings) -> HudSettings) -> Unit,
    onSelectTheme: (HudTheme) -> Unit,
    onResetDefaults: () -> Unit,
    onFullscreenTest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val isRu = config.language == AppLanguage.RU
    val hud = config.hud
    var previewAction by remember { mutableStateOf("torch_toggle") }
    var replayToken by remember { mutableIntStateOf(0) }
    var colorTarget by remember { mutableStateOf(ColorTarget.GLOW) }

    val previewActions = remember(isRu) {
        listOf(
            "sound_cycle_3" to if (isRu) "Звук" else "Sound",
            "torch_toggle" to if (isRu) "Фонарь" else "Torch",
            "volume_up" to if (isRu) "Звук +" else "Vol +",
            "media_play_pause" to if (isRu) "Медиа" else "Media",
            "open_camera" to if (isRu) "Камера" else "Camera",
            "vibrate" to if (isRu) "Вибро" else "Haptic",
            "macro" to if (isRu) "Макрос" else "Macro"
        )
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pinned Live Preview Stage (always visible while tweaking sliders!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .background(cs.background)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isRu) "Edge HUD Студия" else "Edge HUD Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onBackground
                    )
                    Text(
                        text = if (isRu) "Живой предпросмотр закреплён сверху" else "Live preview pinned while editing",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { replayToken += 1 }, modifier = Modifier.testTag("hud_replay_button")) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Replay", tint = cs.primary)
                    }
                    IconButton(onClick = { onFullscreenTest(previewAction) }, modifier = Modifier.testTag("hud_edge_test_button")) {
                        Icon(Icons.Filled.Visibility, contentDescription = "Live Edge", tint = cs.onSurface)
                    }
                    IconButton(onClick = onResetDefaults, modifier = Modifier.testTag("hud_reset_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset", tint = cs.onSurfaceVariant)
                    }
                }
            }

            FreedomHudPreviewCard(
                theme = activeTheme,
                settings = hud,
                actionId = previewAction,
                lang = config.language,
                replayToken = replayToken
            )

            // Quick Action Preview Chips + Instant Replay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                previewActions.forEach { (id, label) ->
                    val selected = id == previewAction
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) cs.primary else cs.surfaceContainer)
                            .border(1.dp, if (selected) cs.primary else cs.outlineVariant, RoundedCornerShape(10.dp))
                            .clickable { previewAction = id; replayToken += 1 }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) cs.onPrimary else cs.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = cs.outlineVariant)

        // All HUD Appearance Controls on one clean vertically scrollable sheet
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1-Tap Quick Format Presets
            item(key = "hud_quick_layouts") {
                NothingCard {
                    SectionHeader(
                        title = if (isRu) "Быстрые форматы" else "Quick Formats",
                        trailing = "${QuickLayouts.size}"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickLayouts.forEach { layout ->
                            val isSelected = hud.widthDp == when (layout.id) {
                                "edge_oval" -> 32
                                "edge_blade" -> 18
                                "drop" -> 38
                                "essential" -> 54
                                "micro" -> 36
                                "glass_chip" -> 46
                                "mini_pill" -> 74
                                "pill" -> 156
                                "ribbon" -> 168
                                "halo" -> 58
                                else -> -1
                            }
                            Column(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh)
                                    .border(
                                        1.dp,
                                        if (isSelected) cs.primary else cs.outlineVariant,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        onUpdateHud(layout.apply)
                                        replayToken += 1
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("layout_${layout.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                // Mini silhouette shape preview
                                Box(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cs.surfaceContainerLowest),
                                    contentAlignment = if (layout.edgeHug) Alignment.CenterStart else Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = if (layout.edgeHug) 1.dp else 0.dp)
                                            .width(layout.previewW.dp)
                                            .height(layout.previewH.dp)
                                            .clip(RoundedCornerShape(layout.previewR.dp))
                                            .background(Color(activeTheme.glowArgb.toInt()).copy(alpha = 0.85f))
                                    )
                                }
                                Text(
                                    text = if (isRu) layout.labelRu else layout.labelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { replayToken += 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRu) "Анимация" else "Replay")
                        }
                        OutlinedButton(
                            onClick = { onFullscreenTest(previewAction) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRu) "Поверх экрана" else "Live Edge")
                        }
                    }
                }
            }

            // Color Presets & Material You Accent
            item(key = "hud_themes") {
                NothingCard {
                    SectionHeader(
                        title = if (isRu) "Цветовые темы" else "Color Presets",
                        trailing = "${FreedomThemePresets.all.size}"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FreedomThemePresets.all.forEach { preset ->
                            val selected = config.selectedThemeId == preset.id && !hud.useSystemColor
                            Column(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerHigh)
                                    .border(
                                        1.5.dp,
                                        if (selected) cs.primary else cs.outlineVariant,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        onSelectTheme(preset)
                                        replayToken += 1
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("preset_${preset.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.fillArgb.toInt()))
                                            .border(1.dp, cs.outline.copy(alpha = 0.7f), CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.glowArgb.toInt()))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.accentArgb.toInt()))
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SettingToggleRow(
                        label = if (isRu) "Системный акцент (Material You)" else "System accent (Material You)",
                        subtitle = if (isRu) "Адаптирует заливку и свечение под обои Android 12+"
                        else "Matches Android 12+ wallpaper accent color",
                        checked = hud.useSystemColor,
                        onCheckedChange = { enabled ->
                            onUpdateHud { it.copy(useSystemColor = enabled, adaptiveColors = enabled) }
                        },
                        tag = "hud_system_color_switch"
                    )
                }
            }

            // Geometry
            item(key = "hud_geometry") {
                NothingCard {
                    SectionHeader(
                        title = if (isRu) "Размер и позиция" else "Geometry & Placement",
                        trailing = "${hud.widthDp}×${hud.heightDp} dp"
                    )
                    Spacer(Modifier.height(10.dp))
                    ChoiceChipGrid(
                        selected = hud.placement,
                        options = listOf(
                            HudPlacement.LEFT to if (isRu) "Левый край" else "Left Edge",
                            HudPlacement.RIGHT to if (isRu) "Правый край" else "Right Edge"
                        ),
                        onSelect = { side -> onUpdateHud { it.copy(placement = side) } }
                    )
                    Spacer(Modifier.height(10.dp))
                    SyncedIntSlider(if (isRu) "Ширина капсулы" else "Capsule width", hud.widthDp, 14, 220, "dp", { v -> onUpdateHud { it.copy(widthDp = v) } }, tag = "hud_width")
                    SyncedIntSlider(if (isRu) "Высота капсулы" else "Capsule height", hud.heightDp, 24, 140, "dp", { v -> onUpdateHud { it.copy(heightDp = v) } }, tag = "hud_height")
                    SyncedIntSlider(if (isRu) "Отступ от края" else "Edge inset", hud.edgeOffsetDp, 0, 64, "dp", { v -> onUpdateHud { it.copy(edgeOffsetDp = v) } }, tag = "hud_inset")
                    SyncedIntSlider(if (isRu) "Скругление углов" else "Corner radius", hud.cornerRadiusDp, 4, 70, "dp", { v -> onUpdateHud { it.copy(cornerRadiusDp = v) } }, tag = "hud_radius")
                    SyncedIntSlider(if (isRu) "Позиция по вертикали" else "Vertical anchor", hud.verticalPositionPct, 10, 90, "%", { v -> onUpdateHud { it.copy(verticalPositionPct = v) } }, tag = "hud_vertical")
                    SyncedFloatSlider(if (isRu) "Масштаб значка" else "Icon scale", hud.iconScale, 0.6f, 1.8f, "×", { v -> onUpdateHud { it.copy(iconScale = v) } }, tag = "hud_icon_scale")
                }
            }

            // Optics & Motion
            item(key = "hud_motion") {
                NothingCard {
                    SectionHeader(
                        title = if (isRu) "Свечение и анимация" else "Glow & Animation",
                        trailing = "${hud.durationMs} ms"
                    )
                    Spacer(Modifier.height(10.dp))
                    ChoiceChipGrid(
                        selected = hud.animationStyle,
                        options = listOf(
                            HudAnimationStyle.SPRING_SLIDE to if (isRu) "Пружина" else "Spring Slide",
                            HudAnimationStyle.ELASTIC_POP to if (isRu) "Эластик" else "Elastic Pop",
                            HudAnimationStyle.PULSE_EXPAND to if (isRu) "Импульс" else "Pulse",
                            HudAnimationStyle.MINIMAL_FADE to if (isRu) "Растворение" else "Fade"
                        ),
                        onSelect = { style ->
                            onUpdateHud { it.copy(animationStyle = style) }
                            replayToken += 1
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    SyncedIntSlider(if (isRu) "Радиус свечения" else "Glow radius", hud.glowRadiusDp, 0, 120, "dp", { v -> onUpdateHud { it.copy(glowRadiusDp = v) } }, tag = "hud_glow_radius")
                    SyncedIntSlider(if (isRu) "Сила свечения" else "Glow intensity", hud.glowIntensityPct, 0, 100, "%", { v -> onUpdateHud { it.copy(glowIntensityPct = v) } }, tag = "hud_glow_intensity")
                    SyncedIntSlider(if (isRu) "Прозрачность капсулы" else "Capsule opacity", hud.opacityPct, 25, 100, "%", { v -> onUpdateHud { it.copy(opacityPct = v) } }, tag = "hud_opacity")
                    SyncedIntSlider(if (isRu) "Длительность показа" else "Display duration", hud.durationMs, 300, 4000, "ms", { v -> onUpdateHud { it.copy(durationMs = v) } }, tag = "hud_duration")
                    SyncedFloatSlider(if (isRu) "Жёсткость пружины" else "Spring tension", hud.springTension, 0.4f, 2.5f, "", { v -> onUpdateHud { it.copy(springTension = v) } }, tag = "hud_spring")
                    SyncedFloatSlider(if (isRu) "Мягкость слияния (Gooey)" else "Gooey edge softness", hud.gooeySoftness, 0.0f, 1.0f, "", { v -> onUpdateHud { it.copy(gooeySoftness = v) } }, tag = "hud_gooey")
                }
            }

            // Glyph & Identity
            item(key = "hud_identity") {
                NothingCard {
                    SectionHeader(if (isRu) "Иконка и подпись" else "Glyph & Labels")
                    Spacer(Modifier.height(10.dp))
                    ChoiceChipGrid(
                        selected = hud.glyphStyle,
                        options = listOf(
                            HudGlyphStyle.DOTTED_E to if (isRu) "Точечная E" else "Dotted E",
                            HudGlyphStyle.MATERIAL to "Material Icon",
                            HudGlyphStyle.MINIMAL_DOT to if (isRu) "Точка" else "Minimal Dot"
                        ),
                        onSelect = { g -> onUpdateHud { it.copy(glyphStyle = g) } }
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingToggleRow(if (isRu) "Показывать значок действия" else "Show action icon", hud.showActionIcon, { v -> onUpdateHud { it.copy(showActionIcon = v) } }, tag = "hud_show_icon_switch")
                    SettingToggleRow(if (isRu) "Шлейф частиц (Particle trail)" else "Particle trail", hud.particleTrail, { v -> onUpdateHud { it.copy(particleTrail = v) } }, subtitle = if (isRu) "Только в режиме без текста" else "Shown in icon-only mode", tag = "hud_particle_switch")
                    SettingToggleRow(if (isRu) "Показывать подпись действия" else "Show action label", hud.showActionLabel, { v -> onUpdateHud { it.copy(showActionLabel = v) } }, subtitle = if (isRu) "Выкл. = минималистичный icon-only" else "Off = minimal icon-only capsule", tag = "hud_show_label_switch")
                }
            }

            // HSV Color Channels
            item(key = "hud_colors") {
                NothingCard {
                    SectionHeader(if (isRu) "Тонкая настройка цвета (HSV)" else "Fine Color Tuning (HSV)")
                    Spacer(Modifier.height(10.dp))
                    ChoiceChipGrid(
                        selected = colorTarget,
                        options = listOf(
                            ColorTarget.FILL to if (isRu) "Заливка" else "Fill",
                            ColorTarget.GLOW to if (isRu) "Свечение" else "Glow",
                            ColorTarget.ACCENT to if (isRu) "Акцент" else "Accent",
                            ColorTarget.TEXT to if (isRu) "Текст" else "Text"
                        ),
                        onSelect = { colorTarget = it }
                    )
                    Spacer(Modifier.height(10.dp))
                    val targetArgb = when (colorTarget) {
                        ColorTarget.FILL -> activeTheme.fillArgb
                        ColorTarget.GLOW -> activeTheme.glowArgb
                        ColorTarget.ACCENT -> activeTheme.accentArgb
                        ColorTarget.TEXT -> activeTheme.textArgb
                    }
                    val targetTitle = when (colorTarget) {
                        ColorTarget.FILL -> if (isRu) "Цвет капсулы" else "Capsule fill"
                        ColorTarget.GLOW -> if (isRu) "Цвет свечения" else "Glow halo"
                        ColorTarget.ACCENT -> if (isRu) "Акцент и рамка" else "Accent & rim"
                        ColorTarget.TEXT -> if (isRu) "Значок и текст" else "Glyph & label"
                    }
                    HsvColorChannelEditor(
                        title = targetTitle,
                        argb = targetArgb,
                        isRussian = isRu,
                        tagPrefix = "hsv_${colorTarget.name.lowercase()}",
                        onColorChange = { nextColor ->
                            val updated = when (colorTarget) {
                                ColorTarget.FILL -> activeTheme.copy(id = "custom", name = "Custom", fillArgb = nextColor)
                                ColorTarget.GLOW -> activeTheme.copy(id = "custom", name = "Custom", glowArgb = nextColor)
                                ColorTarget.ACCENT -> activeTheme.copy(id = "custom", name = "Custom", accentArgb = nextColor)
                                ColorTarget.TEXT -> activeTheme.copy(id = "custom", name = "Custom", textArgb = nextColor)
                            }
                            onSelectTheme(updated)
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

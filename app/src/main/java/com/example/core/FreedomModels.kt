package com.example.core

import androidx.compose.runtime.Immutable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val FREEDOM_SCHEMA_VERSION = 2

enum class AppLanguage(val code: String, val label: String) {
    RU("ru", "RU"),
    EN("en", "EN")
}

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light")
}

enum class GestureType(val key: String) {
    SINGLE("single"),
    DOUBLE("double"),
    TRIPLE("triple"),
    LONG("long")
}

enum class HudPlacement(val id: String) {
    LEFT("left"),
    RIGHT("right")
}

enum class HudAnimationStyle(val id: String) {
    SPRING_SLIDE("spring_slide"),
    ELASTIC_POP("elastic_pop"),
    MINIMAL_FADE("minimal_fade"),
    PULSE_EXPAND("pulse_expand")
}

enum class HudGlyphStyle(val id: String) {
    DOTTED_E("dotted_e"),
    MATERIAL("material"),
    MINIMAL_DOT("minimal_dot")
}

@Immutable
data class ActionSpec(
    val id: String,
    val args: Map<String, String> = emptyMap(),
    val enabled: Boolean = true
)

sealed interface MacroStep {
    @Immutable
    data class Action(val uid: String, val spec: ActionSpec) : MacroStep

    @Immutable
    data class Delay(val uid: String, val millis: Long) : MacroStep
}

@Immutable
data class MacroDefinition(
    val id: String,
    val name: String,
    val steps: List<MacroStep>,
    val enabled: Boolean = true,
    val stopOnError: Boolean = true
)

@Immutable
data class ProfileRule(
    val packageName: String? = null,
    val screenLocked: Boolean? = null,
    val mediaPlaying: Boolean? = null,
    val headsetConnected: Boolean? = null,
    val charging: Boolean? = null,
    val startMinutes: Int? = null,
    val endMinutes: Int? = null
) {
    fun isEmpty(): Boolean =
        packageName.isNullOrBlank() &&
            screenLocked == null &&
            mediaPlaying == null &&
            headsetConnected == null &&
            charging == null &&
            startMinutes == null &&
            endMinutes == null
}

@Immutable
data class ProfileDefinition(
    val id: String,
    val name: String,
    val rule: ProfileRule,
    val macroId: String? = null,
    val singleActionId: String? = null,
    val priority: Int = 50,
    val enabled: Boolean = true
)

@Immutable
data class DeviceSnapshot(
    val foregroundPackage: String? = null,
    val screenLocked: Boolean = false,
    val mediaPlaying: Boolean = false,
    val headsetConnected: Boolean = false,
    val charging: Boolean = false,
    val batteryPercent: Int = 100,
    val ringerModeLabel: String = "NORMAL",
    val mediaVolume: Int = 50,
    val torchOn: Boolean = false,
    val minutesOfDay: Int = 720
)

@Immutable
data class HudTheme(
    val id: String,
    val name: String,
    val fillArgb: Long,
    val glowArgb: Long,
    val accentArgb: Long,
    val textArgb: Long = 0xFFFFFFFFL
)

@Immutable
data class HudSettings(
    val placement: HudPlacement = HudPlacement.LEFT,
    val widthDp: Int = 54,
    val heightDp: Int = 48,
    val edgeOffsetDp: Int = 14,
    val cornerRadiusDp: Int = 15,
    val verticalPositionPct: Int = 48,
    val glowRadiusDp: Int = 55,
    val glowIntensityPct: Int = 72,
    val opacityPct: Int = 92,
    val durationMs: Int = 1150,
    val iconScale: Float = 1.0f,
    val springTension: Float = 1.15f,
    val gooeySoftness: Float = 0.35f,
    val animationStyle: HudAnimationStyle = HudAnimationStyle.SPRING_SLIDE,
    val glyphStyle: HudGlyphStyle = HudGlyphStyle.DOTTED_E,
    val showActionIcon: Boolean = true,
    val showActionLabel: Boolean = false,
    val particleTrail: Boolean = true,
    val adaptiveColors: Boolean = false,
    val useSystemColor: Boolean = false
)

@Immutable
data class GestureTimingSettings(
    val scanCode: Int = 250,
    val multiTapWindowMs: Int = 300,
    val longPressMs: Int = 500,
    val vibrationStrengthPct: Int = 65,
    val unlockedOnly: Boolean = false,
    val consumeEvent: Boolean = true,
    val hudEnabled: Boolean = true
)

@Immutable
data class AppearanceSettings(
    val useDynamicColor: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val pureOledBlack: Boolean = false
)

@Immutable
data class FreedomConfiguration(
    val schemaVersion: Int = FREEDOM_SCHEMA_VERSION,
    val language: AppLanguage = AppLanguage.RU,
    val appearance: AppearanceSettings = AppearanceSettings(),
    val bindings: Map<GestureType, String> = defaultBindings(),
    val macros: List<MacroDefinition> = defaultMacros(),
    val profiles: List<ProfileDefinition> = defaultProfiles(),
    val themes: List<HudTheme> = FreedomThemePresets.all,
    val selectedThemeId: String = FreedomThemePresets.default.id,
    val hud: HudSettings = HudSettings(),
    val timing: GestureTimingSettings = GestureTimingSettings(),
    val customFreezePackages: List<String> = emptyList(),
    val advancedMode: Boolean = true
) {
    fun selectedTheme(): HudTheme =
        themes.firstOrNull { it.id == selectedThemeId } ?: FreedomThemePresets.default

    companion object {
        fun defaultBindings(): Map<GestureType, String> = mapOf(
            GestureType.SINGLE to "torch_toggle",
            GestureType.DOUBLE to "open_camera",
            GestureType.TRIPLE to "media_play_pause",
            GestureType.LONG to "vibrate"
        )

        fun defaultMacros(): List<MacroDefinition> = listOf(
            MacroDefinition(
                id = "macro-night-pulse",
                name = "Night Focus",
                steps = listOf(
                    MacroStep.Action("s1", ActionSpec("volume_mute")),
                    MacroStep.Delay("s2", 350L),
                    MacroStep.Action("s3", ActionSpec("vibrate")),
                    MacroStep.Delay("s4", 350L),
                    MacroStep.Action("s5", ActionSpec("torch_toggle"))
                ),
                enabled = true,
                stopOnError = false
            ),
            MacroDefinition(
                id = "macro-media-check",
                name = "Audio Burst",
                steps = listOf(
                    MacroStep.Action("m1", ActionSpec("volume_up")),
                    MacroStep.Delay("m2", 400L),
                    MacroStep.Action("m3", ActionSpec("media_play_pause"))
                ),
                enabled = true,
                stopOnError = true
            )
        )

        fun defaultProfiles(): List<ProfileDefinition> = listOf(
            ProfileDefinition(
                id = "profile-night",
                name = "Night Mode",
                rule = ProfileRule(startMinutes = 22 * 60, endMinutes = 7 * 60),
                macroId = "macro-night-pulse",
                singleActionId = "torch_toggle",
                priority = 80,
                enabled = true
            ),
            ProfileDefinition(
                id = "profile-audio",
                name = "Headset Media",
                rule = ProfileRule(headsetConnected = true, mediaPlaying = true),
                macroId = "macro-media-check",
                singleActionId = "media_play_pause",
                priority = 70,
                enabled = true
            ),
            ProfileDefinition(
                id = "profile-charging",
                name = "Desk Charging",
                rule = ProfileRule(charging = true),
                singleActionId = "open_display_settings",
                priority = 40,
                enabled = true
            )
        )
    }
}

object FreedomThemePresets {
    val default = HudTheme(
        id = "nothing-red",
        name = "Nothing Red",
        fillArgb = 0xEB101012L,
        glowArgb = 0xFFD71921L,
        accentArgb = 0xFFD71921L,
        textArgb = 0xFFFFFFFFL
    )

    val all: List<HudTheme> = listOf(
        default,
        HudTheme("nothing-white", "Nothing White", 0xECECECEEL, 0xFFFFFFFFL, 0xFF141416L, 0xFF111113L),
        HudTheme("ice-blue", "Ice Blue", 0xEB101D29L, 0xFF38BDF8L, 0xFF7DD3FCL, 0xFFF0F9FFL),
        HudTheme("matrix", "Matrix", 0xEB0A1F14L, 0xFF22C55EL, 0xFF4ADE80L, 0xFFECFDF5L),
        HudTheme("violet", "Violet Pulse", 0xEB181129L, 0xFFA855F7L, 0xFFC084FCL, 0xFFFAF5FFL),
        HudTheme("amber", "Amber Signal", 0xEB221709L, 0xFFF59E0BL, 0xFFFBBF24L, 0xFFFFFBEBL)
    )
}

object HudPalette {
    fun adapt(theme: HudTheme, accentArgb: Int): HudTheme {
        val alpha = ((theme.fillArgb ushr 24) and 0xFF).toInt()
        val r = (accentArgb ushr 16) and 0xFF
        val g = (accentArgb ushr 8) and 0xFF
        val b = accentArgb and 0xFF
        val darkFill = ((alpha.toLong() shl 24) or
            (((r * 0.14f).roundToInt().coerceIn(0, 255)).toLong() shl 16) or
            (((g * 0.14f).roundToInt().coerceIn(0, 255)).toLong() shl 8) or
            ((b * 0.14f).roundToInt().coerceIn(0, 255)).toLong())
        val fullAccent = (0xFF000000L or (accentArgb.toLong() and 0x00FFFFFFL))
        return theme.copy(
            fillArgb = darkFill,
            glowArgb = fullAccent,
            accentArgb = fullAccent
        )
    }

    fun rgbToHsv(argb: Long): Triple<Float, Float, Float> {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb.toInt(), hsv)
        return Triple(hsv[0], hsv[1], hsv[2])
    }

    fun hsvToArgb(h: Float, s: Float, v: Float, alpha: Int = 0xFF): Long {
        val color = android.graphics.Color.HSVToColor(
            alpha.coerceIn(0, 255),
            floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
        )
        return color.toLong() and 0xFFFFFFFFL
    }

    fun formatHex(argb: Long): String =
        "#%06X".format(argb.toInt() and 0xFFFFFF)

    fun clampOpacityAlpha(opacityPct: Int): Int =
        ((opacityPct.coerceIn(25, 100) / 100f) * 255f).roundToInt()

    fun effectiveIconSize(settings: HudSettings): Int = when {
        settings.showActionLabel && settings.showActionIcon ->
            max(34, (settings.iconScale * 28f).roundToInt())
        settings.showActionLabel -> 28
        settings.showActionIcon ->
            max(10, (settings.iconScale * 20f).roundToInt())
        else -> 8
    }

    fun effectiveGlowRadius(settings: HudSettings): Float =
        max(0f, settings.glowRadiusDp * (settings.glowIntensityPct / 100f))

    fun effectiveRadius(settings: HudSettings): Int =
        min(settings.cornerRadiusDp, min(settings.widthDp, settings.heightDp) / 2)
}

object MacroValidator {
    const val MIN_DELAY_MS = 10L
    const val MAX_DELAY_MS = 15_000L

    fun validate(macro: MacroDefinition, lang: AppLanguage): List<String> = buildList {
        if (macro.name.isBlank()) {
            add(if (lang == AppLanguage.RU) "Название макроса пустое" else "Macro name is empty")
        }
        if (macro.steps.isEmpty()) {
            add(if (lang == AppLanguage.RU) "Добавьте хотя бы один шаг" else "Add at least one step")
        }
        macro.steps.forEachIndexed { idx, step ->
            when (step) {
                is MacroStep.Action -> {
                    if (step.spec.id.isBlank() || ActionCatalog.find(step.spec.id) == null) {
                        add(
                            if (lang == AppLanguage.RU) "Шаг ${idx + 1}: неизвестное действие"
                            else "Step ${idx + 1}: unknown action"
                        )
                    }
                }
                is MacroStep.Delay -> {
                    if (step.millis !in MIN_DELAY_MS..MAX_DELAY_MS) {
                        add(
                            if (lang == AppLanguage.RU) "Шаг ${idx + 1}: пауза должна быть ${MIN_DELAY_MS}–${MAX_DELAY_MS} мс"
                            else "Step ${idx + 1}: delay must be ${MIN_DELAY_MS}–${MAX_DELAY_MS} ms"
                        )
                    }
                }
            }
        }
    }
}

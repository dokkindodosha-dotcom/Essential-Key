package com.example.data

import com.example.core.ActionSpec
import com.example.core.AppLanguage
import com.example.core.AppearanceSettings
import com.example.core.FREEDOM_SCHEMA_VERSION
import com.example.core.FreedomConfiguration
import com.example.core.FreedomThemePresets
import com.example.core.GestureTimingSettings
import com.example.core.GestureType
import com.example.core.HapticPattern
import com.example.core.HudAnimationStyle
import com.example.core.HudGlyphStyle
import com.example.core.HudPlacement
import com.example.core.HudSettings
import com.example.core.HudTheme
import com.example.core.MacroDefinition
import com.example.core.MacroStep
import com.example.core.ProfileDefinition
import com.example.core.ProfileRule
import com.example.core.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object FreedomJsonCodec {
    fun encode(config: FreedomConfiguration): String = JSONObject().apply {
        put("schemaVersion", FREEDOM_SCHEMA_VERSION)
        put("language", config.language.code)
        put("appearance", JSONObject().apply {
            put("useDynamicColor", config.appearance.useDynamicColor)
            put("themeMode", config.appearance.themeMode.id)
            put("pureOledBlack", config.appearance.pureOledBlack)
        })
        put("selectedThemeId", config.selectedThemeId)
        put("advancedMode", config.advancedMode)
        put("bindings", JSONObject().apply {
            config.bindings.forEach { (gesture, actionId) -> put(gesture.key, actionId) }
        })
        put("hud", config.hud.toJson())
        put("timing", config.timing.toJson())
        put("themes", JSONArray().apply { config.themes.forEach { put(it.toJson()) } })
        put("macros", JSONArray().apply { config.macros.forEach { put(it.toJson()) } })
        put("profiles", JSONArray().apply { config.profiles.forEach { put(it.toJson()) } })
        put("customFreezePackages", JSONArray().apply { config.customFreezePackages.forEach { put(it) } })
    }.toString(2)

    fun decode(raw: String): FreedomConfiguration {
        val root = JSONObject(raw)
        val langCode = root.optString("language", "ru")
        val language = AppLanguage.entries.firstOrNull { it.code.equals(langCode, true) } ?: AppLanguage.RU

        val bindingsObj = root.optJSONObject("bindings")
        val bindings = GestureType.entries.associateWith { gesture ->
            bindingsObj?.optString(gesture.key)
                ?.takeIf { it.isNotBlank() }
                ?: FreedomConfiguration.defaultBindings()[gesture]
                ?: "none"
        }

        val themesArray = root.optJSONArray("themes")
        val themes = if (themesArray != null && themesArray.length() > 0) {
            (0 until themesArray.length()).mapNotNull { i ->
                themesArray.optJSONObject(i)?.let(::themeFromJson)
            }.ifEmpty { FreedomThemePresets.all }
        } else {
            FreedomThemePresets.all
        }

        val macrosArray = root.optJSONArray("macros")
        val macros = if (macrosArray != null) {
            (0 until macrosArray.length()).mapNotNull { i ->
                macrosArray.optJSONObject(i)?.let(::macroFromJson)
            }
        } else {
            FreedomConfiguration.defaultMacros()
        }

        val profilesArray = root.optJSONArray("profiles")
        val profiles = if (profilesArray != null) {
            (0 until profilesArray.length()).mapNotNull { i ->
                profilesArray.optJSONObject(i)?.let(::profileFromJson)
            }
        } else {
            FreedomConfiguration.defaultProfiles()
        }

        val appJson = root.optJSONObject("appearance")
        val appearance = if (appJson != null) {
            AppearanceSettings(
                useDynamicColor = appJson.optBoolean("useDynamicColor", true),
                themeMode = ThemeMode.entries.firstOrNull { it.id == appJson.optString("themeMode") }
                    ?: ThemeMode.SYSTEM,
                pureOledBlack = appJson.optBoolean("pureOledBlack", false)
            )
        } else {
            AppearanceSettings()
        }

        val freezeArray = root.optJSONArray("customFreezePackages")
        val customFreezePackages = if (freezeArray != null) {
            (0 until freezeArray.length()).mapNotNull { i ->
                freezeArray.optString(i).takeIf { it.isNotBlank() }
            }.distinct()
        } else {
            emptyList()
        }

        return FreedomConfiguration(
            schemaVersion = FREEDOM_SCHEMA_VERSION,
            language = language,
            appearance = appearance,
            bindings = bindings,
            macros = macros,
            profiles = profiles,
            themes = themes,
            selectedThemeId = root.optString("selectedThemeId", FreedomThemePresets.default.id),
            hud = root.optJSONObject("hud")?.let(::hudFromJson) ?: HudSettings(),
            timing = root.optJSONObject("timing")?.let(::timingFromJson) ?: GestureTimingSettings(),
            customFreezePackages = customFreezePackages,
            advancedMode = root.optBoolean("advancedMode", true)
        )
    }

    private fun HudSettings.toJson() = JSONObject().apply {
        put("placement", placement.id)
        put("widthDp", widthDp)
        put("heightDp", heightDp)
        put("edgeOffsetDp", edgeOffsetDp)
        put("cornerRadiusDp", cornerRadiusDp)
        put("verticalPositionPct", verticalPositionPct)
        put("glowRadiusDp", glowRadiusDp)
        put("glowIntensityPct", glowIntensityPct)
        put("opacityPct", opacityPct)
        put("durationMs", durationMs)
        put("iconScale", iconScale.toDouble())
        put("springTension", springTension.toDouble())
        put("gooeySoftness", gooeySoftness.toDouble())
        put("animationStyle", animationStyle.id)
        put("glyphStyle", glyphStyle.id)
        put("showActionIcon", showActionIcon)
        put("showActionLabel", showActionLabel)
        put("particleTrail", particleTrail)
        put("adaptiveColors", adaptiveColors)
        put("useSystemColor", useSystemColor)
    }

    private fun hudFromJson(json: JSONObject): HudSettings = HudSettings(
        placement = HudPlacement.entries.firstOrNull { it.id == json.optString("placement") } ?: HudPlacement.LEFT,
        widthDp = json.optInt("widthDp", 54).coerceIn(14, 220),
        heightDp = json.optInt("heightDp", 48).coerceIn(24, 140),
        edgeOffsetDp = json.optInt("edgeOffsetDp", 14).coerceIn(0, 64),
        cornerRadiusDp = json.optInt("cornerRadiusDp", 15).coerceIn(4, 70),
        verticalPositionPct = json.optInt("verticalPositionPct", 48).coerceIn(10, 90),
        glowRadiusDp = json.optInt("glowRadiusDp", 55).coerceIn(0, 120),
        glowIntensityPct = json.optInt("glowIntensityPct", 72).coerceIn(0, 100),
        opacityPct = json.optInt("opacityPct", 92).coerceIn(25, 100),
        durationMs = json.optInt("durationMs", 1150).coerceIn(300, 4000),
        iconScale = json.optDouble("iconScale", 1.0).toFloat().coerceIn(0.6f, 1.8f),
        springTension = json.optDouble("springTension", 1.15).toFloat().coerceIn(0.4f, 2.5f),
        gooeySoftness = json.optDouble("gooeySoftness", 0.35).toFloat().coerceIn(0f, 1f),
        animationStyle = HudAnimationStyle.entries.firstOrNull { it.id == json.optString("animationStyle") }
            ?: HudAnimationStyle.SPRING_SLIDE,
        glyphStyle = HudGlyphStyle.entries.firstOrNull { it.id == json.optString("glyphStyle") }
            ?: HudGlyphStyle.MATERIAL,
        showActionIcon = json.optBoolean("showActionIcon", true),
        showActionLabel = json.optBoolean("showActionLabel", false),
        particleTrail = json.optBoolean("particleTrail", true),
        adaptiveColors = json.optBoolean("adaptiveColors", false),
        useSystemColor = json.optBoolean("useSystemColor", false)
    )

    private fun GestureTimingSettings.toJson() = JSONObject().apply {
        put("scanCode", scanCode)
        put("multiTapWindowMs", multiTapWindowMs)
        put("longPressMs", longPressMs)
        put("hapticOnAllActions", hapticOnAllActions)
        put("vibrationStrengthPct", vibrationStrengthPct)
        put("hapticDurationMs", hapticDurationMs)
        put("hapticPattern", hapticPattern.id)
        put("unlockedOnly", unlockedOnly)
        put("consumeEvent", consumeEvent)
        put("hudEnabled", hudEnabled)
    }

    private fun timingFromJson(json: JSONObject): GestureTimingSettings = GestureTimingSettings(
        scanCode = json.optInt("scanCode", 250).coerceIn(1, 999),
        multiTapWindowMs = json.optInt("multiTapWindowMs", 300).coerceIn(120, 700),
        longPressMs = json.optInt("longPressMs", 500).coerceIn(250, 1500),
        hapticOnAllActions = json.optBoolean("hapticOnAllActions", true),
        vibrationStrengthPct = json.optInt("vibrationStrengthPct", 65).coerceIn(0, 100),
        hapticDurationMs = json.optInt("hapticDurationMs", 35).coerceIn(10, 120),
        hapticPattern = HapticPattern.entries.firstOrNull { it.id == json.optString("hapticPattern") }
            ?: HapticPattern.TICK,
        unlockedOnly = json.optBoolean("unlockedOnly", false),
        consumeEvent = json.optBoolean("consumeEvent", true),
        hudEnabled = json.optBoolean("hudEnabled", true)
    )

    private fun HudTheme.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("fillArgb", fillArgb)
        put("glowArgb", glowArgb)
        put("accentArgb", accentArgb)
        put("textArgb", textArgb)
    }

    private fun themeFromJson(json: JSONObject): HudTheme = HudTheme(
        id = json.optString("id", "custom"),
        name = json.optString("name", "Custom"),
        fillArgb = json.optLong("fillArgb", 0xEB101012L),
        glowArgb = json.optLong("glowArgb", 0xFFD71921L),
        accentArgb = json.optLong("accentArgb", 0xFFD71921L),
        textArgb = json.optLong("textArgb", 0xFFFFFFFFL)
    )

    private fun MacroDefinition.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("enabled", enabled)
        put("stopOnError", stopOnError)
        put("steps", JSONArray().apply {
            steps.forEach { step ->
                when (step) {
                    is MacroStep.Action -> put(JSONObject().apply {
                        put("type", "action")
                        put("uid", step.uid)
                        put("id", step.spec.id)
                        put("enabled", step.spec.enabled)
                        put("args", JSONObject().apply {
                            step.spec.args.forEach { (k, v) -> put(k, v) }
                        })
                    })
                    is MacroStep.Delay -> put(JSONObject().apply {
                        put("type", "delay")
                        put("uid", step.uid)
                        put("millis", step.millis)
                    })
                }
            }
        })
    }

    private fun macroFromJson(json: JSONObject): MacroDefinition {
        val stepsArr = json.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArr.length()).mapNotNull { i ->
            val obj = stepsArr.optJSONObject(i) ?: return@mapNotNull null
            val uid = obj.optString("uid").ifBlank { UUID.randomUUID().toString() }
            when (obj.optString("type")) {
                "action" -> {
                    val argsObj = obj.optJSONObject("args")
                    val args = buildMap {
                        argsObj?.keys()?.forEach { key -> put(key, argsObj.optString(key)) }
                    }
                    MacroStep.Action(
                        uid = uid,
                        spec = ActionSpec(
                            id = obj.optString("id"),
                            args = args,
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
                "delay" -> MacroStep.Delay(
                    uid = uid,
                    millis = obj.optLong("millis", 300L).coerceIn(10L, 15_000L)
                )
                else -> null
            }
        }
        return MacroDefinition(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = json.optString("name", "Macro"),
            steps = steps,
            enabled = json.optBoolean("enabled", true),
            stopOnError = json.optBoolean("stopOnError", true)
        )
    }

    private fun ProfileDefinition.toJson() = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("priority", priority)
        put("enabled", enabled)
        put("macroId", macroId ?: JSONObject.NULL)
        put("singleActionId", singleActionId ?: JSONObject.NULL)
        put("rule", JSONObject().apply {
            if (!rule.packageName.isNullOrBlank()) put("packageName", rule.packageName)
            rule.screenLocked?.let { put("screenLocked", it) }
            rule.mediaPlaying?.let { put("mediaPlaying", it) }
            rule.headsetConnected?.let { put("headsetConnected", it) }
            rule.charging?.let { put("charging", it) }
            rule.startMinutes?.let { put("startMinutes", it) }
            rule.endMinutes?.let { put("endMinutes", it) }
        })
    }

    private fun profileFromJson(json: JSONObject): ProfileDefinition {
        val r = json.optJSONObject("rule") ?: JSONObject()
        return ProfileDefinition(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = json.optString("name", "Profile"),
            priority = json.optInt("priority", 50).coerceIn(1, 100),
            enabled = json.optBoolean("enabled", true),
            macroId = json.optString("macroId").takeIf { it.isNotBlank() && it != "null" },
            singleActionId = json.optString("singleActionId").takeIf { it.isNotBlank() && it != "null" },
            rule = ProfileRule(
                packageName = r.optString("packageName").takeIf { it.isNotBlank() },
                screenLocked = if (r.has("screenLocked")) r.optBoolean("screenLocked") else null,
                mediaPlaying = if (r.has("mediaPlaying")) r.optBoolean("mediaPlaying") else null,
                headsetConnected = if (r.has("headsetConnected")) r.optBoolean("headsetConnected") else null,
                charging = if (r.has("charging")) r.optBoolean("charging") else null,
                startMinutes = if (r.has("startMinutes")) r.optInt("startMinutes").coerceIn(0, 1439) else null,
                endMinutes = if (r.has("endMinutes")) r.optInt("endMinutes").coerceIn(0, 1439) else null
            )
        )
    }
}

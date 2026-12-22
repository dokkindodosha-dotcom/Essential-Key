package com.example.data

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.core.ActionBindingCodec
import com.example.core.ActionCatalog
import com.example.core.ActionSpec
import com.example.core.AppLanguage
import com.example.core.GestureTimingSettings
import com.example.core.HapticPattern
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class ActionExecutionResult(
    val success: Boolean,
    val message: String,
    val torchState: Boolean? = null,
    val resolvedIconId: String? = null
)

/**
 * Creator-Program-compliant executor: uses zero-permission system intents,
 * AudioManager, Vibrator, and CameraManager.setTorchMode (no CAMERA permission needed on API 23+).
 * Accessibility-only global actions cleanly report standalone sideload requirement.
 */
class SafeActionExecutor(private val context: Context) {
    private val appContext = context.applicationContext
    @Volatile private var torchEnabled = false

    fun isTorchOn(): Boolean = torchEnabled

    fun execute(
        spec: ActionSpec,
        lang: AppLanguage,
        vibrationStrengthPct: Int,
        timing: GestureTimingSettings = GestureTimingSettings(vibrationStrengthPct = vibrationStrengthPct)
    ): ActionExecutionResult {
        if (!spec.enabled) {
            return ActionExecutionResult(
                true,
                if (lang == AppLanguage.RU) "Шаг пропущен" else "Step skipped"
            )
        }
        val effectiveSpec = if (spec.id.startsWith(ActionBindingCodec.LAUNCH_APP_PREFIX)) {
            ActionBindingCodec.toActionSpec(spec.id)
        } else {
            spec
        }
        val def = ActionCatalog.find(effectiveSpec.id)
        val result = runCatching {
            when (effectiveSpec.id) {
                "torch_toggle" -> toggleTorch(lang)
                "vibrate" -> vibratePulse(lang, timing.vibrationStrengthPct, timing.hapticDurationMs, timing.hapticPattern)
                "sound_cycle_3" -> cycleSoundThreeWay(lang, timing)
                "sound_cycle_normal_vibrate" -> cycleNormalVibrate(lang, timing)
                "sound_cycle_normal_silent" -> cycleNormalSilent(lang, timing)
                "sound_cycle_vibrate_silent" -> cycleVibrateSilent(lang, timing)
                "sound_mode_vibrate" -> setRingerVibrate(lang)
                "sound_mode_silent_keep_media" -> setRingerSilent(lang, muteMedia = false)
                "sound_mode_normal" -> setRingerNormal(lang, restoreMedia = false)
                "sound_mode_silent_all" -> setRingerSilent(lang, muteMedia = true)
                "sound_restore_all" -> setRingerNormal(lang, restoreMedia = true)
                "open_dnd_settings" -> launchIntent(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), lang)
                "volume_up" -> adjustVolume(AudioManager.ADJUST_RAISE, lang, "Громкость +", "Volume +")
                "volume_down" -> adjustVolume(AudioManager.ADJUST_LOWER, lang, "Громкость −", "Volume −")
                "volume_mute" -> adjustVolume(AudioManager.ADJUST_MUTE, lang, "Медиа без звука", "Media muted")
                "volume_unmute" -> adjustVolume(AudioManager.ADJUST_UNMUTE, lang, "Медиа включено", "Media unmuted")
                "media_play_pause" -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, lang, "Play / Pause")
                "media_next" -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, lang, "Next Track")
                "media_previous" -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, lang, "Previous Track")
                "media_stop" -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_STOP, lang, "Stop Media")
                "open_camera" -> launchIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), lang)
                "open_settings" -> launchIntent(Intent(Settings.ACTION_SETTINGS), lang)
                "open_wifi_panel" -> {
                    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                    } else {
                        Settings.ACTION_WIFI_SETTINGS
                    }
                    launchIntent(Intent(action), lang)
                }
                "open_bluetooth_panel" -> launchIntent(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), lang)
                "open_notification_settings" -> launchIntent(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName),
                    lang
                )
                "open_display_settings" -> launchIntent(Intent(Settings.ACTION_DISPLAY_SETTINGS), lang)
                "open_battery_settings" -> launchIntent(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), lang)
                "voice_assistant" -> launchIntent(Intent(Intent.ACTION_VOICE_COMMAND), lang)
                "open_dialer" -> launchIntent(Intent(Intent.ACTION_DIAL), lang)
                "open_sms" -> {
                    val phone = effectiveSpec.args["phone"].orEmpty().trim()
                    val uri = Uri.parse(if (phone.isNotEmpty()) "smsto:$phone" else "smsto:")
                    launchIntent(Intent(Intent.ACTION_SENDTO, uri), lang)
                }
                "open_browser" -> launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")), lang)
                "open_calendar" -> launchIntent(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                    lang
                )
                "open_contacts" -> launchIntent(
                    Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI),
                    lang
                )
                "open_maps" -> launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")), lang)
                "open_alarms" -> launchIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS), lang)
                "open_url" -> {
                    val raw = effectiveSpec.args["url"].orEmpty().trim()
                    if (raw.isEmpty()) {
                        ActionExecutionResult(
                            false,
                            if (lang == AppLanguage.RU) "Укажите URL" else "URL is required"
                        )
                    } else {
                        val normalized = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
                        launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)), lang)
                    }
                }
                "launch_app" -> {
                    val pkg = effectiveSpec.args["package"].orEmpty().trim()
                    val launch = if (pkg.isNotEmpty()) appContext.packageManager.getLaunchIntentForPackage(pkg) else null
                    if (launch != null) {
                        val appLabel = runCatching {
                            val info = appContext.packageManager.getApplicationInfo(pkg, 0)
                            appContext.packageManager.getApplicationLabel(info).toString()
                        }.getOrDefault(pkg)
                        val launched = launchIntent(launch, lang)
                        launched.copy(
                            message = if (launched.success) appLabel else launched.message,
                            resolvedIconId = ActionBindingCodec.encodeLaunchApp(pkg)
                        )
                    } else {
                        ActionExecutionResult(
                            false,
                            if (lang == AppLanguage.RU) "Приложение не найдено: $pkg" else "App not found: $pkg"
                        )
                    }
                }
                else -> {
                    if (def != null && !def.inAppSupported) {
                        ActionExecutionResult(
                            false,
                            if (lang == AppLanguage.RU) {
                                "${def.titleRu}: требует sideload-сборку с AccessibilityService"
                            } else {
                                "${def.titleEn}: requires standalone AccessibilityService build"
                            }
                        )
                    } else {
                        ActionExecutionResult(
                            false,
                            if (lang == AppLanguage.RU) "Неизвестное действие" else "Unknown action"
                        )
                    }
                }
            }
        }.getOrElse { err ->
            ActionExecutionResult(
                false,
                err.localizedMessage ?: if (lang == AppLanguage.RU) "Ошибка выполнения" else "Execution failed"
            )
        }

        // Unified haptic feedback on ALL actions when enabled
        if (effectiveSpec.id != "vibrate" && timing.hapticOnAllActions && timing.vibrationStrengthPct > 0) {
            vibratePulse(lang, timing.vibrationStrengthPct, timing.hapticDurationMs, timing.hapticPattern)
        }

        return result.copy(resolvedIconId = result.resolvedIconId ?: effectiveSpec.id)
    }

    private fun toggleTorch(lang: AppLanguage): ActionExecutionResult {
        val cm = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Камера недоступна" else "Camera unavailable")
        val id = cm.cameraIdList.firstOrNull { cid ->
            cm.getCameraCharacteristics(cid).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Вспышка не найдена" else "No flashlight found")
        val next = !torchEnabled
        cm.setTorchMode(id, next)
        torchEnabled = next
        val msg = when {
            next && lang == AppLanguage.RU -> "Фонарик ВКЛ"
            !next && lang == AppLanguage.RU -> "Фонарик ВЫКЛ"
            next -> "Flashlight ON"
            else -> "Flashlight OFF"
        }
        return ActionExecutionResult(true, msg, torchState = next)
    }

    fun vibratePulse(
        lang: AppLanguage,
        strengthPct: Int,
        durationMs: Int = 35,
        pattern: HapticPattern = HapticPattern.TICK
    ): ActionExecutionResult {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) {
            return ActionExecutionResult(
                true,
                if (lang == AppLanguage.RU) "Виброотклик (симуляция)" else "Haptic pulse (simulated)"
            )
        }
        val baseDur = durationMs.coerceIn(10, 120).toLong()
        val amp = ((strengthPct.coerceIn(10, 100) / 100f) * 255f).roundToInt().coerceIn(1, 255)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = when (pattern) {
                HapticPattern.TICK -> VibrationEffect.createOneShot(baseDur, amp)
                HapticPattern.SOFT -> VibrationEffect.createOneShot((baseDur * 0.7f).roundToLong().coerceAtLeast(10L), (amp * 0.55f).roundToInt().coerceIn(1, 255))
                HapticPattern.DOUBLE -> VibrationEffect.createWaveform(
                    longArrayOf(0L, baseDur, 55L, baseDur),
                    intArrayOf(0, amp, 0, amp),
                    -1
                )
                HapticPattern.PULSE -> VibrationEffect.createWaveform(
                    longArrayOf(0L, (baseDur * 0.6f).roundToLong().coerceAtLeast(10L), 35L, (baseDur * 1.4f).roundToLong().coerceAtLeast(18L)),
                    intArrayOf(0, (amp * 0.6f).roundToInt().coerceIn(1, 255), 0, amp),
                    -1
                )
                HapticPattern.HEAVY -> VibrationEffect.createOneShot((baseDur * 1.8f).roundToLong().coerceIn(25L, 180L), 255)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(baseDur)
        }
        return ActionExecutionResult(
            true,
            if (lang == AppLanguage.RU) "Вибро: ${pattern.labelRu} ($strengthPct%)" else "Haptic: ${pattern.labelEn} ($strengthPct%)"
        )
    }

    private fun adjustVolume(direction: Int, lang: AppLanguage, ru: String, en: String): ActionExecutionResult {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        return ActionExecutionResult(true, if (lang == AppLanguage.RU) ru else en)
    }

    private fun dispatchMediaKey(keyCode: Int, lang: AppLanguage, label: String): ActionExecutionResult {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        val now = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        return ActionExecutionResult(
            true,
            if (lang == AppLanguage.RU) "Медиа: $label" else "Media: $label"
        )
    }

    private fun launchIntent(intent: Intent, lang: AppLanguage): ActionExecutionResult {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolved = intent.resolveActivity(appContext.packageManager)
        return if (resolved != null) {
            appContext.startActivity(intent)
            ActionExecutionResult(
                true,
                if (lang == AppLanguage.RU) "Открыто" else "Launched"
            )
        } else {
            ActionExecutionResult(
                false,
                if (lang == AppLanguage.RU) "Приложение недоступно" else "App unavailable"
            )
        }
    }

    fun hasDndAccess(): Boolean {
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm?.isNotificationPolicyAccessGranted ?: false
    }

    fun currentRingerMode(): Int {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        return audio?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
    }

    private fun soundPrefs() =
        appContext.getSharedPreferences("sound_profile_prefs", Context.MODE_PRIVATE)

    private fun audioManager(): AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private fun saveCurrentVolumes(audio: AudioManager, includeMedia: Boolean) {
        val editor = soundPrefs().edit()
        val ring = audio.getStreamVolume(AudioManager.STREAM_RING)
        val notif = audio.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        val sys = audio.getStreamVolume(AudioManager.STREAM_SYSTEM)
        if (ring > 0) editor.putInt("saved_ring", ring)
        if (notif > 0) editor.putInt("saved_notif", notif)
        if (sys > 0) editor.putInt("saved_sys", sys)
        if (includeMedia) {
            val music = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (music > 0) editor.putInt("saved_music", music)
        }
        editor.apply()
    }

    private fun cycleSoundThreeWay(lang: AppLanguage, timing: GestureTimingSettings): ActionExecutionResult {
        val audio = audioManager()
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        return when (audio.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> setRingerVibrate(lang)
            AudioManager.RINGER_MODE_VIBRATE -> setRingerSilent(lang, muteMedia = false)
            AudioManager.RINGER_MODE_SILENT -> setRingerNormal(lang, restoreMedia = false)
            else -> setRingerVibrate(lang)
        }
    }

    private fun cycleNormalVibrate(lang: AppLanguage, timing: GestureTimingSettings): ActionExecutionResult {
        val audio = audioManager()
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        return if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            setRingerVibrate(lang)
        } else {
            setRingerNormal(lang, restoreMedia = false)
        }
    }

    private fun cycleNormalSilent(lang: AppLanguage, timing: GestureTimingSettings): ActionExecutionResult {
        val audio = audioManager()
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        return if (audio.ringerMode == AudioManager.RINGER_MODE_SILENT) {
            setRingerNormal(lang, restoreMedia = false)
        } else {
            setRingerSilent(lang, muteMedia = false)
        }
    }

    private fun cycleVibrateSilent(lang: AppLanguage, timing: GestureTimingSettings): ActionExecutionResult {
        val audio = audioManager()
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        return if (audio.ringerMode == AudioManager.RINGER_MODE_SILENT) {
            setRingerVibrate(lang)
        } else {
            setRingerSilent(lang, muteMedia = false)
        }
    }

    private fun setRingerVibrate(lang: AppLanguage): ActionExecutionResult {
        val audio = audioManager()
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            saveCurrentVolumes(audio, includeMedia = false)
        }
        audio.ringerMode = AudioManager.RINGER_MODE_VIBRATE
        return ActionExecutionResult(
            true,
            if (lang == AppLanguage.RU) "Режим: Вибро" else "Mode: Vibrate",
            resolvedIconId = "sound_mode_vibrate"
        )
    }

    private fun setRingerSilent(lang: AppLanguage, muteMedia: Boolean): ActionExecutionResult {
        val audio = audioManager()
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        if (!hasDndAccess()) {
            runCatching {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
            }
            return ActionExecutionResult(
                false,
                if (lang == AppLanguage.RU) "Нужен доступ «Не беспокоить» для тишины"
                else "Grant Do Not Disturb access for Silent mode",
                resolvedIconId = "open_dnd_settings"
            )
        }
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL || muteMedia) {
            saveCurrentVolumes(audio, includeMedia = muteMedia)
        }
        audio.ringerMode = AudioManager.RINGER_MODE_SILENT
        if (muteMedia) {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        }
        val msg = when {
            muteMedia && lang == AppLanguage.RU -> "Полная тишина (+ медиа)"
            muteMedia -> "Full Mute (all streams)"
            lang == AppLanguage.RU -> "Тишина (медиа сохранено)"
            else -> "Silent (media kept)"
        }
        return ActionExecutionResult(
            true,
            msg,
            resolvedIconId = if (muteMedia) "sound_mode_silent_all" else "sound_mode_silent_keep_media"
        )
    }

    private fun setRingerNormal(
        lang: AppLanguage,
        restoreMedia: Boolean
    ): ActionExecutionResult {
        val audio = audioManager()
            ?: return ActionExecutionResult(false, if (lang == AppLanguage.RU) "Аудио недоступно" else "Audio unavailable")
        if (audio.ringerMode == AudioManager.RINGER_MODE_SILENT && !hasDndAccess()) {
            runCatching {
                appContext.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return ActionExecutionResult(
                false,
                if (lang == AppLanguage.RU) "Нужен доступ «Не беспокоить» для возврата"
                else "Grant DND access to exit Silent mode",
                resolvedIconId = "open_dnd_settings"
            )
        }
        val prefs = soundPrefs()
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
        restoreStreamIfPositive(audio, AudioManager.STREAM_RING, prefs.getInt("saved_ring", -1))
        restoreStreamIfPositive(audio, AudioManager.STREAM_NOTIFICATION, prefs.getInt("saved_notif", -1))
        restoreStreamIfPositive(audio, AudioManager.STREAM_SYSTEM, prefs.getInt("saved_sys", -1))
        if (restoreMedia) {
            val savedMusic = prefs.getInt("saved_music", -1)
            if (savedMusic > 0) {
                restoreStreamIfPositive(audio, AudioManager.STREAM_MUSIC, savedMusic)
            } else {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
            }
        }
        val msg = when {
            restoreMedia && lang == AppLanguage.RU -> "Весь звук восстановлен (+ медиа)"
            restoreMedia -> "All sound & media restored"
            lang == AppLanguage.RU -> "Режим: Звук включён"
            else -> "Mode: Sound ON"
        }
        return ActionExecutionResult(
            true,
            msg,
            resolvedIconId = "sound_mode_normal"
        )
    }

    private fun restoreStreamIfPositive(audio: AudioManager, stream: Int, saved: Int) {
        if (saved > 0) {
            val max = audio.getStreamMaxVolume(stream)
            audio.setStreamVolume(stream, saved.coerceIn(1, max), 0)
        }
    }
}

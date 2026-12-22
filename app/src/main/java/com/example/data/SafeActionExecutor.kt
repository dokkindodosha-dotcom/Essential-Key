package com.example.data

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
import com.example.core.ActionCatalog
import com.example.core.ActionSpec
import com.example.core.AppLanguage
import kotlin.math.roundToInt

data class ActionExecutionResult(
    val success: Boolean,
    val message: String,
    val torchState: Boolean? = null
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
        vibrationStrengthPct: Int
    ): ActionExecutionResult {
        if (!spec.enabled) {
            return ActionExecutionResult(
                true,
                if (lang == AppLanguage.RU) "Шаг пропущен" else "Step skipped"
            )
        }
        val def = ActionCatalog.find(spec.id)
        return runCatching {
            when (spec.id) {
                "torch_toggle" -> toggleTorch(lang)
                "vibrate" -> vibratePulse(lang, vibrationStrengthPct)
                "volume_up" -> adjustVolume(AudioManager.ADJUST_RAISE, lang, "Громкость +", "Volume +")
                "volume_down" -> adjustVolume(AudioManager.ADJUST_LOWER, lang, "Громкость −", "Volume −")
                "volume_mute" -> adjustVolume(AudioManager.ADJUST_MUTE, lang, "Звук выключен", "Media muted")
                "volume_unmute" -> adjustVolume(AudioManager.ADJUST_UNMUTE, lang, "Звук включён", "Media unmuted")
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
                    val phone = spec.args["phone"].orEmpty().trim()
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
                    val raw = spec.args["url"].orEmpty().trim()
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
                    val pkg = spec.args["package"].orEmpty().trim()
                    val launch = if (pkg.isNotEmpty()) appContext.packageManager.getLaunchIntentForPackage(pkg) else null
                    if (launch != null) {
                        launchIntent(launch, lang)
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

    fun vibratePulse(lang: AppLanguage, strengthPct: Int): ActionExecutionResult {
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
        val amp = ((strengthPct.coerceIn(10, 100) / 100f) * 255f).roundToInt().coerceIn(1, 255)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(42L, amp))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(42L)
        }
        return ActionExecutionResult(
            true,
            if (lang == AppLanguage.RU) "Виброотклик ($strengthPct%)" else "Haptic ($strengthPct%)"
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
}

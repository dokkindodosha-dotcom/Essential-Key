package com.example.core

import androidx.compose.runtime.Immutable

enum class ActionCategory(val labelRu: String, val labelEn: String) {
    ALL("Все", "All"),
    SOUND("Звук", "Sound"),
    DEVICE("Устройство", "Device"),
    MEDIA("Медиа", "Media"),
    APPS("Приложения", "Apps"),
    SYSTEM("Система", "System"),
    ACCESSIBILITY("Навигация", "Navigation")
}

@Immutable
data class ActionDefinition(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val descriptionRu: String,
    val descriptionEn: String,
    val category: ActionCategory,
    val inAppSupported: Boolean,
    val requirementRu: String? = null,
    val requirementEn: String? = null,
    val argumentKey: String? = null,
    val argumentHintRu: String? = null,
    val argumentHintEn: String? = null
) {
    fun title(lang: AppLanguage): String = if (lang == AppLanguage.RU) titleRu else titleEn
    fun description(lang: AppLanguage): String = if (lang == AppLanguage.RU) descriptionRu else descriptionEn
    fun requirement(lang: AppLanguage): String? = if (lang == AppLanguage.RU) requirementRu else requirementEn
    fun argumentHint(lang: AppLanguage): String? = if (lang == AppLanguage.RU) argumentHintRu else argumentHintEn
}

object ActionCatalog {
    val all: List<ActionDefinition> = listOf(
        // Sound Profiles / Alert Slider (10)
        ActionDefinition(
            id = "sound_cycle_3",
            titleRu = "Цикл: Вибро → Тишина → Звук",
            titleEn = "Cycle: Vibrate → Silent → Sound",
            descriptionRu = "1-е нажатие: вибро, 2-е: тишина без медиа, 3-е: весь звук обратно",
            descriptionEn = "1st: vibrate, 2nd: silent keeping media, 3rd: restore all sound",
            category = ActionCategory.SOUND,
            inAppSupported = true,
            requirementRu = "Для режима «Тишина» нужен доступ DND",
            requirementEn = "Silent step requires DND access"
        ),
        ActionDefinition(
            id = "sound_cycle_normal_vibrate",
            titleRu = "Переключатель: Звук ⇄ Вибро",
            titleEn = "Toggle: Sound ⇄ Vibrate",
            descriptionRu = "Мгновенное переключение между звонком и вибрацией",
            descriptionEn = "Switch between normal ringer and vibrate",
            category = ActionCategory.SOUND,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "sound_cycle_normal_silent",
            titleRu = "Переключатель: Звук ⇄ Тишина",
            titleEn = "Toggle: Sound ⇄ Silent",
            descriptionRu = "Отключает все звуки кроме медиа и возвращает обратно",
            descriptionEn = "Mute everything except media and restore",
            category = ActionCategory.SOUND,
            inAppSupported = true,
            requirementRu = "Нужен доступ DND",
            requirementEn = "Requires DND access"
        ),
        ActionDefinition(
            id = "sound_cycle_vibrate_silent",
            titleRu = "Переключатель: Вибро ⇄ Тишина",
            titleEn = "Toggle: Vibrate ⇄ Silent",
            descriptionRu = "Переключает между вибрацией и тишиной без медиа",
            descriptionEn = "Switch between vibrate and silent (keeps media)",
            category = ActionCategory.SOUND,
            inAppSupported = true,
            requirementRu = "Нужен доступ DND",
            requirementEn = "Requires DND access"
        ),
        ActionDefinition(
            id = "sound_mode_vibrate",
            titleRu = "Режим: Только вибро",
            titleEn = "Mode: Vibrate Only",
            descriptionRu = "Включает режим вибрации для звонков и уведомлений",
            descriptionEn = "Set ringer mode to vibrate",
            category = ActionCategory.SOUND,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "sound_mode_silent_keep_media",
            titleRu = "Тишина (кроме медиа)",
            titleEn = "Silent (Keep Media)",
            descriptionRu = "Выключает звонок, уведомления и систему, но оставляет медиа",
            descriptionEn = "Silence ring, notifications & system; keep media volume",
            category = ActionCategory.SOUND,
            inAppSupported = true,
            requirementRu = "Нужен доступ DND",
            requirementEn = "Requires DND access"
        ),
        ActionDefinition(
            id = "sound_mode_normal",
            titleRu = "Включить весь звук",
            titleEn = "Mode: Normal Sound",
            descriptionRu = "Возвращает обычный режим со звуком звонка и уведомлений",
            descriptionEn = "Restore normal ringer and notification sound",
            category = ActionCategory.SOUND,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "sound_mode_silent_all",
            titleRu = "Полная тишина (+ медиа)",
            titleEn = "Full Mute (Incl. Media)",
            descriptionRu = "Отключает абсолютно весь звук, включая мультимедиа",
            descriptionEn = "Silence ringer, notifications, system and media",
            category = ActionCategory.SOUND,
            inAppSupported = true,
            requirementRu = "Нужен доступ DND",
            requirementEn = "Requires DND access"
        ),
        ActionDefinition(
            id = "sound_restore_all",
            titleRu = "Вернуть всё (+ медиа)",
            titleEn = "Restore All (Incl. Media)",
            descriptionRu = "Восстанавливает обычный режим и прежнюю громкость медиа",
            descriptionEn = "Restore normal ringer and saved media volume",
            category = ActionCategory.SOUND,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_dnd_settings",
            titleRu = "Доступ «Не беспокоить»",
            titleEn = "DND Access Settings",
            descriptionRu = "Открыть разрешение для режима полной тишины",
            descriptionEn = "Open notification policy access settings",
            category = ActionCategory.SOUND,
            inAppSupported = true
        ),
        // Device (2)
        ActionDefinition(
            id = "torch_toggle",
            titleRu = "Фонарик",
            titleEn = "Flashlight",
            descriptionRu = "Включить или выключить вспышку камеры",
            descriptionEn = "Toggle the device rear flashlight torch",
            category = ActionCategory.DEVICE,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "vibrate",
            titleRu = "Виброотклик",
            titleEn = "Haptic Pulse",
            descriptionRu = "Короткая тактильная отдача с настроенной силой",
            descriptionEn = "Short tactile pulse using configured intensity",
            category = ActionCategory.DEVICE,
            inAppSupported = true
        ),
        // Media (8)
        ActionDefinition(
            id = "volume_up",
            titleRu = "Громкость +",
            titleEn = "Volume Up",
            descriptionRu = "Увеличить громкость мультимедиа на 1 шаг",
            descriptionEn = "Raise media stream volume by one step",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "volume_down",
            titleRu = "Громкость −",
            titleEn = "Volume Down",
            descriptionRu = "Уменьшить громкость мультимедиа на 1 шаг",
            descriptionEn = "Lower media stream volume by one step",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "volume_mute",
            titleRu = "Выключить звук",
            titleEn = "Mute Media",
            descriptionRu = "Отключить громкость мультимедиа",
            descriptionEn = "Mute the media audio stream",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "volume_unmute",
            titleRu = "Включить звук",
            titleEn = "Unmute Media",
            descriptionRu = "Вернуть громкость мультимедиа",
            descriptionEn = "Restore the media audio stream",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "media_play_pause",
            titleRu = "Воспроизведение / пауза",
            titleEn = "Play / Pause",
            descriptionRu = "Отправить системную медиакоманду",
            descriptionEn = "Dispatch media play/pause key event",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "media_next",
            titleRu = "Следующий трек",
            titleEn = "Next Track",
            descriptionRu = "Переключить медиатрек вперёд",
            descriptionEn = "Skip to next media track",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "media_previous",
            titleRu = "Предыдущий трек",
            titleEn = "Previous Track",
            descriptionRu = "Переключить медиатрек назад",
            descriptionEn = "Return to previous media track",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "media_stop",
            titleRu = "Остановить медиа",
            titleEn = "Stop Media",
            descriptionRu = "Отправить системную команду Stop",
            descriptionEn = "Dispatch media stop key event",
            category = ActionCategory.MEDIA,
            inAppSupported = true
        ),
        // Apps (9)
        ActionDefinition(
            id = "launch_app",
            titleRu = "Открыть приложение",
            titleEn = "Launch App",
            descriptionRu = "Запустить приложение по имени пакета",
            descriptionEn = "Open an installed app by package name",
            category = ActionCategory.APPS,
            inAppSupported = true,
            argumentKey = "package",
            argumentHintRu = "com.spotify.music",
            argumentHintEn = "com.spotify.music"
        ),
        ActionDefinition(
            id = "open_camera",
            titleRu = "Открыть камеру",
            titleEn = "Open Camera",
            descriptionRu = "Запустить системное приложение камеры",
            descriptionEn = "Launch the default camera intent",
            category = ActionCategory.APPS,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_url",
            titleRu = "Открыть ссылку",
            titleEn = "Open URL",
            descriptionRu = "Открыть HTTPS или HTTP ссылку",
            descriptionEn = "Open an HTTPS or HTTP web URL",
            category = ActionCategory.APPS,
            inAppSupported = true,
            argumentKey = "url",
            argumentHintRu = "https://example.com",
            argumentHintEn = "https://example.com"
        ),
        ActionDefinition(
            id = "open_dialer",
            titleRu = "Телефон",
            titleEn = "Dialer",
            descriptionRu = "Открыть номеронабиратель без автовызова",
            descriptionEn = "Open phone dialer without auto-calling",
            category = ActionCategory.APPS,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_sms",
            titleRu = "Сообщения",
            titleEn = "Messages",
            descriptionRu = "Открыть создание SMS через системный клиент",
            descriptionEn = "Open SMS composer via system app",
            category = ActionCategory.APPS,
            inAppSupported = true,
            argumentKey = "phone",
            argumentHintRu = "Номер телефона (необязательно)",
            argumentHintEn = "Phone number (optional)"
        ),
        ActionDefinition(
            id = "open_browser",
            titleRu = "Браузер",
            titleEn = "Browser",
            descriptionRu = "Открыть браузер по умолчанию",
            descriptionEn = "Launch the default web browser",
            category = ActionCategory.APPS,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_calendar",
            titleRu = "Календарь",
            titleEn = "Calendar",
            descriptionRu = "Открыть приложение календаря",
            descriptionEn = "Open the calendar app",
            category = ActionCategory.APPS,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_contacts",
            titleRu = "Контакты",
            titleEn = "Contacts",
            descriptionRu = "Открыть список контактов",
            descriptionEn = "Open the contacts directory",
            category = ActionCategory.APPS,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_maps",
            titleRu = "Карты",
            titleEn = "Maps",
            descriptionRu = "Открыть карты по текущему контексту",
            descriptionEn = "Launch maps application",
            category = ActionCategory.APPS,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_alarms",
            titleRu = "Будильники",
            titleEn = "Alarms",
            descriptionRu = "Открыть системные будильники",
            descriptionEn = "Show configured system alarms",
            category = ActionCategory.APPS,
            inAppSupported = true
        ),
        // System (7)
        ActionDefinition(
            id = "open_settings",
            titleRu = "Настройки Android",
            titleEn = "Android Settings",
            descriptionRu = "Открыть системные настройки устройства",
            descriptionEn = "Launch system settings screen",
            category = ActionCategory.SYSTEM,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_wifi_panel",
            titleRu = "Панель Wi-Fi",
            titleEn = "Wi-Fi Panel",
            descriptionRu = "Открыть системную панель подключения",
            descriptionEn = "Open floating Wi-Fi settings panel",
            category = ActionCategory.SYSTEM,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_bluetooth_panel",
            titleRu = "Настройки Bluetooth",
            titleEn = "Bluetooth Settings",
            descriptionRu = "Открыть системный раздел Bluetooth",
            descriptionEn = "Open Bluetooth preferences",
            category = ActionCategory.SYSTEM,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_notification_settings",
            titleRu = "Настройки уведомлений",
            titleEn = "Notification Settings",
            descriptionRu = "Открыть уведомления приложения",
            descriptionEn = "Open app notification settings",
            category = ActionCategory.SYSTEM,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_display_settings",
            titleRu = "Настройки экрана",
            titleEn = "Display Settings",
            descriptionRu = "Открыть параметры яркости и дисплея",
            descriptionEn = "Open system display preferences",
            category = ActionCategory.SYSTEM,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "open_battery_settings",
            titleRu = "Экономия батареи",
            titleEn = "Battery Saver",
            descriptionRu = "Открыть настройки энергосбережения",
            descriptionEn = "Open battery saver settings",
            category = ActionCategory.SYSTEM,
            inAppSupported = true
        ),
        ActionDefinition(
            id = "voice_assistant",
            titleRu = "Голосовой помощник",
            titleEn = "Voice Assistant",
            descriptionRu = "Вызвать системный голосовой интерфейс",
            descriptionEn = "Trigger default voice command intent",
            category = ActionCategory.SYSTEM,
            inAppSupported = true
        ),
        // Accessibility / Global Navigation (10)
        ActionDefinition(
            id = "global_back",
            titleRu = "Назад",
            titleEn = "Back",
            descriptionRu = "Глобальное системное действие «Назад»",
            descriptionEn = "System global Back navigation",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        ),
        ActionDefinition(
            id = "global_home",
            titleRu = "Домой",
            titleEn = "Home",
            descriptionRu = "Перейти на главный экран",
            descriptionEn = "Go to launcher home screen",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        ),
        ActionDefinition(
            id = "global_recents",
            titleRu = "Недавние приложения",
            titleEn = "Recents",
            descriptionRu = "Открыть список последних приложений",
            descriptionEn = "Show recent apps overview",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        ),
        ActionDefinition(
            id = "notifications",
            titleRu = "Шторка уведомлений",
            titleEn = "Notifications",
            descriptionRu = "Развернуть панель уведомлений",
            descriptionEn = "Expand notification shade",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        ),
        ActionDefinition(
            id = "quick_settings",
            titleRu = "Быстрые настройки",
            titleEn = "Quick Settings",
            descriptionRu = "Развернуть панель быстрых настроек",
            descriptionEn = "Expand quick settings tiles",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        ),
        ActionDefinition(
            id = "lock_screen",
            titleRu = "Заблокировать экран",
            titleEn = "Lock Screen",
            descriptionRu = "Заблокировать устройство",
            descriptionEn = "Lock device screen",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей (API 28+)",
            requirementEn = "Via Accessibility Service (API 28+)"
        ),
        ActionDefinition(
            id = "take_screenshot",
            titleRu = "Снимок экрана",
            titleEn = "Screenshot",
            descriptionRu = "Сделать системный скриншот",
            descriptionEn = "Capture system screenshot",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей (API 28+)",
            requirementEn = "Via Accessibility Service (API 28+)"
        ),
        ActionDefinition(
            id = "power_dialog",
            titleRu = "Меню питания",
            titleEn = "Power Dialog",
            descriptionRu = "Открыть системное меню питания",
            descriptionEn = "Open system power menu",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        ),
        ActionDefinition(
            id = "split_screen",
            titleRu = "Разделить экран",
            titleEn = "Split Screen",
            descriptionRu = "Переключить режим разделённого экрана",
            descriptionEn = "Toggle split-screen mode",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        ),
        ActionDefinition(
            id = "accessibility_button",
            titleRu = "Кнопка спец. возможностей",
            titleEn = "Accessibility Button",
            descriptionRu = "Вызвать системную кнопку доступности",
            descriptionEn = "Trigger system accessibility button",
            category = ActionCategory.ACCESSIBILITY,
            inAppSupported = true,
            requirementRu = "Через службу спец. возможностей",
            requirementEn = "Via Accessibility Service"
        )
    )

    private val byId = all.associateBy(ActionDefinition::id)

    fun find(id: String): ActionDefinition? = byId[id]
}

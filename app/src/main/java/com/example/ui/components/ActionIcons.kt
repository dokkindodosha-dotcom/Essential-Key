package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

fun actionIconFor(actionId: String): ImageVector = when (actionId) {
    "sound_cycle_3",
    "sound_cycle_normal_vibrate",
    "sound_cycle_normal_silent",
    "sound_cycle_vibrate_silent" -> Icons.Filled.Sync
    "sound_mode_vibrate" -> Icons.Filled.Vibration
    "sound_mode_silent_keep_media" -> Icons.Filled.NotificationsOff
    "sound_mode_normal", "sound_restore_all" -> Icons.Filled.NotificationsActive
    "sound_mode_silent_all" -> Icons.Filled.DoNotDisturbOn
    "open_dnd_settings" -> Icons.Filled.DoNotDisturbOn
    "torch_toggle" -> Icons.Filled.FlashlightOn
    "vibrate" -> Icons.Filled.Vibration
    "volume_up" -> Icons.AutoMirrored.Filled.VolumeUp
    "volume_down" -> Icons.AutoMirrored.Filled.VolumeDown
    "volume_mute" -> Icons.AutoMirrored.Filled.VolumeOff
    "volume_unmute" -> Icons.AutoMirrored.Filled.VolumeMute
    "media_play_pause" -> Icons.Filled.PlayArrow
    "media_next" -> Icons.Filled.SkipNext
    "media_previous" -> Icons.Filled.SkipPrevious
    "media_stop" -> Icons.Filled.Stop
    "launch_app" -> Icons.Filled.Apps
    "open_camera" -> Icons.Filled.CameraAlt
    "open_url" -> Icons.Filled.Link
    "open_dialer" -> Icons.Filled.Call
    "open_sms" -> Icons.Filled.Sms
    "open_browser" -> Icons.Filled.Language
    "open_calendar" -> Icons.Filled.CalendarMonth
    "open_contacts" -> Icons.Filled.Contacts
    "open_maps" -> Icons.Filled.Map
    "open_alarms" -> Icons.Filled.Alarm
    "open_settings" -> Icons.Filled.Settings
    "open_wifi_panel" -> Icons.Filled.Wifi
    "open_bluetooth_panel" -> Icons.Filled.Bluetooth
    "open_notification_settings" -> Icons.Filled.Notifications
    "open_display_settings" -> Icons.Filled.DisplaySettings
    "open_battery_settings" -> Icons.Filled.BatterySaver
    "voice_assistant" -> Icons.Filled.Mic
    "global_back" -> Icons.AutoMirrored.Filled.ArrowBack
    "global_home" -> Icons.Filled.Home
    "global_recents" -> Icons.Filled.Splitscreen
    "notifications" -> Icons.Filled.Notifications
    "quick_settings" -> Icons.Filled.Tune
    "lock_screen" -> Icons.Filled.Lock
    "take_screenshot" -> Icons.Filled.Screenshot
    "power_dialog" -> Icons.Filled.PowerSettingsNew
    "split_screen" -> Icons.Filled.Splitscreen
    "accessibility_button" -> Icons.Filled.AccessibilityNew
    "macro" -> Icons.Filled.AutoAwesome
    else -> Icons.Filled.AutoAwesome
}

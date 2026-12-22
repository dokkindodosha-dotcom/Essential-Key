package com.example.data

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import com.example.core.DeviceSnapshot
import java.util.Calendar

class DeviceSnapshotCollector(private val context: Context) {
    private val appContext = context.applicationContext

    fun capture(torchOn: Boolean = false): DeviceSnapshot {
        val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val keyguard = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val headset = audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.any { device ->
            device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                device.type == AudioDeviceInfo.TYPE_USB_HEADSET
        } ?: false

        val ringerLabel = when (audio?.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "SILENT"
            AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
            else -> "RING"
        }

        val maxVol = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val curVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        val mediaPct = ((curVol * 100f) / maxVol).toInt().coerceIn(0, 100)

        val cal = Calendar.getInstance()
        val minutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        return DeviceSnapshot(
            foregroundPackage = appContext.packageName,
            screenLocked = keyguard?.isKeyguardLocked ?: false,
            mediaPlaying = audio?.isMusicActive ?: false,
            headsetConnected = headset,
            charging = charging,
            batteryPercent = batteryPct,
            ringerModeLabel = ringerLabel,
            mediaVolume = mediaPct,
            torchOn = torchOn,
            minutesOfDay = minutesOfDay
        )
    }
}

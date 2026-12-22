package com.example.core

object ProfileResolver {
    fun resolve(profiles: List<ProfileDefinition>, device: DeviceSnapshot): ProfileDefinition? =
        profiles
            .withIndex()
            .filter { it.value.enabled && matches(it.value.rule, device) }
            .sortedWith(
                compareByDescending<IndexedValue<ProfileDefinition>> { it.value.priority }
                    .thenBy { it.index }
            )
            .firstOrNull()
            ?.value

    fun matches(rule: ProfileRule, device: DeviceSnapshot): Boolean {
        if (rule.isEmpty()) return false
        if (!rule.packageName.isNullOrBlank()) {
            val expected = rule.packageName.trim()
            val actual = device.foregroundPackage?.trim()
            if (actual == null || !actual.equals(expected, ignoreCase = true)) return false
        }
        if (rule.screenLocked != null && rule.screenLocked != device.screenLocked) return false
        if (rule.mediaPlaying != null && rule.mediaPlaying != device.mediaPlaying) return false
        if (rule.headsetConnected != null && rule.headsetConnected != device.headsetConnected) return false
        if (rule.charging != null && rule.charging != device.charging) return false
        if (rule.startMinutes != null && rule.endMinutes != null) {
            if (!matchesTimeWindow(device.minutesOfDay, rule.startMinutes, rule.endMinutes)) {
                return false
            }
        }
        return true
    }

    fun matchesTimeWindow(now: Int, start: Int, end: Int): Boolean {
        val current = ((now % 1440) + 1440) % 1440
        val s = ((start % 1440) + 1440) % 1440
        val e = ((end % 1440) + 1440) % 1440
        return if (s <= e) current in s..e else (current >= s || current <= e)
    }

    fun formatClock(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        return "%02d:%02d".format(m / 60, m % 60)
    }

    fun parseClock(value: String): Int? {
        val parts = value.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
}

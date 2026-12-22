package com.example.ui.map

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.example.domain.DeviceCapabilities
import com.example.domain.PerfMode
import com.example.domain.PerformanceGovernor
import com.example.domain.ResolvedPerfProfile

/**
 * Android 6.0 (API 23+) safe hardware capability detector.
 * Uses only API 21/23 safe system service calls with graceful fallbacks.
 */
object DevicePerfDetector {
    fun detect(context: Context): DeviceCapabilities {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isLowRam = runCatching { am?.isLowRamDevice ?: false }.getOrDefault(false)
        val memClass = runCatching { am?.memoryClass ?: 192 }.getOrDefault(192)
        val powerSave = runCatching { pm?.isPowerSaveMode ?: false }.getOrDefault(false)
        return DeviceCapabilities(
            apiLevel = Build.VERSION.SDK_INT,
            isLowRamDevice = isLowRam,
            memoryClassMb = memClass,
            isPowerSaveMode = powerSave
        )
    }

    fun resolveForDevice(context: Context, mode: PerfMode): ResolvedPerfProfile =
        PerformanceGovernor.resolve(mode, detect(context))
}

package com.pulsenet.speedtest.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import com.pulsenet.speedtest.data.VisualEffectsMode
import dev.chrisbanes.haze.HazePerformanceMode
import kotlin.math.ceil

enum class DevicePerformanceTier {
    FULL_GLASS,
    LITE_GLASS,
    SOLID_LOW_RAM
}

@Immutable
data class DeviceHardwareProfile(
    val autoTier: DevicePerformanceTier = DevicePerformanceTier.SOLID_LOW_RAM,
    val totalRamBytes: Long = 0L,
    val totalRamGbLabel: Int = 0,
    val isLowRamDevice: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val sdkInt: Int = Build.VERSION.SDK_INT
)

object DevicePerformanceDetector {
    private const val ONE_GIB_BYTES = 1024L * 1024L * 1024L
    private const val THREE_GIB_BYTES = 3L * ONE_GIB_BYTES
    private const val FOUR_GIB_BYTES = 4L * ONE_GIB_BYTES

    fun detect(context: Context): DeviceHardwareProfile {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager

        val memInfo = ActivityManager.MemoryInfo()
        val totalMem = runCatching {
            am?.getMemoryInfo(memInfo)
            memInfo.totalMem
        }.getOrDefault(0L)

        val isLowRam = runCatching { am?.isLowRamDevice == true }.getOrDefault(false)
        val isPowerSave = runCatching { pm?.isPowerSaveMode == true }.getOrDefault(false)
        val sdk = Build.VERSION.SDK_INT

        // Round up to standard marketed RAM bucket (e.g. ~3.7 GiB usable -> 4GB RAM)
        val ramGbRounded = if (totalMem > 0L) {
            ceil(totalMem.toDouble() / ONE_GIB_BYTES.toDouble()).toInt().coerceAtLeast(1)
        } else 0

        val tier = when {
            sdk <= Build.VERSION_CODES.R ||
                totalMem <= THREE_GIB_BYTES ||
                isLowRam ||
                isPowerSave -> DevicePerformanceTier.SOLID_LOW_RAM

            sdk >= Build.VERSION_CODES.TIRAMISU &&
                totalMem > FOUR_GIB_BYTES -> DevicePerformanceTier.FULL_GLASS

            sdk >= Build.VERSION_CODES.S &&
                totalMem > THREE_GIB_BYTES -> DevicePerformanceTier.LITE_GLASS

            else -> DevicePerformanceTier.SOLID_LOW_RAM
        }

        return DeviceHardwareProfile(
            autoTier = tier,
            totalRamBytes = totalMem,
            totalRamGbLabel = ramGbRounded,
            isLowRamDevice = isLowRam,
            isPowerSaveMode = isPowerSave,
            sdkInt = sdk
        )
    }

    fun resolveEffectiveTier(
        mode: VisualEffectsMode,
        profile: DeviceHardwareProfile
    ): DevicePerformanceTier = when (mode) {
        VisualEffectsMode.AUTO -> profile.autoTier
        VisualEffectsMode.SOLID_LOW_RAM -> DevicePerformanceTier.SOLID_LOW_RAM
        VisualEffectsMode.LIQUID_GLASS -> {
            if (profile.sdkInt >= Build.VERSION_CODES.TIRAMISU && !profile.isLowRamDevice) {
                DevicePerformanceTier.FULL_GLASS
            } else {
                DevicePerformanceTier.LITE_GLASS
            }
        }
    }

    fun hazePerformanceModeFor(tier: DevicePerformanceTier): HazePerformanceMode? = when (tier) {
        DevicePerformanceTier.FULL_GLASS -> HazePerformanceMode.Performance
        DevicePerformanceTier.LITE_GLASS -> HazePerformanceMode.Performance
        DevicePerformanceTier.SOLID_LOW_RAM -> null
    }

    fun formatActiveTierCaption(
        mode: VisualEffectsMode,
        profile: DeviceHardwareProfile,
        isBn: Boolean
    ): String {
        val ramSuffix = if (profile.totalRamGbLabel > 0) "${profile.totalRamGbLabel}GB RAM" else "Android ${profile.sdkInt}"
        return when (mode) {
            VisualEffectsMode.AUTO -> when (profile.autoTier) {
                DevicePerformanceTier.FULL_GLASS ->
                    if (isBn) "Auto: Full Glass ($ramSuffix)" else "Auto: Full Glass ($ramSuffix)"
                DevicePerformanceTier.LITE_GLASS ->
                    if (isBn) "Auto: Lite Glass ($ramSuffix)" else "Auto: Lite Glass ($ramSuffix)"
                DevicePerformanceTier.SOLID_LOW_RAM -> {
                    val reason = when {
                        profile.isPowerSaveMode -> if (isBn) "Battery Saver" else "Battery Saver"
                        profile.isLowRamDevice || profile.totalRamBytes <= THREE_GIB_BYTES ->
                            if (profile.totalRamGbLabel > 0) "Low-RAM · $ramSuffix" else "Low-RAM"
                        else -> "Android ${profile.sdkInt}"
                    }
                    "Auto: Solid Mode ($reason)"
                }
            }
            VisualEffectsMode.LIQUID_GLASS -> {
                val tier = resolveEffectiveTier(mode, profile)
                val label = if (tier == DevicePerformanceTier.FULL_GLASS) "Full Glass" else "Lite Glass"
                if (isBn) "ম্যানুয়াল: $label ($ramSuffix)" else "Manual: $label ($ramSuffix)"
            }
            VisualEffectsMode.SOLID_LOW_RAM ->
                if (isBn) "Solid / Low-RAM মোড · কোনো Blur বা Shader লোড নেই"
                else "Solid Mode · Zero blur or shader overhead"
        }
    }
}

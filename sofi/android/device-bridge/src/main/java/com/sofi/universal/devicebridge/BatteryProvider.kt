package com.sofi.universal.devicebridge

import android.content.Context
import android.os.BatteryManager

/** Battery snapshot. [level] is null when unavailable (graceful, no crash). */
data class BatteryInfo(
    val level: Int?,
    val status: String,
    val charging: Boolean,
)

/** Data source abstraction so JVM tests can inject fakes. */
interface BatterySource {
    fun read(): BatteryInfo
}

class BatteryProvider(private val source: BatterySource) {
    fun info(): BatteryInfo = source.read()
}

/** Android source. Returns "unknown" values instead of failing when absent. */
class AndroidBatterySource(
    private val context: Context,
) : BatterySource {

    override fun read(): BatteryInfo {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            ?: return BatteryInfo(level = null, status = "unknown", charging = false)
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            .takeIf { it >= 0 }
        val status = when (bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "not_charging"
            else -> "unknown"
        }
        return BatteryInfo(level = level, status = status, charging = status == "charging")
    }
}
package com.sofi.universal.devicebridge

import android.content.Context

/**
 * Provides vetted, non-sensitive device information. No IMEI, no serial,
 * no identifiers that require restricted permissions.
 */
class DeviceInfoProvider(private val context: Context) {

    fun summary(): Map<String, Any?> = mapOf(
        "manufacturer" to android.os.Build.MANUFACTURER,
        "model" to android.os.Build.MODEL,
        "android_release" to android.os.Build.VERSION.RELEASE,
        "sdk_int" to android.os.Build.VERSION.SDK_INT,
        "abi" to (android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"),
    )
}
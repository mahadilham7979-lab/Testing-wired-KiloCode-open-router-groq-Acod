package com.sofi.universal.devicebridge

import android.content.Context
import android.os.Environment
import android.os.StatFs

/** Data partition free/total bytes. */
data class StorageInfo(
    val availableBytes: Long,
    val totalBytes: Long,
)

/** Data source abstraction so JVM tests can inject fakes. */
interface StorageSource {
    fun read(): StorageInfo
}

class StorageProvider(private val source: StorageSource) {
    fun info(): StorageInfo = source.read()
}

/**
 * Android source. Reads only the data partition via StatFs — no external
 * storage permission, no scoped-storage violation.
 */
class AndroidStorageSource(
    @Suppress("UNUSED_PARAMETER") private val context: Context,
) : StorageSource {

    override fun read(): StorageInfo {
        val stat = StatFs(Environment.getDataDirectory().path)
        return StorageInfo(
            availableBytes = stat.availableBytes,
            totalBytes = stat.totalBytes,
        )
    }
}
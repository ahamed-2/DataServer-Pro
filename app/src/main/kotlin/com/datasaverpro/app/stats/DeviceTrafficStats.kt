package com.datasaverpro.app.stats

import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import java.time.Instant
import java.time.ZoneId

/**
 * Device-wide mobile / Wi-Fi traffic for the current local day, read from the
 * system [NetworkStatsManager]. This requires Usage Access; when the permission
 * is missing or the ROM does not expose the summary, the individual values are
 * `null` so the UI can show an honest "permission required / unavailable" state
 * instead of fabricated numbers.
 */
object DeviceTrafficStats {

    data class Today(val mobileBytes: Long?, val wifiBytes: Long?) {
        val available: Boolean get() = mobileBytes != null || wifiBytes != null
    }

    fun queryToday(context: Context, nowMillis: Long = System.currentTimeMillis()): Today {
        val manager = runCatching { context.getSystemService(NetworkStatsManager::class.java) }.getOrNull()
            ?: return Today(null, null)
        val zone = ZoneId.systemDefault()
        val startMillis = Instant.ofEpochMilli(nowMillis)
            .atZone(zone)
            .toLocalDate()
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()
        @Suppress("DEPRECATION")
        val mobileType = ConnectivityManager.TYPE_MOBILE
        @Suppress("DEPRECATION")
        val wifiType = ConnectivityManager.TYPE_WIFI
        return Today(
            mobileBytes = query(manager, mobileType, startMillis, nowMillis),
            wifiBytes = query(manager, wifiType, startMillis, nowMillis),
        )
    }

    private fun query(
        manager: NetworkStatsManager,
        networkType: Int,
        startMillis: Long,
        endMillis: Long,
    ): Long? = runCatching {
        val bucket = manager.querySummaryForDevice(networkType, null, startMillis, endMillis)
        bucket.rxBytes + bucket.txBytes
    }.getOrNull()
}

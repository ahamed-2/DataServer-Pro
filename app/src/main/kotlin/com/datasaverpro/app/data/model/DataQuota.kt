package com.datasaverpro.app.data.model

import kotlinx.serialization.Serializable

/** What happens when an app reaches its daily data quota. */
@Serializable
enum class QuotaAction {
    /** Stop new connections for the app until the quota resets at midnight. */
    BLOCK,

    /** Keep working but clamp new connections to [DataQuota.throttleTo]. */
    THROTTLE,
}

/** Friendly unit for daily data allowances (binary multiples). */
enum class DataSizeUnit(val label: String, val bytes: Long) {
    MB("MB", 1024L * 1024L),
    GB("GB", 1024L * 1024L * 1024L),
}

/**
 * A per-app daily data allowance. Enforced by the quota monitor at flow-open
 * time (existing connections finish naturally; new ones are blocked/throttled).
 *
 * @param limitBytes      allowance for the local calendar day (binary bytes).
 * @param action          block new flows or throttle them once exhausted.
 * @param throttleTo      cap used when [action] is THROTTLE.
 * @param alertPercent    post a warning notification at this percentage (0 = off).
 */
@Serializable
data class DataQuota(
    val limitBytes: Long,
    val action: QuotaAction = QuotaAction.BLOCK,
    val throttleTo: BandwidthLimit = BandwidthLimit(128, BandwidthUnit.KBPS, true),
    val alertPercent: Int = 80,
) {
    /** True when [used] is at or above the allowance. */
    fun isExhausted(used: Long): Boolean = limitBytes > 0 && used >= limitBytes

    /** True when [used] crosses the warning threshold (but is not exhausted). */
    fun isWarning(used: Long): Boolean {
        if (limitBytes <= 0 || alertPercent <= 0 || isExhausted(used)) return false
        return used * 100 >= limitBytes * alertPercent
    }

    val isValid: Boolean get() = limitBytes > 0
}

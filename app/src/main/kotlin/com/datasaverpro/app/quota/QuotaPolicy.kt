package com.datasaverpro.app.quota

import com.datasaverpro.app.data.model.DataQuota
import com.datasaverpro.app.data.model.QuotaAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enforcement state produced when an app exhausts its daily quota. Kept as a
 * plain value so the decision is unit-testable without Android or Room.
 */
data class QuotaState(
    val blocked: Boolean = false,
    val downloadBytesPerSec: Long? = null,
    val uploadBytesPerSec: Long? = null,
    val reason: String? = null,
)

/** Pure quota → enforcement mapping. */
object QuotaPolicy {
    /**
     * @return the enforcement to apply once [usedBytes] reaches the quota, or
     *         null while the app is still under its allowance.
     */
    fun stateFor(usedBytes: Long, quota: DataQuota): QuotaState? {
        if (!quota.isValid || !quota.isExhausted(usedBytes)) return null
        return when (quota.action) {
            QuotaAction.BLOCK -> QuotaState(blocked = true, reason = "daily quota reached")
            QuotaAction.THROTTLE -> QuotaState(
                downloadBytesPerSec = quota.throttleTo.bytesPerSecondOrNull(),
                uploadBytesPerSec = quota.throttleTo.bytesPerSecondOrNull(),
                reason = "daily quota reached; throttled",
            )
        }
    }
}

/**
 * Shared state between the periodic [QuotaMonitor] (writer) and the per-flow
 * [com.datasaverpro.app.module.DefaultPolicyModule] (reader). Keyed by UID so
 * the packet path never needs a package lookup.
 */
@Singleton
class QuotaGuard @Inject constructor() {
    private val _states = MutableStateFlow<Map<Int, QuotaState>>(emptyMap())
    val states: StateFlow<Map<Int, QuotaState>> = _states.asStateFlow()

    fun set(states: Map<Int, QuotaState>) {
        // Cheap identity guard: the monitor runs every few seconds, and an
        // unchanged map should not wake UI collectors.
        if (_states.value != states) _states.value = states
    }

    fun clear() {
        if (_states.value.isNotEmpty()) _states.value = emptyMap()
    }

    fun stateFor(uid: Int): QuotaState? = _states.value[uid]
}

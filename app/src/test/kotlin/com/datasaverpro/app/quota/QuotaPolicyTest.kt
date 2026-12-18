package com.datasaverpro.app.quota

import com.datasaverpro.app.data.model.BandwidthLimit
import com.datasaverpro.app.data.model.BandwidthUnit
import com.datasaverpro.app.data.model.DataQuota
import com.datasaverpro.app.data.model.QuotaAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The quota decision is safety-critical: it is evaluated on the packet path for
 * every new flow. These tests pin the block/throttle mapping and the warning
 * boundaries without touching Android or Room.
 */
class QuotaPolicyTest {

    private val blockQuota = DataQuota(limitBytes = 100L, action = QuotaAction.BLOCK)
    private val throttleQuota = DataQuota(
        limitBytes = 100L,
        action = QuotaAction.THROTTLE,
        throttleTo = BandwidthLimit(128, BandwidthUnit.KBPS, true),
    )

    @Test
    fun belowQuotaIsNotEnforced() {
        assertNull(QuotaPolicy.stateFor(0, blockQuota))
        assertNull(QuotaPolicy.stateFor(99, blockQuota))
    }

    @Test
    fun quotaIsInclusiveAtTheLimit() {
        assertTrue(blockQuota.isExhausted(100))
        assertFalse(blockQuota.isExhausted(99))
    }

    @Test
    fun exhaustedBlockQuotaBlocks() {
        val state = QuotaPolicy.stateFor(100, blockQuota)
        assertTrue(state != null && state.blocked)
        assertNull(state?.downloadBytesPerSec)
        assertNull(state?.uploadBytesPerSec)
    }

    @Test
    fun exhaustedThrottleQuotaClampsBothDirections() {
        val state = QuotaPolicy.stateFor(150, throttleQuota)
        assertFalse(state!!.blocked)
        // 128 kbps = 128_000 / 8 bytes per second.
        assertEquals(16_000L, state.downloadBytesPerSec)
        assertEquals(16_000L, state.uploadBytesPerSec)
    }

    @Test
    fun invalidQuotaIsIgnored() {
        val invalid = blockQuota.copy(limitBytes = 0)
        assertNull(QuotaPolicy.stateFor(10_000, invalid))
        assertFalse(invalid.isValid)
    }

    @Test
    fun warningFiresAtConfiguredPercentButNotWhenExhausted() {
        val quota = blockQuota.copy(alertPercent = 80)
        assertFalse(quota.isWarning(79))
        assertTrue(quota.isWarning(80))
        assertFalse(quota.isWarning(100))
    }

    @Test
    fun warningCanBeDisabled() {
        assertFalse(blockQuota.copy(alertPercent = 0).isWarning(99))
    }
}

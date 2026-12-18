package com.datasaverpro.app.ui.appdetail

import com.datasaverpro.app.data.model.AppRule
import com.datasaverpro.app.data.model.BandwidthUnit
import com.datasaverpro.app.data.model.DataQuota
import com.datasaverpro.app.data.model.DataSizeUnit
import com.datasaverpro.app.data.model.QuotaAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The UI draft must round-trip quotas without losing the enforcement settings. */
class RuleDraftQuotaTest {

    @Test
    fun disabledQuotaCompilesToNull() {
        val rule = RuleDraft("com.example", quotaEnabled = false).toAppRule()
        assertNull(rule.dailyQuota)
    }

    @Test
    fun enabledQuotaCompilesBytesAndAction() {
        val draft = RuleDraft(
            packageName = "com.example",
            quotaEnabled = true,
            quotaValue = 2,
            quotaUnit = DataSizeUnit.GB,
            quotaAction = QuotaAction.THROTTLE,
            quotaThrottleValue = 64,
            quotaThrottleUnit = BandwidthUnit.KBPS,
            quotaAlertPercent = 90,
        )
        val quota = draft.toAppRule().dailyQuota
        assertEquals(2L * DataSizeUnit.GB.bytes, quota?.limitBytes)
        assertEquals(QuotaAction.THROTTLE, quota?.action)
        assertEquals(64L, quota?.throttleTo?.value)
        assertEquals(BandwidthUnit.KBPS, quota?.throttleTo?.unit)
        assertEquals(90, quota?.alertPercent)
    }

    @Test
    fun zeroAllowanceIsNotPersisted() {
        val rule = RuleDraft("com.example", quotaEnabled = true, quotaValue = 0).toAppRule()
        assertNull(rule.dailyQuota)
    }

    @Test
    fun existingRuleHydratesTheEditor() {
        val original = AppRule(
            packageName = "com.example",
            dailyQuota = DataQuota(
                limitBytes = 3L * DataSizeUnit.GB.bytes,
                action = QuotaAction.BLOCK,
                alertPercent = 75,
            ),
        )
        val draft = RuleDraft.from("com.example", original)
        assertTrue(draft.quotaEnabled)
        assertEquals(3L, draft.quotaValue)
        assertEquals(DataSizeUnit.GB, draft.quotaUnit)
        assertEquals(QuotaAction.BLOCK, draft.quotaAction)
        assertEquals(75, draft.quotaAlertPercent)
        assertFalse(draft.toAppRule().dailyQuota?.isExhausted(1) ?: true)
    }
}

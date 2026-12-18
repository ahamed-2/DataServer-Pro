package com.datasaverpro.app.rules

import com.datasaverpro.app.data.model.AppRule
import com.datasaverpro.app.data.model.BandwidthLimit
import com.datasaverpro.app.data.model.BandwidthUnit
import com.datasaverpro.app.data.model.GlobalSettings
import com.datasaverpro.app.data.model.RuleAction
import com.datasaverpro.app.data.model.RuleCondition
import com.datasaverpro.app.data.model.ThrottleMode

/**
 * Compiles the ergonomic per-app [AppRule] into generic [PolicyRule]s. Keeping
 * this translation in one place is what lets the UI expose a simple, opinionated
 * form while the engine stays fully generic.
 *
 * Priorities: Block (100) > Throttle (50) so a block always wins over a cap.
 */
fun AppRule.toPolicyRules(): List<PolicyRule> {
    if (!enabled) return emptyList()

    val base = buildList {
        if (activeNetworks.isNotEmpty()) add(RuleCondition.OnNetworkType(activeNetworks))
        schedule?.takeIf { !it.isEffectivelyUnset }?.let { s ->
            if (s.startMinute != s.endMinute) add(RuleCondition.TimeWindow(s.startMinute, s.endMinute))
            if (s.days.isNotEmpty()) add(RuleCondition.OnDaysOfWeek(s.days))
        }
        addAll(extraConditions)
    }

    return when {
        blocked -> listOf(
            PolicyRule(id = "$packageName#block", conditions = base, action = RuleAction.Block, priority = 100),
        )
        hasActiveCap -> {
            val conds = if (throttleMode == ThrottleMode.BACKGROUND_ONLY) {
                base + RuleCondition.RequireForeground(false)
            } else {
                base
            }
            listOf(
                PolicyRule(
                    id = "$packageName#throttle",
                    conditions = conds,
                    action = RuleAction.Throttle(
                        download = download.takeUnless { it.isUnlimited },
                        upload = upload.takeUnless { it.isUnlimited },
                    ),
                    priority = 50,
                ),
            )
        }
        else -> emptyList()
    }
}

/** Conservative caps applied when Low Data Mode is enabled. */
private val LOW_DATA_DOWNLOAD = BandwidthLimit(1, BandwidthUnit.MBPS, true)
private val LOW_DATA_UPLOAD = BandwidthLimit(512, BandwidthUnit.KBPS, true)

/** Pick whichever cap is stricter; an unlimited [configured] cap yields [fallback]. */
private fun stricterCap(configured: BandwidthLimit, fallback: BandwidthLimit): BandwidthLimit {
    val configuredRate = configured.bytesPerSecondOrNull() ?: return fallback
    val fallbackRate = fallback.bytesPerSecondOrNull() ?: return configured
    return if (fallbackRate < configuredRate) fallback else configured
}

/** The engine's fallback action when no per-app rule matches a controlled flow. */
fun GlobalSettings.defaultAction(): RuleAction {
    val configuredDown = defaultDownload.takeUnless { it.isUnlimited }
    val configuredUp = defaultUpload.takeUnless { it.isUnlimited }
    val d = if (lowDataModeEnabled) {
        stricterCap(configuredDown ?: LOW_DATA_DOWNLOAD, LOW_DATA_DOWNLOAD)
    } else {
        configuredDown
    }
    val u = if (lowDataModeEnabled) {
        stricterCap(configuredUp ?: LOW_DATA_UPLOAD, LOW_DATA_UPLOAD)
    } else {
        configuredUp
    }
    return if (d == null && u == null) RuleAction.Allow else RuleAction.Throttle(d, u)
}

package com.datasaverpro.app.backup

import com.datasaverpro.app.data.model.AppRule
import com.datasaverpro.app.data.model.GlobalSettings
import com.datasaverpro.app.repository.AppSelectionRepository
import com.datasaverpro.app.repository.SettingsRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Portable, human-readable configuration backup. Contains only user config
 * (settings, per-app rules, selection) — never logs, credentials or usage data.
 */
@Serializable
data class ConfigSnapshot(
    val schema: Int = 1,
    val product: String = "DataSaverPro",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val settings: GlobalSettings,
    val rules: Map<String, AppRule>,
    val selectedPackages: Set<String>,
)

/**
 * Exports/imports [ConfigSnapshot] as JSON. Import is validated (product tag +
 * schema) and leaves the current tunnel on/off state untouched. Rules are
 * replaced atomically from the user's point of view.
 */
@Singleton
class ConfigBackupManager @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val selectionRepository: AppSelectionRepository,
    private val json: Json,
) {
    suspend fun exportJson(): String {
        val snapshot = ConfigSnapshot(
            exportedAtMillis = System.currentTimeMillis(),
            settings = settingsRepository.current(),
            rules = settingsRepository.currentRules(),
            selectedPackages = selectionRepository.current(),
        )
        return json.encodeToString(ConfigSnapshot.serializer(), snapshot)
    }

    suspend fun importJson(text: String): Result<Unit> = runCatching {
        val snapshot = json.decodeFromString(ConfigSnapshot.serializer(), text)
        require(snapshot.product == "DataSaverPro") { "Not a Data Saver Pro backup" }
        require(snapshot.schema in 1..CURRENT_SCHEMA) {
            "Unsupported backup schema ${snapshot.schema} (app supports $CURRENT_SCHEMA)"
        }

        // Preserve the live tunnel state: importing config must not silently
        // start or stop protection.
        val currentEnabled = settingsRepository.current().enabled
        settingsRepository.updateSettings { snapshot.settings.copy(enabled = currentEnabled) }

        settingsRepository.clearRules()
        for (rule in snapshot.rules.values) {
            if (rule.packageName.isNotBlank()) settingsRepository.upsertRule(rule)
        }
        selectionRepository.setSelected(snapshot.selectedPackages)
    }

    companion object {
        const val CURRENT_SCHEMA = 1
    }
}

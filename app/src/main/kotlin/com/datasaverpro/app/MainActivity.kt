package com.datasaverpro.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.datasaverpro.app.backup.ConfigBackupManager
import com.datasaverpro.app.service.BatteryOptimizations
import com.datasaverpro.app.service.VpnController
import com.datasaverpro.app.ui.navigation.AppActions
import com.datasaverpro.app.ui.navigation.DataSaverNavGraph
import com.datasaverpro.app.ui.theme.DataSaverTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Single-activity Compose host. It owns the pieces that legitimately need an
 * Activity — the VPN-consent result contract, the notifications permission, and
 * intent launches — and passes them into the Compose tree as [AppActions] so the
 * screens/ViewModels stay free of Activity plumbing.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var controller: VpnController
    @Inject lateinit var backupManager: ConfigBackupManager

    private val consentLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) controller.start()
        }

    private val notificationsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* best-effort */ }

    private val createConfigDocument =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                runCatching {
                    val json = backupManager.exportJson()
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open the selected file")
                }.onSuccess {
                    toast("Configuration exported")
                }.onFailure {
                    toast("Export failed: ${it.message}")
                }
            }
        }

    private val openConfigDocument =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                runCatching {
                    val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Cannot read the selected file")
                    backupManager.importJson(text).getOrThrow()
                }.onSuccess {
                    toast("Configuration imported")
                    if (controller.status.value.isActive) controller.restart()
                }.onFailure {
                    toast("Import failed: ${it.message}")
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationsPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            DataSaverTheme {
                val actions = remember { buildActions() }
                DataSaverNavGraph(actions = actions)
            }
        }
    }

    private fun buildActions() = AppActions(
        toggleVpn = { enable ->
            if (enable) {
                val consent = controller.consentIntent()
                if (consent != null) consentLauncher.launch(consent) else controller.start()
            } else {
                controller.stop()
            }
        },
        restartTunnel = { controller.restart() },
        requestUsageAccess = {
            runCatching {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
        requestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationsPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                runCatching {
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        },
        requestBatteryExemption = {
            runCatching { startActivity(BatteryOptimizations.requestExemptionIntent(this)) }
        },
        openVendorSettings = {
            BatteryOptimizations.vendorHint(this)?.settingsIntent?.let { runCatching { startActivity(it) } }
        },
        exportLogs = { text -> shareText(text) },
        exportConfig = {
            createConfigDocument.launch("datasaverpro-config.json")
        },
        importConfig = {
            openConfigDocument.launch(arrayOf("application/json", "text/plain"))
        },
    )

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun shareText(text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Data Saver Pro logs")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { startActivity(Intent.createChooser(send, "Export logs")) }
    }
}

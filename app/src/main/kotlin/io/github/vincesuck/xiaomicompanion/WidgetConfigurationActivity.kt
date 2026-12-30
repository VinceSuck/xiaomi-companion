package io.github.vincesuck.xiaomicompanion

import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.vincesuck.xiaomicompanion.bluetooth.BudsBluetoothManager
import io.github.vincesuck.xiaomicompanion.preferences.WidgetPreferences
import io.github.vincesuck.xiaomicompanion.ui.XiaomiCompanionTheme
import io.github.vincesuck.xiaomicompanion.util.Permissions
import io.github.vincesuck.xiaomicompanion.widget.BudsWidgetProvider

class WidgetConfigurationActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setContent {
            XiaomiCompanionTheme {
                ConfigurationScreen(
                    appWidgetId = appWidgetId,
                    onCancel = { finish() },
                    onSave = { address -> saveAndFinish(address) }
                )
            }
        }
    }

    private fun saveAndFinish(address: String?) {
        if (address != null) {
            WidgetPreferences.setSelectedDeviceAddress(this, address)
        }
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetPreferences.saveDeviceAddress(this, appWidgetId, address)
            BudsWidgetProvider.updateWidget(this, appWidgetId)
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            )
        }
        finish()
    }
}

@Composable
private fun ConfigurationScreen(
    appWidgetId: Int,
    onCancel: () -> Unit,
    onSave: (String?) -> Unit
) {
    val context = LocalContext.current
    var permissionsGranted by remember {
        mutableStateOf(Permissions.hasBluetoothPermissions(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionsGranted = Permissions.hasBluetoothPermissions(context)
    }

    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            permissionLauncher.launch(Permissions.requiredBluetoothPermissions())
        }
    }

    var bondedDevices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var listRefreshKey by remember { mutableIntStateOf(0) }
    var selectedAddress by remember {
        mutableStateOf(
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WidgetPreferences.getDeviceAddress(context, appWidgetId)
            } else {
                WidgetPreferences.getSelectedDeviceAddress(context)
            }
        )
    }

    LaunchedEffect(permissionsGranted, listRefreshKey) {
        bondedDevices = if (permissionsGranted) {
            BudsBluetoothManager.bondedDevices(context)
        } else {
            emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Configure widget",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Choose which paired earbuds this widget should control.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!permissionsGranted) {
            Card {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Bluetooth permission required", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Grant Bluetooth / nearby devices permission to list paired earbuds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = {
                        permissionLauncher.launch(Permissions.requiredBluetoothPermissions())
                    }) {
                        Text("Grant permissions")
                    }
                }
            }
        } else {
            Card {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Paired devices", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { listRefreshKey++ }) {
                            Text("Refresh list")
                        }
                    }

                    if (bondedDevices.isEmpty()) {
                        Text(
                            "No paired devices found. Pair your REDMI Buds in system Bluetooth settings first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        bondedDevices.forEach { device ->
                            val address = device.address
                            val name = try {
                                device.name
                            } catch (_: SecurityException) {
                                null
                            } ?: "Unknown device"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAddress = address }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedAddress == address,
                                    onClick = { selectedAddress = address }
                                )
                                Column(modifier = Modifier.padding(start = 8.dp)) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = { onSave(selectedAddress) },
                enabled = selectedAddress != null,
                modifier = Modifier.weight(1f)
            ) {
                Text("Save")
            }
        }
    }
}

package com.redmi.buds.widget

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentContract
import androidx.activity.requestPermissions
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.compose.viewModelScope
import com.redmi.buds.widget.bluetooth.BluetoothManager
import com.redmi.buds.widget.device.BatteryInfo

class MainActivity : AppCompatActivity() {

    private val bluetoothPermissionLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                BluetoothManager.getInstance()?.startConnection() ?: Log.w("MainActivity", "BluetoothManager not initialized")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check permissions
        val bluetoothGranted = checkSelfPermission(Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        val bluetoothAdminGranted = checkSelfPermission(Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
        val locationGranted = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!bluetoothGranted || !bluetoothAdminGranted || !locationGranted) {
            requestPermissions(
                arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN, Manifest.permission.ACCESS_FINE_LOCATION),
                1
            )
        } else {
            BluetoothManager.getInstance()?.startConnection() ?: Log.w("MainActivity", "BluetoothManager not initialized")
        }

        setContent {
            RedmiBudsTheme {
                val viewModel = viewModelScope { BluetoothManager.getInstance(this) }
                val connectionState by viewModel.connectionStateFlow.collectAsState()
                val batteryInfo by viewModel.batteryInfoFlow.collectAsState()
                val ancMode by viewModel.ancModeFlow.collectAsState()

                AndroidGraphics {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (connectionState == BluetoothManager.BluetoothConnectionState.DISCONNECTED) {
                                disconnectedView()
                            } else {
                                connectedView(batteryInfo, ancMode)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun disconnectedView() {
        Text(
            text = "Connect REDMI Buds 8 Lite",
            style = MaterialTheme.typography.h6,
            modifier = Modifier.align(Alignment.CenterCenter)
        )
        Button(
            onClick = { bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH) },
            modifier = Modifier.padding(8.dp)
        ) {
            Text(text = "Enable Bluetooth")
        }
    }

    private fun connectedView(batteryInfo: BatteryInfo?, ancMode: BluetoothManager.AncMode?) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header with device name and battery
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "REDMI Buds 8 Lite",
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BatteryDisplay(batteryInfo)
            }

            // ANC mode indicator
            if (ancMode != null) {
                ANCModeIndicator(ancMode = ancMode)
            }

            // Control buttons
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ANCButton()
                TransparencyButton()
                OffButton()
            }

            Spacer(Modifier.height(16.dp))

            // Connection status
            Text(
                text = "Connected",
                style = MaterialTheme.typography.subtitle1,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

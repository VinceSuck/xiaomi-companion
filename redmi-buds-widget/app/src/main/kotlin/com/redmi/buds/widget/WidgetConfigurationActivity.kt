package com.redmi.buds.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.redmi.buds.widget.bluetooth.BluetoothManager
import com.redmi.buds.widget.device.BatteryInfo

/**
 * Activity for configuring the REDMI Buds 8 Lite widget.
 * Allows users to select the device and widget settings.
 */
class WidgetConfigurationActivity : AppCompatActivity() {

    private var deviceAddress: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Get device address from intent
        deviceAddress = intent.getStringExtra("DEVICE_ADDRESS") ?: ""
        
        // Setup back button
        onBackPressedCallback(true) { handleBackPressed() }

        setContent {
            RedmiBudsTheme {
                val viewModel = viewModelScope { BluetoothManager.getInstance(this) }
                val connectionState by viewModel.connectionStateFlow.collectAsState()
                val batteryInfo by viewModel.batteryInfoFlow.collectAsState()

                AndroidGraphics {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { text("Widget Configuration") },
                                navigationIcon = {
                                    IconButton(onClick = { handleBackPressed() }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_baseline_close_24),
                                            contentDescription = "Close"
                                        )
                                    }
                                }
                            )
                        },
                        bottomBar = {
                            Button(
                                onClick = { saveAndFinish() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                text("Done")
                            }
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (connectionState != BluetoothManager.BluetoothConnectionState.CONNECTED) {
                                ConnectionStatusCard(
                                    state = connectionState,
                                    onConnect = { connectDevice() }
                                )
                            } else {
                                DeviceInfoCard(
                                    batteryInfo = batteryInfo,
                                    onToggleAnc = { toggleAnc() },
                                    onToggleTransparency = { toggleTransparency() },
                                    onToggleOff = { toggleOff() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun connectDevice() {
        // Start Bluetooth connection
        BluetoothManager.getInstance()?.startConnection()
    }

    private fun toggleAnc() {
        BluetoothManager.getInstance()?.switchAncMode(BluetoothManager.AncMode.values()[
            (BluetoothManager.AncMode.values().indexOf(BluetoothManager.AncMode.OFF) + 1) % 3
        ])
    }

    private fun toggleTransparency() {
        val current = BluetoothManager.getInstance()?.ancModeFlow?.value ?: BluetoothManager.AncMode.OFF
        val next = when (current) {
            BluetoothManager.AncMode.OFF -> BluetoothManager.AncMode.ANC
            BluetoothManager.AncMode.ANC -> BluetoothManager.AncMode.TRANSPARENCY
            BluetoothManager.AncMode.TRANSPARENCY -> BluetoothManager.AncMode.OFF
        }
        BluetoothManager.getInstance()?.switchAncMode(next)
    }

    private fun toggleOff() {
        BluetoothManager.getInstance()?.switchAncMode(BluetoothManager.AncMode.OFF)
    }

    private fun saveAndFinish() {
        // Save widget configuration
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val widgetIds = appWidgetManager.getAppWidgetIds(
            componentName(this, BudsWidgetProvider::class.java)
        )

        for (widgetId in widgetIds) {
            WidgetPreferences.saveDeviceAddress(this, widgetId, deviceAddress)
            BudsWidgetProvider.updateWidget(this, widgetId)
        }

        finish()
    }

    private fun handleBackPressed() {
        // Return to main screen or dismiss
        if (!deviceAddress.isEmpty()) {
            // Show confirmation or just finish
            finish()
        } else {
            finish()
        }
    }
}

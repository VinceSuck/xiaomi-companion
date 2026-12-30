package io.github.vincesuck.xiaomicompanion

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.vincesuck.xiaomicompanion.bluetooth.BudsBluetoothManager
import io.github.vincesuck.xiaomicompanion.preferences.WidgetPreferences
import io.github.vincesuck.xiaomicompanion.protocol.XiaomiProtocol
import io.github.vincesuck.xiaomicompanion.service.BudsConnectionService
import io.github.vincesuck.xiaomicompanion.ui.ANCModeIndicator
import io.github.vincesuck.xiaomicompanion.ui.AncModeSelector
import io.github.vincesuck.xiaomicompanion.ui.BatteryDisplay
import io.github.vincesuck.xiaomicompanion.ui.DeviceTogglesCard
import io.github.vincesuck.xiaomicompanion.ui.LongPressCycleCard
import io.github.vincesuck.xiaomicompanion.ui.FindEarbudsCard
import io.github.vincesuck.xiaomicompanion.ui.CustomEqCard
import io.github.vincesuck.xiaomicompanion.ui.EqualizerCard
import io.github.vincesuck.xiaomicompanion.ui.GesturesCard
import io.github.vincesuck.xiaomicompanion.ui.NoiseStrengthCard
import io.github.vincesuck.xiaomicompanion.ui.XiaomiCompanionTheme
import io.github.vincesuck.xiaomicompanion.util.Permissions
import io.github.vincesuck.xiaomicompanion.widget.BudsWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            XiaomiCompanionTheme {
                MainScreen()
            }
        }
    }
}

@Composable
private fun MainScreen() {
    val context = LocalContext.current
    var permissionsGranted by remember {
        mutableStateOf(Permissions.hasBluetoothPermissions(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionsGranted = Permissions.hasBluetoothPermissions(context)
    }
    var notificationPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notificationPermissionGranted = granted }

    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            permissionLauncher.launch(Permissions.requiredBluetoothPermissions())
        }
    }
    LaunchedEffect(permissionsGranted) {
        if (permissionsGranted && !notificationPermissionGranted &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var manager by remember { mutableStateOf(BudsBluetoothManager.getInstance()) }
    var bondedDevices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var selectedAddress by remember {
        mutableStateOf(WidgetPreferences.getSelectedDeviceAddress(context))
    }
    var listRefreshKey by remember { mutableIntStateOf(0) }
    var serviceRunning by remember { mutableStateOf(BudsConnectionService.isRunning) }

    LaunchedEffect(permissionsGranted, selectedAddress) {
        val address = selectedAddress
        if (permissionsGranted && address != null) {
            BudsConnectionService.start(context, address)
            if (manager == null) {
                manager = BudsBluetoothManager.getInstance()
                    ?: BudsBluetoothManager.getOrCreate(context, address)
            }
        }
        serviceRunning = BudsConnectionService.isRunning
    }
    LaunchedEffect(Unit) {
        while (true) {
            serviceRunning = BudsConnectionService.isRunning
            delay(500)
        }
    }

    LaunchedEffect(permissionsGranted, listRefreshKey) {
        bondedDevices = if (permissionsGranted) {
            BudsBluetoothManager.bondedDevices(context)
        } else {
            emptyList()
        }
        if (selectedAddress == null) {
            selectedAddress = WidgetPreferences.getSelectedDeviceAddress(context)
        }
    }

    fun selectDevice(device: BluetoothDevice) {
        val address = device.address
        selectedAddress = address
        WidgetPreferences.setSelectedDeviceAddress(context, address)
        val existing = manager
        if (existing == null || existing.device.address != address) {
            existing?.close()
            manager = BudsBluetoothManager.getOrCreate(context, address)
        }
        if (permissionsGranted) {
            BudsConnectionService.start(context, address)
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
            text = "Xiaomi Companion",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Monitor battery and switch noise control without opening Xiaomi Earbuds.",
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
                        "Grant Bluetooth / nearby devices permission to find and connect to your earbuds.",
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
                                    .clickable { selectDevice(device) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedAddress == address,
                                    onClick = { selectDevice(device) }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Background service", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (serviceRunning) {
                                    "Active — persistent notification shown"
                                } else {
                                    "Not active — connection closes when app is swiped away"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (serviceRunning) {
                            OutlinedButton(onClick = {
                                BudsConnectionService.stop(context)
                                BudsBluetoothManager.getInstance()?.releaseConnection()
                                serviceRunning = false
                            }) {
                                Text("Stop")
                            }
                        } else {
                            Button(
                                onClick = {
                                    selectedAddress?.let { address ->
                                        BudsConnectionService.start(context, address)
                                        serviceRunning = BudsConnectionService.isRunning
                                    }
                                },
                                enabled = selectedAddress != null
                            ) {
                                Text("Start")
                            }
                        }
                    }
                    if (!notificationPermissionGranted &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    ) {
                        Text(
                            "Allow notifications so the persistent service status notification is visible.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(onClick = {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }) {
                            Text("Allow notifications")
                        }
                    }
                }
            }

            val currentManager = manager
            if (currentManager != null) {
                ManagerStatusSection(currentManager)
            } else {
                Card {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Device connection", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (selectedAddress == null) {
                                "Select a paired device above to connect."
                            } else {
                                "Tap Connect to start a session with the selected earbuds."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                val address = selectedAddress ?: return@Button
                                manager = BudsBluetoothManager.getOrCreate(context, address)
                            },
                            enabled = selectedAddress != null
                        ) {
                            Text("Connect")
                        }
                    }
                }
            }
        }

        Text(
            "Tip: add the Xiaomi Companion widget to your home screen for quick ANC and battery access.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ManagerStatusSection(manager: BudsBluetoothManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val connectionState by manager.connectionState.collectAsStateWithLifecycle()
    val batteryInfo by manager.batteryInfo.collectAsStateWithLifecycle()
    val ancMode by manager.ancMode.collectAsStateWithLifecycle()
    val lastError by manager.lastError.collectAsStateWithLifecycle()
    val deviceInfo by manager.deviceInfo.collectAsStateWithLifecycle()
    val config by manager.config.collectAsStateWithLifecycle()
    val profile = manager.profile
    val wearing by manager.wearing.collectAsStateWithLifecycle()
    val deviceName = remember(manager.device.address) { manager.displayName }

    LaunchedEffect(connectionState, batteryInfo, ancMode) {
        BudsWidgetProvider.updateAllWidgets(context)
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = manager.device.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(connectionState)
            }

            if (connectionState == BudsBluetoothManager.ConnectionState.CONNECTING ||
                connectionState == BudsBluetoothManager.ConnectionState.AUTHENTICATING
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            lastError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (connectionState) {
                    BudsBluetoothManager.ConnectionState.DISCONNECTED -> {
                        Button(onClick = {
                            BudsConnectionService.start(context, manager.device.address)
                            scope.launch { manager.connect() }
                        }) {
                            Text("Connect")
                        }
                    }
                    BudsBluetoothManager.ConnectionState.CONNECTED -> {
                        OutlinedButton(onClick = { scope.launch { manager.refresh() } }) {
                            Text("Refresh")
                        }
                        OutlinedButton(onClick = {
                            BudsConnectionService.stop(context)
                            scope.launch { manager.disconnect() }
                        }) {
                            Text("Disconnect")
                        }
                    }
                    else -> {
                        OutlinedButton(onClick = { scope.launch { manager.disconnect() } }) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }

    if (connectionState == BudsBluetoothManager.ConnectionState.CONNECTED || batteryInfo.isValid) {
        Card {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Battery", style = MaterialTheme.typography.titleMedium)
                BatteryDisplay(batteryInfo)
            }
        }
    }

    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Noise control", style = MaterialTheme.typography.titleMedium)
            if (profile.features.anc || profile.features.transparency) {
                ANCModeIndicator(ancMode)
                AncModeSelector(
                    currentMode = ancMode,
                    enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
                    onModeSelected = { mode ->
                        scope.launch { manager.switchAncMode(mode) }
                    }
                )
                if (connectionState != BudsBluetoothManager.ConnectionState.CONNECTED) {
                    Text(
                        "Connect to change noise control.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    "This model has no noise cancellation or transparency mode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (!deviceInfo.name.isNullOrBlank() || deviceInfo.vendorId != null ||
        deviceInfo.productId != null || deviceInfo.firmware != null || wearing != null ||
        config.serialNumber != null || config.caseStatus != null
    ) {
        Card {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Device information", style = MaterialTheme.typography.titleMedium)
                deviceInfo.name?.takeIf { it.isNotBlank() }?.let {
                    Text("Name: $it", style = MaterialTheme.typography.bodySmall)
                }
                deviceInfo.firmware?.takeIf { it.isNotBlank() }?.let {
                    Text("Firmware: $it", style = MaterialTheme.typography.bodySmall)
                }
                deviceInfo.vendorId?.let {
                    Text("Vendor ID: $it", style = MaterialTheme.typography.bodySmall)
                }
                deviceInfo.productId?.let {
                    Text("Product ID: $it", style = MaterialTheme.typography.bodySmall)
                }
                wearing?.let {
                    Text(
                        "In ear: ${if (it) "Yes" else "No"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                config.serialNumber?.let {
                    Text("Serial: $it", style = MaterialTheme.typography.bodySmall)
                }
                config.caseStatus?.let { status ->
                    fun sideState(inCase: Boolean, worn: Boolean) = when {
                        inCase -> "In case"
                        worn -> "In ear"
                        else -> "—"
                    }
                    Text(
                        "Left earbud: ${sideState(status.leftInCase, status.leftWorn)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Right earbud: ${sideState(status.rightInCase, status.rightWorn)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    config.eqPreset?.let { preset ->
        EqualizerCard(
            eqPreset = preset,
            enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
            onPresetSelected = { selected ->
                scope.launch { manager.setEqPreset(selected) }
            },
            presets = profile.features.eqPresets
        )
    }

    if (profile.features.customEq) {
        config.customEqBands?.let { bands ->
            CustomEqCard(
                bands = bands,
                enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
                onApply = { updated ->
                    scope.launch { manager.setCustomEq(updated) }
                },
                onReset = {
                    scope.launch { manager.resetCustomEq() }
                }
            )
        }
    }

    config.gestures?.let { gestures ->
        GesturesCard(
            gestures = gestures,
            enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
            onGestureChanged = { type, leftSide, action ->
                scope.launch { manager.setGesture(type, leftSide, action) }
            }
        )
    }

    if (config.longPressCycleLeft != null && config.longPressCycleRight != null) {
        LongPressCycleCard(
            leftMask = config.longPressCycleLeft!!,
            rightMask = config.longPressCycleRight!!,
            enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
            onMaskChanged = { leftMask, rightMask ->
                scope.launch { manager.setLongPressCycle(leftMask, rightMask) }
            }
        )
    }

    NoiseStrengthCard(
        ancStrength = config.effectStrengthAnc,
        transparencyStrength = config.effectStrengthTransparency,
        enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
        onAncStrengthChanged = { strength ->
            scope.launch { manager.setEffectStrength(target = 1, strength = strength) }
        },
        onTransparencyStrengthChanged = { strength ->
            scope.launch { manager.setEffectStrength(target = 2, strength = strength) }
        }
    )

    DeviceTogglesCard(
        config = config,
        enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
        onDoubleConnectionChanged = { enabled ->
            scope.launch { manager.setDoubleConnection(enabled) }
        },
        onAutoAnswerChanged = { enabled ->
            scope.launch { manager.setAutoAnswer(enabled) }
        },
        onAdaptiveSoundChanged = { enabled ->
            scope.launch { manager.setAdaptiveSound(enabled) }
        },
        onAdaptiveAncChanged = { enabled ->
            scope.launch { manager.setAdaptiveAnc(enabled) }
        },
        onCustomizedAncChanged = { enabled ->
            scope.launch { manager.setCustomizedAnc(enabled) }
        },
        onEarDetectionChanged = { enabled ->
            scope.launch { manager.setEarDetection(enabled) }
        },
        onLowLatencyChanged = { enabled ->
            scope.launch { manager.setLowLatency(enabled) }
        }
    )

    if (profile.features.findEarbuds) {
        FindEarbudsCard(
            enabled = connectionState == BudsBluetoothManager.ConnectionState.CONNECTED,
            onRing = { side ->
                scope.launch { manager.findEarbuds(ringing = true, side = side) }
            },
            onStop = {
                scope.launch { manager.findEarbuds(ringing = false, side = XiaomiProtocol.FIND_BOTH) }
            }
        )
    }
}

@Composable
private fun StatusBadge(state: BudsBluetoothManager.ConnectionState) {
    val label: String
    val color: androidx.compose.ui.graphics.Color
    when (state) {
        BudsBluetoothManager.ConnectionState.DISCONNECTED -> {
            label = "Disconnected"
            color = MaterialTheme.colorScheme.onSurfaceVariant
        }
        BudsBluetoothManager.ConnectionState.CONNECTING -> {
            label = "Connecting"
            color = MaterialTheme.colorScheme.tertiary
        }
        BudsBluetoothManager.ConnectionState.AUTHENTICATING -> {
            label = "Authenticating"
            color = MaterialTheme.colorScheme.tertiary
        }
        BudsBluetoothManager.ConnectionState.CONNECTED -> {
            label = "Connected"
            color = MaterialTheme.colorScheme.secondary
        }
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

package io.github.vincesuck.xiaomicompanion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.vincesuck.xiaomicompanion.device.BudsConfig
import io.github.vincesuck.xiaomicompanion.device.EqPresets
import io.github.vincesuck.xiaomicompanion.device.GestureActions
import io.github.vincesuck.xiaomicompanion.device.GestureBindings
import io.github.vincesuck.xiaomicompanion.device.GestureType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerCard(
    eqPreset: Int,
    enabled: Boolean,
    onPresetSelected: (Int) -> Unit
) {
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Equalizer", style = MaterialTheme.typography.titleMedium)
            Text(
                "Current: ${EqPresets.label(eqPreset)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EqPresets.all.forEach { preset ->
                    FilterChip(
                        selected = eqPreset == preset.code,
                        onClick = { onPresetSelected(preset.code) },
                        enabled = enabled,
                        label = { Text(preset.label) }
                    )
                }
            }
            if (!enabled) {
                Text(
                    "Connect to change the equalizer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "Tap to change EQ preset",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun GesturesCard(
    gestures: GestureBindings,
    enabled: Boolean,
    onGestureChanged: (GestureType, Boolean, Int) -> Unit
) {
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Touch controls", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tap actions can be assigned separately for the left and right earbud.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GestureType.entries.forEach { type ->
                GestureRow(
                    type = type,
                    leftValue = gestures.left(type),
                    rightValue = gestures.right(type),
                    enabled = enabled,
                    onChange = { leftSide, action ->
                        onGestureChanged(type, leftSide, action)
                    }
                )
            }
            if (!enabled) {
                Text(
                    "Connect to change touch controls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GestureRow(
    type: GestureType,
    leftValue: Int,
    rightValue: Int,
    enabled: Boolean,
    onChange: (Boolean, Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(type.label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GestureActionPicker(
                sideLabel = "Left",
                value = leftValue,
                type = type,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onSelected = { onChange(true, it) }
            )
            GestureActionPicker(
                sideLabel = "Right",
                value = rightValue,
                type = type,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onSelected = { onChange(false, it) }
            )
        }
    }
}

@Composable
private fun GestureActionPicker(
    sideLabel: String,
    value: Int,
    type: GestureType,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            colors = ButtonDefaults.outlinedButtonColors(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "$sideLabel: ${GestureActions.label(value)}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            GestureActions.actionsFor(type).forEach { action ->
                DropdownMenuItem(
                    text = { Text(action.label) },
                    onClick = {
                        expanded = false
                        onSelected(action.code)
                    }
                )
            }
        }
    }
}

@Composable
fun DeviceTogglesCard(
    config: BudsConfig,
    enabled: Boolean,
    onDoubleConnectionChanged: (Boolean) -> Unit,
    onAutoAnswerChanged: (Boolean) -> Unit,
    onAdaptiveSoundChanged: (Boolean) -> Unit,
    onAdaptiveAncChanged: (Boolean) -> Unit,
    onCustomizedAncChanged: (Boolean) -> Unit,
    onEarDetectionChanged: (Boolean) -> Unit
) {
    val rows = buildList {
        config.doubleConnection?.let {
            add(ToggleRowData("Dual-device connection", "Stay connected to two devices", it, onDoubleConnectionChanged))
        }
        config.autoAnswer?.let {
            add(ToggleRowData("Auto answer calls", "Answer incoming calls automatically", it, onAutoAnswerChanged))
        }
        config.earDetection?.let {
            add(ToggleRowData("In-ear detection", "Pause and resume when an earbud is removed", it, onEarDetectionChanged))
        }
        config.adaptiveSound?.let {
            add(ToggleRowData("Adaptive sound", "Adjust sound to your surroundings", it, onAdaptiveSoundChanged))
        }
        config.adaptiveAnc?.let {
            add(ToggleRowData("Adaptive ANC", "Adjust noise cancellation automatically", it, onAdaptiveAncChanged))
        }
        config.customizedAnc?.let {
            add(ToggleRowData("Personalized ANC", "Use a personalized noise profile", it, onCustomizedAncChanged))
        }
    }
    if (rows.isEmpty()) return

    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Device settings", style = MaterialTheme.typography.titleMedium)
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.label, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            row.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = row.value,
                        onCheckedChange = row.onChanged,
                        enabled = enabled
                    )
                }
            }
        }
    }
}

private data class ToggleRowData(
    val label: String,
    val description: String,
    val value: Boolean,
    val onChanged: (Boolean) -> Unit
)

private val StrengthOptions = listOf(
    0 to "Balanced",
    1 to "Light",
    2 to "Deep",
    3 to "Adaptive"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoiseStrengthCard(
    ancStrength: Int?,
    transparencyStrength: Int?,
    enabled: Boolean,
    onAncStrengthChanged: (Int) -> Unit,
    onTransparencyStrengthChanged: (Int) -> Unit
) {
    if (ancStrength == null && transparencyStrength == null) return
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Noise control strength", style = MaterialTheme.typography.titleMedium)
            ancStrength?.let { current ->
                StrengthSelector(
                    title = "Active noise cancellation",
                    current = current,
                    enabled = enabled,
                    onSelected = onAncStrengthChanged
                )
            }
            transparencyStrength?.let { current ->
                StrengthSelector(
                    title = "Transparency",
                    current = current,
                    enabled = enabled,
                    onSelected = onTransparencyStrengthChanged
                )
            }
            if (!enabled) {
                Text(
                    "Connect to change noise control strength.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StrengthSelector(
    title: String,
    current: Int,
    enabled: Boolean,
    onSelected: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StrengthOptions.forEach { (value, label) ->
                FilterChip(
                    selected = current == value,
                    onClick = { onSelected(value) },
                    enabled = enabled,
                    label = { Text(label) }
                )
            }
        }
    }
}

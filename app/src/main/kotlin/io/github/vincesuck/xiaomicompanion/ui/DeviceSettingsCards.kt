package io.github.vincesuck.xiaomicompanion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.vincesuck.xiaomicompanion.device.BudsConfig
import io.github.vincesuck.xiaomicompanion.device.EqBand
import io.github.vincesuck.xiaomicompanion.device.EqPreset
import io.github.vincesuck.xiaomicompanion.device.EqPresets
import io.github.vincesuck.xiaomicompanion.device.GestureActions
import io.github.vincesuck.xiaomicompanion.device.GestureBindings
import io.github.vincesuck.xiaomicompanion.device.GestureType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerCard(
    eqPreset: Int,
    enabled: Boolean,
    onPresetSelected: (Int) -> Unit,
    presets: List<EqPreset> = EqPresets.standard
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
                "Current: ${presets.firstOrNull { it.code == eqPreset }?.label ?: EqPresets.label(eqPreset)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                presets.forEach { preset ->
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
    onEarDetectionChanged: (Boolean) -> Unit,
    onLowLatencyChanged: (Boolean) -> Unit = {}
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
        config.lowLatency?.let {
            add(ToggleRowData("Low latency (game mode)", "Reduce audio delay for gaming and video", it, onLowLatencyChanged))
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

@Composable
fun CustomEqCard(
    bands: List<EqBand>,
    enabled: Boolean,
    onApply: (List<EqBand>) -> Unit,
    onReset: () -> Unit
) {
    if (bands.isEmpty()) return
    var gains by remember(bands) { mutableStateOf(bands.map { it.gain }) }
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Custom equalizer", style = MaterialTheme.typography.titleMedium)
            bands.forEachIndexed { index, band ->
                val label = if (band.frequencyHz >= 1000) {
                    "${band.frequencyHz / 1000} kHz"
                } else if (band.frequencyHz > 0) {
                    "${band.frequencyHz} Hz"
                } else {
                    "Band ${index + 1}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(0.28f)
                    )
                    Slider(
                        value = gains.getOrElse(index) { 0 }.toFloat(),
                        onValueChange = { v ->
                            gains = gains.toMutableList().also { it[index] = v.toInt() }
                        },
                        valueRange = -12f..12f,
                        steps = 23,
                        enabled = enabled,
                        modifier = Modifier.weight(0.52f)
                    )
                    Text(
                        "${gains.getOrElse(index) { 0 }} dB",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(0.2f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onApply(bands.mapIndexed { i, band ->
                            band.copy(gain = gains.getOrElse(i) { band.gain })
                        })
                    },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) { Text("Apply") }
                OutlinedButton(
                    onClick = onReset,
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) { Text("Reset") }
            }
            if (!enabled) {
                Text(
                    "Connect to change the custom equalizer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun FindEarbudsCard(
    enabled: Boolean,
    onRing: (Int) -> Unit,
    onStop: () -> Unit
) {
    var ringingSide by remember { mutableStateOf<Int?>(null) }
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Find earbuds", style = MaterialTheme.typography.titleMedium)
            Text(
                "Rings the selected earbud(s). Take them out of your ears first — the sound is loud.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1 to "Left", 2 to "Right", 3 to "Both").forEach { (side, label) ->
                    OutlinedButton(
                        onClick = {
                            ringingSide = side
                            onRing(side)
                        },
                        enabled = enabled,
                        modifier = Modifier.weight(1f)
                    ) { Text(label, maxLines = 1) }
                }
            }
            if (ringingSide != null) {
                Button(
                    onClick = {
                        ringingSide = null
                        onStop()
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Stop ringing") }
            }
        }
    }
}

@Composable
fun LongPressCycleCard(
    leftMask: Int,
    rightMask: Int,
    enabled: Boolean,
    onMaskChanged: (leftMask: Int, rightMask: Int) -> Unit
) {
    var left by remember(leftMask) { mutableIntStateOf(leftMask and 0x07) }
    var right by remember(rightMask) { mutableIntStateOf(rightMask and 0x07) }
    val options = listOf(
        0x01 to "Off",
        0x02 to "ANC",
        0x04 to "Transparency"
    )
    Card {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Long-press noise cycle", style = MaterialTheme.typography.titleMedium)
            Text(
                "Modes a long press cycles through, per earbud.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listOf("Left" to true, "Right" to false).forEach { (label, isLeft) ->
                val mask = if (isLeft) left else right
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { (bit, name) ->
                            FilterChip(
                                selected = mask and bit != 0,
                                onClick = {
                                    val newMask = if (mask and bit != 0) mask and bit.inv() else mask or bit
                                    if (newMask == 0) return@FilterChip
                                    if (isLeft) left = newMask else right = newMask
                                    onMaskChanged(left, right)
                                },
                                enabled = enabled,
                                label = { Text(name) }
                            )
                        }
                    }
                }
            }
        }
    }
}

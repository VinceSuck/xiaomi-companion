package io.github.vincesuck.xiaomicompanion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.vincesuck.xiaomicompanion.device.AncMode

@Composable
fun AncModeSelector(
    currentMode: AncMode,
    enabled: Boolean,
    onModeSelected: (AncMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AncMode.entries.forEach { mode ->
            val selected = mode == currentMode
            FilledTonalButton(
                onClick = { onModeSelected(mode) },
                enabled = enabled,
                colors = if (selected) {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = mode.label, maxLines = 1)
            }
        }
    }
}

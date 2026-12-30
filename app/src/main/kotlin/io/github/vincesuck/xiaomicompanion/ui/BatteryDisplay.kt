package io.github.vincesuck.xiaomicompanion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vincesuck.xiaomicompanion.device.BatteryInfo

@Composable
fun BatteryDisplay(batteryInfo: BatteryInfo, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        BatteryCell("Left", batteryInfo.left, batteryInfo.leftCharging)
        BatteryCell("Right", batteryInfo.right, batteryInfo.rightCharging)
        BatteryCell("Case", batteryInfo.case, batteryInfo.caseCharging)
    }
}

@Composable
private fun BatteryCell(label: String, level: Int, charging: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = if (level > 0) "$level%" else "--",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (charging) "$label · charging" else label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

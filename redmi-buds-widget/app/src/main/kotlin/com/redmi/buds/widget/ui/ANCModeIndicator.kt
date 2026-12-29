package com.redmi.buds.widget.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.redmi.buds.widget.device.AncMode

@Composable
fun ANCModeIndicator(ancMode: com.redmi.buds.widget.device.AncMode) {
    Row(
        modifier = Modifier.padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Mode: ${ancMode.toString()}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Icon(
            painter = painterResource(
                when (ancMode) {
                    com.redmi.buds.widget.device.AncMode.OFF -> R.drawable.anc_off
                    com.redmi.buds.widget.device.AncMode.ANC -> R.drawable.anc_on
                    com.redmi.buds.widget.device.AncMode.TRANSPARENCY -> R.drawable.anc_transparency
                }
            ),
            contentDescription = when (ancMode) {
                com.redmi.buds.widget.device.AncMode.OFF -> "Off"
                com.redmi.buds.widget.device.AncMode.ANC -> "Active Noise Cancellation"
                com.redmi.buds.widget.device.AncMode.TRANSPARENCY -> "Transparency mode"
            },
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}

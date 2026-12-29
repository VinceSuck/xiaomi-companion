package com.redmi.buds.widget.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.basic.ansi
import androidx.compose.ui.text.layout.TextUnit

@Composable
fun BatteryDisplay(batteryInfo: com.redmi.buds.widget.device.BatteryInfo?) {
    val info = batteryInfo ?: com.redmi.buds.widget.device.BatteryInfo(0, 0, 0, false)
    
    val leftValid = info.left > 0
    val rightValid = info.right > 0
    val caseValid = info.case > 0
    
    Text(
        text = if (info.isValid) {
            if (caseValid) {
                "@{(${info.left}%/${info.right}%/${info.case}%)}"
            } else {
                "@{(${info.left}%/${info.right}%)}"
            }
        } else {
            "--%/--%/--%"
        },
        style = MaterialTheme.typography.subtitle1,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(4.dp)
    )
}

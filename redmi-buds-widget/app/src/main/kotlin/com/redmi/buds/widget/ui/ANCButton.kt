package com.redmi.buds.widget.ui

import androidx.compose.foundation.Button
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.redmi.buds.widget.bluetooth.BluetoothManager
import com.redmi.buds.widget.device.AncMode

@Composable
fun ANCButton() {
    val ancMode = BluetoothManager.getInstance()?.ancModeFlow?.value ?: com.redmi.buds.widget.device.AncMode.OFF
    var unit by remember { mutableStateOf(ancMode) }
    
    Button(
        onClick = {
            when (unit) {
                com.redmi.buds.widget.device.AncMode.OFF -> BluetoothManager.getInstance()?.switchAncMode(com.redmi.buds.widget.device.AncMode.ANC)
                com.redmi.buds.widget.device.AncMode.ANC -> BluetoothManager.getInstance()?.switchAncMode(com.redmi.buds.widget.device.AncMode.TRANSPARENCY)
                com.redmi.buds.widget.device.AncMode.TRANSPARENCY -> BluetoothManager.getInstance()?.switchAncMode(com.redmi.buds.widget.device.AncMode.OFF)
            }
            unit = BluetoothManager.getInstance()?.ancModeFlow?.value ?: com.redmi.buds.widget.device.AncMode.OFF
        },
        modifier = Modifier
            .size(40.dp)
            .background(
                when (unit) {
                    com.redmi.buds.widget.device.AncMode.OFF -> Color(0x442A2A2A)
                    com.redmi.buds.widget.device.AncMode.ANC -> Color(0x440066CC)
                    com.redmi.buds.widget.device.AncMode.TRANSPARENCY -> Color(0x44009933)
                }
            )
    ) {
        when (unit) {
            com.redmi.buds.widget.device.AncMode.OFF -> {
                Icon(
                    painter = painterResource(R.drawable.anc_off),
                    contentDescription = "Off",
                    tint = Color.White
                )
                Text(
                    text = "Off",
                    style = MaterialTheme.typography.caption,
                    color = Color.White,
                    modifier = Modifier.padding(Top.value = 4.dp)
                )
            }
            com.redmi.buds.widget.device.AncMode.ANC -> {
                Icon(
                    painter = painterResource(R.drawable.anc_on),
                    contentDescription = "ANC",
                    tint = Color.White
                )
                Text(
                    text = "ANC",
                    style = MaterialTheme.typography.caption,
                    color = Color.White,
                    modifier = Modifier.padding(Top.value = 4.dp)
                )
            }
            com.redmi.buds.widget.device.AncMode.TRANSPARENCY -> {
                Icon(
                    painter = painterResource(R.drawable.anc_transparency),
                    contentDescription = "Transparency",
                    tint = Color.White
                )
                Text(
                    text = "Trans",
                    style = MaterialTheme.typography.caption,
                    color = Color.White,
                    modifier = Modifier.padding(Top.value = 4.dp)
                )
            }
        }
    }
}

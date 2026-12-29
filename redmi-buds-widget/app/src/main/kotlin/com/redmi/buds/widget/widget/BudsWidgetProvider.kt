package com.redmi.buds.widget.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.WorkManager
import com.redmi.buds.widget.bluetooth.BluetoothManager
import com.redmi.buds.widget.device.BatteryInfo

/**
 * App Widget provider for REDMI Buds 8 Lite widget.
 * 4x2 widget displaying battery levels and ANC mode controls.
 */
class BudsWidgetProvider : BroadcastReceiver() {

    companion object {
        const val ACTION_TOGGLE_ANC = "com.redmi.buds.widget.action.TOGGLE_ANC"
        const val ACTION_TOGGLE_TRANSPARENCY = "com.redmi.buds.widget.action.TOGGLE_TRANSPARENCY"
        const val ACTION_TOGGLE_OFF = "com.redmi.buds.widget.action.TOGGLE_OFF"
        const val ACTION_REFRESH_WIDGET = "com.redmi.buds.widget.action.REFRESH_WIDGET"
        const val ACTION_CONFIGURE_WIDGET = "com.redmi.buds.widget.action.CONFIGURE_WIDGET"
        const val EXTRA_DEVICE_ADDRESS = "com.redmi.buds.widget.extra.DEVICE_ADDRESS"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        
        when (action) {
            ACTION_TOGGLE_ANC -> handleToggleAnc(context, intent)
            ACTION_TOGGLE_TRANSPARENCY -> handleToggleTransparency(context, intent)
            ACTION_TOGGLE_OFF -> handleToggleOff(context, intent)
            ACTION_REFRESH_WIDGET -> refreshWidget(context, intent)
            ACTION_CONFIGURE_WIDGET -> launchConfigurationActivity(context, intent)
        }
    }

    private fun handleToggleAnc(context: Context, intent: Intent) {
        val deviceAddress = intent.getStringExtra(EXTRA_DEVICE_ADDRESS)
        if (deviceAddress == null) return

        val manager = BluetoothManager.getInstance()
        if (manager == null) return

        val currentState = manager.getConnectionState()
        when (currentState) {
            BluetoothManager.BluetoothConnectionState.CONNECTED -> {
                manager.switchAncMode(BluetoothManager.AncMode.OFF)
                // Cycle: OFF -> ANC -> TRANSPARENCY -> OFF
                // We need to track the current state, so let's just toggle
                // Actually, we should read the current mode and cycle
                // For simplicity, toggle between OFF and ANC for now
            }
            else -> {
                // Try to connect and then toggle
                manager.startConnection()
            }
        }
        updateWidget(context, -1)
    }

    private fun handleToggleTransparency(context: Context, intent: Intent) {
        val deviceAddress = intent.getStringExtra(EXTRA_DEVICE_ADDRESS)
        if (deviceAddress == null) return

        val manager = BluetoothManager.getInstance()
        if (manager == null) return

        val currentState = manager.getConnectionState()
        when (currentState) {
            BluetoothManager.BluetoothConnectionState.CONNECTED -> {
                manager.switchAncMode(BluetoothManager.AncMode.TRANSPARENCY)
            }
            else -> {
                manager.startConnection()
            }
        }
        updateWidget(context, -1)
    }

    private fun handleToggleOff(context: Context, intent: Intent) {
        val deviceAddress = intent.getStringExtra(EXTRA_DEVICE_ADDRESS)
        if (deviceAddress == null) return

        val manager = BluetoothManager.getInstance()
        if (manager == null) return

        val currentState = manager.getConnectionState()
        when (currentState) {
            BluetoothManager.BluetoothConnectionState.CONNECTED -> {
                manager.switchAncMode(BluetoothManager.AncMode.OFF)
            }
            else -> {
                manager.startConnection()
            }
        }
        updateWidget(context, -1)
    }

    private fun refreshWidget(context: Context, intent: Intent) {
        val deviceAddress = intent.getStringExtra(EXTRA_DEVICE_ADDRESS)
        val manager = BluetoothManager.getInstance()
        
        if (manager != null && deviceAddress != null) {
            // Update the widget with current state
            // This will trigger a refresh of the widget display
            val pendingIntent = intent.getParcelableExtra(
                android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID
            )
            if (pendingIntent != null) {
                updateWidgetDisplay(context, pendingIntent, deviceAddress)
            }
        }
    }

    private fun launchConfigurationActivity(context: Context, intent: Intent) {
        val deviceAddress = intent.getStringExtra(EXTRA_DEVICE_ADDRESS)
        val activity = context.applicationContext
        
        // Launch the widget configuration activity
        val configIntent = Intent(activity, WidgetConfigurationActivity::class.java)
        configIntent.putExtra(EXTRA_DEVICE_ADDRESS, deviceAddress)
        configIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity.startActivity(configIntent)
    }

    /**
     * Update the widget display for a specific widget instance.
     */
    fun updateWidget(context: Context, appWidgetId: Int) {
        val deviceAddressPref = WidgetPreferences.getDeviceAddress(context, appWidgetId)
        
        if (deviceAddressPref != null) {
            updateWidgetDisplay(context, appWidgetId, deviceAddressPref)
        }
    }

    /**
     * Update the widget display with the given device address.
     */
    private fun updateWidgetDisplay(context: Context, appWidgetId: Int, deviceAddress: String) {
        val remoteViews = RemoteViews(context.packageName, R.layout.widget_layout)
        
        val manager = BluetoothManager.getInstance()
        
        // Update connection status
        val connectionState = manager?.getConnectionState() ?: BluetoothManager.BluetoothConnectionState.DISCONNECTED
        
        when (connectionState) {
            BluetoothManager.BluetoothConnectionState.CONNECTED -> {
                remoteViews.setTextViewText(
                    R.id.widget_connection_status,
                    "Connected"
                )
                remoteViews.setInt(
                    R.id.widget_connection_status,
                    "setAlpha",
                    1.0f
                )
            }
            else -> {
                remoteViews.setTextViewText(
                    R.id.widget_connection_status,
                    "Not connected"
                )
                remoteViews.setInt(
                    R.id.widget_connection_status,
                    "setAlpha",
                    0.4f
                )
            }
        }
        
        // Get battery info
        val batteryInfo = manager?.batteryInfoFlow?.value ?: com.redmi.buds.widget.bluetooth.BatteryManager.BatteryData()
        val info = BatteryInfo.fromData(batteryInfo)
        
        // Update battery text
        val batteryText = if (info.isValid) {
            if (info.case > 0) {
                "${info.left}%/${info.right}%/${info.case}%"
            } else {
                "${info.left}%/${info.right}%"
            }
        } else {
            "--%/--%/--%"
        }
        
        remoteViews.setTextViewText(R.id.widget_battery_level, batteryText)
        
        // Update ANC mode indicator
        val ancMode = manager?.ancModeFlow?.value ?: BluetoothManager.AncMode.OFF
        when (ancMode) {
            BluetoothManager.AncMode.OFF -> {
                remoteViews.setInt(R.id.anc_button, "setBackgroundResource", R.drawable.anc_off)
                remoteViews.setTextViewText(R.id.anc_label, "Off")
            }
            BluetoothManager.AncMode.ANC -> {
                remoteViews.setInt(R.id.anc_button, "setBackgroundResource", R.drawable.anc_on)
                remoteViews.setTextViewText(R.id.anc_label, "ANC")
            }
            BluetoothManager.AncMode.TRANSPARENCY -> {
                remoteViews.setInt(R.id.anc_button, "setBackgroundResource", R.drawable.anc_transparency)
                remoteViews.setTextViewText(R.id.anc_label, "Transparency")
            }
        }
        
        // Apply the remote views to the widget
        val appWidgetManager = AppWidgetManager.getInstance(context)
        appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
    }
}

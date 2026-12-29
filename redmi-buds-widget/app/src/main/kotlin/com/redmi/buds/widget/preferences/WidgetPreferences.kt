package com.redmi.buds.widget.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.redmi.buds.widget.bluetooth.BluetoothManager

object WidgetPreferences {

    private const val KEY_DEVICE_ADDRESS = "device_address_"

    fun getDeviceAddress(context: Context, appWidgetId: Int): String? {
        val prefs: SharedPreferences = getSharedPreferences(context, appWidgetId)
        return prefs.getString(KEY_DEVICE_ADDRESS + appWidgetId, null)
    }

    fun saveDeviceAddress(context: Context, appWidgetId: Int, address: String?) {
        val prefs: SharedPreferences = getSharedPreferences(context, appWidgetId)
        prefs.edit().putString(KEY_DEVICE_ADDRESS + appWidgetId, address).apply()
    }

    private fun getSharedPreferences(context: Context, appWidgetId: Int): SharedPreferences {
        return context.getSharedPreferences(
            "com.redmi.buds.widget.preferences.$appWidgetId",
            Context.MODE_PRIVATE
        )
    }
}

package io.github.vincesuck.xiaomicompanion.preferences

import android.content.Context
import androidx.core.content.edit

/**
 * Persistent widget and selected-device preferences.
 */
object WidgetPreferences {
    private const val PREFS_NAME = "xiaomi_companion_prefs"
    private const val KEY_SELECTED_DEVICE = "selected_device_address"
    private const val KEY_WIDGET_DEVICE_PREFIX = "widget_device_"

    fun getSelectedDeviceAddress(context: Context): String? =
        prefs(context).getString(KEY_SELECTED_DEVICE, null)

    fun setSelectedDeviceAddress(context: Context, address: String?) {
        prefs(context).edit { putString(KEY_SELECTED_DEVICE, address) }
    }

    fun getDeviceAddress(context: Context, appWidgetId: Int): String? =
        prefs(context).getString(KEY_WIDGET_DEVICE_PREFIX + appWidgetId, null)
            ?: getSelectedDeviceAddress(context)

    fun getOwnWidgetDeviceAddress(context: Context, appWidgetId: Int): String? =
        prefs(context).getString(KEY_WIDGET_DEVICE_PREFIX + appWidgetId, null)

    fun saveDeviceAddress(context: Context, appWidgetId: Int, address: String?) {
        prefs(context).edit { putString(KEY_WIDGET_DEVICE_PREFIX + appWidgetId, address) }
    }

    fun removeWidget(context: Context, appWidgetId: Int) {
        prefs(context).edit { remove(KEY_WIDGET_DEVICE_PREFIX + appWidgetId) }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

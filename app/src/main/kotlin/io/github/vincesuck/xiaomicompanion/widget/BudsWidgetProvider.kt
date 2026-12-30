package io.github.vincesuck.xiaomicompanion.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.RemoteViews
import io.github.vincesuck.xiaomicompanion.MainActivity
import io.github.vincesuck.xiaomicompanion.R
import io.github.vincesuck.xiaomicompanion.bluetooth.BudsBluetoothManager
import io.github.vincesuck.xiaomicompanion.device.AncMode
import io.github.vincesuck.xiaomicompanion.device.BatteryInfo
import io.github.vincesuck.xiaomicompanion.preferences.WidgetPreferences
import io.github.vincesuck.xiaomicompanion.service.BudsConnectionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home-screen widget showing connection state, battery levels and one-tap
 * ANC / Transparency / Off controls. Three layouts share the same view IDs
 * and are picked by current widget size: [R.layout.widget_layout] (4x2 and
 * wider), [R.layout.widget_layout_2x2] (square), and
 * [R.layout.widget_layout_2x1] (wide/short). Resizing re-renders through
 * [onAppWidgetOptionsChanged].
 */
class BudsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId -> updateWidget(context, appWidgetId) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetId -> WidgetPreferences.removeWidget(context, appWidgetId) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_SET_ANC,
            ACTION_SET_TRANSPARENCY,
            ACTION_SET_OFF,
            ACTION_REFRESH -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

                val pendingResult = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    val address = WidgetPreferences.getDeviceAddress(appContext, appWidgetId)
                    val manager = address?.let { BudsBluetoothManager.getOrCreate(appContext, it) }
                    val serviceStarted = address != null && BudsConnectionService.start(appContext, address)
                    try {
                        if (manager != null) {
                            handleAction(manager, intent.action)
                        }
                    } finally {
                        updateWidget(appContext, appWidgetId)
                        // When the background service is active it owns the
                        // connection. Otherwise release the exclusive control
                        // socket shortly after the tap so the Xiaomi Earbuds
                        // companion app can use it again.
                        if (!serviceStarted && !BudsConnectionService.isRunning) {
                            manager?.scheduleRelease(WIDGET_SOCKET_RELEASE_DELAY_MS) {
                                updateAllWidgets(appContext)
                            }
                        }
                        pendingResult.finish()
                    }
                }
            }
            else -> super.onReceive(context, intent)
        }
    }

    private suspend fun handleAction(manager: BudsBluetoothManager, action: String?) {
        if (!manager.isConnected) {
            if (!manager.connect()) return
        }

        when (action) {
            ACTION_SET_ANC -> manager.switchAncMode(AncMode.ANC)
            ACTION_SET_TRANSPARENCY -> manager.switchAncMode(AncMode.TRANSPARENCY)
            ACTION_SET_OFF -> manager.switchAncMode(AncMode.OFF)
            ACTION_REFRESH -> manager.refresh()
        }
    }

    companion object {
        private const val WIDGET_SOCKET_RELEASE_DELAY_MS = 2_500L

        const val ACTION_SET_ANC = "io.github.vincesuck.xiaomicompanion.action.SET_ANC"
        const val ACTION_SET_TRANSPARENCY = "io.github.vincesuck.xiaomicompanion.action.SET_TRANSPARENCY"
        const val ACTION_SET_OFF = "io.github.vincesuck.xiaomicompanion.action.SET_OFF"
        const val ACTION_REFRESH = "io.github.vincesuck.xiaomicompanion.action.REFRESH"

        private const val REQ_ANC = 1
        private const val REQ_TRANSPARENCY = 2
        private const val REQ_OFF = 3
        private const val REQ_REFRESH = 4
        private const val REQ_OPEN_APP = 5

        // One UI Home blurs the wallpaper behind the view with
        // @android:id/background and tints it with this semi-transparent color.
        // Keep the tint a light warm-neutral charcoal so it adopts the
        // wallpaper's hue and stays airy on both light and dark wallpapers.
        private val ONE_UI_GLASS_TINT = Color.argb(84, 52, 50, 47)

        /** Updates one widget instance. */
        fun updateWidget(context: Context, appWidgetId: Int) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            manager.updateAppWidget(appWidgetId, buildViews(appContext, appWidgetId))
        }

        /** Updates every instance of the widget. */
        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val appWidgetManager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, BudsWidgetProvider::class.java)
            appWidgetManager.getAppWidgetIds(component).forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, buildViews(appContext, appWidgetId))
            }
        }

        private fun widgetSizeDp(
            options: Bundle,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ): Pair<Int, Int> {
            fun optionSize(minKey: String, maxKey: String): Int {
                val min = options.getInt(minKey, 0)
                val max = options.getInt(maxKey, 0)
                return if (min > 0) min else max
            }
            var width = optionSize("appWidgetMinWidth", "appWidgetMaxWidth")
            var height = optionSize("appWidgetMinHeight", "appWidgetMaxHeight")
            if (width <= 0 || height <= 0) {
                val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
                if (width <= 0) width = info?.minWidth ?: 0
                if (height <= 0) height = info?.minHeight ?: 0
            }
            return width to height
        }

        private fun buildViews(context: Context, appWidgetId: Int): RemoteViews {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val (widthDp, heightDp) = widgetSizeDp(options, appWidgetManager, appWidgetId)
            val layoutRes = WidgetLayouts.forSize(widthDp, heightDp)
            val views = RemoteViews(context.packageName, layoutRes)
            if (options.getBoolean("semIsWallpaperBlurSupported", false)) {
                views.setInt(android.R.id.background, "setBackgroundColor", ONE_UI_GLASS_TINT)
            }
            val address = WidgetPreferences.getDeviceAddress(context, appWidgetId)
            val manager = BudsBluetoothManager.getInstance()?.takeIf { it.device.address == address }
            val connectionState = manager?.connectionState?.value
                ?: BudsBluetoothManager.ConnectionState.DISCONNECTED

            val statusText = when {
                address == null -> context.getString(R.string.widget_no_device)
                connectionState == BudsBluetoothManager.ConnectionState.CONNECTED ->
                    context.getString(R.string.widget_connected)
                connectionState == BudsBluetoothManager.ConnectionState.CONNECTING ->
                    context.getString(R.string.widget_connecting)
                connectionState == BudsBluetoothManager.ConnectionState.AUTHENTICATING ->
                    context.getString(R.string.widget_authenticating)
                else -> context.getString(R.string.widget_not_connected)
            }
            val subtitle = context.getString(R.string.widget_subtitle_format, statusText)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setFloat(
                R.id.widget_subtitle,
                "setAlpha",
                if (connectionState == BudsBluetoothManager.ConnectionState.CONNECTED) 1.0f else 0.6f
            )

            // 2x1 has no room for status text: a dot carries the state
            // (green connected, amber connecting/authenticating, grey
            // disconnected) and its content description keeps it legible
            // to accessibility services.
            if (layoutRes == R.layout.widget_layout_2x1) {
                val dotRes = when (connectionState) {
                    BudsBluetoothManager.ConnectionState.CONNECTED ->
                        R.drawable.widget_status_connected
                    BudsBluetoothManager.ConnectionState.CONNECTING,
                    BudsBluetoothManager.ConnectionState.AUTHENTICATING ->
                        R.drawable.widget_status_connecting
                    else -> R.drawable.widget_status_disconnected
                }
                views.setInt(R.id.widget_status_dot, "setBackgroundResource", dotRes)
                views.setContentDescription(R.id.widget_status_dot, statusText)
            }

            val battery = manager?.batteryInfo?.value ?: BatteryInfo()
            views.setTextViewText(R.id.widget_battery_level, battery.primaryText())
            views.setFloat(
                R.id.widget_battery_level,
                "setAlpha",
                if (battery.isValid) 1.0f else 0.5f
            )

            // Keep the last known active mode highlighted even after the widget
            // releases the control socket to coexist with the companion app.
            val mode = manager?.ancMode?.value
            setButtonState(views, R.id.anc_button, R.id.anc_label, mode == AncMode.ANC)
            setButtonState(
                views,
                R.id.transparency_button,
                R.id.transparency_label,
                mode == AncMode.TRANSPARENCY
            )
            setButtonState(views, R.id.off_button, R.id.off_label, mode == AncMode.OFF)

            val ancIntent = actionIntent(context, ACTION_SET_ANC, appWidgetId, REQ_ANC)
            val transparencyIntent =
                actionIntent(context, ACTION_SET_TRANSPARENCY, appWidgetId, REQ_TRANSPARENCY)
            val offIntent = actionIntent(context, ACTION_SET_OFF, appWidgetId, REQ_OFF)
            views.setOnClickPendingIntent(R.id.anc_button, ancIntent)
            views.setOnClickPendingIntent(R.id.anc_label, ancIntent)
            views.setOnClickPendingIntent(R.id.transparency_button, transparencyIntent)
            views.setOnClickPendingIntent(R.id.transparency_label, transparencyIntent)
            views.setOnClickPendingIntent(R.id.off_button, offIntent)
            views.setOnClickPendingIntent(R.id.off_label, offIntent)
            val appIntent = openAppIntent(context, appWidgetId)
            views.setOnClickPendingIntent(android.R.id.background, appIntent)
            views.setOnClickPendingIntent(R.id.widget_root, appIntent)
            views.setOnClickPendingIntent(R.id.widget_brand, appIntent)
            views.setOnClickPendingIntent(R.id.widget_earbuds, appIntent)
            views.setOnClickPendingIntent(R.id.widget_subtitle, appIntent)
            views.setOnClickPendingIntent(R.id.widget_battery_level, appIntent)
            return views
        }

        private fun setButtonState(
            views: RemoteViews,
            buttonId: Int,
            labelId: Int,
            active: Boolean
        ) {
            views.setInt(
                buttonId,
                "setBackgroundResource",
                if (active) R.drawable.widget_circle_active else R.drawable.widget_circle_inactive
            )
            views.setTextColor(labelId, if (active) 0xFFFFFFFF.toInt() else 0xD9FFFFFF.toInt())
        }

        private fun openAppIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                appWidgetId * 10 + REQ_OPEN_APP,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun actionIntent(
            context: Context,
            action: String,
            appWidgetId: Int,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, BudsWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

package io.github.vincesuck.xiaomicompanion.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.vincesuck.xiaomicompanion.R
import io.github.vincesuck.xiaomicompanion.MainActivity
import io.github.vincesuck.xiaomicompanion.bluetooth.BudsBluetoothManager
import io.github.vincesuck.xiaomicompanion.device.AncMode
import io.github.vincesuck.xiaomicompanion.device.BatteryInfo
import io.github.vincesuck.xiaomicompanion.preferences.WidgetPreferences
import io.github.vincesuck.xiaomicompanion.widget.BudsWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Keeps the REDMI Buds RFCOMM control session alive after the app is swiped
 * away from recents, with an ongoing notification showing whether the
 * service has an active earbuds connection.
 */
class BudsConnectionService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var manager: BudsBluetoothManager? = null
    private var observeJob: Job? = null
    private var connectionJob: Job? = null

    private data class Snapshot(
        val state: BudsBluetoothManager.ConnectionState,
        val battery: BatteryInfo,
        val ancMode: AncMode,
        val error: String?
    )

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        updateNotificationAndWidgets(
            Snapshot(
                state = BudsBluetoothManager.ConnectionState.DISCONNECTED,
                battery = BatteryInfo(),
                ancMode = AncMode.OFF,
                error = "Starting service…"
            )
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            manager?.releaseConnection()
            stopSelf()
            return START_NOT_STICKY
        }

        val address = intent?.getStringExtra(EXTRA_ADDRESS)
            ?: WidgetPreferences.getSelectedDeviceAddress(this)
            ?: manager?.device?.address

        if (address == null) {
            updateNotificationAndWidgets(
                Snapshot(
                    state = BudsBluetoothManager.ConnectionState.DISCONNECTED,
                    battery = BatteryInfo(),
                    ancMode = AncMode.OFF,
                    error = "No earbuds selected. Open the app to choose your device."
                )
            )
            return START_STICKY
        }

        if (manager?.device?.address != address) {
            observeJob?.cancel()
            connectionJob?.cancel()

            val newManager = BudsBluetoothManager.getOrCreate(this, address)
            manager = newManager
            if (newManager == null) {
                updateNotificationAndWidgets(
                    Snapshot(
                        state = BudsBluetoothManager.ConnectionState.DISCONNECTED,
                        battery = BatteryInfo(),
                        ancMode = AncMode.OFF,
                        error = "Bluetooth unavailable or permission missing."
                    )
                )
                return START_STICKY
            }

            observeJob = scope.launch {
                combine(
                    newManager.connectionState,
                    newManager.batteryInfo,
                    newManager.ancMode,
                    newManager.lastError
                ) { state, battery, mode, error ->
                    Snapshot(state, battery, mode, error)
                }.collect { snapshot ->
                    updateNotificationAndWidgets(snapshot)
                }
            }

            connectionJob = scope.launch {
                while (currentCoroutineContext().isActive) {
                    if (newManager.isConnected) {
                        delay(500)
                        continue
                    }
                    try {
                        newManager.connect()
                    } catch (e: Exception) {
                        Log.w(TAG, "Background connect failed", e)
                    }
                    if (!newManager.isConnected) {
                        delay(RECONNECT_DELAY_MS)
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        observeJob?.cancel()
        connectionJob?.cancel()
        // Keep cached battery/ANC state but free the exclusive control socket.
        manager?.releaseConnection()
        scope.cancel()
    }

    private fun updateNotificationAndWidgets(snapshot: Snapshot) {
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(snapshot),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                } else {
                    0
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to update foreground notification", e)
        }
        try {
            BudsWidgetProvider.updateAllWidgets(this)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to update widgets", e)
        }
    }

    private fun buildNotification(snapshot: Snapshot): Notification {
        val statusText = when (snapshot.state) {
            BudsBluetoothManager.ConnectionState.CONNECTED ->
                getString(R.string.service_status_connected)
            BudsBluetoothManager.ConnectionState.CONNECTING ->
                getString(R.string.service_status_connecting)
            BudsBluetoothManager.ConnectionState.AUTHENTICATING ->
                getString(R.string.service_status_authenticating)
            BudsBluetoothManager.ConnectionState.DISCONNECTED ->
                getString(R.string.service_status_disconnected)
        }

        val details = buildList {
            if (snapshot.state == BudsBluetoothManager.ConnectionState.CONNECTED) {
                add("Battery ${snapshot.battery.summary()}")
                add("Noise control ${snapshot.ancMode.label}")
            }
            snapshot.error?.takeIf { it.isNotBlank() }?.let(::add)
        }.joinToString(" • ")
        val expandedText = if (details.isEmpty()) statusText else "$statusText\n$details"

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BudsConnectionService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_anc)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText(statusText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.notification_disconnect), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        // minSdk is 26 (Android O), so notification channels always exist.
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.service_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.service_channel_description)
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "BudsConnectionService"
        private const val CHANNEL_ID = "buds_connection"
        private const val NOTIFICATION_ID = 1001
        private const val RECONNECT_DELAY_MS = 5_000L

        const val ACTION_STOP = "io.github.vincesuck.xiaomicompanion.action.STOP_SERVICE"
        const val EXTRA_ADDRESS = "extra_device_address"

        @Volatile
        var isRunning: Boolean = false
            private set

        /** Starts or refreshes the background service without throwing from background callers. */
        fun start(context: Context, address: String? = null): Boolean {
            val appContext = context.applicationContext
            val intent = Intent(appContext, BudsConnectionService::class.java).apply {
                if (!address.isNullOrBlank()) {
                    putExtra(EXTRA_ADDRESS, address)
                }
            }
            return try {
                ContextCompat.startForegroundService(appContext, intent)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Unable to start foreground service", e)
                false
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            appContext.stopService(Intent(appContext, BudsConnectionService::class.java))
        }
    }
}

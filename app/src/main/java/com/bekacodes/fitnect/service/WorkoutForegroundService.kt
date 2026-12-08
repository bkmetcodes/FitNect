package com.bekacodes.fitnect.service

import android.R
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log

class WorkoutForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                try {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to stop foreground notification", e)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_OR_UPDATE, null -> {
                val bpm = intent?.getIntExtra(EXTRA_BPM, 142) ?: 142
                val zone = intent?.getStringExtra(EXTRA_ZONE) ?: "Z3 · AEROBIC"
                val elapsed = intent?.getStringExtra(EXTRA_ELAPSED) ?: "24:18"
                val isPaused = intent?.getBooleanExtra(EXTRA_PAUSED, false) ?: false

                val notification = buildNotification(bpm, zone, elapsed, isPaused)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        startForeground(
                            NOTIFICATION_ID,
                            notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
                        )
                    } else {
                        startForeground(NOTIFICATION_ID, notification)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start foreground service", e)
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun buildNotification(
        bpm: Int,
        zone: String,
        elapsed: String,
        isPaused: Boolean,
    ): Notification {
        val statusText = if (isPaused) "Workout Paused" else "BLE GATT 0x180D Active"
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("FitNect · $bpm BPM ($zone)")
            .setContentText("$statusText · Elapsed $elapsed")
            .setSmallIcon(R.drawable.ic_menu_compass)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Active BLE Workout Tracking",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Persistent live heart-rate and workout telemetry notification"
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "WorkoutFGService"
        private const val CHANNEL_ID = "fitnect_workout_live"
        private const val NOTIFICATION_ID = 1809

        const val ACTION_START_OR_UPDATE = "com.fitnect.action.START_OR_UPDATE"
        const val ACTION_STOP = "com.fitnect.action.STOP"

        const val EXTRA_BPM = "extra_bpm"
        const val EXTRA_ZONE = "extra_zone"
        const val EXTRA_ELAPSED = "extra_elapsed"
        const val EXTRA_PAUSED = "extra_paused"

        fun syncNotification(
            context: Context,
            bpm: Int,
            zoneLabel: String,
            elapsed: String,
            isPaused: Boolean,
        ) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_BPM, bpm)
                putExtra(EXTRA_ZONE, zoneLabel)
                putExtra(EXTRA_ELAPSED, elapsed)
                putExtra(EXTRA_PAUSED, isPaused)
            }
            runCatching {
                context.startForegroundService(intent)
            }.onFailure { e ->
                Log.e(TAG, "Failed to startForegroundService", e)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.startService(intent)
            }.onFailure { e ->
                Log.e(TAG, "Failed to stop service", e)
            }
        }
    }
}

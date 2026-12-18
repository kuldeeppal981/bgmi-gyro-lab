package com.gyrokeeper

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

/** Foreground service that registers the motion sensors so they stay active. */
class HS : Service() {

    private val listener = Y5()

    private lateinit var sm: SensorManager

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val stop = intent?.getBooleanExtra(EXTRA_STOP, false) ?: false
        val start = intent?.getBooleanExtra(EXTRA_START, false) ?: false
        if (stop) {
            if (running) {
                running = false
                sm.unregisterListener(listener)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        } else if (start && !running) {
            running = true
            startedAt = android.os.SystemClock.elapsedRealtime()
            sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val types = intArrayOf(
                Sensor.TYPE_GYROSCOPE,
                Sensor.TYPE_GAME_ROTATION_VECTOR,
                Sensor.TYPE_ACCELEROMETER,
                Sensor.TYPE_GRAVITY,
            )
            for (t in types) sm.getDefaultSensor(t)?.let { sm.registerListener(listener, it, 0) }
            showNotification()
        }
        return START_STICKY
    }

    private fun showNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Gyro Keeper", NotificationManager.IMPORTANCE_MIN)
            )
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, FA::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getForegroundService(
            this, 1, Intent(this, HS::class.java).putExtra(EXTRA_STOP, true), PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, CHANNEL)
            .addAction(0, "Stop", stopIntent)
            .setContentTitle("Gyro Keeper")
            .setContentText("Gyro Keeper is on fire…")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    override fun onDestroy() {
        running = false
        if (::sm.isInitialized) sm.unregisterListener(listener)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_START = "start"
        const val EXTRA_STOP = "stop"
        private const val CHANNEL = "gyro_keeper"
        private const val NOTIF_ID = 101
        @Volatile var running = false
        @Volatile var startedAt = 0L
    }
}

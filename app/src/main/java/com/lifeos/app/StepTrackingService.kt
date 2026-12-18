package com.lifeos.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import java.time.LocalDate

class StepTrackingService : Service(), SensorEventListener {
    private lateinit var manager: SensorManager
    private var sensor: Sensor? = null
    private var baseline = -1f
    private var dayStart = 0f
    private val prefs by lazy { getSharedPreferences("lifeos_steps", Context.MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification: Notification = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(this, CHANNEL)
            .setContentTitle("LIFE OS activity tracking")
            .setContentText("Counting steps in the background. Tap the app to view your progress.")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true).build() else android.app.Notification.Builder(this)
            .setContentTitle("LIFE OS activity tracking").setSmallIcon(android.R.drawable.ic_menu_mylocation).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(31, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH) else startForeground(31, notification)
        manager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val total = event?.values?.firstOrNull() ?: return
        val today = LocalDate.now().toString()
        val savedDay = prefs.getString("day", "")
        if (savedDay != today) {
            prefs.edit().putString("day", today).putFloat("base", total).apply()
            dayStart = total
        } else dayStart = prefs.getFloat("base", total)
        if (baseline < 0f) baseline = total
        val count = (total - dayStart).toLong().coerceAtLeast(0)
        sendBroadcast(Intent(ACTION_STEPS).setPackage(packageName).putExtra("steps", count))
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { manager.unregisterListener(this); super.onDestroy() }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Activity tracking", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }
    companion object { const val ACTION_STEPS = "com.lifeos.app.STEPS"; private const val CHANNEL = "lifeos_tracking" }
}

```kotlin
package com.guardianeye.kids

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL

class GuardianMonitoringService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val dbUrl = "https://developer-ee19-default-rtdb.firebaseio.com"
    private val deviceId = "aarav_pixel_8"

    companion object {
        const val CHANNEL_ID = "guardian_eye_monitor_channel"
        const val NOTIFICATION_ID = 1001
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildPersistentNotification())
        startTelemetrySyncLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    private fun startTelemetrySyncLoop() {
        serviceScope.launch {
            while (isActive) {
                try {
                    val batteryPct = getBatteryPercentage()
                    syncToFirebase(batteryPct)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                delay(15_000L)
            }
        }
    }

    private fun getBatteryPercentage(): Int {
        val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    private fun syncToFirebase(battery: Int) {
        val endpoint = URL("$dbUrl/devices/$deviceId/telemetry.json")
        val conn = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val payload = """{"battery":$battery,"updatedAt":${System.currentTimeMillis()}}"""
        conn.outputStream.use { it.write(payload.toByteArray()) }
        conn.responseCode
        conn.disconnect()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Safety Monitoring Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps safety features synced with your parent's app."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildPersistentNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GuardianEye Kids Active")
            .setContentText("Device safety sync is running")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
```

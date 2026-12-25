```kotlin
package com.guardianeye.kids

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class GuardianNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val dbUrl = "https://developer-ee19-default-rtdb.firebaseio.com"
    private val deviceId = "aarav_pixel_8"

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val packageName = sbn.packageName ?: return
        if (packageName == applicationContext.packageName) return

        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        if (title.isBlank() && text.isBlank()) return

        sendNotificationToFirebase(packageName, title, text)
    }

    private fun sendNotificationToFirebase(pkg: String, title: String, text: String) {
        scope.launch {
            try {
                val url = URL("$dbUrl/devices/$deviceId/notifications.json")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                val json = JSONObject().apply {
                    put("app", pkg)
                    put("title", title)
                    put("message", text)
                    put("timestamp", System.currentTimeMillis())
                }
                conn.outputStream.use { it.write(json.toString().toByteArray()) }
                conn.responseCode
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
```

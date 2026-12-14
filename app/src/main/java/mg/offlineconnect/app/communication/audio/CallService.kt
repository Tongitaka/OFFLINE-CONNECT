package mg.offlineconnect.app.communication.audio

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat

/** Foreground service ho an'ny micro mandritra ny antso (Android 14+). */
class CallService : Service() {
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(NotificationChannel("call", "Antso", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "call")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Offline Connect")
            .setContentText("Antso mandeha...")
            .build()
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(7, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        else startForeground(7, n)
        return START_NOT_STICKY
    }

    companion object {
        fun start(c: Context) =
            runCatching { ContextCompat.startForegroundService(c, Intent(c, CallService::class.java)) }
        fun stop(c: Context) = runCatching { c.stopService(Intent(c, CallService::class.java)) }
    }
}

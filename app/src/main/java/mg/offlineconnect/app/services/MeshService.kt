package mg.offlineconnect.app.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import mg.offlineconnect.app.communication.Notifier

/** Foreground service: mitazona ny process mba tsy hatsahatra ny fikarohana rehefa ao ambadika ny app. */
class MeshService : Service() {
    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val n = Notifier.service(this)
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(8, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        else startForeground(8, n)
        return START_NOT_STICKY
    }

    companion object {
        fun start(c: Context) =
            runCatching { ContextCompat.startForegroundService(c, Intent(c, MeshService::class.java)) }
        fun stop(c: Context) = runCatching { c.stopService(Intent(c, MeshService::class.java)) }
    }
}

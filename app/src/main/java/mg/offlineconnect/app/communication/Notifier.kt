package mg.offlineconnect.app.communication

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import mg.offlineconnect.app.MainActivity

/** Notification: hafatra vaovao, fitaovana hita, ary fampandrenesana ny service ambadika. */
object Notifier {
    @Volatile var foreground = false
    private const val MSG = "msg"
    private const val FOUND = "found"
    const val SERVICE = "mesh"

    private fun nm(c: Context) = c.getSystemService(NotificationManager::class.java)

    private fun allowed(c: Context) = Build.VERSION.SDK_INT < 33 ||
        c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun open(c: Context) = PendingIntent.getActivity(
        c, 0,
        Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun channels(c: Context) {
        val m = nm(c)
        m.createNotificationChannel(NotificationChannel(MSG, "Hafatra", NotificationManager.IMPORTANCE_HIGH))
        m.createNotificationChannel(NotificationChannel(FOUND, "Fitaovana hita", NotificationManager.IMPORTANCE_LOW))
        m.createNotificationChannel(NotificationChannel(SERVICE, "Offline Connect miasa", NotificationManager.IMPORTANCE_LOW))
    }

    fun service(c: Context): Notification {
        channels(c)
        return Notification.Builder(c, SERVICE)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("Offline Connect")
            .setContentText("Mikaroka sy miandry hafatra")
            .setContentIntent(open(c)).setOngoing(true).build()
    }

    /** Tsy aseho ny votoatin'ny hafatra amin'ny efijery misokatra (version publique). */
    fun message(c: Context, title: String, text: String) {
        if (foreground || !allowed(c)) return
        channels(c)
        val public = Notification.Builder(c, MSG)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("Offline Connect").setContentText("Hafatra vaovao").build()
        val n = Notification.Builder(c, MSG)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title).setContentText(text.take(100))
            .setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(public)
            .setContentIntent(open(c)).setAutoCancel(true).build()
        nm(c).notify(title.hashCode(), n)
    }

    fun found(c: Context, name: String) {
        if (foreground || !allowed(c)) return
        channels(c)
        val n = Notification.Builder(c, FOUND)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("Fitaovana hita").setContentText(name)
            .setContentIntent(open(c)).setAutoCancel(true).build()
        nm(c).notify(("found" + name).hashCode(), n)
    }
}

package mg.offlineconnect.app.communication

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

object PowerInfo {
    private fun intent(c: Context): Intent? =
        c.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    fun level(c: Context): Int {
        val i = intent(c) ?: return -1
        val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        return if (l < 0 || s <= 0) -1 else l * 100 / s
    }

    fun charging(c: Context): Boolean {
        val st = intent(c)?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: return false
        return st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
    }

    /** Batterie < 15 % ary tsy mamoaka herinaratra. */
    fun low(c: Context): Boolean {
        val l = level(c)
        return l in 0..14 && !charging(c)
    }
}

package mg.offlineconnect.app

import android.Manifest.permission.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object Permissions {
    fun required(): Array<String> = buildList {
        val sdk = Build.VERSION.SDK_INT
        // Android 12 mitaky COARSE sy FINE miaraka
        if (sdk <= 32) { add(ACCESS_COARSE_LOCATION); add(ACCESS_FINE_LOCATION) }
        if (sdk >= 31) { add(BLUETOOTH_SCAN); add(BLUETOOTH_ADVERTISE); add(BLUETOOTH_CONNECT) }
        if (sdk >= 33) add(NEARBY_WIFI_DEVICES)
        add(RECORD_AUDIO)
    }.toTypedArray()

    fun missing(context: Context) = required().filter {
        context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
    }
}

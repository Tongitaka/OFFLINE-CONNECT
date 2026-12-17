package mg.offlineconnect.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import mg.offlineconnect.app.security.Crypto
import java.util.UUID

// Manome ny nodeId sy ny clé PUBLIQUE ihany, ho an'ny app BTA irery (tsy misy écran).
class IdentityActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (callingPackage == "mg.brieville.academy") {
            try {
                val prefs = getSharedPreferences("identity", MODE_PRIVATE)
                val nodeId = prefs.getString("nodeId", null)
                    ?: UUID.randomUUID().toString().also { prefs.edit().putString("nodeId", it).apply() }
                val crypto = Crypto(applicationContext)
                setResult(RESULT_OK, Intent()
                    .putExtra("nodeId", nodeId)
                    .putExtra("encKey", crypto.publicKey())
                    .putExtra("sigKey", crypto.signKey()))
            } catch (e: Exception) {
                setResult(RESULT_CANCELED)
            }
        }
        finish()
    }
}

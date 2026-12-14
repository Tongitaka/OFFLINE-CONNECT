package mg.offlineconnect.app.security

import android.content.Context
import android.util.Base64
import com.google.crypto.tink.*
import com.google.crypto.tink.hybrid.HybridConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager

// Tink (ECIES P-256 + AES-GCM). Ny clé privée dia arovan'ny Android Keystore.
class Crypto(context: Context) {
    private val own: KeysetHandle

    init {
        HybridConfig.register()
        own = AndroidKeysetManager.Builder()
            .withSharedPref(context, "keyset", "crypto")
            .withKeyTemplate(KeyTemplates.get("ECIES_P256_HKDF_HMAC_SHA256_AES128_GCM"))
            .withMasterKeyUri("android-keystore://offline_connect_master")
            .build().keysetHandle
    }

    fun publicKey(): String =
        b64(TinkProtoKeysetFormat.serializeKeysetWithoutSecret(own.publicKeysetHandle))

    fun encrypt(peerKey: String, text: String, context: String): String {
        val handle = TinkProtoKeysetFormat.parseKeysetWithoutSecret(bytes(peerKey))
        return b64(handle.getPrimitive(HybridEncrypt::class.java)
            .encrypt(text.toByteArray(), context.toByteArray()))
    }

    fun decrypt(data: String, context: String): String =
        String(own.getPrimitive(HybridDecrypt::class.java).decrypt(bytes(data), context.toByteArray()))

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun bytes(s: String) = Base64.decode(s, Base64.NO_WRAP)
}

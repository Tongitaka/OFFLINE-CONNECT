package mg.offlineconnect.app.security

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Chiffrement des paquets audio/vidéo (AES-256-GCM) avec une clé de session par appel.
 * Format: [type 1 octet, authentifié (AAD)][nonce 12][chiffré + tag 16]
 */
object MediaCipher {
    private val rnd = SecureRandom()
    private const val NONCE = 12
    private const val TAG_BITS = 128

    fun newKey(): ByteArray = ByteArray(32).also { rnd.nextBytes(it) }

    fun seal(key: ByteArray, pkt: ByteArray): ByteArray {
        val nonce = ByteArray(NONCE).also { rnd.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        c.updateAAD(pkt, 0, 1)
        val ct = c.doFinal(pkt, 1, pkt.size - 1)
        val out = ByteArray(1 + NONCE + ct.size)
        out[0] = pkt[0]
        System.arraycopy(nonce, 0, out, 1, NONCE)
        System.arraycopy(ct, 0, out, 1 + NONCE, ct.size)
        return out
    }

    /** Miverina ny packet tsotra [type][...] na null raha diso ny sonia/clé. */
    fun open(key: ByteArray, pkt: ByteArray): ByteArray? {
        if (pkt.size < 1 + NONCE + 16) return null
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BITS, pkt, 1, NONCE))
            c.updateAAD(pkt, 0, 1)
            val pt = c.doFinal(pkt, 1 + NONCE, pkt.size - 1 - NONCE)
            val out = ByteArray(1 + pt.size)
            out[0] = pkt[0]
            System.arraycopy(pt, 0, out, 1, pt.size)
            out
        } catch (_: Exception) {
            null
        }
    }
}

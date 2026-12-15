package mg.offlineconnect.app.communication.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue

/**
 * Antso vondrona (topologie kintana): ny host no mifandray amin'ny mpandray tsirairay.
 * Isaky ny 40 ms: mamory ny feon'ny rehetra ary mandefa amin'ny mpandray tsirairay
 * ny fangaro ankoatry ny feony manokana (tsy mandre ny feony ny olona).
 */
class GroupMixer {
    private val queues = ConcurrentHashMap<String, LinkedBlockingQueue<ByteArray>>()
    @Volatile private var hostMic: ByteArray? = null
    @Volatile private var running = false
    private var thread: Thread? = null

    fun add(ep: String) { queues[ep] = LinkedBlockingQueue() }
    fun remove(ep: String) { queues.remove(ep) }
    fun count() = queues.size

    fun onMember(ep: String, pkt: ByteArray) {
        val q = queues[ep] ?: return
        if (q.size >= 3) q.clear()
        q.offer(pkt)
    }

    fun onHostMic(pkt: ByteArray) { hostMic = pkt }

    @Synchronized
    fun start(sendTo: (String, ByteArray) -> Unit, playLocal: (ByteArray) -> Unit) {
        stop()
        running = true
        thread = Thread({
            val len = AudioCall.FRAME * AudioCall.FRAMES_PER_PACKET / 2   // samples isaky packet
            var next = System.currentTimeMillis()
            while (running) {
                next += 40
                try {
                    mixOnce(len, sendTo, playLocal)
                } catch (_: Exception) { }
                val wait = next - System.currentTimeMillis()
                if (wait > 0) {
                    try { Thread.sleep(wait) } catch (_: InterruptedException) { break }
                } else next = System.currentTimeMillis()
            }
        }, "group-mixer").also { it.start() }
    }

    @Synchronized
    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
        queues.clear()
        hostMic = null
    }

    private fun decode(pkt: ByteArray, len: Int): ShortArray {
        val out = ShortArray(len)
        val n = minOf(len, (pkt.size - 1) / 2)
        ByteBuffer.wrap(pkt, 1, n * 2).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(out, 0, n)
        return out
    }

    private fun encode(mix: IntArray, sub: ShortArray?): ByteArray? {
        val pkt = ByteArray(mix.size * 2 + 1)
        pkt[0] = AudioCall.MAGIC
        val bb = ByteBuffer.wrap(pkt, 1, mix.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        var peak = 0
        for (i in mix.indices) {
            var v = mix[i] - (sub?.get(i)?.toInt() ?: 0)
            if (v > 32767) v = 32767 else if (v < -32768) v = -32768
            if (kotlin.math.abs(v) > peak) peak = kotlin.math.abs(v)
            bb.putShort(v.toShort())
        }
        return if (peak < 40) null else pkt   // tsy mandefa rehefa mangina ny rehetra
    }

    private fun mixOnce(len: Int, sendTo: (String, ByteArray) -> Unit, playLocal: (ByteArray) -> Unit) {
        val frames = HashMap<String, ShortArray>()
        for ((ep, q) in queues) q.poll()?.let { frames[ep] = decode(it, len) }
        val mic = hostMic?.also { hostMic = null }?.let { decode(it, len) }
        val all = IntArray(len)
        mic?.let { m -> for (i in 0 until len) all[i] += m[i] }
        for (f in frames.values) for (i in 0 until len) all[i] += f[i]
        // ho an'ny host: ny mpandray ihany (tsy ao ny micro-ny)
        encode(all, mic)?.let(playLocal)
        for (ep in queues.keys) encode(all, frames[ep])?.let { sendTo(ep, it) }
    }
}

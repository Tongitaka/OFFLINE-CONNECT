package mg.offlineconnect.app.network.discovery

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Diagnostic réseau (Cahier §4.10): statistiques en mémoire, thread-safe.
 * Tsy state Compose: ny efijery no mamaky isaky ny 1 s.
 */
class NetDiag {
    class LinkStat(val name: String, val since: Long) {
        @Volatile var rtt = -1
        @Volatile var last = since
        val tx = AtomicLong()
        val rx = AtomicLong()
    }

    val links = ConcurrentHashMap<String, LinkStat>()
    val sent = AtomicInteger()
    val received = AtomicInteger()
    val forwarded = AtomicInteger()
    val rejected = AtomicInteger()
    val interruptions = AtomicInteger()

    private val log = java.util.ArrayDeque<String>()
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Synchronized fun log(text: String) {
        log.addFirst(fmt.format(Date()) + "  " + text)
        while (log.size > 60) log.removeLast()
    }

    @Synchronized fun events(): List<String> = log.toList()

    fun up(id: String, name: String) {
        links[id] = LinkStat(name, System.currentTimeMillis())
        log("Mifandray: $name")
    }

    fun down(id: String, name: String) {
        if (links.remove(id) != null) {
            interruptions.incrementAndGet()
            log("Tapaka: $name")
        }
    }

    fun tx(id: String, n: Int) { links[id]?.tx?.addAndGet(n.toLong()) }

    fun rx(id: String, n: Int) {
        links[id]?.let { it.rx.addAndGet(n.toLong()); it.last = System.currentTimeMillis() }
    }

    fun rtt(id: String, ms: Int) { links[id]?.rtt = ms }

    fun reject(text: String) { rejected.incrementAndGet(); log(text) }

    @Synchronized fun reset() {
        log.clear()
        sent.set(0); received.set(0); forwarded.set(0); rejected.set(0); interruptions.set(0)
        links.values.forEach { it.tx.set(0); it.rx.set(0) }
    }
}

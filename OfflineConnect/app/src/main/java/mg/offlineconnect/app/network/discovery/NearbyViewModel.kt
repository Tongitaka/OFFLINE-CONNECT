package mg.offlineconnect.app.network.discovery

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import java.util.UUID

enum class Link { FOUND, REQUESTING, PENDING, CONNECTED }

data class Peer(
    val endpointId: String, val nodeId: String, val name: String, val relay: Boolean,
    val link: Link = Link.FOUND, val code: String = "", val accepted: Boolean = false
)

class NearbyViewModel(app: Application) : AndroidViewModel(app) {
    private val client = Nearby.getConnectionsClient(app)
    private val prefs = app.getSharedPreferences("identity", 0)
    private val serviceId = "mg.offlineconnect.app"

    val nodeId: String = prefs.getString("nodeId", null)
        ?: UUID.randomUUID().toString().also { prefs.edit().putString("nodeId", it).apply() }
    var name by mutableStateOf(prefs.getString("name", "") ?: ""); private set
    var visible by mutableStateOf(prefs.getBoolean("visible", true)); private set
    var relay by mutableStateOf(prefs.getBoolean("relay", false)); private set
    var running by mutableStateOf(false); private set
    var error by mutableStateOf(""); private set
    var blocked by mutableStateOf(prefs.getStringSet("blocked", emptySet())!!.toSet()); private set
    val peers = mutableStateMapOf<String, Peer>()

    private fun announce() = "$nodeId|${if (relay) 1 else 0}|${name.ifBlank { "Anonyme" }}"

    private fun parse(id: String, info: String): Peer? {
        val p = info.split("|", limit = 3)
        return if (p.size == 3) Peer(id, p[0], p[2].take(30), p[1] == "1") else null
    }

    fun rename(value: String) {
        name = value.replace("|", "").take(30)
        prefs.edit().putString("name", name).apply()
    }

    fun changeVisible(value: Boolean) {
        visible = value
        prefs.edit().putBoolean("visible", value).apply()
        if (running) advertise()
    }

    fun changeRelay(value: Boolean) {
        relay = value
        prefs.edit().putBoolean("relay", value).apply()
        if (running) advertise()
    }

    private fun advertise() {
        client.stopAdvertising()
        if (!visible) return
        client.startAdvertising(announce(), serviceId, lifecycle,
            AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
            .addOnFailureListener { error = "Advertising: ${it.message}" }
    }

    fun start() {
        error = ""
        running = true
        advertise()
        client.startDiscovery(serviceId, discovery,
            DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
            .addOnFailureListener { error = "Discovery: ${it.message}"; running = false }
    }

    fun stop() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        peers.clear()
        running = false
    }

    private fun update(id: String, change: (Peer) -> Peer) {
        peers[id]?.let { peers[id] = change(it) }
    }

    fun connect(id: String) {
        update(id) { it.copy(link = Link.REQUESTING) }
        client.requestConnection(announce(), id, lifecycle).addOnFailureListener { e ->
            error = "Connexion: ${e.message}"
            update(id) { it.copy(link = Link.FOUND) }
        }
    }

    fun accept(id: String) {
        update(id) { it.copy(accepted = true) }
        client.acceptConnection(id, payloads).addOnFailureListener { error = "Accept: ${it.message}" }
    }

    fun reject(id: String) {
        client.rejectConnection(id)
        update(id) { it.copy(link = Link.FOUND) }
    }

    fun disconnect(id: String) {
        client.disconnectFromEndpoint(id)
        update(id) { it.copy(link = Link.FOUND) }
    }

    fun block(peer: Peer) {
        if (peer.link == Link.PENDING) client.rejectConnection(peer.endpointId)
        else client.disconnectFromEndpoint(peer.endpointId)
        saveBlocked(blocked + peer.nodeId)
        peers.remove(peer.endpointId)
    }

    fun unblockAll() {
        saveBlocked(emptySet())
        if (running) { stop(); start() }
    }

    private fun saveBlocked(set: Set<String>) {
        blocked = set
        prefs.edit().putStringSet("blocked", set).apply()
    }

    private val discovery = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(id: String, info: DiscoveredEndpointInfo) {
            val peer = parse(id, info.endpointName) ?: return
            if (peer.nodeId !in blocked && id !in peers) peers[id] = peer
        }
        override fun onEndpointLost(id: String) {
            if (peers[id]?.link == Link.FOUND) peers.remove(id)
        }
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(id: String, info: ConnectionInfo) {
            val peer = parse(id, info.endpointName)
            if (peer == null || peer.nodeId in blocked) { client.rejectConnection(id); return }
            // Tsy misy acceptation automatique: samy manamarina ny code ny roa tonta
            peers[id] = peer.copy(link = Link.PENDING, code = info.authenticationDigits)
        }
        override fun onConnectionResult(id: String, result: ConnectionResolution) {
            val ok = result.status.isSuccess
            update(id) { it.copy(link = if (ok) Link.CONNECTED else Link.FOUND, accepted = false) }
        }
        override fun onDisconnected(id: String) { peers.remove(id) }
    }

    // V2: eto no handraisana ny hafatra
    private val payloads = object : PayloadCallback() {
        override fun onPayloadReceived(id: String, payload: Payload) {}
        override fun onPayloadTransferUpdate(id: String, update: PayloadTransferUpdate) {}
    }

    override fun onCleared() = stop()
}

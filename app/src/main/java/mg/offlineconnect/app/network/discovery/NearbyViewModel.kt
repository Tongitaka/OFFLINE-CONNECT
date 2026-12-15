package mg.offlineconnect.app.network.discovery

import android.app.Application
import mg.offlineconnect.app.communication.Notifier
import mg.offlineconnect.app.services.MeshService
import android.content.Context
import android.util.Base64
import mg.offlineconnect.app.security.MediaCipher
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.lifecycle.LifecycleOwner
import mg.offlineconnect.app.communication.video.VideoCall
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import mg.offlineconnect.app.data.*
import mg.offlineconnect.app.communication.audio.AudioCall
import mg.offlineconnect.app.communication.audio.GroupMixer
import java.util.concurrent.atomic.AtomicLong
import mg.offlineconnect.app.communication.audio.CallService
import mg.offlineconnect.app.security.Crypto

enum class Link { FOUND, REQUESTING, PENDING, CONNECTED }
enum class CallState { IDLE, OUTGOING, INCOMING, ACTIVE }

data class Peer(
    val endpointId: String, val nodeId: String, val name: String, val relay: Boolean,
    val link: Link = Link.FOUND, val code: String = "", val accepted: Boolean = false,
    val priv: Boolean = false, val asked: Boolean = false, val wants: Boolean = false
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
    // V10: diagnostic réseau
    val diag = NetDiag()
    var showDiag by mutableStateOf(false); private set
    fun openDiag(value: Boolean) { showDiag = value }
    fun diagPending(): Int = store.waiting().size
    private val pingTick = object : Runnable {
        override fun run() {
            if (!running) return
            val ts = System.currentTimeMillis()
            peers.values.filter { it.link == Link.CONNECTED }.forEach {
                post(it.endpointId, JSONObject().put("t", "ping").put("ts", ts))
            }
            handler.postDelayed(this, 15_000)
        }
    }

    private fun announce(mode: String = "P") = "$nodeId|${if (relay) 1 else 0}|${name.ifBlank { "Anonyme" }}|$mode"

    private fun parse(id: String, info: String): Peer? {
        val p = info.split("|")
        return if (p.size == 4) Peer(id, p[0], p[2].take(30), p[1] == "1") else null
    }

    private val store = ChatStore(app)
    private val crypto = Crypto(app)
    private val retries = mutableMapOf<String, Int>()
    private val auto = mutableSetOf<String>() // lien Relay ihany
    var chat by mutableStateOf<String?>(null); private set
    var messages by mutableStateOf(listOf<Message>()); private set
    var contacts by mutableStateOf(store.contacts()); private set
    var groups by mutableStateOf(store.groups()); private set
    private val gpending = HashMap<String, Pair<String, String>>()   // packet id -> (msg id, conversation)

    fun chatTitle(key: String): String =
        if (key.startsWith("g:")) groups.firstOrNull { it.id == key.removePrefix("g:") }?.name ?: "Vondrona"
        else contacts[key] ?: key.take(8)

    fun groupMemberIds(key: String): List<String> =
        groups.firstOrNull { it.id == key.removePrefix("g:") }?.members ?: emptyList()

    /** Contacts izay manana fanalahidy (azo ampiana ao anaty vondrona). */
    fun groupChatCandidates(): Map<String, String> = contacts.filter { store.keys(it.key) != null }

    fun createGroup(name: String, members: List<String>) {
        val clean = name.replace("|", "").trim().take(40)
        if (clean.isEmpty() || members.size < 2) return
        val g = Group(UUID.randomUUID().toString(), clean, (members + nodeId).distinct(), nodeId, 1)
        store.saveGroup(g)
        groups = store.groups()
        sendCtl(g, g.members)
        openChat("g:" + g.id)
    }

    fun isGroupOwner(key: String) =
        groups.firstOrNull { it.id == key.removePrefix("g:") }?.owner == nodeId

    /** Fampandrenesana fiovan'ny vondrona (voasonia, voasoratra ho an'ny mpikambana tsirairay, mandalo ny Relay). */
    private fun sendCtl(g: Group, to: List<String>) {
        val plain = JSONObject().put("g", g.id).put("n", g.name).put("m", JSONArray(g.members))
            .put("o", g.owner).put("r", g.rev).toString()
        for (m in to.distinct()) {
            if (m == nodeId) continue
            val enc = store.keys(m)?.first ?: continue
            val pktId = "ctl-${g.id.take(8)}-${g.rev}-${m.take(8)}"
            emit(pktId, "gctl", m, crypto.encrypt(enc, plain, "$nodeId|$m|$pktId"))
        }
    }

    fun addMember(key: String, node: String) {
        val g = groups.firstOrNull { it.id == key.removePrefix("g:") } ?: return
        if (g.owner != nodeId || node in g.members || store.keys(node) == null) return
        val n = g.copy(members = g.members + node, rev = g.rev + 1)
        store.updateGroup(n); groups = store.groups(); sendCtl(n, n.members)
    }

    fun removeMember(key: String, node: String) {
        val g = groups.firstOrNull { it.id == key.removePrefix("g:") } ?: return
        if (g.owner != nodeId || node == nodeId || node !in g.members || g.members.size <= 2) return
        val n = g.copy(members = g.members - node, rev = g.rev + 1)
        store.updateGroup(n); groups = store.groups(); sendCtl(n, n.members + node)
    }

    fun deleteGroup(key: String) {
        store.deleteGroup(key.removePrefix("g:"))
        groups = store.groups()
        openChat(null)
    }

    private fun sendGroup(key: String, text: String) {
        val g = groups.firstOrNull { it.id == key.removePrefix("g:") } ?: return
        val body = text.take(2000)
        val mid = UUID.randomUUID().toString()
        store.add(Message(mid, key, true, body, 0, nodeId))
        val plain = JSONObject().put("g", g.id).put("n", g.name).put("m", JSONArray(g.members))
            .put("o", g.owner).put("r", g.rev).put("i", mid).put("x", body).toString()
        var skipped = 0
        for (m in g.members) {
            if (m == nodeId) continue
            val enc = store.keys(m)?.first
            if (enc == null) { skipped++; continue }
            val pktId = "$mid-${m.take(8)}"
            gpending[pktId] = mid to key
            emit(pktId, "gmsg", m, crypto.encrypt(enc, plain, "$nodeId|$m|$pktId"))
        }
        if (skipped > 0) error = "Tsy nahazo ny hafatra: $skipped (tsy mbola nifanakalo fanalahidy)"
        refresh()
    }

    // V11: efijery vaovao: tsy novakiana, hafatra farany, fangatahana
    var inboxTick by mutableStateOf(0); private set
    private val readPrefs = app.getSharedPreferences("read", 0)
    fun lastMessage(key: String) = store.last(key)
    fun unread(key: String): Int = store.unread(key, readPrefs.getLong(key, 0L))
    fun requests(): List<Peer> = peers.values.filter {
        (it.link == Link.PENDING && !it.accepted) || (it.link == Link.CONNECTED && it.wants && !it.priv)
    }

    fun openChat(peer: String?) {
        val now = System.currentTimeMillis()
        chat?.let { readPrefs.edit().putLong(it, now).apply() }   // nodina ny chat teo aloha
        peer?.let { readPrefs.edit().putLong(it, now).apply() }
        chat = peer; refresh()
    }
    private fun refresh() {
        messages = chat?.let { store.messages(it) } ?: emptyList()
        chat?.let { readPrefs.edit().putLong(it, System.currentTimeMillis()).apply() }   // efa novakiana ny hafatra vaovao rehefa misokatra ny chat
        inboxTick++
    }

    private fun endpointOf(peer: String) =
        peers.values.firstOrNull { it.nodeId == peer && it.link == Link.CONNECTED }?.endpointId

    fun ready(peer: String) = peers.values.any {
        it.link == Link.CONNECTED && ((it.priv && it.nodeId == peer) || (relay && it.relay))
    }

    // ---------- V4: ANTSO AUDIO (mivantana, chat privé nekena ihany) ----------
    var callState by mutableStateOf(CallState.IDLE); private set
    var callPeer by mutableStateOf<String?>(null); private set
    var muted by mutableStateOf(false); private set
    var speaker by mutableStateOf(false); private set
    // V5: vidéo
    var callVideo by mutableStateOf(false); private set
    var camOn by mutableStateOf(false); private set
    var remoteCam by mutableStateOf(false); private set
    var frontCam by mutableStateOf(true); private set
    var remoteFrame by mutableStateOf<Bitmap?>(null); private set
    private val video = VideoCall()
    @Volatile private var callKey: ByteArray? = null
    var secure by mutableStateOf(false); private set
    // V6: antso vondrona (host mifangaro)
    var groupHost by mutableStateOf(false); private set
    var callGroup by mutableStateOf(false); private set
    val groupMembers = mutableStateListOf<String>()
    private val invited = mutableSetOf<String>()
    private val mixer = GroupMixer()
    // V6: diagnostic
    var kbpsUp by mutableStateOf(0); private set
    var kbpsDown by mutableStateOf(0); private set
    private val tx = AtomicLong(0)
    private val rx = AtomicLong(0)
    private val statsTick = object : Runnable {
        override fun run() {
            kbpsUp = (tx.getAndSet(0) / 1024).toInt()
            kbpsDown = (rx.getAndSet(0) / 1024).toInt()
            if (callState == CallState.ACTIVE) handler.postDelayed(this, 1000)
        }
    }
    private fun startStats() {
        tx.set(0); rx.set(0)
        handler.removeCallbacks(statsTick)
        handler.postDelayed(statsTick, 1000)
    }
    // Tsy mandefa mihitsy raha tsy misy clé: tsy misy audio/vidéo tsy voasoratra
    private fun sendRaw(ep: String, pkt: ByteArray) {
        val k = callKey ?: return
        val sealed = MediaCipher.seal(k, pkt)
        diag.tx(ep, sealed.size)
        tx.addAndGet(sealed.size.toLong())
        client.sendPayload(ep, Payload.fromBytes(sealed))
    }

    // Sonia ny invite: miaro amin'ny invite sandoka (voafatotra amin'ny fanalahidy voatahiry)
    private fun inviteData(from: String, to: String, k: String, v: Boolean, g: Boolean) =
        "invite|$from|$to|$k|$v|$g"

    private fun wrapKey(peerNode: String, key: ByteArray): String? {
        val enc = store.keys(peerNode)?.first ?: return null
        return runCatching {
            crypto.encrypt(enc, Base64.encodeToString(key, Base64.NO_WRAP), "$nodeId|$peerNode|call")
        }.getOrNull()
    }

    fun groupCandidates() = peers.values.filter { it.link == Link.CONNECTED && it.priv }

    fun startGroup(endpoints: List<String>) {
        if (callState != CallState.IDLE || endpoints.size < 2) return
        val key = MediaCipher.newKey()
        val wraps = endpoints.map { ep -> ep to peers[ep]?.nodeId?.let { wrapKey(it, key) } }
        if (wraps.any { it.second == null }) { error = "Fanalahidy tsy feno: mifandraisa indray amin'ny mpandray"; return }
        callKey = key; secure = true
        error = ""
        groupHost = true; callPeer = "group"; callVideo = false; camOn = false
        callState = CallState.OUTGOING
        invited.clear(); invited.addAll(endpoints)
        wraps.forEach { (ep, w) ->
            val node = peers[ep]?.nodeId ?: return@forEach
            post(ep, JSONObject().put("t", "call").put("a", "invite").put("g", true).put("k", w)
                .put("s", crypto.sign(inviteData(nodeId, node, w ?: "", false, true))))
        }
        handler.postDelayed({ if (groupHost && callState == CallState.OUTGOING) hangUp() }, 30_000)
    }

    private fun startGroupAudio() {
        try {
            callState = CallState.ACTIVE
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = speaker
            CallService.start(getApplication<Application>())
            audio.start { pkt -> mixer.onHostMic(pkt) }
            mixer.start({ ep, pkt -> sendRaw(ep, pkt) }, { pkt -> audio.enqueue(pkt) })
            startStats()
        } catch (e: Exception) {
            error = "Micro: ${e.message}"
            hangUp()
        }
    }

    private fun removeMember(ep: String) {
        invited.remove(ep); groupMembers.remove(ep); mixer.remove(ep)
        if ((callState == CallState.ACTIVE && groupMembers.isEmpty()) ||
            (callState == CallState.OUTGOING && invited.isEmpty())) hangUp()
    }
    private var callEndpoint: String? = null
    private val audio = AudioCall()
    private val audioManager = app.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())

    fun canCall(peer: String) = peers.values.any {
        it.link == Link.CONNECTED && it.priv && it.nodeId == peer
    }

    fun call(peer: String, withVideo: Boolean = false) {
        if (callState != CallState.IDLE) return
        val p = peers.values.firstOrNull { it.link == Link.CONNECTED && it.priv && it.nodeId == peer }
        if (p == null) { error = "Tsy mifandray mivantana amin'ity finday ity"; return }
        val key = MediaCipher.newKey()
        val wrapped = wrapKey(peer, key)
        if (wrapped == null) { error = "Mifandraisa mivantana aminy indray mandeha aloha (fanalahidy)"; return }
        callKey = key; secure = true
        error = ""
        callEndpoint = p.endpointId; callPeer = peer; callState = CallState.OUTGOING
        callVideo = withVideo; camOn = withVideo
        post(p.endpointId, JSONObject().put("t", "call").put("a", "invite").put("v", withVideo).put("k", wrapped)
            .put("s", crypto.sign(inviteData(nodeId, peer, wrapped, withVideo, false))))
        handler.postDelayed({
            if (callState == CallState.OUTGOING) hangUp()
        }, 30_000)
    }

    fun answer(accept: Boolean) {
        val ep = callEndpoint ?: return
        if (callState != CallState.INCOMING) return
        if (accept) {
            post(ep, JSONObject().put("t", "call").put("a", "accept"))
            startAudio()
            if (callVideo) post(ep, JSONObject().put("t", "call").put("a", "cam").put("on", camOn))
        } else {
            post(ep, JSONObject().put("t", "call").put("a", "reject"))
            stopCall()
        }
    }

    fun hangUp() {
        if (groupHost) {
            (invited + groupMembers).toSet().forEach { post(it, JSONObject().put("t", "call").put("a", "end")) }
        } else {
            callEndpoint?.let { post(it, JSONObject().put("t", "call").put("a", "end")) }
        }
        stopCall()
    }

    /** Ny UI no manome ny alalana camera alohan'ny hekena ny antso vidéo. */
    fun setCamAllowed(ok: Boolean) { camOn = ok && callVideo }

    fun toggleCam() {
        if (callState != CallState.ACTIVE || !callVideo) return
        camOn = !camOn
        callEndpoint?.let { post(it, JSONObject().put("t", "call").put("a", "cam").put("on", camOn)) }
    }

    fun switchCamera() { frontCam = !frontCam }

    fun startCamera(ctx: Context, owner: LifecycleOwner) {
        val ep = callEndpoint ?: return
        video.start(ctx, owner, frontCam) { pkt -> sendRaw(ep, pkt) }
    }

    fun stopCamera() = video.stop()

    private fun onVideo(endpoint: String, raw: ByteArray) {
        if (raw.size < 4) return
        client.sendPayload(endpoint, Payload.fromBytes(byteArrayOf(VideoCall.ACK)))
        val bmp = BitmapFactory.decodeByteArray(raw, 2, raw.size - 2) ?: return
        val deg = (raw[1].toInt() and 3) * 90f
        remoteFrame = if (deg == 0f) bmp else {
            val m = Matrix().apply { postRotate(deg) }
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
    }

    fun changeMuted(value: Boolean) { muted = value; audio.muted = value }

    fun changeSpeaker(value: Boolean) {
        speaker = value
        audioManager.isSpeakerphoneOn = value
    }

    private fun startAudio() {
        val ep = callEndpoint ?: return
        try {
            callState = CallState.ACTIVE
            speaker = callVideo
            remoteCam = callVideo
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isSpeakerphoneOn = speaker
            CallService.start(getApplication<Application>())
            audio.start { pkt -> sendRaw(ep, pkt) }
            startStats()
        } catch (e: Exception) {
            error = "Micro: ${e.message}"
            hangUp()
        }
    }

    private fun stopCall() {
        callKey = null; secure = false
        mixer.stop()
        groupHost = false; callGroup = false
        groupMembers.clear(); invited.clear()
        handler.removeCallbacks(statsTick); kbpsUp = 0; kbpsDown = 0
        video.stop()
        callVideo = false; camOn = false; remoteCam = false; remoteFrame = null
        audio.stop()
        CallService.stop(getApplication<Application>())
        audioManager.mode = AudioManager.MODE_NORMAL
        audioManager.isSpeakerphoneOn = false
        callState = CallState.IDLE
        callEndpoint = null; callPeer = null
        muted = false; speaker = false
    }

    private fun onCall(endpoint: String, peer: Peer, json: JSONObject) {
        if (!peer.priv) return // mila fanekena chat privé aloha
        if (groupHost) {
            when (json.getString("a")) {
                "accept" -> if (endpoint in invited && endpoint !in groupMembers) {
                    groupMembers.add(endpoint); mixer.add(endpoint)
                    if (callState == CallState.OUTGOING) startGroupAudio()
                }
                "reject", "end" -> removeMember(endpoint)
            }
            return
        }
        when (json.getString("a")) {
            "invite" -> if (callState != CallState.IDLE) {
                post(endpoint, JSONObject().put("t", "call").put("a", "reject"))
            } else {
                val sigOk = runCatching {
                    crypto.verify(store.keys(peer.nodeId)!!.second, json.getString("s"),
                        inviteData(peer.nodeId, nodeId, json.optString("k", ""),
                            json.optBoolean("v", false), json.optBoolean("g", false)))
                }.isSuccess
                val key = if (!sigOk) null else runCatching {
                    Base64.decode(crypto.decrypt(json.optString("k", ""), "${peer.nodeId}|$nodeId|call"), Base64.NO_WRAP)
                }.getOrNull()
                if (key == null || key.size != 32) {
                    post(endpoint, JSONObject().put("t", "call").put("a", "reject"))
                    error = "Antso tsy voasoratra nolavina"
                    return
                }
                callKey = key; secure = true
                error = ""
                callEndpoint = endpoint; callPeer = peer.nodeId; callState = CallState.INCOMING
                callVideo = json.optBoolean("v", false); camOn = false
                callGroup = json.optBoolean("g", false)
            }
            "accept" -> if (callState == CallState.OUTGOING && endpoint == callEndpoint) startAudio()
            "cam" -> if (endpoint == callEndpoint) {
                remoteCam = json.optBoolean("on", false)
                if (!remoteCam) remoteFrame = null
            }
            "reject", "end" -> if (endpoint == callEndpoint) stopCall()
        }
    }

    fun send(text: String) {
        val peer = chat ?: return
        if (text.isBlank()) return
        if (peer.startsWith("g:")) { sendGroup(peer, text); return }
        val known = store.keys(peer)
        if (known == null) { error = "Mifandraisa mivantana aminy indray mandeha aloha"; return }
        val id = UUID.randomUUID().toString()
        store.add(Message(id, peer, true, text.take(2000), 0))
        emit(id, "msg", peer, crypto.encrypt(known.first, text.take(2000), "$nodeId|$peer|$id"))
        refresh()
    }

    private fun post(endpoint: String, json: JSONObject) =
        client.sendPayload(endpoint, Payload.fromBytes(json.toString().toByteArray()))
            .also { diag.tx(endpoint, json.toString().length) }

    private fun signed(p: JSONObject) =
        listOf("id", "k", "from", "to", "c").joinToString("|") { p.getString(it) }

    private fun emit(id: String, kind: String, to: String, content: String) {
        val p = JSONObject().put("t", "mesh").put("id", id).put("k", kind)
            .put("from", nodeId).put("to", to).put("c", content).put("ttl", 6)
        p.put("s", crypto.sign(signed(p)))
        if (kind == "msg" || kind == "gmsg") diag.sent.incrementAndGet()
        store.keep(id, p.toString())
        forward(p, null)
    }

    // Lien azo andalovana: privé mankany amin'ny destinataire, na Relay ON ny roa tonta
    private fun forward(p: JSONObject, except: String?) {
        if (p.getInt("ttl") <= 0) return
        peers.values.filter {
            it.link == Link.CONNECTED && it.endpointId != except &&
                ((it.priv && it.nodeId == p.getString("to")) || (relay && it.relay))
        }.forEach { peer ->
            post(peer.endpointId, p).addOnSuccessListener {
                if (p.getString("from") == nodeId && p.getString("k") == "msg") {
                    store.status(p.getString("id"), p.getString("to"), 1); refresh()
                } else if (p.getString("from") == nodeId && p.getString("k") == "gmsg") {
                    gpending[p.getString("id")]?.let { store.status(it.first, it.second, 1); refresh() }
                }
            }
        }
    }

    private fun flush() = store.waiting().forEach { forward(JSONObject(it), null) }

    private fun route(endpoint: String, p: JSONObject) {
        val link = peers[endpoint] ?: return
        val to = p.getString("to")
        if (!(relay && link.relay) && !(link.priv && to == nodeId)) return
        val id = p.getString("id")
        val kind = p.getString("k")
        if (to != nodeId) {
            p.put("ttl", minOf(p.getInt("ttl"), 6) - 1)
            if (store.keep(id, p.toString())) {
                diag.forwarded.incrementAndGet()
                if (kind == "ack") store.done(p.getString("c"))
                forward(p, endpoint)
            }
            return
        }
        val from = p.getString("from")
        val known = store.keys(from) ?: return
        if (from in blocked) return
        // Sonia diso na hafatra simba: foanana fa tsy manapaka ny application
        try {
            crypto.verify(known.second, p.getString("s"), signed(p))
        } catch (e: Exception) {
            error = "Hafatra tsy marina nolavina"
            diag.reject("Sonia diso avy amin'i ${peers[endpoint]?.name ?: "?"}")
            return
        }
        if (!store.keep(id, "")) return
        if (kind == "msg" || kind == "gmsg") diag.received.incrementAndGet()
        if (kind == "msg") {
            val text = try {
                crypto.decrypt(p.getString("c"), "$from|$nodeId|$id")
            } catch (e: Exception) {
                error = "Tsy voaray ny hafatra (chiffrement diso)"
                return
            }
            store.add(Message(id, from, false, text, 2))
            if (chat != from) Notifier.message(getApplication<Application>(), contacts[from] ?: from.take(8), text)
            emit("a-$id", "ack", from, id)
        } else if (kind == "gmsg") {
            val plain = try {
                JSONObject(crypto.decrypt(p.getString("c"), "$from|$nodeId|$id"))
            } catch (e: Exception) {
                error = "Tsy voaray ny hafatra vondrona (chiffrement diso)"
                return
            }
            val gid = plain.getString("g")
            var cur = store.group(gid)
            if (cur == null) {
                // Vondrona vaovao: avy amin'ny tompony ihany no ekena (tsy azon'ny mpikambana hafa ahazoana ny fahefana)
                val members = plain.getJSONArray("m").let { a -> List(a.length()) { a.getString(it) } }
                val owner = plain.optString("o")
                if (owner.isEmpty() || from != owner || nodeId !in members) return
                cur = Group(gid, plain.getString("n").take(40), members, owner, plain.optInt("r"))
                store.saveGroup(cur)
                groups = store.groups()
            }
            // Ny lisitry ny mpikambana voatahiry no ampiasaina, fa tsy ilay ao amin'ny hafatra
            if (from !in cur.members || nodeId !in cur.members) return
            store.add(Message(plain.getString("i"), "g:$gid", false, plain.getString("x").take(2000), 2, from))
            if (chat != "g:$gid") Notifier.message(getApplication<Application>(), "Vondrona · " + plain.getString("n").take(40), (contacts[from] ?: from.take(8)) + ": " + plain.getString("x"))
            emit("a-$id", "ack", from, id)
        } else if (kind == "gctl") {
            val plain = try {
                JSONObject(crypto.decrypt(p.getString("c"), "$from|$nodeId|$id"))
            } catch (e: Exception) { return }
            val gid = plain.getString("g")
            val owner = plain.getString("o")
            val rev = plain.getInt("r")
            if (from != owner) return          // ny tompony ihany no afaka manova
            val members = plain.getJSONArray("m").let { a -> List(a.length()) { a.getString(it) } }
            val cur = store.group(gid)
            val name = plain.getString("n").take(40)
            if (cur == null) {
                if (nodeId in members && from in members) {
                    store.saveGroup(Group(gid, name, members, owner, rev))
                    Notifier.message(getApplication<Application>(), "Vondrona vaovao", name)
                }
            } else if (cur.owner == owner && rev > cur.rev) {
                if (nodeId !in members) {
                    store.deleteGroup(gid)
                    if (chat == "g:$gid") chat = null
                    Notifier.message(getApplication<Application>(), "Vondrona", "Nesorina tamin'ny \"${cur.name}\" ianao")
                } else store.updateGroup(Group(gid, name, members, owner, rev))
            }
            groups = store.groups()
            emit("a-$id", "ack", from, id)
        } else {
            gpending.remove(p.getString("c"))?.let { store.status(it.first, it.second, 2) }
            store.status(p.getString("c"), from, 2)
            store.done(p.getString("c"))
        }
    }

    private fun shareKey(endpoint: String) =
        post(endpoint, JSONObject().put("t", "key").put("k", crypto.publicKey()).put("s", crypto.signKey()))

    private fun trust(endpoint: String) {
        update(endpoint) { it.copy(priv = true, asked = false, wants = false) }
        val peer = peers[endpoint] ?: return
        store.saveContact(peer.nodeId, peer.name)
        contacts = store.contacts()
        shareKey(endpoint)
    }

    fun askPrivate(id: String) {
        update(id) { it.copy(asked = true) }
        post(id, JSONObject().put("t", "ask"))
    }

    fun allowPrivate(id: String) {
        post(id, JSONObject().put("t", "ok"))
        trust(id)
    }

    private fun receive(endpoint: String, raw: ByteArray) {
        val peer = peers[endpoint] ?: return
        val json = try { JSONObject(String(raw)) } catch (e: Exception) { return }
        try { handle(endpoint, peer, json) } catch (e: Exception) { error = "Hafatra tsy mety nolavina" }
        refresh()
    }

    private fun handle(endpoint: String, peer: Peer, json: JSONObject) {
        when (json.getString("t")) {
            "ask" -> update(endpoint) { it.copy(wants = true) }
            "ok" -> if (peer.asked) trust(endpoint)
            "key" -> if (peer.priv) {
                store.saveKeys(peer.nodeId, json.getString("k"), json.getString("s"))
                flush()
            }
            "mesh" -> route(endpoint, json)
            "ping" -> post(endpoint, JSONObject().put("t", "pong").put("ts", json.optLong("ts")))
            "pong" -> diag.rtt(endpoint, (System.currentTimeMillis() - json.optLong("ts")).toInt().coerceAtLeast(0))
            "call" -> onCall(endpoint, peer, json)
        }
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

    private val notified = mutableSetOf<String>()

    fun start() {
        error = ""
        running = true
        handler.removeCallbacks(pingTick)
        handler.postDelayed(pingTick, 5_000)
        MeshService.start(getApplication<Application>())
        advertise()
        client.startDiscovery(serviceId, discovery,
            DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
            .addOnFailureListener { error = "Discovery: ${it.message}"; running = false }
    }

    fun stop() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        stopCall()
        handler.removeCallbacks(pingTick)
        diag.links.clear()
        notified.clear()
        MeshService.stop(getApplication<Application>())
        retries.clear()
        auto.clear()
        peers.clear()
        running = false
    }

    private fun update(id: String, change: (Peer) -> Peer) {
        peers[id]?.let { peers[id] = change(it) }
    }

    fun connect(id: String) {
        update(id) { it.copy(link = Link.REQUESTING) }
        client.requestConnection(announce(if (id in auto) "R" else "P"), id, lifecycle).addOnFailureListener { e ->
            val cur = peers[id]?.link ?: return@addOnFailureListener
            // Efa misy lien (ny ankilany no nanomboka): tsy erreur
            if (cur == Link.PENDING || cur == Link.CONNECTED) return@addOnFailureListener
            update(id) { it.copy(link = Link.FOUND) }
            val n = retries[id] ?: 0
            if (n < 3) {
                // 8012 (IO_ERROR) matetika vonjimaika (fifanoherana na fiovan'ny radio): manandrana indray
                retries[id] = n + 1
                handler.postDelayed({
                    if (peers[id]?.link == Link.FOUND && running) connect(id)
                }, 1500L * (n + 1))
            } else {
                retries.remove(id)
                error = "Connexion: ${e.message}"
            }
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
        auto.remove(id)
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
            if (peer.nodeId in blocked || id in peers) return
            peers[id] = peer
            if (notified.add(peer.nodeId)) Notifier.found(getApplication<Application>(), peer.name)
            if (relay && peer.relay && (!visible || nodeId < peer.nodeId)) {
                auto.add(id)
                connect(id)
            }
        }
        override fun onEndpointLost(id: String) {
            if (peers[id]?.link == Link.FOUND) peers.remove(id)
        }
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(id: String, info: ConnectionInfo) {
            val peer = parse(id, info.endpointName)
            if (peer == null || peer.nodeId in blocked) { client.rejectConnection(id); return }
            if (info.isIncomingConnection) {
                auto.remove(id)
                if (info.endpointName.endsWith("|R")) auto.add(id)
            }
            peers[id] = peer.copy(link = Link.PENDING, code = info.authenticationDigits)
            // Relay: ekena ho azy raha samy nampandeha Relay. Chat privé: mbola mila fanekena
            if (id in auto) { if (relay && peer.relay) accept(id) else reject(id) }
        }
        override fun onConnectionResult(id: String, result: ConnectionResolution) {
            val ok = result.status.isSuccess
            if (ok) diag.up(id, peers[id]?.name ?: id)
            else diag.log("Fifandraisana tsy nahomby (kaody ${result.status.statusCode}) ${peers[id]?.name ?: ""}")
            update(id) { it.copy(link = if (ok) Link.CONNECTED else Link.FOUND, accepted = false) }
            if (ok) { retries.remove(id); error = ""; if (id !in auto) trust(id); flush() }
        }
        override fun onDisconnected(id: String) {
            diag.down(id, peers[id]?.name ?: id)
            if (groupHost && id in invited) removeMember(id)
            else if (id == callEndpoint) stopCall()
            auto.remove(id); peers.remove(id)
        }
    }

    private val payloads = object : PayloadCallback() {
        override fun onPayloadReceived(id: String, payload: Payload) {
            val raw = payload.asBytes() ?: return
            rx.addAndGet(raw.size.toLong())
            diag.rx(id, raw.size)
            if (raw.isNotEmpty() && raw[0] == AudioCall.MAGIC) {
                val k = callKey
                if (callState == CallState.ACTIVE && k != null) {
                    val plain = MediaCipher.open(k, raw) ?: return
                    if (groupHost) { if (id in groupMembers) mixer.onMember(id, plain) }
                    else if (id == callEndpoint) audio.enqueue(plain)
                }
                return
            }
            if (raw.isNotEmpty() && raw[0] == VideoCall.MAGIC) {
                val k = callKey
                if (callState == CallState.ACTIVE && id == callEndpoint && k != null) {
                    val plain = MediaCipher.open(k, raw) ?: return
                    runCatching { onVideo(id, plain) }
                }
                return
            }
            if (raw.size == 1 && raw[0] == VideoCall.ACK) { video.onAck(); return }
            runCatching { receive(id, raw) }.onFailure { error = "Hafatra tsy voavaky" }
        }
        override fun onPayloadTransferUpdate(id: String, update: PayloadTransferUpdate) {}
    }

    override fun onCleared() { stop(); super.onCleared() }
}

package mg.offlineconnect.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mg.offlineconnect.app.communication.PowerInfo
import mg.offlineconnect.app.network.discovery.*

private data class Conv(
    val key: String, val title: String, val last: String, val time: Long,
    val unread: Int, val group: Boolean, val online: Boolean
)

private fun conv(vm: NearbyViewModel, key: String, title: String, group: Boolean): Conv {
    val l = vm.lastMessage(key)
    return Conv(
        key, title, l?.let { (if (it.mine) "Ianao: " else "") + it.text } ?: "Tsy mbola misy hafatra",
        l?.time ?: 0L, vm.unread(key), group,
        !group && vm.peers.values.any { it.link == Link.CONNECTED && it.nodeId == key }
    )
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(label)
        Switch(value, onChange)
    }
}

@Composable
fun DiscoveryScreen(vm: NearbyViewModel) {
    if (vm.callState != CallState.IDLE) { CallScreen(vm); return }
    if (vm.chat != null) { ChatScreen(vm); return }
    if (vm.showDiag) { DiagnosticScreen(vm); return }

    var tab by rememberSaveable { mutableStateOf(0) }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var sheetPeer by remember { mutableStateOf<String?>(null) }
    var showRequests by remember { mutableStateOf(false) }
    var showArchive by remember { mutableStateOf(false) }
    var showNewGroup by remember { mutableStateOf(false) }
    var showGroupCall by remember { mutableStateOf(false) }
    val requests = vm.requests()

    BackHandler(drawer.isOpen || tab != 0) {
        if (drawer.isOpen) scope.launch { drawer.close() } else tab = 0
    }

    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(vm.name.ifBlank { "?" }, vm.nodeId, 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(vm.name.ifBlank { "Anonyme" }, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Node ${vm.nodeId.take(8)}", fontSize = 12.sp, color = OcGray)
                    }
                }
                NavigationDrawerItem(
                    label = { Text("Chats") }, selected = tab == 0, icon = { Text("💬") },
                    onClick = { tab = 0; scope.launch { drawer.close() } })
                NavigationDrawerItem(
                    label = { Text("Message Request") }, selected = false, icon = { Text("📨") },
                    badge = { if (requests.isNotEmpty()) Badge { Text("${requests.size}") } },
                    onClick = { showRequests = true; scope.launch { drawer.close() } })
                NavigationDrawerItem(
                    label = { Text("Archive (voasakana)") }, selected = false, icon = { Text("🗄") },
                    badge = { if (vm.blocked.isNotEmpty()) Text("${vm.blocked.size}") },
                    onClick = { showArchive = true; scope.launch { drawer.close() } })
                NavigationDrawerItem(
                    label = { Text("Diagnostic réseau") }, selected = false, icon = { Text("📊") },
                    onClick = { vm.openDiag(true); scope.launch { drawer.close() } })
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    listOf("Chat" to "💬", "Antso" to "📞", "Vondrona" to "👥", "Profil" to "👤")
                        .forEachIndexed { i, (label, emoji) ->
                            NavigationBarItem(
                                selected = tab == i, onClick = { tab = i },
                                icon = { Text(emoji) }, label = { Text(label) })
                        }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> ChatsTab(vm, requests.size,
                        onMenu = { scope.launch { drawer.open() } },
                        onPeer = { sheetPeer = it },
                        onNewGroup = { showNewGroup = true })
                    1 -> CallsTab(vm) { showGroupCall = true }
                    2 -> GroupsTab(vm) { showNewGroup = true }
                    else -> ProfileTab(vm)
                }
            }
        }
    }

    sheetPeer?.let { ep -> vm.peers[ep]?.let { PeerDialog(vm, it) { sheetPeer = null } } }
    if (showRequests) RequestsDialog(vm) { showRequests = false }
    if (showArchive) AlertDialog(
        onDismissRequest = { showArchive = false },
        title = { Text("Archive") },
        text = { Text("Fitaovana voasakana: ${vm.blocked.size}") },
        confirmButton = { TextButton({ showArchive = false }) { Text("Akatony") } },
        dismissButton = {
            if (vm.blocked.isNotEmpty()) TextButton({ vm.unblockAll(); showArchive = false }) { Text("Esory ny blocage") }
        })
    if (showNewGroup) {
        if (vm.contacts.size >= 2) NewGroupDialog(vm) { showNewGroup = false }
        else AlertDialog(
            onDismissRequest = { showNewGroup = false },
            title = { Text("Vondrona chat vaovao") },
            text = { Text("Mila contact 2 farafahakeliny (chat privé efa nekena) ianao.") },
            confirmButton = { TextButton({ showNewGroup = false }) { Text("Eny") } })
    }
    if (showGroupCall) GroupCallDialog(vm) { showGroupCall = false }
}

@Composable
private fun ChatsTab(
    vm: NearbyViewModel, requests: Int,
    onMenu: () -> Unit, onPeer: (String) -> Unit, onNewGroup: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val tick = vm.inboxTick   // mamerina ny lisitra rehefa misy hafatra vaovao
    val convs = (vm.contacts.map { (id, n) -> conv(vm, id, n, false) } +
        vm.groups.map { conv(vm, "g:" + it.id, it.name, true) })
        .filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }
        .sortedByDescending { it.time }
    val connected = vm.peers.values.count { it.link == Link.CONNECTED }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                IconButton(onMenu) { Icon(Icons.Default.Menu, contentDescription = "Menu") }
                if (requests > 0) Badge(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp)) { Text("$requests") }
            }
            Text("Chats", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 4.dp))
            IconButton(onNewGroup, Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Icon(Icons.Default.Edit, contentDescription = "Vondrona vaovao")
            }
        }
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Karoka") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true, shape = RoundedCornerShape(24.dp))
        if (!vm.running) {
            Button(vm::start, Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { Text("Atombohy ny fikarohana") }
        } else {
            Text("● Mikaroka · hita ${vm.peers.size} · mifandray $connected",
                color = MaterialTheme.colorScheme.primary, fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp))
        }
        if (vm.error.isNotEmpty())
            Text(vm.error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        if (vm.peers.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(vm.peers.values.toList(), key = { it.endpointId }) { p ->
                    Column(Modifier.width(64.dp).clickable { onPeer(p.endpointId) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Avatar(p.name, p.nodeId, 56.dp, online = p.link == Link.CONNECTED)
                        Text(p.name.take(9), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else if (vm.running) {
            Text("Tsy mbola misy fitaovana hita. Miandry…", color = OcGray, fontSize = 13.sp,
                modifier = Modifier.padding(16.dp))
        }
        if (convs.isEmpty() && tick >= 0) {
            Text("Tsy mbola misy resaka. Tsindrio ny sary eo ambony mba hifandray amin'ny fitaovana.",
                color = OcGray, modifier = Modifier.padding(16.dp))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(convs, key = { it.key }) { c -> ConvRow(c) { vm.openChat(c.key) } }
        }
    }
}

@Composable
private fun ConvRow(c: Conv, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(c.title, c.key, 52.dp, c.online)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(c.title, fontWeight = if (c.unread > 0) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(c.last, color = OcGray, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (c.time > 0) Text(timeLabel(c.time), fontSize = 12.sp, color = OcGray)
            if (c.unread > 0) {
                Spacer(Modifier.height(4.dp))
                Box(Modifier.size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center) {
                    Text("${minOf(c.unread, 99)}", color = Color.White, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun CallsTab(vm: NearbyViewModel, onGroupCall: () -> Unit) {
    val ready = vm.peers.values.filter { it.link == Link.CONNECTED && it.priv }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Antso", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        if (vm.groupCandidates().size >= 2)
            OutlinedButton(onGroupCall, Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text("📞 Antso vondrona") }
        if (ready.isEmpty())
            Text("Tsy misy fitaovana mifandray misy chat privé. Mifandraisa aloha ao amin'ny Chat.",
                color = OcGray, modifier = Modifier.padding(top = 16.dp))
        LazyColumn {
            items(ready, key = { it.endpointId }) { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.name, p.nodeId, 48.dp, online = true)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(p.name, fontWeight = FontWeight.SemiBold)
                        Text("Relay ${if (p.relay) "ON" else "OFF"}", fontSize = 12.sp, color = OcGray)
                    }
                    IconButton({ vm.call(p.nodeId) }) {
                        Icon(Icons.Default.Call, contentDescription = "Antso audio", tint = MaterialTheme.colorScheme.primary)
                    }
                    VideoCallButton(vm, p.nodeId)
                }
            }
        }
    }
}

@Composable
private fun GroupsTab(vm: NearbyViewModel, onNew: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Vondrona", fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onNew) { Text("+ Vaovao") }
        }
        if (vm.groups.isEmpty())
            Text("Tsy mbola misy vondrona.", color = OcGray, modifier = Modifier.padding(top = 16.dp))
        LazyColumn {
            items(vm.groups, key = { "g" + it.id }) { g ->
                Row(Modifier.fillMaxWidth().clickable { vm.openChat("g:" + g.id) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Avatar(g.name, g.id, 52.dp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(g.name, fontWeight = FontWeight.SemiBold)
                        Text("${g.members.size} mpikambana", fontSize = 12.sp, color = OcGray)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileTab(vm: NearbyViewModel) {
    val ctx = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally
    ) {
        Avatar(vm.name.ifBlank { "?" }, vm.nodeId, 96.dp)
        OutlinedTextField(vm.name, vm::rename, Modifier.fillMaxWidth(), enabled = !vm.running,
            label = { Text("Anaranao") }, singleLine = true, shape = RoundedCornerShape(16.dp))
        Text("Node ID: ${vm.nodeId.take(8)}", color = OcGray)
        Toggle(if (vm.visible) "VISIBLE" else "INVISIBLE", vm.visible, vm::changeVisible)
        Toggle("Relay (mampita amin'ny hafa)", vm.relay, vm::changeRelay)
        Button({ if (vm.running) vm.stop() else vm.start() }, Modifier.fillMaxWidth()) {
            Text(if (vm.running) "Ajanony" else "Atombohy ny fikarohana")
        }
        val bat = PowerInfo.level(ctx)
        if (bat >= 0) Text("Batterie: $bat%" + if (PowerInfo.low(ctx)) " (ambany: vidéo voafetra)" else "", color = OcGray)
        OutlinedButton({ vm.openDiag(true) }, Modifier.fillMaxWidth()) { Text("Diagnostic réseau") }
        if (vm.blocked.isNotEmpty())
            TextButton(vm::unblockAll) { Text("Esory ny blocage (${vm.blocked.size})") }
        if (vm.error.isNotEmpty()) Text(vm.error, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun PeerActions(vm: NearbyViewModel, peer: Peer) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (peer.link) {
            Link.FOUND -> Button({ vm.connect(peer.endpointId) }) { Text("Hifandray") }
            Link.REQUESTING -> Text("Miandry…")
            Link.PENDING -> {
                Text("Code: ${peer.code} (tokony hitovy amin'ny roa)", fontSize = 13.sp)
                if (peer.accepted) Text("Miandry ny ankilany…") else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ vm.accept(peer.endpointId) }) { Text("Ekena") }
                    OutlinedButton({ vm.reject(peer.endpointId) }) { Text("Lavina") }
                }
            }
            Link.CONNECTED -> {
                when {
                    peer.priv -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button({ vm.openChat(peer.nodeId) }) { Text("Chat") }
                        IconButton({ vm.call(peer.nodeId) }) {
                            Icon(Icons.Default.Call, contentDescription = "Antso", tint = MaterialTheme.colorScheme.primary)
                        }
                        VideoCallButton(vm, peer.nodeId)
                    }
                    peer.wants -> Button({ vm.allowPrivate(peer.endpointId) }) { Text("Ekeo chat ${peer.code}") }
                    peer.asked -> Text("Miandry ny fanekena…")
                    else -> Button({ vm.askPrivate(peer.endpointId) }) { Text("Chat privé ${peer.code}") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ vm.disconnect(peer.endpointId) }) { Text("Tapaho") }
                    TextButton({ vm.block(peer) }) { Text("Sakano") }
                }
            }
        }
        if (peer.link != Link.CONNECTED) TextButton({ vm.block(peer) }) { Text("Sakano") }
    }
}

@Composable
private fun PeerDialog(vm: NearbyViewModel, peer: Peer, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(peer.name, peer.nodeId, 44.dp, online = peer.link == Link.CONNECTED)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(peer.name, fontWeight = FontWeight.Bold)
                    Text("Relay ${if (peer.relay) "ON" else "OFF"} · ${peer.nodeId.take(8)}", fontSize = 12.sp, color = OcGray)
                }
            }
        },
        text = { PeerActions(vm, peer) },
        confirmButton = { TextButton(onDismiss) { Text("Akatony") } }
    )
}

@Composable
private fun RequestsDialog(vm: NearbyViewModel, onDismiss: () -> Unit) {
    val list = vm.requests()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Message Request") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (list.isEmpty()) Text("Tsy misy fangatahana.", color = OcGray)
                list.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.name, p.nodeId, 40.dp)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold)
                            PeerActions(vm, p)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Akatony") } }
    )
}

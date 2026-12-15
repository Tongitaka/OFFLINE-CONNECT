package mg.offlineconnect.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import mg.offlineconnect.app.communication.PowerInfo
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mg.offlineconnect.app.network.discovery.*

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
    LazyColumn(Modifier.safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("OFFLINE CONNECT", style = MaterialTheme.typography.headlineMedium)
            Text("Node ID: ${vm.nodeId.take(8)}")
            OutlinedTextField(vm.name, vm::rename, Modifier.fillMaxWidth(),
                enabled = !vm.running, label = { Text("Anaranao") }, singleLine = true)
            Toggle(if (vm.visible) "VISIBLE" else "INVISIBLE", vm.visible, vm::changeVisible)
            Toggle("Relay", vm.relay, vm::changeRelay)
            Button(onClick = { if (vm.running) vm.stop() else vm.start() }) {
                Text(if (vm.running) "Ajanony" else "Atombohy ny fikarohana")
            }
            if (vm.error.isNotEmpty()) Text(vm.error, color = MaterialTheme.colorScheme.error)
            val ctx = LocalContext.current
            val bat = PowerInfo.level(ctx)
            if (bat >= 0) Text("Batterie: $bat%" + if (PowerInfo.low(ctx)) " (ambany: vidéo voafetra)" else "")
            if (vm.groupCandidates().size >= 2) {
                var showGroup by remember { mutableStateOf(false) }
                TextButton({ showGroup = true }) { Text("Antso vondrona") }
                if (showGroup) GroupCallDialog(vm) { showGroup = false }
            }
            if (vm.contacts.size >= 2) {
                var showNew by remember { mutableStateOf(false) }
                TextButton({ showNew = true }) { Text("Vondrona chat vaovao") }
                if (showNew) NewGroupDialog(vm) { showNew = false }
            }
            TextButton({ vm.openDiag(true) }) { Text("Diagnostic réseau") }
            Text("Hita: ${vm.peers.size} · Mifandray: ${vm.peers.values.count { it.link == Link.CONNECTED }}")
            if (vm.blocked.isNotEmpty())
                TextButton(onClick = vm::unblockAll) { Text("Esory ny blocage (${vm.blocked.size})") }
        }
        items(vm.peers.values.toList(), key = { it.endpointId }) { peer ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${peer.name} · ${peer.nodeId.take(8)}")
                    Text("Relay ${if (peer.relay) "ON" else "OFF"}")
                    Row {
                        when (peer.link) {
                            Link.FOUND -> TextButton({ vm.connect(peer.endpointId) }) { Text("Hifandray") }
                            Link.REQUESTING -> Text("Miandry…")
                            Link.PENDING -> if (peer.accepted) Text("Miandry ny ankilany…") else {
                                TextButton({ vm.accept(peer.endpointId) }) { Text("Ekena") }
                                TextButton({ vm.reject(peer.endpointId) }) { Text("Lavina") }
                            }
                            Link.CONNECTED -> {
                                when {
                                    peer.priv -> {
                                        TextButton({ vm.openChat(peer.nodeId) }) { Text("Chat") }
                                        TextButton({ vm.call(peer.nodeId) }) { Text("Antso") }
                                        VideoCallButton(vm, peer.nodeId)
                                    }
                                    peer.wants -> TextButton({ vm.allowPrivate(peer.endpointId) }) { Text("Ekeo chat ${peer.code}") }
                                    peer.asked -> Text("Miandry…")
                                    else -> TextButton({ vm.askPrivate(peer.endpointId) }) { Text("Chat privé ${peer.code}") }
                                }
                                TextButton({ vm.disconnect(peer.endpointId) }) { Text("Tapaho") }
                            }
                        }
                        TextButton({ vm.block(peer) }) { Text("Sakano") }
                    }
                    if (peer.link == Link.PENDING) Text("Code: ${peer.code} (tokony hitovy amin'ny roa)")
                }
            }
        }
        if (vm.groups.isNotEmpty()) item { Text("Vondrona") }
        items(vm.groups, key = { "g" + it.id }) { g ->
            TextButton({ vm.openChat("g:" + g.id) }) { Text("${g.name} · ${g.members.size} mpikambana") }
        }
        if (vm.contacts.isNotEmpty()) item { Text("Resaka voatahiry") }
        items(vm.contacts.toList(), key = { "c" + it.first }) { (peer, name) ->
            TextButton({ vm.openChat(peer) }) { Text("$name · ${peer.take(8)}") }
        }
    }
}

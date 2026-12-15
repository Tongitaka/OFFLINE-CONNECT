package mg.offlineconnect.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import mg.offlineconnect.app.communication.PowerInfo
import mg.offlineconnect.app.network.discovery.CallState
import mg.offlineconnect.app.network.discovery.Link
import mg.offlineconnect.app.network.discovery.NearbyViewModel

private fun quality(rtt: Int, idleMs: Long): String = when {
    idleMs > 45_000 -> "Mety ho tapaka"
    rtt < 0 -> "…"
    rtt < 150 -> "Tsara ($rtt ms)"
    rtt < 500 -> "Antonony ($rtt ms)"
    else -> "Ratsy ($rtt ms)"
}

private fun duration(ms: Long): String {
    val s = ms / 1000
    return if (s < 60) "${s}s" else "${s / 60}min ${s % 60}s"
}

@Composable
fun DiagnosticScreen(vm: NearbyViewModel) {
    BackHandler { vm.openDiag(false) }
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    val t = tick                                   // mamerina ny fanaovana efijery isaky ny 1 s
    val d = vm.diag
    val now = System.currentTimeMillis()
    val pending = remember(t / 5) { vm.diagPending() }
    val connected = vm.peers.values.count { it.link == Link.CONNECTED }
    val relays = vm.peers.values.count { it.link == Link.CONNECTED && it.relay }
    val bat = PowerInfo.level(ctx)

    LazyColumn(Modifier.safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            TextButton({ vm.openDiag(false) }) { Text("← Miverina") }
            Text("Diagnostic réseau", style = MaterialTheme.typography.headlineSmall)
            Text("Fikarohana: ${if (vm.running) "mandeha" else "mijanona"} · " +
                (if (vm.visible) "VISIBLE" else "INVISIBLE") + " · Relay " + (if (vm.relay) "ON" else "OFF"))
            if (bat >= 0) Text("Batterie: $bat%" + if (PowerInfo.charging(ctx)) " (mamoaka herinaratra)" else
                if (PowerInfo.low(ctx)) " (ambany)" else "")
            Text("Fitaovana hita: ${vm.peers.size} · Mifandray: $connected · Relay mandeha: $relays")
            Text("Hafatra miandry (Store and Forward): $pending")
            Text("Nalefa: ${d.sent.get()} · Voaray: ${d.received.get()} · Nampitaina: ${d.forwarded.get()} · Nolavina: ${d.rejected.get()}")
            Text("Fanapahana fifandraisana: ${d.interruptions.get()}")
            if (vm.callState == CallState.ACTIVE)
                Text("Antso: ↑ ${vm.kbpsUp} KB/s · ↓ ${vm.kbpsDown} KB/s" + if (vm.secure) " · 🔒" else "")
            if (vm.error.isNotEmpty()) Text(vm.error, color = MaterialTheme.colorScheme.error)
            Text("Fifandraisana", style = MaterialTheme.typography.titleMedium)
            if (d.links.isEmpty()) Text("Tsy misy fifandraisana.")
        }
        items(d.links.entries.sortedBy { it.value.since }, key = { it.key }) { (ep, s) ->
            val peer = vm.peers[ep]
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${s.name}" + (peer?.let { " · ${it.nodeId.take(8)}" } ?: ""))
                    Text("Relay ${if (peer?.relay == true) "ON" else "OFF"} · Chat privé ${if (peer?.priv == true) "eny" else "tsia"}")
                    Text("Kalitao: ${quality(s.rtt, now - s.last)}")
                    Text("↑ ${s.tx.get() / 1024} KB · ↓ ${s.rx.get() / 1024} KB · efa ${duration(now - s.since)}")
                }
            }
        }
        item {
            Text("Tranga (hadisoana sy fanapahana)", style = MaterialTheme.typography.titleMedium)
            TextButton({ d.reset() }) { Text("Fafana ny log") }
        }
        items(d.events()) { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

package mg.offlineconnect.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import mg.offlineconnect.app.network.discovery.CallState
import mg.offlineconnect.app.network.discovery.NearbyViewModel

@Composable
fun CallScreen(vm: NearbyViewModel) {
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { }
    val peer = vm.callPeer ?: return
    val who = vm.contacts[peer] ?: peer.take(8)
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally
    ) {
        Text(who, style = MaterialTheme.typography.headlineMedium)
        Text(when (vm.callState) {
            CallState.OUTGOING -> "Miantso…"
            CallState.INCOMING -> "Antso audio miditra"
            CallState.ACTIVE -> "Antso mandeha"
            CallState.IDLE -> ""
        })
        if (vm.error.isNotEmpty()) Text(vm.error, color = MaterialTheme.colorScheme.error)
        when (vm.callState) {
            CallState.INCOMING -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button({ vm.answer(true) }) { Text("Ekena") }
                OutlinedButton({ vm.answer(false) }) { Text("Lavina") }
            }
            CallState.OUTGOING -> OutlinedButton({ vm.hangUp() }) { Text("Foano") }
            CallState.ACTIVE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton({ vm.changeMuted(!vm.muted) }) { Text(if (vm.muted) "Micro OFF" else "Micro ON") }
                    OutlinedButton({ vm.changeSpeaker(!vm.speaker) }) { Text(if (vm.speaker) "Haut-parleur ON" else "Haut-parleur OFF") }
                }
                Button({ vm.hangUp() }) { Text("Ampitoviny") }
            }
            CallState.IDLE -> {}
        }
    }
}

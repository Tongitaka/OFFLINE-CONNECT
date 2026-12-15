package mg.offlineconnect.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import mg.offlineconnect.app.network.discovery.NearbyViewModel

@Composable
fun GroupCallDialog(vm: NearbyViewModel, onDismiss: () -> Unit) {
    val candidates = vm.groupCandidates()
    val selected = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Antso vondrona") },
        text = {
            Column {
                Text("Safidio ny mpandray (2 farafahakeliny):")
                candidates.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(p.endpointId in selected, { on ->
                            if (on) selected.add(p.endpointId) else selected.remove(p.endpointId)
                        })
                        Text("${p.name} · ${p.nodeId.take(8)}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ vm.startGroup(selected.toList()); onDismiss() }, enabled = selected.size >= 2) { Text("Antso") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Foano") } }
    )
}

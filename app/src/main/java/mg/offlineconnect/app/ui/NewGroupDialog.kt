package mg.offlineconnect.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import mg.offlineconnect.app.network.discovery.NearbyViewModel

@Composable
fun NewGroupDialog(vm: NearbyViewModel, onDismiss: () -> Unit) {
    val candidates = remember { vm.groupChatCandidates().toList() }
    var name by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Vondrona chat vaovao") },
        text = {
            Column {
                OutlinedTextField(name, { name = it.take(40) }, Modifier.fillMaxWidth(),
                    label = { Text("Anaran'ny vondrona") }, singleLine = true)
                Text("Mpikambana (2 farafahakeliny):")
                candidates.forEach { (node, who) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(node in selected, { on -> if (on) selected.add(node) else selected.remove(node) })
                        Text("$who · ${node.take(8)}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ vm.createGroup(name, selected.toList()); onDismiss() },
                enabled = name.isNotBlank() && selected.size >= 2) { Text("Mamorona") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Foano") } }
    )
}

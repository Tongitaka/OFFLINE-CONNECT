package mg.offlineconnect.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mg.offlineconnect.app.network.discovery.NearbyViewModel

@Composable
fun ChatScreen(vm: NearbyViewModel) {
    val peer = vm.chat ?: return
    var draft by rememberSaveable(peer) { mutableStateOf("") }
    val isGroup = peer.startsWith("g:")
    var showMembers by remember { mutableStateOf(false) }
    BackHandler { vm.openChat(null) }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Row {
            TextButton({ vm.openChat(null) }) { Text("← Hiverina") }
            if (!isGroup) {
                TextButton({ vm.call(peer) }, enabled = vm.canCall(peer)) { Text("Antso audio") }
                VideoCallButton(vm, peer, vm.canCall(peer))
            } else {
                TextButton({ showMembers = true }) { Text("Mpikambana") }
                TextButton({ vm.deleteGroup(peer) }) { Text("Fafao ity vondrona") }
            }
        }
        if (showMembers) GroupMembersDialog(vm, peer) { showMembers = false }
        Text(vm.chatTitle(peer), style = MaterialTheme.typography.titleLarge)
        if (isGroup) Text("Mpikambana: ${vm.groupMemberIds(peer).size}")
        else Text(if (vm.ready(peer)) "Misy lalana · voaaro" else "Tsy misy lalana: miandry")
        if (vm.error.isNotEmpty()) Text(vm.error, color = MaterialTheme.colorScheme.error)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), reverseLayout = true) {
            items(vm.messages.asReversed()) { m ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start) {
                    if (isGroup && !m.mine) Text(vm.contacts[m.sender] ?: m.sender.take(8),
                        style = MaterialTheme.typography.labelSmall)
                    Card { Text(m.text, Modifier.padding(12.dp)) }
                    if (m.mine) Text(listOf("Miandry", "Lasa", "Voaray")[m.status],
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(draft, { draft = it.take(2000) }, Modifier.weight(1f), label = { Text("Hafatra") })
            TextButton(onClick = { vm.send(draft); draft = "" }, enabled = draft.isNotBlank()) { Text("Alefa") }
        }
    }
}

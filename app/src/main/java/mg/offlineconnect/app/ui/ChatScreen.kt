package mg.offlineconnect.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.offlineconnect.app.network.discovery.NearbyViewModel

@Composable
fun ChatScreen(vm: NearbyViewModel) {
    val peer = vm.chat ?: return
    var draft by rememberSaveable(peer) { mutableStateOf("") }
    val isGroup = peer.startsWith("g:")
    var showMembers by remember { mutableStateOf(false) }
    BackHandler { vm.openChat(null) }
    val primary = MaterialTheme.colorScheme.primary
    val title = vm.chatTitle(peer)

    Column(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding()) {
        // --- header
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ vm.openChat(null) }) { Text("←", fontSize = 22.sp, color = primary) }
            Avatar(title, peer, 40.dp, online = !isGroup && vm.ready(peer))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1)
                Text(
                    if (isGroup) "${vm.groupMemberIds(peer).size} mpikambana"
                    else if (vm.ready(peer)) "Misy lalana · voaaro" else "Tsy misy lalana: miandry",
                    fontSize = 12.sp, color = OcGray)
            }
            if (!isGroup) {
                IconButton({ vm.call(peer) }, enabled = vm.canCall(peer)) {
                    Icon(Icons.Default.Call, contentDescription = "Antso audio", tint = primary)
                }
                VideoCallButton(vm, peer, vm.canCall(peer))
            } else {
                IconButton({ showMembers = true }) { Icon(Icons.Default.Info, contentDescription = "Mpikambana", tint = primary) }
                IconButton({ vm.deleteGroup(peer) }) { Icon(Icons.Default.Delete, contentDescription = "Fafao", tint = OcGray) }
            }
        }
        HorizontalDivider(color = Color(0xFFE5E5EA))
        if (showMembers) GroupMembersDialog(vm, peer) { showMembers = false }
        if (vm.error.isNotEmpty())
            Text(vm.error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(8.dp))

        // --- hafatra
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp), reverseLayout = true) {
            items(vm.messages.asReversed()) { m ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start) {
                    if (isGroup && !m.mine) Text(vm.contacts[m.sender] ?: m.sender.take(8),
                        fontSize = 11.sp, color = OcGray, modifier = Modifier.padding(start = 6.dp, bottom = 2.dp))
                    Box(
                        Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(18.dp))
                            .background(if (m.mine) primary else OcBubbleGray)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) { Text(m.text, color = if (m.mine) Color.White else Color(0xFF1B1B1F)) }
                    if (m.mine) Text(listOf("Miandry…", "✓ Lasa", "✓✓ Voaray")[m.status],
                        fontSize = 10.sp, color = OcGray, modifier = Modifier.padding(end = 6.dp, top = 2.dp))
                }
            }
        }

        // --- fampidirana hafatra
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(
                draft, { draft = it.take(2000) }, Modifier.weight(1f),
                placeholder = { Text("Hafatra") }, shape = RoundedCornerShape(24.dp), maxLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedContainerColor = OcBubbleGray, unfocusedContainerColor = OcBubbleGray))
            Spacer(Modifier.width(8.dp))
            IconButton(
                { vm.send(draft); draft = "" }, enabled = draft.isNotBlank(),
                modifier = Modifier.clip(CircleShape).background(if (draft.isNotBlank()) primary else OcBubbleGray)
            ) { Icon(Icons.Default.Send, contentDescription = "Alefa", tint = if (draft.isNotBlank()) Color.White else OcGray) }
        }
    }
}

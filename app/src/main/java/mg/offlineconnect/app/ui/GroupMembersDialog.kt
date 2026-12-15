package mg.offlineconnect.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import mg.offlineconnect.app.network.discovery.NearbyViewModel

/** Mpikambana ao amin'ny vondrona. Ny tompony (mpamorona) ihany no afaka manampy / manala. */
@Composable
fun GroupMembersDialog(vm: NearbyViewModel, key: String, onDismiss: () -> Unit) {
    val g = vm.groups.firstOrNull { it.id == key.removePrefix("g:") }
    val owner = vm.isGroupOwner(key)
    fun who(id: String) = if (id == vm.nodeId) "Ianao" else (vm.contacts[id] ?: id.take(8))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(g?.name ?: "Vondrona") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (g == null) { Text("Tsy hita intsony ny vondrona"); return@Column }
                Text(if (g.owner.isEmpty()) "Vondrona taloha: tsy azo ovaina" else "Tompony: ${who(g.owner)}")
                g.members.forEach { m ->
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(who(m))
                        if (owner && m != vm.nodeId)
                            TextButton({ vm.removeMember(key, m) }, enabled = g.members.size > 2) { Text("Esory") }
                    }
                }
                if (owner) {
                    val others = vm.groupChatCandidates().filterKeys { it !in g.members }
                    if (others.isNotEmpty()) Text("Ampidirina:")
                    others.forEach { (id, name) ->
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(name)
                            TextButton({ vm.addMember(key, id) }) { Text("Ampio") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Akatony") } }
    )
}

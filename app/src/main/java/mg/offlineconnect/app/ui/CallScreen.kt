package mg.offlineconnect.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import mg.offlineconnect.app.network.discovery.CallState
import mg.offlineconnect.app.network.discovery.NearbyViewModel

@Composable
fun CallScreen(vm: NearbyViewModel) {
    val view = LocalView.current
    val ctx = LocalContext.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Camera: mandeha rehefa ACTIVE + vidéo + camOn; miova rehefa mivadika camera
    LaunchedEffect(vm.callState, vm.callVideo, vm.camOn, vm.frontCam) {
        val owner = ctx as? LifecycleOwner
        if (vm.callState == CallState.ACTIVE && vm.callVideo && vm.camOn && owner != null)
            vm.startCamera(ctx, owner)
        else vm.stopCamera()
    }
    DisposableEffect(Unit) { onDispose { vm.stopCamera() } }

    // Mpandray: angatahana ny alalana camera alohan'ny hekena ny antso vidéo
    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        vm.setCamAllowed(ok)
        vm.answer(true)
    }

    BackHandler { }
    val peer = vm.callPeer ?: return
    val who = if (vm.groupHost || vm.callGroup) "Antso vondrona" else (vm.contacts[peer] ?: peer.take(8))
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally
    ) {
        Avatar(who, peer, 96.dp)
        Text(who, style = MaterialTheme.typography.headlineMedium)
        Text(when (vm.callState) {
            CallState.OUTGOING -> "Miantso…"
            CallState.INCOMING -> if (vm.callVideo) "Antso vidéo miditra" else if (vm.callGroup) "Antso vondrona miditra" else "Antso audio miditra"
            CallState.ACTIVE -> if (vm.groupHost) "Antso vondrona: ${vm.groupMembers.size} mpandray" else "Antso mandeha"
            CallState.IDLE -> ""
        })
        if (vm.callState == CallState.ACTIVE && vm.callVideo) {
            val frame = vm.remoteFrame
            if (frame != null && vm.remoteCam) {
                Image(
                    bitmap = frame.asImageBitmap(), contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)
                )
            } else {
                Text(if (vm.remoteCam) "Miandry sary…" else "Camera any aminy: OFF (audio ihany)")
            }
        }
        if (vm.callState == CallState.ACTIVE && vm.secure) Text("🔒 Voasoratra (AES-256-GCM)", style = MaterialTheme.typography.bodySmall)
        if (vm.callState == CallState.ACTIVE) Text("↑ ${vm.kbpsUp} KB/s   ↓ ${vm.kbpsDown} KB/s", style = MaterialTheme.typography.bodySmall)
        if (vm.error.isNotEmpty()) Text(vm.error, color = MaterialTheme.colorScheme.error)
        when (vm.callState) {
            CallState.INCOMING -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button({
                    if (vm.callVideo) {
                        if (ctx.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            vm.setCamAllowed(true); vm.answer(true)
                        } else camLauncher.launch(Manifest.permission.CAMERA)
                    } else vm.answer(true)
                }) { Text("Ekena") }
                OutlinedButton({ vm.answer(false) }) { Text("Lavina") }
            }
            CallState.OUTGOING -> OutlinedButton({ vm.hangUp() }) { Text("Foano") }
            CallState.ACTIVE -> {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton({ vm.changeMuted(!vm.muted) }) { Text(if (vm.muted) "Micro OFF" else "Micro ON") }
                    OutlinedButton({ vm.changeSpeaker(!vm.speaker) }) { Text(if (vm.speaker) "Haut-parleur ON" else "Haut-parleur OFF") }
                }
                if (vm.callVideo) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton({ vm.toggleCam() }) { Text(if (vm.camOn) "Camera ON" else "Camera OFF") }
                        OutlinedButton({ vm.switchCamera() }, enabled = vm.camOn) {
                            Text(if (vm.frontCam) "Aloha → Aoriana" else "Aoriana → Aloha")
                        }
                    }
                }
                Button({ vm.hangUp() }, colors = ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFFE53935))) { Text("Ampitoviny") }
            }
            CallState.IDLE -> {}
        }
    }
}

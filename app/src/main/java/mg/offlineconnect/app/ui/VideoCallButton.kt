package mg.offlineconnect.app.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import mg.offlineconnect.app.network.discovery.NearbyViewModel

@Composable
fun VideoCallButton(vm: NearbyViewModel, peer: String, enabled: Boolean = true) {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.call(peer, true)
    }
    TextButton({
        if (ctx.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
            vm.call(peer, true)
        else launcher.launch(Manifest.permission.CAMERA)
    }, enabled = enabled) { Text("Antso vidéo") }
}

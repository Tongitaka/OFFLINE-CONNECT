package mg.offlineconnect.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.addCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import mg.offlineconnect.app.ui.OcColors
import mg.offlineconnect.app.communication.Notifier
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import mg.offlineconnect.app.network.discovery.NearbyViewModel
import mg.offlineconnect.app.ui.DiscoveryScreen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val vm: NearbyViewModel by viewModels()

    override fun onStart() { super.onStart(); Notifier.foreground = true }
    override fun onStop() { Notifier.foreground = false; super.onStop() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        // Back: raha mikaroka, mankany ambadika fa tsy manakatona (mba tsy ho very ny fifandraisana)
        onBackPressedDispatcher.addCallback(this) {
            if (vm.running) moveTaskToBack(true) else { isEnabled = false; onBackPressedDispatcher.onBackPressed() }
        }
        setContent {
            MaterialTheme(colorScheme = OcColors) {
                Surface(Modifier.fillMaxSize()) { PermissionScreen { DiscoveryScreen(vm) } }
            }
        }
    }
}

@Composable
private fun PermissionScreen(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var missing by remember { mutableStateOf(Permissions.missing(context)) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { missing = Permissions.missing(context) }

    // Notification: fangatahana misaraka, tsy manakana ny app raha lavina
    val notif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    if (missing.isEmpty()) {
        LaunchedEffect(Unit) {
            if (Build.VERSION.SDK_INT >= 33 &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        content(); return
    }
    Column(Modifier.safeDrawingPadding().padding(24.dp), Arrangement.spacedBy(16.dp)) {
        Text("OFFLINE CONNECT", style = MaterialTheme.typography.headlineMedium)
            Text("Permission tsy mbola nomena: ${missing.size}")
            missing.forEach { Text("• " + it.substringAfterLast('.')) }
            Button(onClick = { launcher.launch(Permissions.required()) }) { Text("Omeo alalana") }
    }
}

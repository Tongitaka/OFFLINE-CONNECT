package mg.offlineconnect.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val palette = listOf(0xFF6A2EF0, 0xFF0EA5E9, 0xFFF97316, 0xFF10B981, 0xFFEC4899, 0xFF8B5CF6, 0xFFEAB308, 0xFF14B8A6)

/** Sary boribory misy litera voalohany (tsy mbola misy sary profil). */
@Composable
fun Avatar(label: String, seed: String, size: Dp = 48.dp, online: Boolean = false) {
    val color = Color(palette[(seed.hashCode() and 0x7fffffff) % palette.size])
    val initial = label.trim().firstOrNull()?.uppercase() ?: "?"
    Box(Modifier.size(size)) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
        }
        if (online) {
            Box(
                Modifier.size(size / 4).align(Alignment.BottomEnd).clip(CircleShape)
                    .background(Color(0xFF22C55E)).border(2.dp, Color.White, CircleShape)
            )
        }
    }
}

fun timeLabel(ms: Long): String {
    if (ms <= 0) return ""
    val f = if (System.currentTimeMillis() - ms < 86_400_000L) "HH:mm" else "dd/MM"
    return SimpleDateFormat(f, Locale.US).format(Date(ms))
}

package mg.offlineconnect.app.ui

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val OcPurple = Color(0xFF6A2EF0)
val OcGray = Color(0xFF8A8A93)
val OcBubbleGray = Color(0xFFEFEFF3)

val OcColors = lightColorScheme(
    primary = OcPurple, onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DEFF), onPrimaryContainer = Color(0xFF21005D),
    secondaryContainer = Color(0xFFE9DEFF), onSecondaryContainer = Color(0xFF21005D),
    background = Color.White, onBackground = Color(0xFF1B1B1F),
    surface = Color.White, onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFF1F1F4), onSurfaceVariant = Color(0xFF55555C),
    error = Color(0xFFD32F2F)
)

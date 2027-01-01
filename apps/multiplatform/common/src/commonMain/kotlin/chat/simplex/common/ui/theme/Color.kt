package chat.simplex.common.ui.theme

import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.math.cos
import kotlin.math.sin

fun oklch(L: Float, C: Float, H: Float, alpha: Float = 1f): Color {
  val hRad = H * (Math.PI.toFloat() / 180f)
  return Color(L, C * cos(hRad), C * sin(hRad), alpha, ColorSpaces.Oklab)
}

val Indigo = Color(0xFF9966FF)
val SimplexBlue = Color(0, 136, 255, 255)  // If this value changes also need to update #0088ff in string resource files
val SimplexGreen = Color(46, 184, 92, 255)
val SecretColor = Color(0x40808080)
val CircleSky = Color(0xFF0B6BCB)
val CircleSkyDark = Color(0xFF084E96)
val CircleSun = Color(0xFFFFC93C)
val CircleSunDark = Color(0xFFE0A800)
val CircleCoral = Color(0xFFFF6B4A)
val CircleMint = Color(0xFF2FBF8F)
val CircleCream = Color(0xFFFFF6E8)
val CircleInk = Color(0xFF1C2430)
val CircleNight = Color(0xFF172033)
val CircleNightSurface = Color(0xFF243152)
val LightGray = Color(232, 240, 250, 255)
val DarkGray = Color(36, 49, 82, 255)
val HighOrLowlight = Color(139, 135, 134, 255)
val MessagePreviewDark = Color(214, 222, 235, 255)
val MessagePreviewLight = Color(28, 36, 48, 255)
val ToolbarLight = Color(220, 232, 246, 18)
val ToolbarDark = Color(80, 96, 128, 18)
val SettingsSecondaryLight = Color(186, 206, 230, 90)
val GroupDark = Color(80, 96, 128, 60)
val IncomingCallLight = Color(255, 246, 232, 255)
val WarningOrange = Color(255, 127, 0, 255)
val WarningYellow = Color(255, 192, 0, 255)
val FileLight = Color(176, 196, 220, 255)
val FileDark = Color(92, 108, 138, 255)

val MenuTextColor: Color @Composable get () = if (isInDarkTheme()) LocalContentColor.current.copy(alpha = 0.8f) else Color.Black
val NoteFolderIconColor: Color @Composable get() = MaterialTheme.appColors.primaryVariant2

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
val CircleBlue = Color(0xFF365C9A)
val CircleBlueDark = Color(0xFF2A4A7C)
val CircleOrange = Color(0xFFD58C40)
val CircleGreen = Color(0xFF5F9C87)
val CircleNavy = Color(0xFF142847)
val CircleCream = Color(0xFFFCF7EC)
val CircleSky = CircleBlue
val CircleSkyDark = CircleBlueDark
val CircleSun = CircleOrange
val CircleSunDark = Color(0xFFB8732E)
val CircleCoral = CircleOrange
val CircleMint = CircleGreen
val CircleInk = CircleNavy
val CircleNight = CircleNavy
val CircleNightSurface = Color(0xFF1C3458)
val LightGray = Color(232, 236, 242, 255)
val DarkGray = Color(28, 52, 88, 255)
val HighOrLowlight = Color(90, 104, 128, 255)
val MessagePreviewDark = Color(214, 222, 235, 255)
val MessagePreviewLight = Color(20, 40, 71, 255)
val ToolbarLight = Color(220, 226, 236, 18)
val ToolbarDark = Color(80, 96, 128, 18)
val SettingsSecondaryLight = Color(186, 206, 230, 90)
val GroupDark = Color(80, 96, 128, 60)
val IncomingCallLight = Color(252, 247, 236, 255)
val WarningOrange = Color(255, 127, 0, 255)
val WarningYellow = Color(255, 192, 0, 255)
val FileLight = Color(176, 196, 220, 255)
val FileDark = Color(92, 108, 138, 255)

val MenuTextColor: Color @Composable get () = if (isInDarkTheme()) LocalContentColor.current.copy(alpha = 0.8f) else CircleNavy
val NoteFolderIconColor: Color @Composable get() = MaterialTheme.appColors.primaryVariant2

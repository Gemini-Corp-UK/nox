package chat.simplex.common.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CircleMark(
  modifier: Modifier = Modifier,
  size: Dp = 120.dp,
) {
  Canvas(modifier.size(size)) {
    val stroke = this.size.minDimension * 0.18f
    val inset = stroke / 2f + this.size.minDimension * 0.03f
    val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
    val topLeft = Offset(inset, inset)
    val style = Stroke(width = stroke, cap = StrokeCap.Round)
    drawArc(CircleOrange, startAngle = 125f, sweepAngle = 95f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
    drawArc(CircleBlue, startAngle = 232f, sweepAngle = 100f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
    drawArc(CircleGreen, startAngle = 344f, sweepAngle = 100f, useCenter = false, topLeft = topLeft, size = arcSize, style = style)
  }
}

@Composable
fun CircleWordmark(
  modifier: Modifier = Modifier,
  color: Color = if (isInDarkTheme()) CircleCream else CircleNavy,
  fontSize: androidx.compose.ui.unit.TextUnit = 42.sp,
) {
  Text(
    "circle.",
    modifier = modifier,
    color = color,
    fontFamily = Inter,
    fontWeight = FontWeight.Bold,
    fontSize = fontSize,
  )
}

@Composable
fun CircleLockup(
  modifier: Modifier = Modifier,
  markSize: Dp = 128.dp,
  showTagline: Boolean = true,
  wordmarkColor: Color = if (isInDarkTheme()) CircleCream else CircleNavy,
  taglineColor: Color = CircleBlue,
  wordmarkSize: androidx.compose.ui.unit.TextUnit = 42.sp,
) {
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    CircleMark(size = markSize)
    Spacer(Modifier.height(12.dp))
    CircleWordmark(color = wordmarkColor, fontSize = wordmarkSize)
    if (showTagline) {
      Spacer(Modifier.height(6.dp))
      Text(
        "Your people. Your circle.",
        color = taglineColor,
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
      )
    }
  }
}

@Composable
fun CircleHeaderLockup(
  modifier: Modifier = Modifier,
  markSize: Dp = 28.dp,
) {
  Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    CircleMark(size = markSize)
    CircleWordmark(fontSize = 22.sp, color = MaterialTheme.colors.onBackground)
  }
}

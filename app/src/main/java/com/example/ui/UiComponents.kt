package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ColorRules
import com.example.model.SignalColor
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalGreenContainer
import com.example.ui.theme.SignalGreenGlow
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalRedContainer
import com.example.ui.theme.SignalRedGlow
import com.example.ui.theme.SignalViolet
import com.example.ui.theme.SignalVioletContainer
import com.example.ui.theme.SignalVioletGlow
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun SignalColor.toComposeColor(): Color = when (this) {
  SignalColor.GREEN -> SignalGreen
  SignalColor.RED -> SignalRed
  SignalColor.VIOLET -> SignalViolet
}

fun SignalColor.toGlowColor(): Color = when (this) {
  SignalColor.GREEN -> SignalGreenGlow
  SignalColor.RED -> SignalRedGlow
  SignalColor.VIOLET -> SignalVioletGlow
}

fun SignalColor.toContainerColor(): Color = when (this) {
  SignalColor.GREEN -> SignalGreenContainer
  SignalColor.RED -> SignalRedContainer
  SignalColor.VIOLET -> SignalVioletContainer
}

@Composable
fun SimulatorDisclaimerBanner(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .testTag("simulator_info_banner"),
    shape = RoundedCornerShape(50),
    color = SurfaceCardElevated.copy(alpha = 0.85f),
    border = BorderStroke(1.dp, OutlineSubtle),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .clip(CircleShape)
          .background(CyberCyan),
      )
      Text(
        text = stringResource(R.string.simulator_badge),
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
      Icon(
        imageVector = Icons.Outlined.Info,
        contentDescription = stringResource(R.string.simulator_info_title),
        tint = CyberCyan,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}

@Composable
fun DigitOrb(
  digit: Int,
  size: Dp = 44.dp,
  isInteractive: Boolean = false,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val primary = ColorRules.primaryColorForDigit(digit)
  val hasViolet = ColorRules.hasViolet(digit)
  val primaryColor = primary.toComposeColor()
  val glowColor = primary.toGlowColor()

  val clickModifier = if (onClick != null) {
    Modifier
      .minimumInteractiveComponentSize()
      .clip(CircleShape)
      .clickable(onClick = onClick)
  } else {
    Modifier.clip(CircleShape)
  }

  val desc = buildString {
    append("Digit $digit, ${primary.label}")
    if (hasViolet) append(" and Violet")
  }

  Box(
    modifier = modifier
      .size(size)
      .then(clickModifier)
      .semantics { contentDescription = desc },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      if (hasViolet) {
        drawArc(
          color = primaryColor,
          startAngle = -90f,
          sweepAngle = 180f,
          useCenter = true,
        )
        drawArc(
          color = SignalViolet,
          startAngle = 90f,
          sweepAngle = 180f,
          useCenter = true,
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.28f),
          style = Stroke(width = 1.5.dp.toPx()),
        )
      } else {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(glowColor, primaryColor),
            center = Offset(this.size.width * 0.35f, this.size.height * 0.3f),
            radius = this.size.minDimension * 0.75f,
          ),
        )
        if (isInteractive) {
          drawCircle(
            color = Color.White.copy(alpha = 0.2f),
            style = Stroke(width = 1.2.dp.toPx()),
          )
        }
      }
    }
    Text(
      text = digit.toString(),
      style = MaterialTheme.typography.titleMedium.copy(
        fontSize = if (size >= 44.dp) 18.sp else 13.sp,
        fontWeight = FontWeight.Bold,
      ),
      color = TextPrimary,
    )
  }
}

@Composable
fun ConfidenceGauge(
  confidencePercent: Int,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val animatedSweep by animateFloatAsState(
    targetValue = (confidencePercent / 100f) * 260f,
    animationSpec = tween(durationMillis = 450),
    label = "confidence_sweep",
  )

  Box(
    modifier = modifier.size(96.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val strokeWidth = 8.dp.toPx()
      val pad = strokeWidth / 2f
      val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
      drawArc(
        color = OutlineSubtle,
        startAngle = 140f,
        sweepAngle = 260f,
        useCenter = false,
        topLeft = Offset(pad, pad),
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
      drawArc(
        color = accentColor,
        startAngle = 140f,
        sweepAngle = animatedSweep,
        useCenter = false,
        topLeft = Offset(pad, pad),
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "${confidencePercent}%",
        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
        color = TextPrimary,
      )
      Text(
        text = stringResource(R.string.label_confidence),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = TextSecondary,
      )
    }
  }
}

@Composable
fun ProbabilitySpectrumBar(
  greenProb: Float,
  violetProb: Float,
  redProb: Float,
  modifier: Modifier = Modifier,
) {
  val gAnim by animateFloatAsState(targetValue = greenProb.coerceAtLeast(0.05f), label = "gProb")
  val vAnim by animateFloatAsState(targetValue = violetProb.coerceAtLeast(0.05f), label = "vProb")
  val rAnim by animateFloatAsState(targetValue = redProb.coerceAtLeast(0.05f), label = "rProb")

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(10.dp)
        .clip(RoundedCornerShape(50))
        .border(1.dp, OutlineSubtle, RoundedCornerShape(50)),
    ) {
      Box(
        modifier = Modifier
          .weight(gAnim)
          .height(10.dp)
          .background(SignalGreen),
      )
      Box(
        modifier = Modifier
          .weight(vAnim)
          .height(10.dp)
          .background(SignalViolet),
      )
      Box(
        modifier = Modifier
          .weight(rAnim)
          .height(10.dp)
          .background(SignalRed),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      SpectrumLegendDot("Green ${(greenProb * 100).toInt()}%", SignalGreen)
      SpectrumLegendDot("Violet ${(violetProb * 100).toInt()}%", SignalViolet)
      SpectrumLegendDot("Red ${(redProb * 100).toInt()}%", SignalRed)
    }
  }
}

@Composable
private fun SpectrumLegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
    )
  }
}

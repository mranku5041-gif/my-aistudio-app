package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RoundEntity
import com.example.model.PredictionStrategy
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SignalViolet
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun MatrixScreen(
  state: ChromaUiState,
  modifier: Modifier = Modifier,
) {
  val summary = state.summary

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp)
        .testTag("matrix_screen_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = stringResource(R.string.matrix_title),
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiTile(
            label = "Hit Rate",
            value = String.format(Locale.US, "%.1f%%", summary.hitRatePercent),
            accent = SignalGreen,
            modifier = Modifier.weight(1f),
          )
          KpiTile(
            label = "Best Streak",
            value = "${summary.bestStreak}x",
            accent = CyberCyan,
            modifier = Modifier.weight(1f),
          )
          KpiTile(
            label = "Rounds",
            value = "${summary.totalRounds}",
            accent = AmberGold,
            modifier = Modifier.weight(1f),
          )
        }
      }

      if (state.rounds.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceCard),
            border = BorderStroke(1.dp, OutlineSubtle),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text = stringResource(R.string.matrix_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }
        }
      } else {
        item {
          BeadPlateRoadmapCard(roundsNewestFirst = state.rounds)
        }

        item {
          ColorAndSizeDistributionCard(state = state)
        }

        item {
          DigitHeatmapCard(
            digitCounts = summary.digitCounts,
            total = summary.totalRounds,
          )
        }

        item {
          StrategyBenchmarkCard(strategyAccuracy = summary.strategyAccuracy)
        }
      }
    }
  }
}

@Composable
private fun KpiTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.dp, OutlineSubtle),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = accent,
      )
    }
  }
}

@Composable
private fun BeadPlateRoadmapCard(roundsNewestFirst: List<RoundEntity>) {
  val chrono = roundsNewestFirst.asReversed().takeLast(60)
  val columns = chrono.chunked(6)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.dp, OutlineSubtle),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.matrix_bead_plate),
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Text(
          text = "Last ${chrono.size}",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(columns) { col ->
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            for (rowIdx in 0 until 6) {
              if (rowIdx < col.size) {
                DigitOrb(digit = col[rowIdx].actualDigit, size = 34.dp)
              } else {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(SurfaceCardElevated.copy(alpha = 0.5f))
                    .border(1.dp, OutlineSubtle, CircleShape),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ColorAndSizeDistributionCard(state: ChromaUiState) {
  val s = state.summary
  val total = s.totalRounds.coerceAtLeast(1)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.dp, OutlineSubtle),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.matrix_color_split),
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )

      DistributionRow("Green (1,3,5,7,9)", s.greenCount, total, SignalGreen)
      DistributionRow("Red (0,2,4,6,8)", s.redCount, total, SignalRed)
      DistributionRow("Violet (0,5)", s.violetCount, total, SignalViolet)

      Spacer(modifier = Modifier.height(2.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = SurfaceCardElevated,
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("BIG (5–9)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
              text = "${s.bigCount} (${(s.bigCount * 100) / total}%)",
              style = MaterialTheme.typography.titleMedium,
              color = CyberCyan,
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = SurfaceCardElevated,
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text("SMALL (0–4)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(
              text = "${s.smallCount} (${(s.smallCount * 100) / total}%)",
              style = MaterialTheme.typography.titleMedium,
              color = AmberGold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DistributionRow(label: String, count: Int, total: Int, color: Color) {
  val ratio = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
      Text(
        text = "$count (${(ratio * 100).toInt()}%)",
        style = MaterialTheme.typography.labelMedium,
        color = TextPrimary,
      )
    }
    LinearProgressIndicator(
      progress = { ratio },
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(50)),
      color = color,
      trackColor = SurfaceCardElevated,
    )
  }
}

@Composable
private fun DigitHeatmapCard(
  digitCounts: Map<Int, Int>,
  total: Int,
) {
  val maxCount = (digitCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.dp, OutlineSubtle),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.matrix_digit_heatmap),
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        (0..9).forEach { digit ->
          val count = digitCounts[digit] ?: 0
          val heightRatio = (count.toFloat() / maxCount).coerceIn(0.12f, 1f)
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "$count",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
            Box(
              modifier = Modifier
                .width(18.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SurfaceCardElevated),
              contentAlignment = Alignment.BottomCenter,
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height((64f * heightRatio).dp)
                  .clip(RoundedCornerShape(6.dp))
                  .background(
                    when (digit) {
                      0, 5 -> SignalViolet
                      1, 3, 7, 9 -> SignalGreen
                      else -> SignalRed
                    },
                  ),
              )
            }
            DigitOrb(digit = digit, size = 26.dp)
          }
        }
      }
      Text(
        text = "Total samples analyzed: $total",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
  }
}

@Composable
private fun StrategyBenchmarkCard(
  strategyAccuracy: Map<PredictionStrategy, Pair<Int, Int>>,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.dp, OutlineSubtle),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.matrix_strategy_bench),
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
      )
      PredictionStrategy.entries.forEach { strategy ->
        val (hits, total) = strategyAccuracy[strategy] ?: (0 to 0)
        val pct = if (total > 0) (hits * 100f / total) else 0f
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceCardElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strategy.title,
              style = MaterialTheme.typography.labelLarge,
              color = TextPrimary,
            )
            Text(
              text = "$hits / $total hits",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
          }
          Text(
            text = if (total > 0) String.format(Locale.US, "%.1f%%", pct) else "—",
            style = MaterialTheme.typography.titleMedium,
            color = if (pct >= 50f) SignalGreen else TextSecondary,
          )
        }
      }
    }
  }
}

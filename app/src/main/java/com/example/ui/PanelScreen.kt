package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PredictionStrategy
import com.example.model.RoundInterval
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianBg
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
fun PanelScreen(
  state: ChromaUiState,
  onSelectStrategy: (PredictionStrategy) -> Unit,
  onSelectStake: (Int) -> Unit,
  onSimulateOne: () -> Unit,
  onSimulateTen: () -> Unit,
  onLogDigit: (Int) -> Unit,
  onShowInfo: () -> Unit,
  onAskGemini: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
            )
            SimulatorDisclaimerBanner(
              onClick = onShowInfo,
              modifier = Modifier.padding(top = 4.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, OutlineSubtle),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.End,
            ) {
              Text(
                text = stringResource(R.string.label_practice_bankroll),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = "${state.summary.virtualCredits}",
                  style = MaterialTheme.typography.titleMedium,
                  color = AmberGold,
                )
                Spacer(modifier = Modifier.width(4.dp))
                val delta = state.summary.netCreditsDelta
                val deltaText = if (delta >= 0) "+$delta" else "$delta"
                Text(
                  text = deltaText,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (delta >= 0) SignalGreen else SignalRed,
                )
              }
            }
          }
        }
      }

      item {
        HeroPredictionCard(state = state)
      }

      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onAskGemini)
            .testTag("panel_ask_gemini_card"),
          shape = RoundedCornerShape(16.dp),
          color = SurfaceCardElevated,
          border = BorderStroke(1.dp, SignalViolet.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = SignalViolet,
                modifier = Modifier.size(20.dp),
              )
              Column {
                Text(
                  text = stringResource(R.string.ai_ask_cta),
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
                Text(
                  text = "Get live Gemini sequence brief & strategy chat",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
            }
            Text(
              text = "ANALYZE",
              style = MaterialTheme.typography.labelMedium,
              color = CyberCyan,
            )
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = stringResource(R.string.label_strategy_engine),
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(PredictionStrategy.entries) { strategy ->
              val selected = strategy == state.selectedStrategy
              FilterChip(
                selected = selected,
                onClick = { onSelectStrategy(strategy) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("strategy_chip_${strategy.name.lowercase()}"),
                label = {
                  Text(
                    text = strategy.title,
                    style = MaterialTheme.typography.labelLarge,
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.AutoGraph,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = CyberCyan.copy(alpha = 0.18f),
                  selectedLabelColor = CyberCyan,
                  selectedLeadingIconColor = CyberCyan,
                  containerColor = SurfaceCard,
                  labelColor = TextSecondary,
                ),
                border = FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = OutlineSubtle,
                  selectedBorderColor = CyberCyan,
                ),
              )
            }
          }
        }
      }

      item {
        SimulationControlCard(
          selectedStake = state.virtualStake,
          onSelectStake = onSelectStake,
          onSimulateOne = onSimulateOne,
          onSimulateTen = onSimulateTen,
        )
      }

      item {
        OutcomeKeypadCard(onLogDigit = onLogDigit)
      }

      item {
        RecentTapeCard(state = state)
      }

      item {
        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun HeroPredictionCard(state: ChromaUiState) {
  val signal = state.currentSignal
  val accentColor by animateColorAsState(
    targetValue = signal.predictedColor.toComposeColor(),
    animationSpec = tween(400),
    label = "signal_accent",
  )

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("hero_prediction_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_panel_hero_bg),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .matchParentSize()
          .alpha(0.32f),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                ObsidianBg.copy(alpha = 0.55f),
                SurfaceCard.copy(alpha = 0.92f),
              ),
            ),
          ),
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Period & Timer header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.label_period),
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
            Text(
              text = "#${state.nextPeriodNumber}",
              style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
              ),
              color = TextPrimary,
            )
          }

          Surface(
            shape = RoundedCornerShape(50),
            color = SurfaceCardElevated.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.45f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(16.dp),
              )
              val timerText = if (state.roundInterval == RoundInterval.MANUAL) {
                RoundInterval.MANUAL.label.uppercase(Locale.US)
              } else {
                String.format(Locale.US, "00:%02d", state.secondsRemaining)
              }
              Text(
                text = timerText,
                style = MaterialTheme.typography.labelLarge.copy(
                  fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                ),
                color = CyberCyan,
              )
            }
          }
        }

        // Main Signal + Confidence Gauge
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = stringResource(R.string.label_next_signal),
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .background(
                    Brush.radialGradient(
                      listOf(signal.predictedColor.toGlowColor(), accentColor),
                    ),
                  )
                  .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
              )
              Text(
                text = signal.predictedColor.label.uppercase(Locale.US),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp),
                color = accentColor,
              )
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = SurfaceCardElevated,
                border = BorderStroke(1.dp, OutlineSubtle),
              ) {
                Text(
                  text = signal.sizeClass.label.uppercase(Locale.US),
                  style = MaterialTheme.typography.labelSmall,
                  color = TextPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }

              if (signal.secondaryVioletAlert) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = SignalViolet.copy(alpha = 0.2f),
                  border = BorderStroke(1.dp, SignalViolet),
                ) {
                  Text(
                    text = stringResource(R.string.label_violet_alert),
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalViolet,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }

            // Top Candidate Digits
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "${stringResource(R.string.label_top_digits)}:",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
              signal.topDigits.forEach { d ->
                DigitOrb(digit = d, size = 30.dp)
              }
            }
          }

          Spacer(modifier = Modifier.width(12.dp))

          ConfidenceGauge(
            confidencePercent = signal.confidencePercent,
            accentColor = accentColor,
          )
        }

        // Probability Spectrum
        ProbabilitySpectrumBar(
          greenProb = signal.greenProb,
          violetProb = signal.violetProb,
          redProb = signal.redProb,
        )

        // Model Rationale
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = ObsidianBg.copy(alpha = 0.65f),
          border = BorderStroke(1.dp, OutlineSubtle),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = CyberCyan,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = signal.rationale,
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SimulationControlCard(
  selectedStake: Int,
  onSelectStake: (Int) -> Unit,
  onSimulateOne: () -> Unit,
  onSimulateTen: () -> Unit,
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.label_stake),
          style = MaterialTheme.typography.labelLarge,
          color = TextSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(10, 25, 50, 100).forEach { stake ->
            val selected = stake == selectedStake
            Surface(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelectStake(stake) }
                .testTag("stake_chip_$stake"),
              shape = RoundedCornerShape(10.dp),
              color = if (selected) AmberGold.copy(alpha = 0.2f) else SurfaceCardElevated,
              border = BorderStroke(1.dp, if (selected) AmberGold else OutlineSubtle),
            ) {
              Text(
                text = "$stake",
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) AmberGold else TextSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onSimulateOne,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("simulate_one_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberCyan,
            contentColor = ObsidianBg,
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_simulate_one),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onSimulateTen,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("simulate_ten_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberCyan),
        ) {
          Icon(
            imageVector = Icons.Rounded.Casino,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_simulate_ten),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun OutcomeKeypadCard(
  onLogDigit: (Int) -> Unit,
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.label_log_outcome),
        style = MaterialTheme.typography.labelLarge,
        color = TextSecondary,
      )
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          (0..4).forEach { digit ->
            DigitOrb(
              digit = digit,
              size = 50.dp,
              isInteractive = true,
              onClick = { onLogDigit(digit) },
              modifier = Modifier.testTag("digit_key_$digit"),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          (5..9).forEach { digit ->
            DigitOrb(
              digit = digit,
              size = 50.dp,
              isInteractive = true,
              onClick = { onLogDigit(digit) },
              modifier = Modifier.testTag("digit_key_$digit"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RecentTapeCard(state: ChromaUiState) {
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
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.label_recent_tape),
          style = MaterialTheme.typography.labelLarge,
          color = TextSecondary,
        )
        if (state.summary.totalRounds > 0) {
          Text(
            text = "Hit Rate ${String.format(Locale.US, "%.1f%%", state.summary.hitRatePercent)}",
            style = MaterialTheme.typography.labelMedium,
            color = SignalGreen,
          )
        }
      }

      if (state.rounds.isEmpty()) {
        Text(
          text = stringResource(R.string.empty_tape_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      } else {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(state.rounds.take(14), key = { it.id }) { round ->
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              DigitOrb(digit = round.actualDigit, size = 38.dp)
              Box(
                modifier = Modifier
                  .size(width = 16.dp, height = 4.dp)
                  .clip(RoundedCornerShape(50))
                  .background(if (round.isHit) SignalGreen else SignalRed.copy(alpha = 0.7f)),
              )
            }
          }
        }
      }
    }
  }
}

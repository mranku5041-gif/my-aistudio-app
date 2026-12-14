package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.RoundEntity
import com.example.model.PredictionStrategy
import com.example.model.RoundInterval
import com.example.model.SignalColor
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HistoryScreen(
  state: ChromaUiState,
  onSelectInterval: (RoundInterval) -> Unit,
  onToggleAutoSim: () -> Unit,
  onOpenImportDialog: () -> Unit,
  onOpenClearDialog: () -> Unit,
  onSelectFilter: (HistoryFilter) -> Unit,
  onDeleteRound: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filteredRounds = when (state.historyFilter) {
    HistoryFilter.ALL -> state.rounds
    HistoryFilter.HITS -> state.rounds.filter { it.isHit }
    HistoryFilter.MISSES -> state.rounds.filter { !it.isHit }
    HistoryFilter.MANUAL -> state.rounds.filter { !it.isSimulated }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp)
        .testTag("history_screen_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          text = stringResource(R.string.history_title),
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
      }

      item {
        LabControlsCard(
          roundInterval = state.roundInterval,
          autoSimulateOnTimer = state.autoSimulateOnTimer,
          onSelectInterval = onSelectInterval,
          onToggleAutoSim = onToggleAutoSim,
          onOpenImportDialog = onOpenImportDialog,
          onOpenClearDialog = onOpenClearDialog,
        )
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(HistoryFilter.entries) { filter ->
            val selected = filter == state.historyFilter
            FilterChip(
              selected = selected,
              onClick = { onSelectFilter(filter) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("history_filter_${filter.name.lowercase()}"),
              label = { Text(filter.label, style = MaterialTheme.typography.labelLarge) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyberCyan.copy(alpha = 0.18f),
                selectedLabelColor = CyberCyan,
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

      if (filteredRounds.isEmpty()) {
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
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text = stringResource(R.string.history_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }
        }
      } else {
        items(filteredRounds, key = { it.id }) { round ->
          RoundHistoryItemCard(
            round = round,
            onDelete = { onDeleteRound(round.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun LabControlsCard(
  roundInterval: RoundInterval,
  autoSimulateOnTimer: Boolean,
  onSelectInterval: (RoundInterval) -> Unit,
  onToggleAutoSim: () -> Unit,
  onOpenImportDialog: () -> Unit,
  onOpenClearDialog: () -> Unit,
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
          text = stringResource(R.string.label_timer_interval),
          style = MaterialTheme.typography.labelLarge,
          color = TextSecondary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          RoundInterval.entries.forEach { interval ->
            val selected = interval == roundInterval
            FilterChip(
              selected = selected,
              onClick = { onSelectInterval(interval) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("interval_chip_${interval.name.lowercase()}"),
              label = { Text(interval.label, style = MaterialTheme.typography.labelMedium) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                selectedLabelColor = CyberCyan,
                containerColor = SurfaceCardElevated,
                labelColor = TextSecondary,
              ),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.label_auto_sim),
          style = MaterialTheme.typography.bodyLarge,
          color = TextPrimary,
        )
        Switch(
          checked = autoSimulateOnTimer,
          onCheckedChange = { onToggleAutoSim() },
          modifier = Modifier.testTag("auto_simulate_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onOpenImportDialog,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("import_sequence_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberCyan,
            contentColor = ObsidianBg,
          ),
        ) {
          Icon(Icons.Rounded.Input, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.action_import_sequence),
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onOpenClearDialog,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("clear_history_button"),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalRed),
        ) {
          Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.action_clear_history),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}

@Composable
private fun RoundHistoryItemCard(
  round: RoundEntity,
  onDelete: () -> Unit,
) {
  val predictedColor = runCatching { SignalColor.valueOf(round.predictedColor) }
    .getOrDefault(SignalColor.GREEN)
  val strategy = runCatching { PredictionStrategy.valueOf(round.strategyName) }
    .getOrDefault(PredictionStrategy.MARKOV_MATRIX)
  val netDelta = round.creditsPayout - round.creditsWagered

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("history_round_${round.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.dp, OutlineSubtle),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      DigitOrb(digit = round.actualDigit, size = 44.dp)

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "#${round.periodNumber}",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = predictedColor.toContainerColor(),
          ) {
            Text(
              text = "Pred: ${predictedColor.label} (${round.confidencePercent}%)",
              style = MaterialTheme.typography.labelSmall,
              color = predictedColor.toGlowColor(),
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = "${strategy.shortTag} • ${if (round.isSimulated) "SIM" else "LOGGED"} • ${if (netDelta >= 0) "+$netDelta" else "$netDelta"} CR",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(
            if (round.isHit) SignalGreen.copy(alpha = 0.16f) else SignalRed.copy(alpha = 0.16f),
          )
          .padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Text(
          text = if (round.isHit) "HIT" else "MISS",
          style = MaterialTheme.typography.labelSmall,
          color = if (round.isHit) SignalGreen else SignalRed,
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("delete_round_${round.id}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = "Delete round ${round.periodNumber}",
          tint = TextSecondary,
        )
      }
    }
  }
}

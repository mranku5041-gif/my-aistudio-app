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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiBriefUiState
import com.example.ai.AiChatMessage
import com.example.model.SignalColor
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

@Composable
fun AiAnalystScreen(
  state: ChromaUiState,
  onAnalyzeSequence: () -> Unit,
  onSendMessage: (String) -> Unit,
  onClearChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var inputText by rememberSaveable { mutableStateOf("") }
  val quickPrompts = listOf(
    "Why did the engine pick ${state.currentSignal.predictedColor.label}?",
    "Is there a streak or parity bias right now?",
    "Recommend virtual unit sizing for this variance.",
  )

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp)
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.ai_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = stringResource(R.string.ai_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = CyberCyan,
          )
        }
        if (state.aiChatMessages.isNotEmpty()) {
          TextButton(
            onClick = onClearChat,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("ai_clear_chat_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteSweep,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.ai_clear_chat))
          }
        }
      }

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .testTag("ai_analyst_list"),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          StructuredBriefCard(
            briefState = state.aiBriefState,
            roundCount = state.rounds.size,
            onAnalyze = onAnalyzeSequence,
          )
        }

        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { prompt ->
              SuggestionChip(
                onClick = { onSendMessage(prompt) },
                enabled = !state.isChatStreaming,
                modifier = Modifier.heightIn(min = 48.dp),
                label = {
                  Text(
                    text = prompt,
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                colors = SuggestionChipDefaults.suggestionChipColors(
                  containerColor = SurfaceCard,
                  labelColor = TextPrimary,
                ),
                border = SuggestionChipDefaults.suggestionChipBorder(
                  enabled = true,
                  borderColor = OutlineSubtle,
                ),
              )
            }
          }
        }

        items(state.aiChatMessages, key = { it.id }) { msg ->
          ChatBubble(message = msg)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = inputText,
          onValueChange = { inputText = it },
          modifier = Modifier
            .weight(1f)
            .testTag("ai_chat_input"),
          placeholder = {
            Text(
              text = stringResource(R.string.ai_chat_placeholder),
              style = MaterialTheme.typography.bodyMedium,
            )
          },
          shape = RoundedCornerShape(16.dp),
          maxLines = 3,
        )
        IconButton(
          onClick = {
            if (inputText.isNotBlank() && !state.isChatStreaming) {
              val toSend = inputText
              inputText = ""
              onSendMessage(toSend)
            }
          },
          enabled = inputText.isNotBlank() && !state.isChatStreaming,
          modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
              if (inputText.isNotBlank() && !state.isChatStreaming) CyberCyan else SurfaceCardElevated,
            )
            .testTag("ai_send_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Send,
            contentDescription = stringResource(R.string.ai_send_description),
            tint = if (inputText.isNotBlank() && !state.isChatStreaming) ObsidianBg else TextSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun StructuredBriefCard(
  briefState: AiBriefUiState,
  roundCount: Int,
  onAnalyze: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("ai_brief_card"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = SurfaceCard),
    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.4f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = CyberCyan,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Sequence Brief ($roundCount rounds)",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
        }

        Button(
          onClick = onAnalyze,
          enabled = briefState !is AiBriefUiState.Loading,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("ai_analyze_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberCyan,
            contentColor = ObsidianBg,
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.ai_analyze_button),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      when (briefState) {
        AiBriefUiState.Idle -> {
          Text(
            text = stringResource(R.string.ai_empty_brief_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }

        AiBriefUiState.Loading -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = CyberCyan,
              strokeWidth = 2.5.dp,
            )
            Text(
              text = stringResource(R.string.ai_analyzing),
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
            )
          }
        }

        is AiBriefUiState.Error -> {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SignalRed.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.6f)),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = SignalRed,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = briefState.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextPrimary,
                )
              }
              OutlinedButton(
                onClick = onAnalyze,
                modifier = Modifier.heightIn(min = 48.dp),
                border = BorderStroke(1.dp, SignalRed.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
              ) {
                Text("Retry")
              }
            }
          }
        }

        is AiBriefUiState.Success -> {
          val brief = briefState.brief
          val suggestedSignal = runCatching { SignalColor.valueOf(brief.suggestedColor) }
            .getOrDefault(SignalColor.GREEN)
          val riskColor = when (brief.riskLevel) {
            "LOW" -> SignalGreen
            "HIGH" -> SignalRed
            else -> AmberGold
          }

          Text(
            text = brief.headline,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = suggestedSignal.toContainerColor(),
              border = BorderStroke(1.dp, suggestedSignal.toComposeColor()),
            ) {
              Text(
                text = "Lean: ${suggestedSignal.label}",
                style = MaterialTheme.typography.labelSmall,
                color = suggestedSignal.toGlowColor(),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = riskColor.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, riskColor),
            ) {
              Text(
                text = "Risk: ${brief.riskLevel}",
                style = MaterialTheme.typography.labelSmall,
                color = riskColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            brief.patternNotes.forEach { note ->
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("•", color = CyberCyan, style = MaterialTheme.typography.bodyMedium)
                Text(
                  text = note,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceCardElevated,
          ) {
            Text(
              text = brief.bankrollAdvice,
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChatBubble(message: AiChatMessage) {
  val isUser = message.isUser
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 520.dp),
      shape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (isUser) 16.dp else 4.dp,
        bottomEnd = if (isUser) 4.dp else 16.dp,
      ),
      color = when {
        message.isError -> SignalRed.copy(alpha = 0.16f)
        isUser -> CyberCyan.copy(alpha = 0.18f)
        else -> SurfaceCard
      },
      border = BorderStroke(
        1.dp,
        when {
          message.isError -> SignalRed
          isUser -> CyberCyan.copy(alpha = 0.45f)
          else -> OutlineSubtle
        },
      ),
    ) {
      Box(modifier = Modifier.padding(12.dp)) {
        if (!isUser && message.text.isEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              color = SignalViolet,
              strokeWidth = 2.dp,
            )
            Text(
              text = "Thinking…",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        } else {
          Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
          )
        }
      }
    }
  }
}

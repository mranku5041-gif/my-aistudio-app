package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiBriefUiState
import com.example.ai.AiChatMessage
import com.example.ai.GeminiPatternAnalyst
import com.example.data.AppDatabase
import com.example.data.RoundEntity
import com.example.data.RoundRepository
import com.example.engine.PredictionEngine
import com.example.model.AnalyticsSummary
import com.example.model.ColorRules
import com.example.model.PredictionSignal
import com.example.model.PredictionStrategy
import com.example.model.RoundInterval
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ChromaPulseVM"

enum class AppTab {
  PANEL,
  MATRIX,
  AI,
  HISTORY,
}

enum class HistoryFilter(val label: String) {
  ALL("All"),
  HITS("Hits"),
  MISSES("Misses"),
  MANUAL("Logged"),
}

data class ChromaUiState(
  val selectedTab: AppTab = AppTab.PANEL,
  val selectedStrategy: PredictionStrategy = PredictionStrategy.MARKOV_MATRIX,
  val roundInterval: RoundInterval = RoundInterval.FAST_30S,
  val autoSimulateOnTimer: Boolean = true,
  val secondsRemaining: Int = RoundInterval.FAST_30S.seconds,
  val virtualStake: Int = 25,
  val historyFilter: HistoryFilter = HistoryFilter.ALL,
  val rounds: List<RoundEntity> = emptyList(),
  val currentSignal: PredictionSignal = PredictionEngine.analyze(emptyList(), PredictionStrategy.MARKOV_MATRIX),
  val summary: AnalyticsSummary = AnalyticsSummary(),
  val nextPeriodNumber: String = "20261214-0001",
  val showInfoDialog: Boolean = false,
  val showImportDialog: Boolean = false,
  val showClearDialog: Boolean = false,
  val statusBannerMessage: String? = null,
  val aiBriefState: AiBriefUiState = AiBriefUiState.Idle,
  val aiChatMessages: List<AiChatMessage> = emptyList(),
  val isChatStreaming: Boolean = false,
)

private data class ControlsState(
  val selectedTab: AppTab = AppTab.PANEL,
  val selectedStrategy: PredictionStrategy = PredictionStrategy.MARKOV_MATRIX,
  val roundInterval: RoundInterval = RoundInterval.FAST_30S,
  val autoSimulateOnTimer: Boolean = true,
  val secondsRemaining: Int = RoundInterval.FAST_30S.seconds,
  val virtualStake: Int = 25,
  val historyFilter: HistoryFilter = HistoryFilter.ALL,
  val showInfoDialog: Boolean = false,
  val showImportDialog: Boolean = false,
  val showClearDialog: Boolean = false,
  val statusBannerMessage: String? = null,
)

private data class AiUiContainer(
  val briefState: AiBriefUiState = AiBriefUiState.Idle,
  val chatMessages: List<AiChatMessage> = emptyList(),
  val isChatStreaming: Boolean = false,
)

class ChromaPulseViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: RoundRepository =
    RoundRepository(AppDatabase.getInstance(application).roundDao())
  private val geminiAnalyst = GeminiPatternAnalyst()

  private val controls = MutableStateFlow(ControlsState())
  private val aiState = MutableStateFlow(AiUiContainer())
  private var timerJob: Job? = null
  private var nextMessageId = 1L

  val uiState: StateFlow<ChromaUiState> =
    combine(repository.roundsFlow, controls, aiState) { rounds, ctrl, ai ->
      val signal = PredictionEngine.analyze(rounds, ctrl.selectedStrategy)
      val summary = PredictionEngine.summarize(rounds)
      val nextIndex = rounds.size + 1
      val dateTag = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
      val period = String.format(Locale.US, "%s-%04d", dateTag, nextIndex)
      ChromaUiState(
        selectedTab = ctrl.selectedTab,
        selectedStrategy = ctrl.selectedStrategy,
        roundInterval = ctrl.roundInterval,
        autoSimulateOnTimer = ctrl.autoSimulateOnTimer,
        secondsRemaining = ctrl.secondsRemaining,
        virtualStake = ctrl.virtualStake,
        historyFilter = ctrl.historyFilter,
        rounds = rounds,
        currentSignal = signal,
        summary = summary,
        nextPeriodNumber = period,
        showInfoDialog = ctrl.showInfoDialog,
        showImportDialog = ctrl.showImportDialog,
        showClearDialog = ctrl.showClearDialog,
        statusBannerMessage = ctrl.statusBannerMessage,
        aiBriefState = ai.briefState,
        aiChatMessages = ai.chatMessages,
        isChatStreaming = ai.isChatStreaming,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = ChromaUiState(),
    )

  init {
    startOrRestartTimer()
  }

  private fun startOrRestartTimer() {
    timerJob?.cancel()
    val interval = controls.value.roundInterval
    if (interval == RoundInterval.MANUAL) {
      controls.update { it.copy(secondsRemaining = 0) }
      return
    }
    controls.update { it.copy(secondsRemaining = interval.seconds) }
    timerJob = viewModelScope.launch {
      while (true) {
        delay(1_000L)
        val current = controls.value
        if (current.roundInterval == RoundInterval.MANUAL) break
        if (current.secondsRemaining > 1) {
          controls.update { it.copy(secondsRemaining = it.secondsRemaining - 1) }
        } else {
          if (current.autoSimulateOnTimer && current.selectedTab == AppTab.PANEL) {
            simulateSingleRoundInternal()
          }
          controls.update { it.copy(secondsRemaining = it.roundInterval.seconds) }
        }
      }
    }
  }

  fun selectTab(tab: AppTab) {
    controls.update { it.copy(selectedTab = tab) }
  }

  fun openAiAnalystAndAnalyze() {
    controls.update { it.copy(selectedTab = AppTab.AI) }
    requestAiPatternBrief()
  }

  fun requestAiPatternBrief() {
    if (aiState.value.briefState is AiBriefUiState.Loading) return
    val snapshot = uiState.value
    viewModelScope.launch {
      aiState.update { it.copy(briefState = AiBriefUiState.Loading) }
      try {
        val brief = geminiAnalyst.generatePatternBrief(
          roundsNewestFirst = snapshot.rounds,
          currentSignal = snapshot.currentSignal,
          summary = snapshot.summary,
        )
        aiState.update { it.copy(briefState = AiBriefUiState.Success(brief)) }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Gemini brief timed out after failover attempt", e)
        aiState.update {
          it.copy(briefState = AiBriefUiState.Error("Analysis timed out. Please try again."))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini brief generation failed", e)
        aiState.update {
          it.copy(
            briefState = AiBriefUiState.Error(
              e.localizedMessage ?: "Failed to generate Gemini analysis.",
            ),
          )
        }
      }
    }
  }

  fun sendAiChatMessage(rawText: String) {
    val prompt = rawText.trim()
    if (prompt.isEmpty() || aiState.value.isChatStreaming) return

    val snapshot = uiState.value
    val priorMessages = aiState.value.chatMessages
    val userMsg = AiChatMessage(id = nextMessageId++, isUser = true, text = prompt)
    val assistantMsgId = nextMessageId++
    val placeholderReply = AiChatMessage(id = assistantMsgId, isUser = false, text = "")

    aiState.update {
      it.copy(
        chatMessages = it.chatMessages + userMsg + placeholderReply,
        isChatStreaming = true,
      )
    }

    viewModelScope.launch {
      try {
        val fullReply = geminiAnalyst.streamChatReply(
          userMessage = prompt,
          chatHistory = priorMessages,
          roundsNewestFirst = snapshot.rounds,
          currentSignal = snapshot.currentSignal,
          summary = snapshot.summary,
          onPartialText = { partial ->
            aiState.update { current ->
              current.copy(
                chatMessages = current.chatMessages.map { msg ->
                  if (msg.id == assistantMsgId) msg.copy(text = partial) else msg
                },
              )
            }
          },
        )
        if (fullReply.isBlank()) {
          aiState.update { current ->
            current.copy(
              isChatStreaming = false,
              chatMessages = current.chatMessages.map { msg ->
                if (msg.id == assistantMsgId) {
                  msg.copy(text = "Gemini returned an empty response.", isError = true)
                } else {
                  msg
                }
              },
            )
          }
        } else {
          aiState.update { current ->
            current.copy(
              isChatStreaming = false,
              chatMessages = current.chatMessages.map { msg ->
                if (msg.id == assistantMsgId) msg.copy(text = fullReply) else msg
              },
            )
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Gemini chat timed out after failover attempt", e)
        aiState.update { current ->
          current.copy(
            isChatStreaming = false,
            chatMessages = current.chatMessages.map { msg ->
              if (msg.id == assistantMsgId) {
                msg.copy(text = "Request timed out. Please try again.", isError = true)
              } else {
                msg
              }
            },
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini chat failed", e)
        val errMsg = e.localizedMessage ?: "Failed to get response from Gemini."
        aiState.update { current ->
          current.copy(
            isChatStreaming = false,
            chatMessages = current.chatMessages.map { msg ->
              if (msg.id == assistantMsgId) {
                msg.copy(text = errMsg, isError = true)
              } else {
                msg
              }
            },
          )
        }
      }
    }
  }

  fun clearAiChat() {
    aiState.update { it.copy(chatMessages = emptyList(), isChatStreaming = false) }
  }

  fun selectStrategy(strategy: PredictionStrategy) {
    controls.update { it.copy(selectedStrategy = strategy) }
  }

  fun selectInterval(interval: RoundInterval) {
    controls.update { it.copy(roundInterval = interval) }
    startOrRestartTimer()
  }

  fun toggleAutoSimulate() {
    controls.update { it.copy(autoSimulateOnTimer = !it.autoSimulateOnTimer) }
  }

  fun selectVirtualStake(stake: Int) {
    controls.update { it.copy(virtualStake = stake) }
  }

  fun setHistoryFilter(filter: HistoryFilter) {
    controls.update { it.copy(historyFilter = filter) }
  }

  fun setShowInfoDialog(show: Boolean) {
    controls.update { it.copy(showInfoDialog = show) }
  }

  fun setShowImportDialog(show: Boolean) {
    controls.update { it.copy(showImportDialog = show) }
  }

  fun setShowClearDialog(show: Boolean) {
    controls.update { it.copy(showClearDialog = show) }
  }

  fun clearStatusBanner() {
    controls.update { it.copy(statusBannerMessage = null) }
  }

  fun logManualDigit(digit: Int) {
    if (digit !in 0..9) return
    viewModelScope.launch {
      val snapshot = uiState.value
      val round = buildRoundEntity(
        history = snapshot.rounds,
        strategy = snapshot.selectedStrategy,
        actualDigit = digit,
        stake = snapshot.virtualStake,
        availableCredits = snapshot.summary.virtualCredits,
        isSimulated = false,
        indexOffset = 1,
        timestampMillis = System.currentTimeMillis(),
      )
      repository.addRound(round)
      if (controls.value.roundInterval != RoundInterval.MANUAL) {
        controls.update { it.copy(secondsRemaining = it.roundInterval.seconds) }
      }
    }
  }

  fun simulateSingleRound() {
    viewModelScope.launch {
      simulateSingleRoundInternal()
      if (controls.value.roundInterval != RoundInterval.MANUAL) {
        controls.update { it.copy(secondsRemaining = it.roundInterval.seconds) }
      }
    }
  }

  private suspend fun simulateSingleRoundInternal() {
    val snapshot = uiState.value
    val simulatedDigit = PredictionEngine.simulateNextDigit(snapshot.rounds)
    val round = buildRoundEntity(
      history = snapshot.rounds,
      strategy = snapshot.selectedStrategy,
      actualDigit = simulatedDigit,
      stake = snapshot.virtualStake,
      availableCredits = snapshot.summary.virtualCredits,
      isSimulated = true,
      indexOffset = 1,
      timestampMillis = System.currentTimeMillis(),
    )
    repository.addRound(round)
  }

  fun simulateBatch(count: Int = 10) {
    viewModelScope.launch {
      val workingHistory = uiState.value.rounds.toMutableList()
      val strategy = controls.value.selectedStrategy
      val stake = controls.value.virtualStake
      var runningCredits = uiState.value.summary.virtualCredits
      val baseTime = System.currentTimeMillis()
      val newEntities = mutableListOf<RoundEntity>()

      for (i in 0 until count) {
        val nextDigit = PredictionEngine.simulateNextDigit(workingHistory)
        val entity = buildRoundEntity(
          history = workingHistory,
          strategy = strategy,
          actualDigit = nextDigit,
          stake = stake,
          availableCredits = runningCredits,
          isSimulated = true,
          indexOffset = i + 1,
          timestampMillis = baseTime + i * 10L,
        )
        runningCredits = (runningCredits - entity.creditsWagered + entity.creditsPayout).coerceAtLeast(0)
        workingHistory.add(0, entity)
        newEntities.add(entity)
      }
      repository.addRounds(newEntities)
      val hits = newEntities.count { it.isHit }
      controls.update {
        it.copy(statusBannerMessage = "Simulated $count rounds: $hits/$count hits (${(hits * 100) / count}%)")
      }
    }
  }

  fun importDigitSequence(raw: String) {
    val parsed = PredictionEngine.parseDigitSequence(raw)
    if (parsed.isEmpty()) {
      controls.update {
        it.copy(statusBannerMessage = "No valid digits (0–9) found in sequence.")
      }
      return
    }
    viewModelScope.launch {
      val workingHistory = uiState.value.rounds.toMutableList()
      val strategy = controls.value.selectedStrategy
      val stake = controls.value.virtualStake
      var runningCredits = uiState.value.summary.virtualCredits
      val baseTime = System.currentTimeMillis()
      val newEntities = mutableListOf<RoundEntity>()

      parsed.forEachIndexed { idx, digit ->
        val entity = buildRoundEntity(
          history = workingHistory,
          strategy = strategy,
          actualDigit = digit,
          stake = stake,
          availableCredits = runningCredits,
          isSimulated = false,
          indexOffset = idx + 1,
          timestampMillis = baseTime + idx * 10L,
        )
        runningCredits = (runningCredits - entity.creditsWagered + entity.creditsPayout).coerceAtLeast(0)
        workingHistory.add(0, entity)
        newEntities.add(entity)
      }
      repository.addRounds(newEntities)
      controls.update {
        it.copy(
          showImportDialog = false,
          statusBannerMessage = "Analyzed ${newEntities.size} imported digits.",
        )
      }
    }
  }

  fun deleteRound(id: Long) {
    viewModelScope.launch {
      repository.deleteRound(id)
    }
  }

  fun clearHistory() {
    viewModelScope.launch {
      repository.clearAll()
      controls.update {
        it.copy(
          showClearDialog = false,
          statusBannerMessage = "Simulation history reset.",
        )
      }
    }
  }

  private fun buildRoundEntity(
    history: List<RoundEntity>,
    strategy: PredictionStrategy,
    actualDigit: Int,
    stake: Int,
    availableCredits: Int,
    isSimulated: Boolean,
    indexOffset: Int,
    timestampMillis: Long,
  ): RoundEntity {
    val signal = PredictionEngine.analyze(history, strategy)
    val isHit = ColorRules.matchesPrediction(signal.predictedColor, actualDigit)
    val effectiveStake = stake.coerceAtMost(availableCredits.coerceAtLeast(0))
    val multiplier = ColorRules.payoutMultiplier(signal.predictedColor, actualDigit)
    val payout = (effectiveStake * multiplier).toInt()
    val dateTag = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(timestampMillis))
    val period = String.format(Locale.US, "%s-%04d", dateTag, history.size + indexOffset)

    return RoundEntity(
      periodNumber = period,
      predictedColor = signal.predictedColor.name,
      predictedDigits = signal.topDigits.joinToString(","),
      confidencePercent = signal.confidencePercent,
      strategyName = strategy.name,
      actualDigit = actualDigit,
      isHit = isHit,
      creditsWagered = effectiveStake,
      creditsPayout = payout,
      isSimulated = isSimulated,
      timestampMillis = timestampMillis,
    )
  }
}

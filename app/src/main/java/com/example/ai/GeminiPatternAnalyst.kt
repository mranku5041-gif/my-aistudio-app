package com.example.ai

import android.util.Log
import com.example.data.RoundEntity
import com.example.model.AnalyticsSummary
import com.example.model.ColorRules
import com.example.model.PredictionSignal
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiPatternAnalyst"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class GeminiPatternBrief(
  val headline: String,
  val suggestedColor: String,
  val riskLevel: String,
  val patternNotes: List<String>,
  val bankrollAdvice: String,
)

sealed interface AiBriefUiState {
  data object Idle : AiBriefUiState
  data object Loading : AiBriefUiState
  data class Success(val brief: GeminiPatternBrief) : AiBriefUiState
  data class Error(val message: String) : AiBriefUiState
}

data class AiChatMessage(
  val id: Long,
  val isUser: Boolean,
  val text: String,
  val isError: Boolean = false,
)

class GeminiPatternAnalyst {

  private val analystSystemInstruction: Content = content {
    text(
      "You are the ChromaPulse Statistical Pattern Analyst. " +
        "ChromaPulse is an offline color-number probability simulator (digits 0-9: " +
        "1,3,5,7,9=Green; 0,2,4,6,8=Red; 0,5 also have Violet; 5-9=Big; 0-4=Small). " +
        "Analyze only the empirical sequences, Markov transition ratios, streaks, and practice-credit metrics provided. " +
        "Never claim guaranteed wins or real-money gambling hacks; be objective, concise, and mathematically grounded.",
    )
  }

  private val briefSchema = Schema.obj(
    properties = mapOf(
      "headline" to Schema.string(description = "Short 6-10 word tactical summary of the current sequence."),
      "suggestedColor" to Schema.enumeration(
        values = listOf("GREEN", "RED", "VIOLET"),
        description = "Statistical lean based on the recent sequence.",
      ),
      "riskLevel" to Schema.enumeration(
        values = listOf("LOW", "MODERATE", "HIGH"),
        description = "Variance and streak volatility level.",
      ),
      "patternNotes" to Schema.array(
        items = Schema.string(),
        description = "2 to 3 concise statistical observations from the recent rounds.",
      ),
      "bankrollAdvice" to Schema.string(description = "One-sentence virtual credit sizing or discipline tip."),
    ),
  )

  private fun createBriefModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = analystSystemInstruction,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = briefSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = analystSystemInstruction,
      generationConfig = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
    )

  private val primaryBriefModel by lazy {
    createBriefModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
  }

  private val fallbackBriefModel by lazy {
    createBriefModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
  }

  private val primaryChatModel by lazy {
    createChatModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
  }

  private val fallbackChatModel by lazy {
    createChatModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; failing over", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  suspend fun generatePatternBrief(
    roundsNewestFirst: List<RoundEntity>,
    currentSignal: PredictionSignal,
    summary: AnalyticsSummary,
  ): GeminiPatternBrief {
    val prompt = buildContextPrompt(roundsNewestFirst, currentSignal, summary) +
      "\nProduce the structured JSON pattern brief for the current session."

    val jsonString = runWithFallback(
      primary = primaryBriefModel,
      fallback = fallbackBriefModel,
    ) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
        }
      }
      buffer.toString()
    }

    if (jsonString.isBlank()) {
      throw IllegalStateException("Gemini returned an empty analysis response.")
    }

    val json = JSONObject(jsonString)
    val notesArray = json.optJSONArray("patternNotes")
    val notes = if (notesArray != null) {
      (0 until notesArray.length()).mapNotNull { idx ->
        notesArray.optString(idx).takeIf { it.isNotBlank() }
      }
    } else {
      emptyList()
    }

    return GeminiPatternBrief(
      headline = json.getString("headline"),
      suggestedColor = json.getString("suggestedColor"),
      riskLevel = json.getString("riskLevel"),
      patternNotes = notes,
      bankrollAdvice = json.getString("bankrollAdvice"),
    )
  }

  suspend fun streamChatReply(
    userMessage: String,
    chatHistory: List<AiChatMessage>,
    roundsNewestFirst: List<RoundEntity>,
    currentSignal: PredictionSignal,
    summary: AnalyticsSummary,
    onPartialText: (String) -> Unit,
  ): String {
    val contextSnapshot = buildContextPrompt(roundsNewestFirst, currentSignal, summary)
    val historyContents = buildList {
      add(content("user") { text("Current session telemetry:\n$contextSnapshot") })
      add(content("model") { text("Telemetry noted. Ask any question about the sequence or strategy.") })
      chatHistory.filter { !it.isError && it.text.isNotBlank() }.takeLast(8).forEach { msg ->
        add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
      }
    }

    return runWithFallback(
      primary = primaryChatModel,
      fallback = fallbackChatModel,
    ) { model ->
      val chat = model.startChat(history = historyContents)
      val accumulated = StringBuilder()
      chat.sendMessageStream(userMessage).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onPartialText(accumulated.toString())
        }
      }
      accumulated.toString()
    }
  }

  private fun buildContextPrompt(
    roundsNewestFirst: List<RoundEntity>,
    signal: PredictionSignal,
    summary: AnalyticsSummary,
  ): String {
    val recentChrono = roundsNewestFirst.take(25).asReversed()
    val recentTape = if (recentChrono.isEmpty()) {
      "None recorded yet"
    } else {
      recentChrono.joinToString(", ") { r ->
        val color = ColorRules.primaryColorForDigit(r.actualDigit).label.first()
        val violet = if (ColorRules.hasViolet(r.actualDigit)) "V" else ""
        "${r.actualDigit}($color$violet)"
      }
    }

    return """
      |Active Strategy: ${signal.strategyUsed.title}
      |Local Engine Projection: ${signal.predictedColor.label} (${signal.confidencePercent}% confidence), Size: ${signal.sizeClass.label}, Top Digits: ${signal.topDigits.joinToString(",")}
      |Probabilities: Green=${(signal.greenProb * 100).toInt()}%, Violet=${(signal.violetProb * 100).toInt()}%, Red=${(signal.redProb * 100).toInt()}%
      |Engine Rationale: ${signal.rationale}
      |Session Stats: Total=${summary.totalRounds}, Hits=${summary.hitCount} (${String.format("%.1f", summary.hitRatePercent)}%), Current Streak=${summary.currentStreak}, Best Streak=${summary.bestStreak}
      |Virtual Credits: ${summary.virtualCredits} (Net ${summary.netCreditsDelta})
      |Recent Chronological Outcomes (oldest->newest): $recentTape
    """.trimMargin()
  }
}

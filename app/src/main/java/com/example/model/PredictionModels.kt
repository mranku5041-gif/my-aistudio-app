package com.example.model

enum class SignalColor(val label: String) {
  GREEN("Green"),
  RED("Red"),
  VIOLET("Violet"),
}

enum class SizeClass(val label: String) {
  BIG("Big"),
  SMALL("Small"),
}

enum class PredictionStrategy(
  val title: String,
  val shortTag: String,
  val description: String,
) {
  MARKOV_MATRIX(
    title = "Markov Matrix",
    shortTag = "MARKOV",
    description = "Calculates next-state transition probabilities from recent 1-step and 2-step sequences.",
  ),
  STREAK_REVERSAL(
    title = "Streak Reversal",
    shortTag = "REVERSAL",
    description = "Detects extended single-color runs and scores mean-reversion pressure.",
  ),
  HOT_FREQUENCY(
    title = "Hot Frequency",
    shortTag = "FREQ",
    description = "Weights rolling 20-round color momentum and top digit density.",
  ),
  BALANCED_PARITY(
    title = "Parity Balance",
    shortTag = "PARITY",
    description = "Evaluates Big/Small and Odd/Even equilibrium across recent draws.",
  ),
}

enum class RoundInterval(val seconds: Int, val label: String) {
  FAST_30S(30, "30s"),
  STANDARD_60S(60, "1m"),
  MANUAL(0, "Manual"),
}

object ColorRules {
  fun primaryColorForDigit(digit: Int): SignalColor = when (digit) {
    1, 3, 5, 7, 9 -> SignalColor.GREEN
    else -> SignalColor.RED
  }

  fun hasViolet(digit: Int): Boolean = digit == 0 || digit == 5

  fun sizeForDigit(digit: Int): SizeClass =
    if (digit >= 5) SizeClass.BIG else SizeClass.SMALL

  fun matchesPrediction(predicted: SignalColor, actualDigit: Int): Boolean {
    val primary = primaryColorForDigit(actualDigit)
    return when (predicted) {
      SignalColor.GREEN -> primary == SignalColor.GREEN
      SignalColor.RED -> primary == SignalColor.RED
      SignalColor.VIOLET -> hasViolet(actualDigit)
    }
  }

  fun payoutMultiplier(predicted: SignalColor, actualDigit: Int): Double {
    if (!matchesPrediction(predicted, actualDigit)) return 0.0
    return when (predicted) {
      SignalColor.VIOLET -> 4.5
      SignalColor.GREEN, SignalColor.RED -> if (hasViolet(actualDigit)) 1.5 else 2.0
    }
  }
}

data class PredictionSignal(
  val predictedColor: SignalColor,
  val secondaryVioletAlert: Boolean,
  val topDigits: List<Int>,
  val sizeClass: SizeClass,
  val confidencePercent: Int,
  val greenProb: Float,
  val redProb: Float,
  val violetProb: Float,
  val rationale: String,
  val strategyUsed: PredictionStrategy,
)

data class AnalyticsSummary(
  val totalRounds: Int = 0,
  val hitCount: Int = 0,
  val hitRatePercent: Float = 0f,
  val currentStreak: Int = 0,
  val bestStreak: Int = 0,
  val virtualCredits: Int = 1000,
  val netCreditsDelta: Int = 0,
  val greenCount: Int = 0,
  val redCount: Int = 0,
  val violetCount: Int = 0,
  val bigCount: Int = 0,
  val smallCount: Int = 0,
  val digitCounts: Map<Int, Int> = (0..9).associateWith { 0 },
  val strategyAccuracy: Map<PredictionStrategy, Pair<Int, Int>> = emptyMap(),
)

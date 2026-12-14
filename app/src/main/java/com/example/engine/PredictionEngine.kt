package com.example.engine

import com.example.data.RoundEntity
import com.example.model.AnalyticsSummary
import com.example.model.ColorRules
import com.example.model.PredictionSignal
import com.example.model.PredictionStrategy
import com.example.model.SignalColor
import com.example.model.SizeClass
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

object PredictionEngine {

  const val INITIAL_VIRTUAL_CREDITS = 1000

  fun analyze(
    historyNewestFirst: List<RoundEntity>,
    strategy: PredictionStrategy,
  ): PredictionSignal {
    val chronoDigits = historyNewestFirst.asReversed().map { it.actualDigit }
    if (chronoDigits.isEmpty()) {
      return PredictionSignal(
        predictedColor = SignalColor.GREEN,
        secondaryVioletAlert = false,
        topDigits = listOf(1, 7),
        sizeClass = SizeClass.BIG,
        confidencePercent = 52,
        greenProb = 0.45f,
        redProb = 0.40f,
        violetProb = 0.15f,
        rationale = "Baseline prior active. Log or simulate rounds to calibrate pattern weights.",
        strategyUsed = strategy,
      )
    }

    val recent = chronoDigits.takeLast(24)
    val lastDigit = recent.last()
    val lastColor = ColorRules.primaryColorForDigit(lastDigit)

    // Base empirical probabilities over rolling window
    var greenWeight = 0.42f
    var redWeight = 0.42f
    var violetWeight = 0.16f
    val rationale: String

    when (strategy) {
      PredictionStrategy.MARKOV_MATRIX -> {
        var gTrans = 1f
        var rTrans = 1f
        var vTrans = 0.35f
        for (i in 0 until chronoDigits.size - 1) {
          if (ColorRules.primaryColorForDigit(chronoDigits[i]) == lastColor) {
            val next = chronoDigits[i + 1]
            when (ColorRules.primaryColorForDigit(next)) {
              SignalColor.GREEN -> gTrans += 1f
              SignalColor.RED -> rTrans += 1f
              SignalColor.VIOLET -> vTrans += 1f
            }
            if (ColorRules.hasViolet(next)) vTrans += 0.45f
          }
        }
        val total = gTrans + rTrans + vTrans
        greenWeight = gTrans / total
        redWeight = rTrans / total
        violetWeight = vTrans / total
        rationale =
          "Transition profile after ${lastColor.label} across ${chronoDigits.size} rounds."
      }

      PredictionStrategy.STREAK_REVERSAL -> {
        var streak = 1
        for (i in recent.size - 2 downTo 0) {
          if (ColorRules.primaryColorForDigit(recent[i]) == lastColor) {
            streak++
          } else {
            break
          }
        }
        val pressure = (streak * 0.08f).coerceAtMost(0.32f)
        if (lastColor == SignalColor.GREEN) {
          redWeight = 0.45f + pressure
          greenWeight = 0.41f - pressure * 0.8f
        } else {
          greenWeight = 0.45f + pressure
          redWeight = 0.41f - pressure * 0.8f
        }
        // Check time since last violet (0 or 5)
        val sinceViolet = recent.reversed().indexOfFirst { ColorRules.hasViolet(it) }
        violetWeight = if (sinceViolet >= 6 || sinceViolet == -1) 0.24f else 0.14f
        rationale =
          if (streak >= 2) {
            "${streak}-round ${lastColor.label} streak detected • Reversal pressure +${(pressure * 100).roundToInt()}%"
          } else {
            "Alternating sequence detected • Balanced reversion weights"
          }
      }

      PredictionStrategy.HOT_FREQUENCY -> {
        var gCount = 1f
        var rCount = 1f
        var vCount = 0.3f
        recent.forEachIndexed { idx, digit ->
          val recencyBoost = 1f + (idx.toFloat() / recent.size.coerceAtLeast(1))
          when (ColorRules.primaryColorForDigit(digit)) {
            SignalColor.GREEN -> gCount += recencyBoost
            SignalColor.RED -> rCount += recencyBoost
            SignalColor.VIOLET -> vCount += recencyBoost
          }
          if (ColorRules.hasViolet(digit)) vCount += recencyBoost * 0.35f
        }
        val total = gCount + rCount + vCount
        greenWeight = gCount / total
        redWeight = rCount / total
        violetWeight = vCount / total
        rationale = "Recency-weighted momentum over last ${recent.size} outcomes."
      }

      PredictionStrategy.BALANCED_PARITY -> {
        val bigCount = recent.count { it >= 5 }
        val smallCount = recent.size - bigCount
        val oddCount = recent.count { it % 2 == 1 }
        val evenCount = recent.size - oddCount
        val oddDeficit = (evenCount - oddCount).toFloat() / recent.size.coerceAtLeast(1)
        greenWeight = (0.43f + oddDeficit * 0.35f).coerceIn(0.18f, 0.72f)
        redWeight = (0.43f - oddDeficit * 0.35f).coerceIn(0.18f, 0.72f)
        violetWeight = (1f - greenWeight - redWeight).coerceIn(0.10f, 0.28f)
        rationale = "Parity split ${oddCount}G/${evenCount}R • Size ${bigCount}B/${smallCount}S"
      }
    }

    val sum = (greenWeight + redWeight + violetWeight).coerceAtLeast(0.01f)
    val gProb = greenWeight / sum
    val rProb = redWeight / sum
    val vProb = violetWeight / sum

    val predictedColor =
      when {
        vProb >= gProb && vProb >= rProb && vProb >= 0.34f -> SignalColor.VIOLET
        gProb >= rProb -> SignalColor.GREEN
        else -> SignalColor.RED
      }

    val secondaryVioletAlert = vProb >= 0.21f && predictedColor != SignalColor.VIOLET

    // Compute top 2 candidate digits matching the predicted color & size balance
    val bigRatio = recent.count { it >= 5 }.toFloat() / recent.size
    val predictedSize = if (bigRatio > 0.56f) SizeClass.SMALL else if (bigRatio < 0.44f) SizeClass.BIG else ColorRules.sizeForDigit(lastDigit).let {
      if (it == SizeClass.BIG) SizeClass.SMALL else SizeClass.BIG
    }

    val digitFrequencies = (0..9).associateWith { d -> recent.count { it == d } }
    val candidates = (0..9).filter { d ->
      when (predictedColor) {
        SignalColor.GREEN -> ColorRules.primaryColorForDigit(d) == SignalColor.GREEN
        SignalColor.RED -> ColorRules.primaryColorForDigit(d) == SignalColor.RED
        SignalColor.VIOLET -> ColorRules.hasViolet(d)
      }
    }.sortedByDescending { d ->
      val sizeBonus = if (ColorRules.sizeForDigit(d) == predictedSize) 2.5 else 0.0
      val recencyPenalty = if (d == lastDigit) -1.5 else 0.0
      val freqScore = (digitFrequencies[d] ?: 0) * 0.6
      sizeBonus + freqScore + recencyPenalty
    }

    val margin = abs(gProb - rProb)
    val depthFactor = (chronoDigits.size.coerceAtMost(30) / 30f) * 14f
    val rawConfidence = (54f + margin * 68f + depthFactor).roundToInt().coerceIn(51, 93)

    return PredictionSignal(
      predictedColor = predictedColor,
      secondaryVioletAlert = secondaryVioletAlert,
      topDigits = candidates.take(2),
      sizeClass = predictedSize,
      confidencePercent = rawConfidence,
      greenProb = gProb,
      redProb = rProb,
      violetProb = vProb,
      rationale = rationale,
      strategyUsed = strategy,
    )
  }

  fun simulateNextDigit(
    historyNewestFirst: List<RoundEntity>,
    random: Random = Random.Default,
  ): Int {
    // Realistic fair-like RNG with slight streak clustering
    val last = historyNewestFirst.firstOrNull()?.actualDigit
    return if (last != null && random.nextFloat() < 0.14f) {
      val sameColorDigits = (0..9).filter {
        ColorRules.primaryColorForDigit(it) == ColorRules.primaryColorForDigit(last)
      }
      sameColorDigits.random(random)
    } else {
      random.nextInt(0, 10)
    }
  }

  fun summarize(historyNewestFirst: List<RoundEntity>): AnalyticsSummary {
    if (historyNewestFirst.isEmpty()) {
      return AnalyticsSummary()
    }
    val chrono = historyNewestFirst.asReversed()
    var hits = 0
    var currentStreak = 0
    var bestStreak = 0
    var green = 0
    var red = 0
    var violet = 0
    var big = 0
    var small = 0
    val digits = (0..9).associateWith { 0 }.toMutableMap()
    val stratCounts = PredictionStrategy.entries.associateWith { 0 to 0 }.toMutableMap()
    var credits = INITIAL_VIRTUAL_CREDITS

    for (round in chrono) {
      if (round.isHit) {
        hits++
        currentStreak++
        if (currentStreak > bestStreak) bestStreak = currentStreak
      } else {
        currentStreak = 0
      }

      credits = (credits - round.creditsWagered + round.creditsPayout).coerceAtLeast(0)

      when (ColorRules.primaryColorForDigit(round.actualDigit)) {
        SignalColor.GREEN -> green++
        SignalColor.RED -> red++
        SignalColor.VIOLET -> violet++
      }
      if (ColorRules.hasViolet(round.actualDigit)) {
        violet++
      }
      if (round.actualDigit >= 5) big++ else small++
      digits[round.actualDigit] = (digits[round.actualDigit] ?: 0) + 1

      val strat = runCatching { PredictionStrategy.valueOf(round.strategyName) }
        .getOrDefault(PredictionStrategy.MARKOV_MATRIX)
      val prev = stratCounts[strat] ?: (0 to 0)
      stratCounts[strat] = (prev.first + if (round.isHit) 1 else 0) to (prev.second + 1)
    }

    val total = chrono.size
    return AnalyticsSummary(
      totalRounds = total,
      hitCount = hits,
      hitRatePercent = (hits.toFloat() / total) * 100f,
      currentStreak = currentStreak,
      bestStreak = bestStreak,
      virtualCredits = credits,
      netCreditsDelta = credits - INITIAL_VIRTUAL_CREDITS,
      greenCount = green,
      redCount = red,
      violetCount = violet,
      bigCount = big,
      smallCount = small,
      digitCounts = digits,
      strategyAccuracy = stratCounts,
    )
  }

  fun parseDigitSequence(raw: String): List<Int> {
    return raw.mapNotNull { ch ->
      if (ch in '0'..'9') ch.digitToInt() else null
    }
  }
}

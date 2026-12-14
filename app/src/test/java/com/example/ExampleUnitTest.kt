package com.example

import com.example.data.RoundEntity
import com.example.engine.PredictionEngine
import com.example.model.ColorRules
import com.example.model.PredictionStrategy
import com.example.model.SignalColor
import com.example.model.SizeClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun colorRules_mapDigitsCorrectly() {
    assertEquals(SignalColor.RED, ColorRules.primaryColorForDigit(0))
    assertTrue(ColorRules.hasViolet(0))
    assertEquals(SignalColor.GREEN, ColorRules.primaryColorForDigit(5))
    assertTrue(ColorRules.hasViolet(5))
    assertEquals(SignalColor.GREEN, ColorRules.primaryColorForDigit(7))
    assertFalse(ColorRules.hasViolet(7))
    assertEquals(SizeClass.SMALL, ColorRules.sizeForDigit(4))
    assertEquals(SizeClass.BIG, ColorRules.sizeForDigit(5))
  }

  @Test
  fun predictionEngine_streakReversalFavorsOppositeColor() {
    val redStreakHistory = (1..5).map { idx ->
      RoundEntity(
        id = idx.toLong(),
        periodNumber = "20261214-000$idx",
        predictedColor = SignalColor.GREEN.name,
        predictedDigits = "1,7",
        confidencePercent = 65,
        strategyName = PredictionStrategy.STREAK_REVERSAL.name,
        actualDigit = 2,
        isHit = false,
        creditsWagered = 25,
        creditsPayout = 0,
        isSimulated = true,
      )
    }
    val signal = PredictionEngine.analyze(redStreakHistory, PredictionStrategy.STREAK_REVERSAL)
    assertEquals(SignalColor.GREEN, signal.predictedColor)
    assertTrue(signal.greenProb > signal.redProb)
    assertTrue(signal.confidencePercent in 51..93)
  }

  @Test
  fun parseDigitSequence_extractsOnlyDigits() {
    val parsed = PredictionEngine.parseDigitSequence("1, 4, 7 - 0 5x9")
    assertEquals(listOf(1, 4, 7, 0, 5, 9), parsed)
  }
}

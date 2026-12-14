package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prediction_rounds")
data class RoundEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val periodNumber: String,
  val predictedColor: String,
  val predictedDigits: String,
  val confidencePercent: Int,
  val strategyName: String,
  val actualDigit: Int,
  val isHit: Boolean,
  val creditsWagered: Int,
  val creditsPayout: Int,
  val isSimulated: Boolean,
  val timestampMillis: Long = System.currentTimeMillis(),
)

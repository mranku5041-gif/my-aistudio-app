package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoundDao {
  @Query("SELECT * FROM prediction_rounds ORDER BY timestampMillis DESC, id DESC")
  fun observeAllRounds(): Flow<List<RoundEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRound(round: RoundEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRounds(rounds: List<RoundEntity>)

  @Query("DELETE FROM prediction_rounds WHERE id = :id")
  suspend fun deleteRoundById(id: Long)

  @Query("DELETE FROM prediction_rounds")
  suspend fun clearAll()
}

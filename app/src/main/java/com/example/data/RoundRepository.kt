package com.example.data

import kotlinx.coroutines.flow.Flow

class RoundRepository(private val dao: RoundDao) {
  val roundsFlow: Flow<List<RoundEntity>> = dao.observeAllRounds()

  suspend fun addRound(round: RoundEntity) = dao.insertRound(round)

  suspend fun addRounds(rounds: List<RoundEntity>) = dao.insertRounds(rounds)

  suspend fun deleteRound(id: Long) = dao.deleteRoundById(id)

  suspend fun clearAll() = dao.clearAll()
}

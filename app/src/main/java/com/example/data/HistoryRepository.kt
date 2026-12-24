package com.example.data

import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val dao: CommandHistoryDao) {
    val allHistory: Flow<List<CommandHistoryEntity>> = dao.getAllHistory()

    suspend fun insert(entity: CommandHistoryEntity) = dao.insert(entity)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}

package com.example.data

import kotlinx.coroutines.flow.Flow

class MemoryRepository(private val dao: SavedMemoryDao) {
    val allMemories: Flow<List<SavedMemoryEntity>> = dao.getAllMemories()

    suspend fun save(
        title: String,
        sourceApp: String,
        queryContext: String,
        note: String = ""
    ): Long = dao.insert(
        SavedMemoryEntity(
            title = title.trim(),
            sourceApp = sourceApp.trim(),
            queryContext = queryContext.trim(),
            note = note.trim()
        )
    )

    suspend fun getRecent(limit: Int = 5): List<SavedMemoryEntity> = dao.getRecent(limit)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.clearAll()
}

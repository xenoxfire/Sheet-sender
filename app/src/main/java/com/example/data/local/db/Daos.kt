package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RowProgressDao {
    @Query("SELECT * FROM row_progress WHERE sheetRowNumber = :sheetRowNumber LIMIT 1")
    suspend fun getByRowNumber(sheetRowNumber: Int): RowProgressEntity?

    @Query("SELECT * FROM row_progress WHERE status = :status ORDER BY sheetRowNumber ASC LIMIT 1")
    suspend fun getFirstByStatus(status: String): RowProgressEntity?

    @Query("SELECT * FROM row_progress WHERE status = :status ORDER BY sheetRowNumber ASC")
    suspend fun getAllByStatus(status: String): List<RowProgressEntity>

    @Query("SELECT * FROM row_progress WHERE status IN ('IN_PROGRESS', 'MESSAGES_SENT_PENDING_DONE') ORDER BY sheetRowNumber ASC")
    suspend fun getUnfinishedRows(): List<RowProgressEntity>

    @Query("SELECT * FROM row_progress ORDER BY sheetRowNumber ASC")
    fun observeAllProgress(): Flow<List<RowProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RowProgressEntity)

    @Query("DELETE FROM row_progress WHERE sheetRowNumber = :sheetRowNumber")
    suspend fun deleteByRowNumber(sheetRowNumber: Int)

    @Query("DELETE FROM row_progress WHERE status = 'DONE' OR status = 'SKIPPED'")
    suspend fun clearCompleted()

    @Query("DELETE FROM row_progress")
    suspend fun clearAll()
}

@Dao
interface ExecutionLogDao {
    @Query("SELECT * FROM execution_logs ORDER BY id DESC LIMIT 400")
    fun observeRecentLogs(): Flow<List<ExecutionLogEntity>>

    @Insert
    suspend fun insert(entity: ExecutionLogEntity)

    @Query("DELETE FROM execution_logs WHERE id NOT IN (SELECT id FROM execution_logs ORDER BY id DESC LIMIT 400)")
    suspend fun trimOldLogs()

    @Query("DELETE FROM execution_logs")
    suspend fun clearAll()
}

@Dao
interface RunHistoryDao {
    @Query("SELECT * FROM run_history ORDER BY startedAtMillis DESC LIMIT 100")
    fun observeHistory(): Flow<List<RunHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RunHistoryEntity)

    @Query("DELETE FROM run_history")
    suspend fun clearAll()
}

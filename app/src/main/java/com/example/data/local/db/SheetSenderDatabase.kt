package com.example.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        RowProgressEntity::class,
        ExecutionLogEntity::class,
        RunHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SheetSenderDatabase : RoomDatabase() {
    abstract fun rowProgressDao(): RowProgressDao
    abstract fun executionLogDao(): ExecutionLogDao
    abstract fun runHistoryDao(): RunHistoryDao
}

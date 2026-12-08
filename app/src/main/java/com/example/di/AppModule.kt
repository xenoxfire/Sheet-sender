package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.db.ExecutionLogDao
import com.example.data.local.db.RowProgressDao
import com.example.data.local.db.RunHistoryDao
import com.example.data.local.db.SheetSenderDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SheetSenderDatabase =
        Room.databaseBuilder(
            context,
            SheetSenderDatabase::class.java,
            "sheet_sender_db"
        ).fallbackToDestructiveMigration(dropAllTables = true).build()

    @Provides
    fun provideRowProgressDao(db: SheetSenderDatabase): RowProgressDao = db.rowProgressDao()

    @Provides
    fun provideExecutionLogDao(db: SheetSenderDatabase): ExecutionLogDao = db.executionLogDao()

    @Provides
    fun provideRunHistoryDao(db: SheetSenderDatabase): RunHistoryDao = db.runHistoryDao()
}

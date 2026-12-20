package com.example.smartfin_app.di

import android.content.Context
import androidx.room.Room
import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.OutboxDao
import com.example.smartfin_app.data.local.dao.ReceiptAttachmentDao
import com.example.smartfin_app.data.local.dao.TransactionConflictDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.database.SmartFinMigrations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSmartFinDatabase(
        @ApplicationContext context: Context
    ): SmartFinDatabase {
        return Room.databaseBuilder(
            context,
            SmartFinDatabase::class.java,
            SmartFinDatabase.DATABASE_NAME
        )
            .addMigrations(
                SmartFinMigrations.MIGRATION_1_2,
                SmartFinMigrations.MIGRATION_2_3
            )
            .build()
    }

    @Provides
    fun provideTransactionDao(database: SmartFinDatabase): TransactionDao {
        return database.transactionDao()
    }

    @Provides
    fun provideCategoryDao(database: SmartFinDatabase): CategoryDao {
        return database.categoryDao()
    }

    @Provides
    fun provideOutboxDao(database: SmartFinDatabase): OutboxDao {
        return database.outboxDao()
    }

    @Provides
    fun provideTransactionConflictDao(database: SmartFinDatabase): TransactionConflictDao {
        return database.transactionConflictDao()
    }

    @Provides
    fun provideReceiptAttachmentDao(database: SmartFinDatabase): ReceiptAttachmentDao {
        return database.receiptAttachmentDao()
    }
}

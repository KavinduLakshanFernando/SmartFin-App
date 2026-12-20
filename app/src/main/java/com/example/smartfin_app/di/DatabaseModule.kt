package com.example.smartfin_app.di

import android.content.Context
import androidx.room.Room
import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.local.database.SmartFinDatabase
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
        ).build()
    }

    @Provides
    fun provideTransactionDao(database: SmartFinDatabase): TransactionDao {
        return database.transactionDao()
    }

    @Provides
    fun provideCategoryDao(database: SmartFinDatabase): CategoryDao {
        return database.categoryDao()
    }
}

package com.example.smartfin_app.di

import com.example.smartfin_app.data.repository.CategoryRepositoryImpl
import com.example.smartfin_app.data.repository.TransactionRepositoryImpl
import com.example.smartfin_app.domain.repository.CategoryRepository
import com.example.smartfin_app.domain.repository.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class TransactionRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(
        impl: TransactionRepositoryImpl
    ): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(
        impl: CategoryRepositoryImpl
    ): CategoryRepository
}

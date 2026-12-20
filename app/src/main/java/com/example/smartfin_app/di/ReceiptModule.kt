package com.example.smartfin_app.di

import com.example.smartfin_app.data.ml.MlKitReceiptOcrDataSource
import com.example.smartfin_app.data.ml.ReceiptOcrDataSource
import com.example.smartfin_app.data.repository.ReceiptAttachmentRepositoryImpl
import com.example.smartfin_app.data.repository.ReceiptRepositoryImpl
import com.example.smartfin_app.domain.repository.ReceiptAttachmentRepository
import com.example.smartfin_app.domain.repository.ReceiptRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ReceiptModule {

    @Binds
    @Singleton
    abstract fun bindReceiptOcrDataSource(
        impl: MlKitReceiptOcrDataSource
    ): ReceiptOcrDataSource

    @Binds
    @Singleton
    abstract fun bindReceiptRepository(
        impl: ReceiptRepositoryImpl
    ): ReceiptRepository

    @Binds
    @Singleton
    abstract fun bindReceiptAttachmentRepository(
        impl: ReceiptAttachmentRepositoryImpl
    ): ReceiptAttachmentRepository
}

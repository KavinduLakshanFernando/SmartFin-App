package com.example.smartfin_app.di

import com.example.smartfin_app.data.local.SyncMetadataStore
import com.example.smartfin_app.data.local.SyncPreferencesDataSource
import com.example.smartfin_app.data.remote.FirestoreTransactionDataSource
import com.example.smartfin_app.data.remote.RemoteTransactionDataSource
import com.example.smartfin_app.data.repository.SyncRepositoryImpl
import com.example.smartfin_app.data.sync.ConnectivityNetworkMonitor
import com.example.smartfin_app.data.sync.NetworkMonitor
import com.example.smartfin_app.data.sync.WorkManagerSyncScheduler
import com.example.smartfin_app.domain.repository.SyncRepository
import com.example.smartfin_app.domain.repository.SyncScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    @Singleton
    abstract fun bindRemoteTransactionDataSource(
        impl: FirestoreTransactionDataSource
    ): RemoteTransactionDataSource

    @Binds
    @Singleton
    abstract fun bindSyncRepository(
        impl: SyncRepositoryImpl
    ): SyncRepository

    @Binds
    @Singleton
    abstract fun bindSyncScheduler(
        impl: WorkManagerSyncScheduler
    ): SyncScheduler

    @Binds
    @Singleton
    abstract fun bindNetworkMonitor(
        impl: ConnectivityNetworkMonitor
    ): NetworkMonitor

    @Binds
    @Singleton
    abstract fun bindSyncMetadataStore(
        impl: SyncPreferencesDataSource
    ): SyncMetadataStore
}

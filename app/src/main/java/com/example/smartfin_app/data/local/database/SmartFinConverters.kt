package com.example.smartfin_app.data.local.database

import androidx.room.TypeConverter
import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.SyncStatus
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate

/**
 * Room type converters for [LocalDate] (epoch days), [TransactionType],
 * [SyncStatus], and [OutboxOperationType].
 */
class SmartFinConverters {

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toLocalDate(epochDay: Long?): LocalDate? = epochDay?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun fromTransactionType(type: TransactionType?): String? = type?.name

    @TypeConverter
    fun toTransactionType(value: String?): TransactionType? =
        value?.let(TransactionType::valueOf)

    @TypeConverter
    fun fromSyncStatus(status: SyncStatus?): String? = status?.name

    @TypeConverter
    fun toSyncStatus(value: String?): SyncStatus? =
        value?.let(SyncStatus::valueOf)

    @TypeConverter
    fun fromOutboxOperationType(type: OutboxOperationType?): String? = type?.name

    @TypeConverter
    fun toOutboxOperationType(value: String?): OutboxOperationType? =
        value?.let(OutboxOperationType::valueOf)
}

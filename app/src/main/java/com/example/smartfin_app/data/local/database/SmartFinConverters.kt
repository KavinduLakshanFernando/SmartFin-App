package com.example.smartfin_app.data.local.database

import androidx.room.TypeConverter
import com.example.smartfin_app.domain.model.TransactionType
import java.time.LocalDate

/**
 * Room type converters for [LocalDate] (epoch days) and [TransactionType].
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
}

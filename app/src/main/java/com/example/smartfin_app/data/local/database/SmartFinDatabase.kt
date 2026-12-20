package com.example.smartfin_app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.smartfin_app.data.local.dao.CategoryDao
import com.example.smartfin_app.data.local.dao.OutboxDao
import com.example.smartfin_app.data.local.dao.ReceiptAttachmentDao
import com.example.smartfin_app.data.local.dao.TransactionConflictDao
import com.example.smartfin_app.data.local.dao.TransactionDao
import com.example.smartfin_app.data.local.entity.CategoryEntity
import com.example.smartfin_app.data.local.entity.OutboxEntity
import com.example.smartfin_app.data.local.entity.ReceiptAttachmentEntity
import com.example.smartfin_app.data.local.entity.TransactionConflictEntity
import com.example.smartfin_app.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        OutboxEntity::class,
        TransactionConflictEntity::class,
        ReceiptAttachmentEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(SmartFinConverters::class)
abstract class SmartFinDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun outboxDao(): OutboxDao
    abstract fun transactionConflictDao(): TransactionConflictDao
    abstract fun receiptAttachmentDao(): ReceiptAttachmentDao

    companion object {
        const val DATABASE_NAME = "smartfin_database"
    }
}

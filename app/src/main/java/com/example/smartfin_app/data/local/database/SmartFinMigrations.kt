package com.example.smartfin_app.data.local.database

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.smartfin_app.data.mapper.OutboxPayloadSerializer
import com.example.smartfin_app.data.mapper.OutboxTransactionPayload
import com.example.smartfin_app.domain.model.OutboxOperationType
import java.time.LocalDate

/**
 * Explicit non-destructive Room schema migrations.
 */
object SmartFinMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE transactions ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'PENDING'"
            )
            db.execSQL(
                "ALTER TABLE transactions ADD COLUMN remoteRevision INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE transactions ADD COLUMN localVersion INTEGER NOT NULL DEFAULT 1"
            )
            db.execSQL(
                "ALTER TABLE transactions ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0"
            )
            db.execSQL(
                "ALTER TABLE transactions ADD COLUMN deletedAt INTEGER"
            )
            db.execSQL(
                "ALTER TABLE transactions ADD COLUMN lastSyncedAt INTEGER"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_transactions_userId_isDeleted ON transactions (userId, isDeleted)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS index_transactions_userId_syncStatus ON transactions (userId, syncStatus)"
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `outbox_operations` (
                    `operationId` TEXT NOT NULL,
                    `userId` TEXT NOT NULL,
                    `transactionId` TEXT NOT NULL,
                    `operationType` TEXT NOT NULL,
                    `localVersion` INTEGER NOT NULL,
                    `baseRemoteRevision` INTEGER NOT NULL,
                    `payload` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `retryCount` INTEGER NOT NULL DEFAULT 0,
                    `lastError` TEXT,
                    `inProgress` INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(`operationId`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_outbox_operations_userId_createdAt` ON `outbox_operations` (`userId`, `createdAt`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_outbox_operations_userId_transactionId` ON `outbox_operations` (`userId`, `transactionId`)"
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transaction_conflicts` (
                    `transactionId` TEXT NOT NULL,
                    `userId` TEXT NOT NULL,
                    `remoteType` TEXT NOT NULL,
                    `remoteAmountMinor` INTEGER NOT NULL,
                    `remoteCategoryId` TEXT NOT NULL,
                    `remoteTitle` TEXT NOT NULL,
                    `remoteDescription` TEXT,
                    `remotePaymentMethod` TEXT,
                    `remoteTransactionDate` INTEGER NOT NULL,
                    `remoteCreatedAt` INTEGER NOT NULL,
                    `remoteUpdatedAt` INTEGER NOT NULL,
                    `remoteRevision` INTEGER NOT NULL,
                    `remoteServerUpdatedAt` INTEGER NOT NULL,
                    `remoteIsDeleted` INTEGER NOT NULL,
                    `remoteDeletedAt` INTEGER,
                    `remoteLastMutationId` TEXT NOT NULL,
                    `detectedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`transactionId`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transaction_conflicts_userId` ON `transaction_conflicts` (`userId`)"
            )

            // Queue existing v1 transactions for initial cloud synchronization with stable operation IDs.
            db.query(
                """
                SELECT id, userId, type, amountMinor, categoryId, title, description,
                       paymentMethod, transactionDate, createdAt, updatedAt
                FROM transactions
                """.trimIndent()
            ).use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow("id")
                val userIdIdx = cursor.getColumnIndexOrThrow("userId")
                val typeIdx = cursor.getColumnIndexOrThrow("type")
                val amountIdx = cursor.getColumnIndexOrThrow("amountMinor")
                val catIdx = cursor.getColumnIndexOrThrow("categoryId")
                val titleIdx = cursor.getColumnIndexOrThrow("title")
                val descIdx = cursor.getColumnIndexOrThrow("description")
                val pmIdx = cursor.getColumnIndexOrThrow("paymentMethod")
                val dateIdx = cursor.getColumnIndexOrThrow("transactionDate")
                val createdIdx = cursor.getColumnIndexOrThrow("createdAt")
                val updatedIdx = cursor.getColumnIndexOrThrow("updatedAt")

                while (cursor.moveToNext()) {
                    val txId = cursor.getString(idIdx)
                    val userId = cursor.getString(userIdIdx)
                    val createdAt = cursor.getLong(createdIdx)
                    val epochDay = cursor.getLong(dateIdx)
                    val payload = OutboxPayloadSerializer.encodePayload(
                        OutboxTransactionPayload(
                            id = txId,
                            userId = userId,
                            type = cursor.getString(typeIdx),
                            amountMinor = cursor.getLong(amountIdx),
                            categoryId = cursor.getString(catIdx),
                            title = cursor.getString(titleIdx),
                            description = if (cursor.isNull(descIdx)) null else cursor.getString(descIdx),
                            paymentMethod = if (cursor.isNull(pmIdx)) null else cursor.getString(pmIdx),
                            transactionDate = LocalDate.ofEpochDay(epochDay).toString(),
                            createdAt = createdAt,
                            updatedAt = cursor.getLong(updatedIdx),
                            isDeleted = false,
                            deletedAt = null
                        )
                    )
                    val values = ContentValues().apply {
                        put("operationId", "init_sync_$txId")
                        put("userId", userId)
                        put("transactionId", txId)
                        put("operationType", OutboxOperationType.UPSERT.name)
                        put("localVersion", 1L)
                        put("baseRemoteRevision", 0L)
                        put("payload", payload)
                        put("createdAt", createdAt)
                        put("retryCount", 0)
                        putNull("lastError")
                        put("inProgress", 0)
                    }
                    db.insert("outbox_operations", SQLiteDatabase.CONFLICT_IGNORE, values)
                }
            }
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `receipt_attachments` (
                    `id` TEXT NOT NULL,
                    `transactionId` TEXT NOT NULL,
                    `userId` TEXT NOT NULL,
                    `relativeFilePath` TEXT NOT NULL,
                    `mimeType` TEXT NOT NULL,
                    `fileSize` INTEGER NOT NULL,
                    `imageHash` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_receipt_attachments_userId` ON `receipt_attachments` (`userId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_receipt_attachments_userId_transactionId` ON `receipt_attachments` (`userId`, `transactionId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_receipt_attachments_userId_imageHash` ON `receipt_attachments` (`userId`, `imageHash`)"
            )
        }
    }
}

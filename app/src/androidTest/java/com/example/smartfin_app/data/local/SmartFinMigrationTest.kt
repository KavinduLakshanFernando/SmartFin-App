package com.example.smartfin_app.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.database.SmartFinMigrations
import com.example.smartfin_app.domain.model.OutboxOperationType
import com.example.smartfin_app.domain.model.SyncStatus
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SmartFinMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        SmartFinDatabase::class.java
    )

    @Test
    fun migrate1To2_preservesTransactionsAndQueuesInitialOutboxOperations() = runTest {
        val epochDay = LocalDate.of(2026, 12, 15).toEpochDay()
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                """
                INSERT INTO transactions (
                    id, userId, type, amountMinor, categoryId, title,
                    description, paymentMethod, transactionDate, createdAt, updatedAt
                ) VALUES (
                    'legacy-tx-1', 'user-a', 'EXPENSE', 250050, 'exp_food', 'Legacy Lunch',
                    'From v1', 'Cash', $epochDay, 1000, 2000
                )
                """.trimIndent()
            )
            close()
        }

        val migratedSqlite = helper.runMigrationsAndValidate(
            TEST_DB,
            2,
            true,
            SmartFinMigrations.MIGRATION_1_2
        )
        migratedSqlite.close()

        val roomDb = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            SmartFinDatabase::class.java,
            TEST_DB
        )
            .addMigrations(SmartFinMigrations.MIGRATION_1_2, SmartFinMigrations.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val migratedTx = roomDb.transactionDao().getByIdForUser("user-a", "legacy-tx-1")
            assertNotNull(migratedTx)
            assertEquals(250050L, migratedTx?.amountMinor)
            assertEquals("Legacy Lunch", migratedTx?.title)
            assertEquals(SyncStatus.PENDING, migratedTx?.syncStatus)
            assertEquals(0L, migratedTx?.remoteRevision)
            assertEquals(1L, migratedTx?.localVersion)
            assertFalse(migratedTx?.isDeleted == true)

            val queuedOps = roomDb.outboxDao().getAllForUser("user-a")
            assertEquals(1, queuedOps.size)
            assertEquals("init_sync_legacy-tx-1", queuedOps.first().operationId)
            assertEquals(OutboxOperationType.UPSERT, queuedOps.first().operationType)
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun migrate2To3_preservesExistingDataAndCreatesReceiptAttachmentsTable() = runTest {
        val dbName = "smartfin_migration_2_to_3.db"
        val epochDay = LocalDate.of(2026, 12, 18).toEpochDay()
        helper.createDatabase(dbName, 2).apply {
            execSQL(
                """
                INSERT INTO transactions (
                    id, userId, type, amountMinor, categoryId, title,
                    description, paymentMethod, transactionDate, createdAt, updatedAt,
                    syncStatus, remoteRevision, localVersion, isDeleted
                ) VALUES (
                    'v2-tx-1', 'user-a', 'EXPENSE', 425000, 'exp_groceries', 'Keells Super',
                    'Weekly groceries', 'Card', $epochDay, 3000, 4000,
                    'SYNCED', 2, 2, 0
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO outbox_operations (
                    operationId, userId, transactionId, operationType, localVersion,
                    baseRemoteRevision, payload, createdAt, retryCount, inProgress
                ) VALUES (
                    'op-v2-1', 'user-a', 'v2-tx-1', 'UPSERT', 2, 1, '{}', 4000, 0, 0
                )
                """.trimIndent()
            )
            close()
        }

        helper.runMigrationsAndValidate(
            dbName,
            3,
            true,
            SmartFinMigrations.MIGRATION_2_3
        ).close()

        val roomDb = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            SmartFinDatabase::class.java,
            dbName
        )
            .addMigrations(SmartFinMigrations.MIGRATION_1_2, SmartFinMigrations.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val tx = roomDb.transactionDao().getByIdForUser("user-a", "v2-tx-1")
            assertNotNull(tx)
            assertEquals(425000L, tx?.amountMinor)
            assertEquals(SyncStatus.SYNCED, tx?.syncStatus)
            assertEquals(2L, tx?.remoteRevision)
            assertEquals(1, roomDb.outboxDao().getAllForUser("user-a").size)
            assertEquals(0, roomDb.receiptAttachmentDao().getAllByTransactionId("user-a", "v2-tx-1").size)
        } finally {
            roomDb.close()
        }
    }

    private companion object {
        const val TEST_DB = "smartfin_migration_test.db"
    }
}

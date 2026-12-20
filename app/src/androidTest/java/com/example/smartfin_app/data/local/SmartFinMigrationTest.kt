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
            .addMigrations(SmartFinMigrations.MIGRATION_1_2)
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

    private companion object {
        const val TEST_DB = "smartfin_migration_test.db"
    }
}

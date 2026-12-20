package com.example.smartfin_app.data.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.smartfin_app.data.local.database.SmartFinDatabase
import com.example.smartfin_app.data.local.receipt.ReceiptFileDataSource
import com.example.smartfin_app.data.parser.ReceiptParser
import com.example.smartfin_app.data.repository.ReceiptAttachmentRepositoryImpl
import com.example.smartfin_app.data.repository.ReceiptRepositoryImpl
import com.example.smartfin_app.data.repository.TransactionRepositoryImpl
import com.example.smartfin_app.domain.model.Transaction
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.repository.SyncScheduler
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReceiptOcrAndAttachmentTest {

    private lateinit var context: Context
    private lateinit var database: SmartFinDatabase
    private lateinit var fileDataSource: ReceiptFileDataSource
    private lateinit var ocrDataSource: MlKitReceiptOcrDataSource
    private lateinit var receiptParser: ReceiptParser
    private lateinit var receiptRepository: ReceiptRepositoryImpl
    private lateinit var attachmentRepository: ReceiptAttachmentRepositoryImpl
    private lateinit var transactionRepository: TransactionRepositoryImpl
    private val scheduledUsers = mutableListOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SmartFinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fileDataSource = ReceiptFileDataSource(context)
        ocrDataSource = MlKitReceiptOcrDataSource(context)
        receiptParser = ReceiptParser()
        receiptRepository = ReceiptRepositoryImpl(fileDataSource, ocrDataSource, receiptParser)

        val scheduler = object : SyncScheduler {
            override fun scheduleUserSync(userId: String) {
                scheduledUsers += userId
            }
            override fun cancelUserSync(userId: String) = Unit
        }
        attachmentRepository = ReceiptAttachmentRepositoryImpl(
            database = database,
            transactionDao = database.transactionDao(),
            categoryDao = database.categoryDao(),
            outboxDao = database.outboxDao(),
            receiptAttachmentDao = database.receiptAttachmentDao(),
            receiptFileDataSource = fileDataSource,
            syncScheduler = scheduler
        )
        transactionRepository = TransactionRepositoryImpl(
            database = database,
            transactionDao = database.transactionDao(),
            categoryDao = database.categoryDao(),
            outboxDao = database.outboxDao(),
            receiptAttachmentDao = database.receiptAttachmentDao(),
            receiptFileDataSource = fileDataSource,
            syncScheduler = scheduler
        )
    }

    @After
    fun tearDown() = runTest {
        fileDataSource.clearAllStagingForUser("ocr-user-a")
        fileDataSource.clearAllStagingForUser("ocr-user-b")
        database.close()
    }

    @Test
    fun offlineMlKitOcr_parsesSyntheticSriLankanReceiptsAndEvaluatesAccuracy() = runTest {
        data class Fixture(
            val lines: List<String>,
            val expectedMerchantContains: String,
            val expectedAmountMinor: Long,
            val expectedDate: LocalDate
        )

        val fixtures = listOf(
            Fixture(
                lines = listOf(
                    "KEELLS SUPERMARKET",
                    "Date: 18/03/2025",
                    "SUBTOTAL 4000.00",
                    "GRAND TOTAL LKR 4250.00",
                    "CASH TENDERED 5000.00"
                ),
                expectedMerchantContains = "KEELLS",
                expectedAmountMinor = 425000L,
                expectedDate = LocalDate.of(2025, 3, 18)
            ),
            Fixture(
                lines = listOf(
                    "CEYPETCO FUEL STATION",
                    "Date: 05-12-2026",
                    "NET TOTAL Rs. 3500.00",
                    "VISA CARD PAYMENT"
                ),
                expectedMerchantContains = "CEYPETCO",
                expectedAmountMinor = 350000L,
                expectedDate = LocalDate.of(2026, 12, 5)
            ),
            Fixture(
                lines = listOf(
                    "HEALTHGUARD PHARMACY",
                    "Date: 2026-11-22",
                    "AMOUNT DUE LKR 1280.50"
                ),
                expectedMerchantContains = "HEALTHGUARD",
                expectedAmountMinor = 128050L,
                expectedDate = LocalDate.of(2026, 11, 22)
            ),
            Fixture(
                lines = listOf(
                    "CEYLON CAFE BISTRO",
                    "14 Dec 2026",
                    "TOTAL Rs. 1850.00"
                ),
                expectedMerchantContains = "CEYLON",
                expectedAmountMinor = 185000L,
                expectedDate = LocalDate.of(2026, 12, 14)
            )
        )

        var merchantOk = 0
        var amountOk = 0
        var dateOk = 0

        for (fixture in fixtures) {
            val jpegBytes = renderSyntheticReceiptJpeg(fixture.lines)
            val staged = fileDataSource.stageRawJpegBytes("ocr-user-a", jpegBytes)
            val scanResult = receiptRepository.scanStagedImage("ocr-user-a", staged).getOrThrow()

            val parsed = scanResult.parsedReceipt
            if (parsed.merchantName?.uppercase()?.contains(fixture.expectedMerchantContains) == true) {
                merchantOk++
            }
            if (parsed.totalAmountMinor == fixture.expectedAmountMinor) {
                amountOk++
            }
            if (parsed.receiptDate == fixture.expectedDate) {
                dateOk++
            }
            fileDataSource.deleteStagingFile("ocr-user-a", staged.stagingRelativePath)
        }

        Log.i(
            "SmartFinOcrEval",
            "Offline ML Kit synthetic evaluation (${fixtures.size} receipts): merchant=$merchantOk/${fixtures.size}, total=$amountOk/${fixtures.size}, date=$dateOk/${fixtures.size}"
        )

        assertTrue("Expected at least 3/4 merchants from ML Kit, got $merchantOk", merchantOk >= 3)
        assertTrue("Expected at least 3/4 totals from ML Kit, got $amountOk", amountOk >= 3)
        assertTrue("Expected at least 3/4 dates from ML Kit, got $dateOk", dateOk >= 3)
    }

    @Test
    fun receiptAttachmentPersistenceIsolationAndDeleteCleanup_workAtomically() = runTest {
        val jpegBytes = renderSyntheticReceiptJpeg(
            listOf("KEELLS SUPERMARKET", "20/12/2026", "TOTAL LKR 2500.00")
        )
        val staged = fileDataSource.stageRawJpegBytes("ocr-user-a", jpegBytes)
        val now = System.currentTimeMillis()
        val tx = Transaction(
            id = UUID.randomUUID().toString(),
            userId = "ocr-user-a",
            type = TransactionType.EXPENSE,
            amountMinor = 250000L,
            categoryId = "exp_groceries",
            title = "Keells Super",
            description = null,
            paymentMethod = "Card",
            transactionDate = LocalDate.of(2026, 12, 20),
            createdAt = now,
            updatedAt = now
        )

        val savedAttachment = attachmentRepository.saveConfirmedExpenseWithAttachment(tx, staged).getOrThrow()
        assertNotNull(fileDataSource.resolveAttachmentFile("ocr-user-a", savedAttachment.relativeFilePath))
        assertEquals(1, database.outboxDao().countForUser("ocr-user-a"))

        // Outbox payload must never leak local filesystem paths
        val outboxPayload = database.outboxDao().getAllForUser("ocr-user-a").first().payload
        assertFalse(outboxPayload.contains("receipts/"))

        // User B must not resolve or access User A's attachment
        assertNull(attachmentRepository.getAttachmentForTransaction("ocr-user-b", tx.id))
        assertNull(fileDataSource.resolveAttachmentFile("ocr-user-b", savedAttachment.relativeFilePath))

        // Deleting transaction removes both attachment DB row and private file
        assertTrue(transactionRepository.deleteTransaction("ocr-user-a", tx.id).isSuccess)
        assertNull(attachmentRepository.getAttachmentForTransaction("ocr-user-a", tx.id))
        assertNull(fileDataSource.resolveAttachmentFile("ocr-user-a", savedAttachment.relativeFilePath))
    }

    private fun renderSyntheticReceiptJpeg(lines: List<String>): ByteArray {
        val width = 900
        val lineHeight = 84
        val height = 160 + lines.size * lineHeight
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 42f
            typeface = Typeface.MONOSPACE
        }

        var y = 100f
        for (line in lines) {
            canvas.drawText(line, 56f, y, paint)
            y += lineHeight
        }

        return ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, stream)
            bitmap.recycle()
            stream.toByteArray()
        }
    }
}

package com.example.smartfin_app.data.repository

import android.net.Uri
import com.example.smartfin_app.data.local.receipt.ReceiptFileDataSource
import com.example.smartfin_app.data.ml.ReceiptOcrDataSource
import com.example.smartfin_app.data.parser.ReceiptParser
import com.example.smartfin_app.domain.model.receipt.ReceiptScanResult
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import com.example.smartfin_app.domain.repository.ReceiptRepository
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

@Singleton
class ReceiptRepositoryImpl @Inject constructor(
    private val fileDataSource: ReceiptFileDataSource,
    private val ocrDataSource: ReceiptOcrDataSource,
    private val receiptParser: ReceiptParser
) : ReceiptRepository {

    override suspend fun stageFromUriString(
        userId: String,
        uriString: String
    ): Result<StagedReceiptImage> {
        return try {
            val uri = Uri.parse(uriString)
            Result.success(fileDataSource.stageFromUri(userId, uri))
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(
                IllegalArgumentException(t.message ?: "Unable to prepare selected image.", t)
            )
        }
    }

    override suspend fun stageCapturedFile(
        userId: String,
        tempFile: File
    ): Result<StagedReceiptImage> {
        return try {
            Result.success(fileDataSource.stageFromCapturedFile(userId, tempFile))
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(
                IllegalArgumentException(t.message ?: "Unable to prepare captured receipt photo.", t)
            )
        }
    }

    override suspend fun rotateStagedImage(
        userId: String,
        stagedImage: StagedReceiptImage,
        deltaDegrees: Int
    ): Result<StagedReceiptImage> {
        return try {
            Result.success(fileDataSource.rotateStagedImage(userId, stagedImage, deltaDegrees))
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Result.failure(
                IllegalStateException(t.message ?: "Unable to rotate receipt image.", t)
            )
        }
    }

    override suspend fun scanStagedImage(
        userId: String,
        stagedImage: StagedReceiptImage
    ): Result<ReceiptScanResult> {
        val stagedFile = fileDataSource.resolveStagingFile(userId, stagedImage.stagingRelativePath)
            ?: return Result.failure(IllegalStateException("Staged receipt image could not be loaded."))

        val ocrResult = ocrDataSource.recognizeFile(stagedFile).getOrElse { error ->
            return Result.failure(error)
        }
        val parsed = receiptParser.parse(ocrResult)
        return Result.success(
            ReceiptScanResult(
                stagedImage = stagedImage,
                ocrResult = ocrResult,
                parsedReceipt = parsed
            )
        )
    }

    override suspend fun discardStagedImage(userId: String, stagingRelativePath: String?) {
        fileDataSource.deleteStagingFile(userId, stagingRelativePath)
    }

    override suspend fun clearAllStaging(userId: String) {
        fileDataSource.clearAllStagingForUser(userId)
    }

    override fun resolveStagedFile(userId: String, stagingRelativePath: String): File? {
        return fileDataSource.resolveStagingFile(userId, stagingRelativePath)
    }

    override fun createCameraCaptureTempFile(userId: String): File {
        return fileDataSource.createCameraCaptureTempFile(userId)
    }
}

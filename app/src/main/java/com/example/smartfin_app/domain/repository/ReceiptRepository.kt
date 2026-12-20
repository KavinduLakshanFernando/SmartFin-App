package com.example.smartfin_app.domain.repository

import com.example.smartfin_app.domain.model.receipt.ReceiptScanResult
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import java.io.File

interface ReceiptRepository {
    suspend fun stageFromUriString(userId: String, uriString: String): Result<StagedReceiptImage>
    suspend fun stageCapturedFile(userId: String, tempFile: File): Result<StagedReceiptImage>
    suspend fun rotateStagedImage(
        userId: String,
        stagedImage: StagedReceiptImage,
        deltaDegrees: Int = 90
    ): Result<StagedReceiptImage>
    suspend fun scanStagedImage(userId: String, stagedImage: StagedReceiptImage): Result<ReceiptScanResult>
    suspend fun discardStagedImage(userId: String, stagingRelativePath: String?)
    suspend fun clearAllStaging(userId: String)
    fun resolveStagedFile(userId: String, stagingRelativePath: String): File?
    fun createCameraCaptureTempFile(userId: String): File
}

package com.example.smartfin_app.data.ml

import android.content.Context
import android.net.Uri
import com.example.smartfin_app.domain.model.receipt.OcrBoundingBox
import com.example.smartfin_app.domain.model.receipt.OcrTextBlock
import com.example.smartfin_app.domain.model.receipt.OcrTextLine
import com.example.smartfin_app.domain.model.receipt.ReceiptOcrResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

interface ReceiptOcrDataSource {
    suspend fun recognizeFile(imageFile: File): Result<ReceiptOcrResult>
}

/**
 * Bundled Google ML Kit Text Recognition v2 (Latin script) wrapper.
 * Executes completely offline on individual captured or imported images and
 * closes recognizer instances immediately after processing to prevent leaks across scans.
 */
@Singleton
class MlKitReceiptOcrDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ReceiptOcrDataSource {

    override suspend fun recognizeFile(imageFile: File): Result<ReceiptOcrResult> =
        withContext(Dispatchers.IO) {
            if (!imageFile.exists() || imageFile.length() == 0L) {
                return@withContext Result.failure(
                    IllegalArgumentException("Receipt image is missing or empty.")
                )
            }

            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val inputImage = InputImage.fromFilePath(context, Uri.fromFile(imageFile))
                val visionText = recognizer.process(inputImage).await()

                val blocks = visionText.textBlocks.map { block ->
                    val lines = block.lines.map { line ->
                        OcrTextLine(
                            text = line.text,
                            boundingBox = line.boundingBox?.let {
                                OcrBoundingBox(it.left, it.top, it.right, it.bottom)
                            }
                        )
                    }
                    OcrTextBlock(
                        text = block.text,
                        lines = lines,
                        boundingBox = block.boundingBox?.let {
                            OcrBoundingBox(it.left, it.top, it.right, it.bottom)
                        }
                    )
                }

                val flattenedLines = blocks.flatMap { it.lines }
                Result.success(
                    ReceiptOcrResult(
                        rawText = visionText.text,
                        blocks = blocks,
                        lines = flattenedLines
                    )
                )
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                Result.failure(
                    IllegalStateException("Unable to read text from the receipt image.", t)
                )
            } finally {
                runCatching { recognizer.close() }
            }
        }
}

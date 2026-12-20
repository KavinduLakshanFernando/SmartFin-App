package com.example.smartfin_app.data.local.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.smartfin_app.domain.model.receipt.StagedReceiptImage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manages controlled app-private staging and permanent local storage of receipt images.
 * Runs all bitmap decoding, EXIF orientation normalization, safe resizing, compression,
 * and SHA-256 hashing strictly off the main thread.
 */
@Singleton
class ReceiptFileDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val safeIdRegex = Regex("[^A-Za-z0-9_-]")

    fun stagingRootDir(): File = File(context.cacheDir, STAGING_DIR_NAME).apply { mkdirs() }
    fun attachmentRootDir(): File = File(context.filesDir, ATTACHMENTS_DIR_NAME).apply { mkdirs() }

    fun createCameraCaptureTempFile(userId: String): File {
        val dir = File(stagingRootDir(), sanitizePathSegment(userId)).apply { mkdirs() }
        return File(dir, "cap_${UUID.randomUUID()}.jpg")
    }

    suspend fun stageFromUri(userId: String, uri: Uri): StagedReceiptImage =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(uri)?.use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(chunk)
                    if (read == -1) break
                    total += read
                    if (total > MAX_INPUT_BYTES) {
                        throw IllegalArgumentException("Selected image exceeds the 20 MB limit.")
                    }
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            } ?: throw IllegalArgumentException("Unable to open the selected image.")

            if (rawBytes.isEmpty()) {
                throw IllegalArgumentException("Selected image file is empty or unreadable.")
            }

            val exifRotation = readExifRotationDegrees(rawBytes)
            stageBytesInternal(
                userId = userId,
                rawBytes = rawBytes,
                rotationDegrees = exifRotation
            )
        }

    suspend fun stageFromCapturedFile(userId: String, tempFile: File): StagedReceiptImage =
        withContext(Dispatchers.IO) {
            try {
                if (!tempFile.exists() || tempFile.length() == 0L) {
                    throw IllegalArgumentException("Captured receipt image was empty or missing.")
                }
                val rawBytes = tempFile.readBytes()
                val exifRotation = readExifRotationDegrees(rawBytes)
                stageBytesInternal(
                    userId = userId,
                    rawBytes = rawBytes,
                    rotationDegrees = exifRotation
                )
            } finally {
                runCatching { tempFile.delete() }
            }
        }

    suspend fun stageRawJpegBytes(userId: String, bytes: ByteArray): StagedReceiptImage =
        withContext(Dispatchers.IO) {
            stageBytesInternal(userId = userId, rawBytes = bytes, rotationDegrees = 0)
        }

    suspend fun rotateStagedImage(
        userId: String,
        stagedImage: StagedReceiptImage,
        deltaDegrees: Int = 90
    ): StagedReceiptImage = withContext(Dispatchers.IO) {
        val existingFile = resolveStagingFile(userId, stagedImage.stagingRelativePath)
            ?: throw IllegalStateException("Staged receipt image could not be found.")
        val rawBytes = existingFile.readBytes()
        val decoded = decodeSampledBitmap(rawBytes)
            ?: throw IllegalArgumentException("Receipt image appears corrupted.")

        val rotated = try {
            applyRotation(decoded, deltaDegrees)
        } catch (t: Throwable) {
            decoded.recycle()
            throw t
        }
        if (rotated !== decoded) {
            decoded.recycle()
        }

        val compressed = try {
            compressBitmapToJpeg(rotated)
        } finally {
            rotated.recycle()
        }

        val normalizedDegrees = ((stagedImage.rotationDegrees + deltaDegrees) % 360 + 360) % 360
        FileOutputStream(existingFile).use { it.write(compressed) }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(compressed, 0, compressed.size, bounds)

        stagedImage.copy(
            fileSize = compressed.size.toLong(),
            imageHash = sha256Hex(compressed),
            widthPx = bounds.outWidth.coerceAtLeast(1),
            heightPx = bounds.outHeight.coerceAtLeast(1),
            rotationDegrees = normalizedDegrees
        )
    }

    suspend fun promoteStagedToPermanent(
        userId: String,
        stagedImage: StagedReceiptImage,
        attachmentId: String
    ): String = withContext(Dispatchers.IO) {
        val stagingFile = resolveStagingFile(userId, stagedImage.stagingRelativePath)
            ?: throw IllegalStateException("Staged receipt image is missing.")

        val safeUid = sanitizePathSegment(userId)
        val safeAttachmentId = sanitizePathSegment(attachmentId)
        val relativePath = "$ATTACHMENTS_DIR_NAME/$safeUid/$safeAttachmentId.jpg"
        val targetFile = resolveAttachmentFileForUser(userId, relativePath)
            ?: throw IllegalStateException("Invalid receipt destination path.")
        targetFile.parentFile?.mkdirs()

        stagingFile.copyTo(targetFile, overwrite = true)
        if (!targetFile.exists() || targetFile.length() == 0L) {
            runCatching { targetFile.delete() }
            throw IllegalStateException("Failed to persist receipt attachment file.")
        }
        runCatching { stagingFile.delete() }
        relativePath
    }

    fun resolveStagingFile(userId: String, relativePath: String): File? {
        val userDir = File(stagingRootDir(), sanitizePathSegment(userId)).canonicalFile
        val candidate = File(context.cacheDir, relativePath).canonicalFile
        return if (candidate.path.startsWith(userDir.path + File.separator) && candidate.exists()) {
            candidate
        } else {
            null
        }
    }

    fun resolveAttachmentFile(userId: String, relativePath: String): File? {
        val candidate = resolveAttachmentFileForUser(userId, relativePath) ?: return null
        return if (candidate.exists() && candidate.length() > 0L) candidate else null
    }

    fun deleteStagingFile(userId: String, relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        val file = resolveStagingFile(userId, relativePath) ?: return
        runCatching { file.delete() }
    }

    fun deleteAttachmentFile(userId: String, relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        val file = resolveAttachmentFileForUser(userId, relativePath) ?: return
        runCatching { file.delete() }
    }

    suspend fun clearAllStagingForUser(userId: String) = withContext(Dispatchers.IO) {
        val userDir = File(stagingRootDir(), sanitizePathSegment(userId))
        runCatching { userDir.deleteRecursively() }
        Unit
    }

    private fun stageBytesInternal(
        userId: String,
        rawBytes: ByteArray,
        rotationDegrees: Int
    ): StagedReceiptImage {
        val decoded = decodeSampledBitmap(rawBytes)
            ?: throw IllegalArgumentException("Unsupported or corrupted image file.")

        val oriented = try {
            applyRotation(decoded, rotationDegrees)
        } catch (t: Throwable) {
            decoded.recycle()
            throw t
        }
        if (oriented !== decoded) {
            decoded.recycle()
        }

        val finalBitmap = scaleToMaxDimension(oriented, MAX_IMAGE_DIMENSION_PX)
        if (finalBitmap !== oriented) {
            oriented.recycle()
        }

        val outWidth = finalBitmap.width
        val outHeight = finalBitmap.height
        val jpegBytes = try {
            compressBitmapToJpeg(finalBitmap)
        } finally {
            finalBitmap.recycle()
        }

        val safeUid = sanitizePathSegment(userId)
        val stagingId = UUID.randomUUID().toString()
        val relativePath = "$STAGING_DIR_NAME/$safeUid/stage_$stagingId.jpg"
        val userDir = File(stagingRootDir(), safeUid).apply { mkdirs() }.canonicalFile
        val outFile = File(context.cacheDir, relativePath).canonicalFile
        if (!outFile.path.startsWith(userDir.path + File.separator)) {
            throw SecurityException("Blocked invalid staging path.")
        }

        FileOutputStream(outFile).use { it.write(jpegBytes) }

        return StagedReceiptImage(
            stagingId = stagingId,
            stagingRelativePath = relativePath,
            mimeType = MIME_JPEG,
            fileSize = jpegBytes.size.toLong(),
            imageHash = sha256Hex(jpegBytes),
            widthPx = outWidth,
            heightPx = outHeight,
            rotationDegrees = ((rotationDegrees % 360) + 360) % 360
        )
    }

    private fun resolveAttachmentFileForUser(userId: String, relativePath: String): File? {
        val userRoot = File(attachmentRootDir(), sanitizePathSegment(userId)).canonicalFile
        val candidate = File(context.filesDir, relativePath).canonicalFile
        return if (candidate.path.startsWith(userRoot.path + File.separator)) {
            candidate
        } else {
            null
        }
    }

    private fun decodeSampledBitmap(rawBytes: ByteArray): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        val w = boundsOpts.outWidth
        val h = boundsOpts.outHeight
        if (w <= 0 || h <= 0) return null

        var sampleSize = 1
        while ((w / sampleSize) > MAX_IMAGE_DIMENSION_PX * 2 || (h / sampleSize) > MAX_IMAGE_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
    }

    private fun scaleToMaxDimension(source: Bitmap, maxDim: Int): Bitmap {
        val maxCurrent = maxOf(source.width, source.height)
        if (maxCurrent <= maxDim) return source
        val scale = maxDim.toFloat() / maxCurrent.toFloat()
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun applyRotation(source: Bitmap, degrees: Int): Bitmap {
        val normalized = ((degrees % 360) + 360) % 360
        if (normalized == 0) return source
        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun compressBitmapToJpeg(bitmap: Bitmap): ByteArray {
        return ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)
            stream.toByteArray()
        }
    }

    private fun readExifRotationDegrees(bytes: ByteArray): Int {
        return runCatching {
            bytes.inputStream().use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
        }.getOrDefault(0)
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun sanitizePathSegment(raw: String): String {
        val sanitized = raw.replace(safeIdRegex, "_")
        return sanitized.ifEmpty { "default" }
    }

    companion object {
        const val STAGING_DIR_NAME = "receipt_staging"
        const val ATTACHMENTS_DIR_NAME = "receipts"
        const val MIME_JPEG = "image/jpeg"
        const val MAX_INPUT_BYTES = 20L * 1024L * 1024L
        const val MAX_IMAGE_DIMENSION_PX = 2048
        const val JPEG_QUALITY = 88
    }
}

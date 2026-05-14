package com.shivansh.weathersnap.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

/**
 * Compresses captured images to reduce file size while maintaining reasonable quality.
 * Returns a Pair of (originalSizeBytes, compressedSizeBytes).
 */
object ImageCompressor {

    /**
     * Compresses the image at [originalPath] and saves it to [compressedPath].
     * @return Pair(originalSize, compressedSize) in bytes
     */
    fun compressImage(
        context: Context,
        originalPath: String,
        compressedPath: String,
        quality: Int = 50,
        maxWidth: Int = 1024,
        maxHeight: Int = 1024
    ): Pair<Long, Long> {
        val originalFile = File(originalPath)
        val originalSize = originalFile.length()

        // Decode with inJustDecodeBounds to get dimensions
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(originalPath, options)

        // Calculate sample size for downscaling
        options.inSampleSize = calculateInSampleSize(options, maxWidth, maxHeight)
        options.inJustDecodeBounds = false

        val bitmap = BitmapFactory.decodeFile(originalPath, options)
            ?: return Pair(originalSize, originalSize)

        // Scale bitmap if still too large
        val scaledBitmap = scaleBitmap(bitmap, maxWidth, maxHeight)

        // Compress and write to file
        val compressedFile = File(compressedPath)
        FileOutputStream(compressedFile).use { out ->
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }

        if (scaledBitmap != bitmap) {
            scaledBitmap.recycle()
        }
        bitmap.recycle()

        val compressedSize = compressedFile.length()
        return Pair(originalSize, compressedSize)
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight &&
                (halfWidth / inSampleSize) >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        if (width <= maxWidth && height <= maxHeight) return bitmap

        val ratio = minOf(
            maxWidth.toFloat() / width,
            maxHeight.toFloat() / height
        )

        val newWidth = (width * ratio).toInt()
        val newHeight = (height * ratio).toInt()

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /**
     * Creates a temporary file for the original camera capture.
     */
    fun createTempImageFile(context: Context, prefix: String = "capture"): File {
        val imagesDir = File(context.filesDir, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()
        return File.createTempFile(prefix, ".jpg", imagesDir)
    }

    /**
     * Creates a permanent compressed image file for saved reports.
     */
    fun createCompressedFile(context: Context, reportId: String): File {
        val imagesDir = File(context.filesDir, "reports")
        if (!imagesDir.exists()) imagesDir.mkdirs()
        return File(imagesDir, "report_${reportId}.jpg")
    }

    /**
     * Formats byte size to human-readable string.
     */
    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
            else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    /**
     * Cleans up a temporary image file.
     */
    fun deleteTempFile(path: String?) {
        if (path.isNullOrEmpty()) return
        try {
            val file = File(path)
            if (file.exists() && file.absolutePath.contains("images")) {
                file.delete()
            }
        } catch (_: Exception) { }
    }
}

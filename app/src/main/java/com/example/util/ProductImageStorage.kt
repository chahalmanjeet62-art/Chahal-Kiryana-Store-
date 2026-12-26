package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies user-selected product photos from the zero-permission Android Photo Picker
 * into app-private internal storage so they persist across restarts without any storage permission.
 */
object ProductImageStorage {
    private const val DIR_NAME = "product_images"
    private const val MAX_DIM_PX = 960
    private const val JPEG_QUALITY = 82

    private fun imagesDir(context: Context): File {
        return File(context.applicationContext.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun savePickedImage(context: Context, sourceUri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.applicationContext.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                } ?: throw IllegalStateException("फ़ोटो नहीं पढ़ी जा सकी।")

                val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM_PX)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: throw IllegalStateException("फ़ोटो लोड नहीं हो सकी।")

                val scaled = scaleDownIfNeeded(decoded, MAX_DIM_PX)
                val targetDir = imagesDir(context)
                val outFile = File(targetDir, "prod_${UUID.randomUUID()}.jpg")

                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                }

                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()

                outFile.absolutePath
            }
        }

    fun deleteImageFileIfManaged(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val baseDir = imagesDir(context).canonicalFile
            val target = File(path).canonicalFile
            val basePrefix = baseDir.path + File.separator
            if (target.path.startsWith(basePrefix) && target.exists()) {
                target.delete()
            }
        } catch (_: Exception) {
            // Best-effort cleanup
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (width > maxDim || height > maxDim) {
            var halfW = width / 2
            var halfH = height / 2
            while (halfW / inSampleSize >= maxDim || halfH / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val largest = maxOf(w, h)
        if (largest <= maxDim || largest <= 0) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}

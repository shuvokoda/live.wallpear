package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Memory-safe Bitmap loader & LRU cache shared identically by both
 * Compose previews and the real WallpaperService Canvas engine.
 */
object ThemeBitmapCache {

    private val maxCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(8 * 1024, 48 * 1024)

    private val cache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val resIdCache = HashMap<String, Int>()

    fun resolveDrawableId(context: Context, drawableName: String): Int {
        val key = "${context.packageName}:$drawableName"
        synchronized(resIdCache) {
            resIdCache[key]?.let { return it }
            val id = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
            resIdCache[key] = id
            return id
        }
    }

    fun getDrawableBitmap(
        context: Context,
        drawableName: String,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap? {
        val resId = resolveDrawableId(context, drawableName)
        if (resId == 0) return null
        val bucketW = bucketDimension(targetWidth)
        val bucketH = bucketDimension(targetHeight)
        val key = "res:$resId:${bucketW}x${bucketH}"
        cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val decoded = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, bucketW, bucketH)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        }.getOrNull() ?: return null

        cache.put(key, decoded)
        return decoded
    }

    fun getFileBitmap(
        filePath: String?,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap? {
        if (filePath.isNullOrBlank()) return null
        val file = File(filePath)
        if (!file.exists()) return null
        val bucketW = bucketDimension(targetWidth)
        val bucketH = bucketDimension(targetHeight)
        val key = "file:${file.absolutePath}:${file.lastModified()}:${bucketW}x${bucketH}"
        cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val decoded = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, bucketW, bucketH)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
            applyExifOrientation(raw, file.absolutePath)
        }.getOrNull() ?: return null

        cache.put(key, decoded)
        return decoded
    }

    fun decodeUriPreview(
        context: Context,
        uri: Uri,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap? {
        val bucketW = bucketDimension(targetWidth)
        val bucketH = bucketDimension(targetHeight)
        val key = "uri:$uri:${bucketW}x${bucketH}"
        cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val decoded = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, bucketW, bucketH)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        }.getOrNull() ?: return null

        cache.put(key, decoded)
        return decoded
    }

    fun clearFileCache(filePath: String?) {
        if (filePath.isNullOrBlank()) return
        val prefix = "file:$filePath:"
        val snapshot = cache.snapshot()
        snapshot.keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
    }

    private fun bucketDimension(value: Int): Int {
        val clamped = value.coerceIn(256, 1600)
        return when {
            clamped <= 360 -> 360
            clamped <= 640 -> 640
            clamped <= 1080 -> 1080
            else -> 1440
        }
    }

    private fun calculateInSampleSize(
        outWidth: Int,
        outHeight: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var inSampleSize = 1
        if (outWidth <= 0 || outHeight <= 0) return 1
        if (outHeight > reqHeight || outWidth > reqWidth) {
            val halfHeight = outHeight / 2
            val halfWidth = outWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return max(1, min(inSampleSize, 16))
    }

    private fun applyExifOrientation(bitmap: Bitmap, path: String): Bitmap {
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }
}

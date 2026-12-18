package com.plainsuite.plainspend.data.scanner

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ReceiptImageProcessor {

    private const val MAX_EDGE_PX = 1024
    private const val JPEG_QUALITY = 80

    suspend fun encodeToBase64Jpeg(
        contentResolver: ContentResolver,
        uri: Uri
    ): String = withContext(Dispatchers.IO) {
        val orientation = readExifOrientation(contentResolver, uri)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val openedForBounds = contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
            true
        } ?: false
        if (!openedForBounds) {
            error("Unable to open receipt image")
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error("Unsupported image format")
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE_PX)
        }

        val decoded = contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: error("Unable to decode receipt image")

        val oriented = applyOrientationAndScale(decoded, orientation, MAX_EDGE_PX)
        if (oriented !== decoded) {
            decoded.recycle()
        }

        val output = ByteArrayOutputStream()
        try {
            oriented.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } finally {
            oriented.recycle()
        }
    }

    private fun readExifOrientation(contentResolver: ContentResolver, uri: Uri): Int {
        return runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    private fun calculateSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sampleSize = 1
        var longest = max(width, height)
        while (longest / 2 >= maxEdge) {
            longest /= 2
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun applyOrientationAndScale(
        bitmap: Bitmap,
        orientation: Int,
        maxEdge: Int
    ): Bitmap {
        val matrix = Matrix()
        var needsTransform = false

        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> {
                matrix.postRotate(90f)
                needsTransform = true
            }
            ExifInterface.ORIENTATION_ROTATE_180 -> {
                matrix.postRotate(180f)
                needsTransform = true
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> {
                matrix.postRotate(270f)
                needsTransform = true
            }
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                matrix.postScale(-1f, 1f)
                needsTransform = true
            }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.postScale(1f, -1f)
                needsTransform = true
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
                needsTransform = true
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
                needsTransform = true
            }
        }

        val currentLongest = max(bitmap.width, bitmap.height)
        if (currentLongest > maxEdge) {
            val scale = maxEdge.toFloat() / currentLongest.toFloat()
            matrix.postScale(scale, scale)
            needsTransform = true
        } else if (!needsTransform) {
            return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

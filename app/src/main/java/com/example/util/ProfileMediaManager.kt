package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Handles saving and sharing local user profile images (avatar & custom payment QR code)
 * in internal app storage so zero external storage permissions are required.
 * Downsamples and applies EXIF rotation before writing so 3 GB RAM devices stay fast and lean.
 */
object ProfileMediaManager {

    private const val PROFILE_MEDIA_DIR = "profile_media"
    private const val AVATAR_MAX_DIMENSION = 512
    private const val QR_MAX_DIMENSION = 1080

    fun savePickedImage(
        context: Context,
        sourceUri: Uri,
        prefix: String,
        previousPath: String? = null
    ): String? {
        val maxDim = if (prefix == "payment_qr") QR_MAX_DIMENSION else AVATAR_MAX_DIMENSION
        val jpegQuality = if (prefix == "payment_qr") 92 else 85

        return try {
            val mediaDir = File(context.filesDir, PROFILE_MEDIA_DIR)
            if (!mediaDir.exists()) {
                mediaDir.mkdirs()
            }

            if (!previousPath.isNullOrBlank()) {
                deleteManagedFile(context, previousPath)
            }

            // 1. Read bounds only (zero pixel memory allocated)
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: return null

            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) {
                return null
            }

            // 2. Read EXIF orientation if available
            val rotationDegrees = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                readExifRotation(stream)
            } ?: 0f

            // 3. Calculate power-of-2 inSampleSize
            var inSampleSize = 1
            while ((srcWidth / inSampleSize) > maxDim * 2 || (srcHeight / inSampleSize) > maxDim * 2) {
                inSampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = if (prefix == "payment_qr") {
                    Bitmap.Config.ARGB_8888
                } else {
                    Bitmap.Config.RGB_565
                }
            }

            val sampledBitmap = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val processedBitmap = scaleAndRotateBitmap(sampledBitmap, maxDim, rotationDegrees)

            val destFile = File(mediaDir, "${prefix}_${System.currentTimeMillis()}.jpg")
            try {
                FileOutputStream(destFile).use { output ->
                    processedBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, output)
                    output.flush()
                }
            } finally {
                if (processedBitmap !== sampledBitmap) {
                    processedBitmap.recycle()
                }
                sampledBitmap.recycle()
            }

            if (destFile.exists() && destFile.length() > 0L) {
                destFile.absolutePath
            } else {
                destFile.delete()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readExifRotation(inputStream: java.io.InputStream): Float {
        return try {
            val exif = ExifInterface(inputStream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (_: Exception) {
            0f
        }
    }

    private fun scaleAndRotateBitmap(bitmap: Bitmap, maxDimension: Int, rotationDegrees: Float): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        val scale = if (longest > maxDimension) maxDimension.toFloat() / longest.toFloat() else 1f

        if (scale == 1f && rotationDegrees == 0f) {
            return bitmap
        }

        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotationDegrees != 0f) postRotate(rotationDegrees)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true)
    }

    fun deleteManagedFile(context: Context, filePath: String) {
        if (filePath.isBlank()) return
        try {
            val mediaDir = File(context.filesDir, PROFILE_MEDIA_DIR).canonicalFile
            val target = File(filePath).canonicalFile
            if (target.path.startsWith(mediaDir.path) && target.exists()) {
                target.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }

    fun shareQrImage(context: Context, qrFilePath: String, displayName: String, upiId: String) {
        val file = File(qrFilePath)
        if (!file.exists()) return
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareText = buildString {
                if (displayName.isNotBlank()) {
                    append("Pay $displayName")
                } else {
                    append("Payment QR Code")
                }
                if (upiId.isNotBlank()) {
                    append(" (UPI: $upiId)")
                }
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Payment QR"))
        } catch (_: Exception) {
            // Ignore if no share target available
        }
    }
}

package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import com.example.model.PassportPreset
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImageUtils {

    fun decodeUriToBitmap(
        context: Context,
        uri: Uri,
        maxDimension: Int = 3000
    ): Bitmap? {
        return try {
            // First decode bounds
            var inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeStream(inputStream, null, options)
            inputStream.close()

            // Calculate inSampleSize
            var inSampleSize = 1
            if (options.outHeight > maxDimension || options.outWidth > maxDimension) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / inSampleSize >= maxDimension && halfWidth / inSampleSize >= maxDimension) {
                    inSampleSize *= 2
                }
            }

            // Decode actual bitmap
            inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val originalBmp = BitmapFactory.decodeStream(inputStream, null, decodeOptions)
            inputStream.close()

            if (originalBmp == null) return null

            // Handle EXIF orientation
            val orientation = getExifOrientation(context, uri)
            if (orientation != 0) {
                val matrix = Matrix().apply { postRotate(orientation.toFloat()) }
                val rotated = Bitmap.createBitmap(originalBmp, 0, 0, originalBmp.width, originalBmp.height, matrix, true)
                if (rotated != originalBmp) {
                    originalBmp.recycle()
                }
                rotated
            } else {
                originalBmp
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun getExifOrientation(context: Context, uri: Uri): Int {
        var inputStream: InputStream? = null
        return try {
            inputStream = context.contentResolver.openInputStream(uri) ?: return 0
            val exif = ExifInterface(inputStream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: Exception) {
            0
        } finally {
            try { inputStream?.close() } catch (ignored: Exception) {}
        }
    }

    fun compressImage(
        context: Context,
        sourceUri: Uri,
        quality: Int, // 1 - 100
        scalePercent: Int, // 10 - 100
        format: Bitmap.CompressFormat,
        outputFile: File
    ): Long {
        val original = decodeUriToBitmap(context, sourceUri) ?: return 0L
        val targetWidth = (original.width * (scalePercent / 100f)).roundToInt().coerceAtLeast(10)
        val targetHeight = (original.height * (scalePercent / 100f)).roundToInt().coerceAtLeast(10)

        val scaled = if (targetWidth != original.width || targetHeight != original.height) {
            Bitmap.createScaledBitmap(original, targetWidth, targetHeight, true)
        } else {
            original
        }

        FileOutputStream(outputFile).use { out ->
            scaled.compress(format, quality, out)
        }

        if (scaled != original) {
            scaled.recycle()
        }
        original.recycle()
        return outputFile.length()
    }

    fun compressToTargetKb(
        context: Context,
        sourceUri: Uri,
        targetKb: Long,
        format: Bitmap.CompressFormat,
        outputFile: File
    ): Long {
        val targetBytes = targetKb * 1024L
        val original = decodeUriToBitmap(context, sourceUri) ?: return 0L

        var lowQuality = 5
        var highQuality = 98
        var bestBytes: ByteArray? = null
        var bestScale = 1.0f

        // If target size is very small, we might also need to scale resolution
        val originalBytes = ByteArrayOutputStream().apply {
            original.compress(format, 90, this)
        }.toByteArray()

        if (originalBytes.size <= targetBytes) {
            FileOutputStream(outputFile).use { it.write(originalBytes) }
            original.recycle()
            return outputFile.length()
        }

        // Determine if resolution downscale is needed
        if (targetBytes < originalBytes.size / 8) {
            bestScale = 0.5f
        } else if (targetBytes < originalBytes.size / 4) {
            bestScale = 0.75f
        }

        val workingBitmap = if (bestScale < 1.0f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * bestScale).roundToInt(),
                (original.height * bestScale).roundToInt(),
                true
            )
        } else original

        // Binary search for closest quality
        for (i in 0..7) {
            val midQuality = (lowQuality + highQuality) / 2
            val stream = ByteArrayOutputStream()
            workingBitmap.compress(format, midQuality, stream)
            val currentBytes = stream.toByteArray()

            if (currentBytes.size <= targetBytes) {
                bestBytes = currentBytes
                lowQuality = midQuality + 1 // try higher quality if fits
            } else {
                highQuality = midQuality - 1
            }
        }

        if (bestBytes == null) {
            // Even lowest quality was too big, downscale further
            val tiny = Bitmap.createScaledBitmap(
                workingBitmap,
                (workingBitmap.width * 0.5f).roundToInt(),
                (workingBitmap.height * 0.5f).roundToInt(),
                true
            )
            val stream = ByteArrayOutputStream()
            tiny.compress(format, 40, stream)
            bestBytes = stream.toByteArray()
            tiny.recycle()
        }

        FileOutputStream(outputFile).use { it.write(bestBytes) }

        if (workingBitmap != original) workingBitmap.recycle()
        original.recycle()
        return outputFile.length()
    }

    fun applyColorAdjustments(
        bitmap: Bitmap,
        brightness: Float, // -100 to 100
        contrast: Float,   // 0.5 to 2.0 (1.0 default)
        saturation: Float  // 0.0 to 2.0 (1.0 default)
    ): Bitmap {
        val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val cm = ColorMatrix()

        // Contrast
        val scale = contrast
        val translate = (-0.5f * scale + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )

        // Saturation
        val satMatrix = ColorMatrix()
        satMatrix.setSaturation(saturation)

        // Brightness
        val brightMatrix = ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, brightness,
                0f, 1f, 0f, 0f, brightness,
                0f, 0f, 1f, 0f, brightness,
                0f, 0f, 0f, 1f, 0f
            )
        )

        cm.postConcat(contrastMatrix)
        cm.postConcat(satMatrix)
        cm.postConcat(brightMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return result
    }

    fun createPassportCroppedPhoto(
        sourceBitmap: Bitmap,
        preset: PassportPreset,
        bgColorInt: Int?, // if non-null, replaces background with solid color/tint
        brightness: Float,
        contrast: Float,
        saturation: Float,
        hasBorder: Boolean,
        borderColorInt: Int = android.graphics.Color.LTGRAY
    ): Bitmap {
        val targetW = preset.standardPxWidth
        val targetH = preset.standardPxHeight

        val targetRatio = targetW.toFloat() / targetH.toFloat()
        val srcW = sourceBitmap.width
        val srcH = sourceBitmap.height
        val srcRatio = srcW.toFloat() / srcH.toFloat()

        // Crop source to match target aspect ratio (centered)
        val cropRect: Rect = if (srcRatio > targetRatio) {
            val newWidth = (srcH * targetRatio).roundToInt()
            val left = (srcW - newWidth) / 2
            Rect(left, 0, left + newWidth, srcH)
        } else {
            val newHeight = (srcW / targetRatio).roundToInt()
            val top = (srcH - newHeight) / 2
            Rect(0, top, srcW, top + newHeight)
        }

        // Create base cropped & scaled photo
        val cropped = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(cropped)

        if (bgColorInt != null) {
            canvas.drawColor(bgColorInt)
        } else {
            canvas.drawColor(android.graphics.Color.WHITE)
        }

        val destRect = Rect(0, 0, targetW, targetH)
        canvas.drawBitmap(sourceBitmap, cropRect, destRect, Paint(Paint.FILTER_BITMAP_FLAG))

        // Apply visual adjustments
        val adjusted = applyColorAdjustments(cropped, brightness, contrast, saturation)
        cropped.recycle()

        // Apply border if requested
        if (hasBorder) {
            val borderCanvas = Canvas(adjusted)
            val borderPaint = Paint().apply {
                color = borderColorInt
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            borderCanvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), borderPaint)
        }

        return adjusted
    }

    fun generatePrintSheet(
        passportPhoto: Bitmap,
        sheetType: String, // "4x6", "5x7", "A4"
        outputFile: File,
        exportAsPdf: Boolean = false
    ): Boolean {
        // Dimensions in 300 DPI
        val (sheetW, sheetH, cols, rows) = when (sheetType) {
            "5x7" -> listOf(1500, 2100, 3, 3) // 9 photos
            "A4" -> listOf(2480, 3508, 4, 6)  // 24 photos
            else -> listOf(1200, 1800, 2, 4) // 4x6" -> 8 photos
        }

        if (exportAsPdf) {
            // In PDF points (72 pt/in): 4x6 is 288 x 432 pt
            val pdfW = when (sheetType) {
                "5x7" -> 360
                "A4" -> 595
                else -> 288
            }
            val pdfH = when (sheetType) {
                "5x7" -> 504
                "A4" -> 842
                else -> 432
            }

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pdfW, pdfH, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(android.graphics.Color.WHITE)

            val margin = 14f
            val availW = pdfW - (margin * 2)
            val availH = pdfH - (margin * 2)

            val cellW = availW / cols
            val cellH = availH / rows

            // Photo dimensions fitting within cell
            val photoAspect = passportPhoto.width.toFloat() / passportPhoto.height.toFloat()
            var drawW = cellW * 0.90f
            var drawH = drawW / photoAspect
            if (drawH > cellH * 0.90f) {
                drawH = cellH * 0.90f
                drawW = drawH * photoAspect
            }

            val linePaint = Paint().apply {
                color = android.graphics.Color.LTGRAY
                strokeWidth = 0.5f
            }

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val cx = margin + c * cellW + (cellW / 2)
                    val cy = margin + r * cellH + (cellH / 2)

                    val rect = RectF(
                        cx - (drawW / 2),
                        cy - (drawH / 2),
                        cx + (drawW / 2),
                        cy + (drawH / 2)
                    )

                    canvas.drawBitmap(passportPhoto, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
                    // Draw cutting guide line
                    canvas.drawRect(rect, linePaint)
                }
            }

            doc.finishPage(page)
            FileOutputStream(outputFile).use { out ->
                doc.writeTo(out)
            }
            doc.close()
            return true
        } else {
            // Generate high-resolution Image sheet (300 DPI)
            val sheetBitmap = Bitmap.createBitmap(sheetW, sheetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sheetBitmap)
            canvas.drawColor(android.graphics.Color.WHITE)

            val margin = 60f
            val availW = sheetW - (margin * 2)
            val availH = sheetH - (margin * 2)

            val cellW = availW / cols
            val cellH = availH / rows

            val photoAspect = passportPhoto.width.toFloat() / passportPhoto.height.toFloat()
            var drawW = cellW * 0.90f
            var drawH = drawW / photoAspect
            if (drawH > cellH * 0.90f) {
                drawH = cellH * 0.90f
                drawW = drawH * photoAspect
            }

            val guidePaint = Paint().apply {
                color = android.graphics.Color.LTGRAY
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }

            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val cx = margin + c * cellW + (cellW / 2)
                    val cy = margin + r * cellH + (cellH / 2)

                    val dest = RectF(
                        cx - (drawW / 2),
                        cy - (drawH / 2),
                        cx + (drawW / 2),
                        cy + (drawH / 2)
                    )

                    canvas.drawBitmap(passportPhoto, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
                    canvas.drawRect(dest, guidePaint)
                }
            }

            FileOutputStream(outputFile).use { out ->
                sheetBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            sheetBitmap.recycle()
            return true
        }
    }
}

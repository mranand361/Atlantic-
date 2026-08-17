package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.model.PdfPageThumbnail
import com.example.model.TextAnnotation
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object PdfUtils {

    fun getPageCount(context: Context, uri: Uri): Int {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            pfd = context.contentResolver.openFileDescriptor(uri, "r")
            if (pfd != null) {
                renderer = PdfRenderer(pfd)
                renderer.pageCount
            } else 0
        } catch (e: Exception) {
            e.printStackTrace()
            0
        } finally {
            try { renderer?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
    }

    fun renderAllPageThumbnails(
        context: Context,
        uri: Uri,
        maxPages: Int = 100,
        targetWidth: Int = 400
    ): List<PdfPageThumbnail> {
        val result = mutableListOf<PdfPageThumbnail>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return result
            renderer = PdfRenderer(pfd)
            val total = renderer.pageCount.coerceAtMost(maxPages)
            for (i in 0 until total) {
                val page = renderer.openPage(i)
                val width = page.width
                val height = page.height
                val scale = targetWidth.toFloat() / width.toFloat()
                val targetHeight = (height * scale).roundToInt()

                val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                // White background before rendering
                val canvas = Canvas(bitmap)
                canvas.drawColor(android.graphics.Color.WHITE)

                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                result.add(
                    PdfPageThumbnail(
                        pageIndex = i,
                        bitmap = bitmap,
                        width = width,
                        height = height,
                        isSelected = true
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try { renderer?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
        return result
    }

    fun renderSinglePageBitmap(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        scale: Float = 2.0f
    ): Bitmap? {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        return try {
            pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
            renderer = PdfRenderer(pfd)
            if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
            val page = renderer.openPage(pageIndex)
            val width = (page.width * scale).roundToInt()
            val height = (page.height * scale).roundToInt()

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.WHITE)

            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            try { renderer?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
    }

    fun addAnnotationsAndSavePdf(
        context: Context,
        sourceUri: Uri,
        annotationsMap: Map<Int, List<TextAnnotation>>,
        outputFile: File
    ): Boolean {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        val doc = PdfDocument()

        return try {
            pfd = context.contentResolver.openFileDescriptor(sourceUri, "r") ?: return false
            renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount

            for (i in 0 until pageCount) {
                val rendererPage = renderer.openPage(i)
                val pageWidth = rendererPage.width
                val pageHeight = rendererPage.height

                // Render page at high quality (2x standard PDF points)
                val renderScale = 2.0f
                val bmpWidth = (pageWidth * renderScale).roundToInt()
                val bmpHeight = (pageHeight * renderScale).roundToInt()
                val pageBitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
                val bmpCanvas = Canvas(pageBitmap)
                bmpCanvas.drawColor(android.graphics.Color.WHITE)
                rendererPage.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                rendererPage.close()

                // Create PdfDocument page matching standard dimensions
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, i + 1).create()
                val docPage = doc.startPage(pageInfo)
                val canvas = docPage.canvas

                // Draw base page bitmap scaled to page bounds
                val destRect = Rect(0, 0, pageWidth, pageHeight)
                canvas.drawBitmap(pageBitmap, null, destRect, null)

                // Draw Text Annotations for this page
                val annotations = annotationsMap[i] ?: emptyList()
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 14f
                }
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

                for (ann in annotations) {
                    val x = ann.xRatio * pageWidth
                    val y = ann.yRatio * pageHeight

                    textPaint.textSize = ann.fontSizeSp
                    textPaint.color = ann.textColor.toInt()
                    textPaint.alpha = (ann.opacity * 255).roundToInt().coerceIn(0, 255)
                    textPaint.typeface = Typeface.create(
                        Typeface.DEFAULT,
                        if (ann.isBold && ann.isItalic) Typeface.BOLD_ITALIC
                        else if (ann.isBold) Typeface.BOLD
                        else if (ann.isItalic) Typeface.ITALIC
                        else Typeface.NORMAL
                    )

                    val textBounds = Rect()
                    textPaint.getTextBounds(ann.text, 0, ann.text.length, textBounds)

                    canvas.save()
                    canvas.translate(x, y)
                    if (ann.rotation != 0f) {
                        canvas.rotate(ann.rotation)
                    }

                    if (ann.hasBackground) {
                        bgPaint.color = ann.bgColor.toInt()
                        val padding = 8f
                        val bgRect = RectF(
                            -padding,
                            textBounds.top - padding,
                            textBounds.width() + padding,
                            textBounds.bottom + padding
                        )
                        canvas.drawRoundRect(bgRect, 4f, 4f, bgPaint)
                    }

                    canvas.drawText(ann.text, 0f, 0f, textPaint)
                    canvas.restore()
                }

                doc.finishPage(docPage)
                pageBitmap.recycle()
            }

            FileOutputStream(outputFile).use { out ->
                doc.writeTo(out)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            doc.close()
            try { renderer?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
    }

    fun convertPdfToJpgList(
        context: Context,
        pdfUri: Uri,
        pageIndices: List<Int>,
        quality: Int = 90,
        dpiScale: Float = 2.0f,
        isPng: Boolean = false,
        onProgress: (current: Int, total: Int) -> Unit
    ): List<File> {
        val outputFiles = mutableListOf<File>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null

        try {
            pfd = context.contentResolver.openFileDescriptor(pdfUri, "r") ?: return outputFiles
            renderer = PdfRenderer(pfd)
            val total = pageIndices.size

            for ((index, pageIdx) in pageIndices.withIndex()) {
                if (pageIdx < 0 || pageIdx >= renderer.pageCount) continue
                val page = renderer.openPage(pageIdx)
                val width = (page.width * dpiScale).roundToInt()
                val height = (page.height * dpiScale).roundToInt()

                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(android.graphics.Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                val ext = if (isPng) "png" else "jpg"
                val compressFormat = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val file = FileUtils.createCacheFile(context, "pdf_page_${pageIdx + 1}_${System.currentTimeMillis()}.$ext")
                FileOutputStream(file).use { out ->
                    bitmap.compress(compressFormat, quality, out)
                }
                bitmap.recycle()
                outputFiles.add(file)
                onProgress(index + 1, total)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            try { renderer?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
        return outputFiles
    }

    fun convertImagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        pageSize: String = "A4", // A4, Letter, Auto (Image size)
        orientation: String = "Portrait", // Portrait, Landscape, Auto
        marginPt: Float = 20f,
        fitMode: String = "Fit", // Fit, Fill
        outputFile: File,
        onProgress: (current: Int, total: Int) -> Unit
    ): Boolean {
        val doc = PdfDocument()
        return try {
            val total = imageUris.size
            for ((index, uri) in imageUris.withIndex()) {
                val bitmap = ImageUtils.decodeUriToBitmap(context, uri, maxDimension = 2400) ?: continue

                // Base dimensions for A4 in points (72 points per inch) -> 595 x 842 pt
                // Letter -> 612 x 792 pt
                var pageW = when (pageSize) {
                    "Letter" -> 612
                    "Fit" -> bitmap.width
                    else -> 595 // A4
                }
                var pageH = when (pageSize) {
                    "Letter" -> 792
                    "Fit" -> bitmap.height
                    else -> 842 // A4
                }

                if (orientation == "Landscape" || (orientation == "Auto" && bitmap.width > bitmap.height && pageSize != "Fit")) {
                    val temp = pageW
                    pageW = pageH
                    pageH = temp
                }

                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas

                // Draw background white
                canvas.drawColor(android.graphics.Color.WHITE)

                val contentW = (pageW - 2 * marginPt).coerceAtLeast(10f)
                val contentH = (pageH - 2 * marginPt).coerceAtLeast(10f)

                val bmpRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
                val targetRatio = contentW / contentH

                val drawRect: RectF = if (fitMode == "Fill") {
                    // Fill content area
                    RectF(marginPt, marginPt, marginPt + contentW, marginPt + contentH)
                } else {
                    // Fit maintaining aspect ratio
                    if (bmpRatio > targetRatio) {
                        val h = contentW / bmpRatio
                        val top = marginPt + (contentH - h) / 2f
                        RectF(marginPt, top, marginPt + contentW, top + h)
                    } else {
                        val w = contentH * bmpRatio
                        val left = marginPt + (contentW - w) / 2f
                        RectF(left, marginPt, left + w, marginPt + contentH)
                    }
                }

                canvas.drawBitmap(bitmap, null, drawRect, null)
                doc.finishPage(page)
                bitmap.recycle()
                onProgress(index + 1, total)
            }

            FileOutputStream(outputFile).use { out ->
                doc.writeTo(out)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            doc.close()
        }
    }

    fun mergePdfFiles(
        context: Context,
        pdfUris: List<Uri>,
        outputFile: File,
        onProgress: (current: Int, total: Int) -> Unit
    ): Boolean {
        val doc = PdfDocument()
        var pageCounter = 1

        return try {
            val totalDocs = pdfUris.size
            for ((docIndex, uri) in pdfUris.withIndex()) {
                var pfd: ParcelFileDescriptor? = null
                var renderer: PdfRenderer? = null
                try {
                    pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    if (pfd != null) {
                        renderer = PdfRenderer(pfd)
                        val pagesInDoc = renderer.pageCount
                        for (i in 0 until pagesInDoc) {
                            val page = renderer.openPage(i)
                            val pw = page.width
                            val ph = page.height

                            val scale = 2.0f
                            val bmp = Bitmap.createBitmap((pw * scale).roundToInt(), (ph * scale).roundToInt(), Bitmap.Config.ARGB_8888)
                            val c = Canvas(bmp)
                            c.drawColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            page.close()

                            val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, pageCounter++).create()
                            val docPage = doc.startPage(pageInfo)
                            docPage.canvas.drawBitmap(bmp, null, Rect(0, 0, pw, ph), null)
                            doc.finishPage(docPage)
                            bmp.recycle()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    try { renderer?.close() } catch (ignored: Exception) {}
                    try { pfd?.close() } catch (ignored: Exception) {}
                }
                onProgress(docIndex + 1, totalDocs)
            }

            FileOutputStream(outputFile).use { out ->
                doc.writeTo(out)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            doc.close()
        }
    }

    fun splitPdf(
        context: Context,
        sourceUri: Uri,
        pageIndices: List<Int>,
        outputFile: File,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): Boolean {
        val doc = PdfDocument()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null

        return try {
            pfd = context.contentResolver.openFileDescriptor(sourceUri, "r") ?: return false
            renderer = PdfRenderer(pfd)
            val total = pageIndices.size

            for ((outIndex, pageIdx) in pageIndices.withIndex()) {
                if (pageIdx < 0 || pageIdx >= renderer.pageCount) continue
                val page = renderer.openPage(pageIdx)
                val pw = page.width
                val ph = page.height

                val scale = 2.0f
                val bmp = Bitmap.createBitmap((pw * scale).roundToInt(), (ph * scale).roundToInt(), Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                c.drawColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                page.close()

                val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, outIndex + 1).create()
                val docPage = doc.startPage(pageInfo)
                docPage.canvas.drawBitmap(bmp, null, Rect(0, 0, pw, ph), null)
                doc.finishPage(docPage)
                bmp.recycle()

                onProgress(outIndex + 1, total)
            }

            FileOutputStream(outputFile).use { out ->
                doc.writeTo(out)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            doc.close()
            try { renderer?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
    }

    fun compressPdf(
        context: Context,
        sourceUri: Uri,
        resolutionScale: Float, // 0.8f to 1.5f
        jpegQuality: Int, // 40 to 85
        outputFile: File,
        onProgress: (current: Int, total: Int) -> Unit
    ): Boolean {
        val doc = PdfDocument()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null

        return try {
            pfd = context.contentResolver.openFileDescriptor(sourceUri, "r") ?: return false
            renderer = PdfRenderer(pfd)
            val totalPages = renderer.pageCount

            for (i in 0 until totalPages) {
                val page = renderer.openPage(i)
                val pw = page.width
                val ph = page.height

                val bmpW = (pw * resolutionScale).roundToInt().coerceAtLeast(100)
                val bmpH = (ph * resolutionScale).roundToInt().coerceAtLeast(100)

                val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                c.drawColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                page.close()

                // Re-encode through JPEG compression to reduce artifact weight
                val compressedStream = java.io.ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality, compressedStream)
                bmp.recycle()

                val compressedBytes = compressedStream.toByteArray()
                val compressedBmp = android.graphics.BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size)

                val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, i + 1).create()
                val docPage = doc.startPage(pageInfo)
                docPage.canvas.drawBitmap(compressedBmp, null, Rect(0, 0, pw, ph), null)
                doc.finishPage(docPage)
                compressedBmp.recycle()

                onProgress(i + 1, totalPages)
            }

            FileOutputStream(outputFile).use { out ->
                doc.writeTo(out)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            doc.close()
            try { renderer?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
    }
}

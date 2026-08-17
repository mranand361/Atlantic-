package com.example.model

import android.graphics.Bitmap
import android.net.Uri

sealed class Screen {
    object Home : Screen()
    data class Tool(val toolType: ToolType) : Screen()
    object SavedFiles : Screen()
}

enum class ToolType(
    val title: String,
    val subtitle: String,
    val category: String,
    val badge: String? = null
) {
    PDF_TEXT_EDIT("PDF Text Edit", "Add & edit text, watermarks & stamps on PDF", "PDF Tools", "Editor"),
    IMAGE_COMPRESSOR("Image Compressor", "Reduce image size with live quality preview", "Photo Tools", "Popular"),
    PDF_TO_JPG("PDF to JPG", "Convert PDF pages to high-res JPG/PNG images", "PDF Tools"),
    JPG_TO_PDF("JPG to PDF", "Combine multiple photos into a single PDF", "PDF Tools"),
    MERGE_PDF("Merge PDF", "Combine 2 or more PDF files in custom order", "PDF Tools"),
    SPLIT_PDF("Split PDF", "Extract pages, split by range or delete pages", "PDF Tools"),
    PDF_COMPRESSOR("PDF Compressor", "Reduce PDF document size for email & portals", "PDF Tools", "Optimizer"),
    PASSPORT_PHOTO("Passport Photo Maker", "Create official ID photos & multi-print sheets", "Photo Tools", "ID Photo")
}

data class TextAnnotation(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String = "Sample Text",
    val xRatio: Float = 0.5f,
    val yRatio: Float = 0.5f,
    val fontSizeSp: Float = 18f,
    val textColor: Long = 0xFF000000,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val rotation: Float = 0f,
    val hasBackground: Boolean = false,
    val bgColor: Long = 0x80FFFFFF,
    val opacity: Float = 1f
)

data class PassportPreset(
    val id: String,
    val country: String,
    val name: String,
    val widthMm: Float,
    val heightMm: Float,
    val widthInches: Float,
    val heightInches: Float,
    val standardPxWidth: Int = 600,
    val standardPxHeight: Int = 600,
    val flag: String = "🌐",
    val description: String = ""
)

object PassportPresets {
    val list = listOf(
        PassportPreset(
            id = "us_passport",
            country = "United States",
            name = "US Passport & Visa (2x2\")",
            widthMm = 51f,
            heightMm = 51f,
            widthInches = 2.0f,
            heightInches = 2.0f,
            standardPxWidth = 600,
            standardPxHeight = 600,
            flag = "🇺🇸",
            description = "Official US Passport, Visa, Green Card"
        ),
        PassportPreset(
            id = "india_passport",
            country = "India",
            name = "India Passport (3.5x4.5 cm)",
            widthMm = 35f,
            heightMm = 45f,
            widthInches = 1.38f,
            heightInches = 1.77f,
            standardPxWidth = 413,
            standardPxHeight = 531,
            flag = "🇮🇳",
            description = "Indian Passport, OCI, PAN Card, Visa"
        ),
        PassportPreset(
            id = "uk_passport",
            country = "United Kingdom",
            name = "UK Passport (35x45 mm)",
            widthMm = 35f,
            heightMm = 45f,
            widthInches = 1.38f,
            heightInches = 1.77f,
            standardPxWidth = 413,
            standardPxHeight = 531,
            flag = "🇬🇧",
            description = "UK Passport, Driving Licence, Visa"
        ),
        PassportPreset(
            id = "schengen_passport",
            country = "Schengen / EU",
            name = "Schengen Visa (35x45 mm)",
            widthMm = 35f,
            heightMm = 45f,
            widthInches = 1.38f,
            heightInches = 1.77f,
            standardPxWidth = 413,
            standardPxHeight = 531,
            flag = "🇪🇺",
            description = "EU & Schengen Member States Visa"
        ),
        PassportPreset(
            id = "canada_passport",
            country = "Canada",
            name = "Canada Passport (50x70 mm)",
            widthMm = 50f,
            heightMm = 70f,
            widthInches = 1.97f,
            heightInches = 2.76f,
            standardPxWidth = 590,
            standardPxHeight = 826,
            flag = "🇨🇦",
            description = "Canadian Passport, Visa, Permanent Residence"
        ),
        PassportPreset(
            id = "japan_passport",
            country = "Japan",
            name = "Japan Passport (35x45 mm)",
            widthMm = 35f,
            heightMm = 45f,
            widthInches = 1.38f,
            heightInches = 1.77f,
            standardPxWidth = 413,
            standardPxHeight = 531,
            flag = "🇯🇵",
            description = "Japan Passport, Resident Card"
        ),
        PassportPreset(
            id = "australia_passport",
            country = "Australia",
            name = "Australia Passport (35x45 mm)",
            widthMm = 35f,
            heightMm = 45f,
            widthInches = 1.38f,
            heightInches = 1.77f,
            standardPxWidth = 413,
            standardPxHeight = 531,
            flag = "🇦🇺",
            description = "Australian Passport, Driver Licence"
        ),
        PassportPreset(
            id = "china_passport",
            country = "China",
            name = "China Passport (33x48 mm)",
            widthMm = 33f,
            heightMm = 48f,
            widthInches = 1.30f,
            heightInches = 1.89f,
            standardPxWidth = 390,
            standardPxHeight = 567,
            flag = "🇨🇳",
            description = "Chinese Passport, Visa, ID"
        )
    )
}

data class ProcessedFileItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val filePath: String,
    val uri: Uri,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val toolSource: ToolType,
    val extraInfo: String = ""
)

data class PdfPageThumbnail(
    val pageIndex: Int,
    val bitmap: Bitmap,
    val width: Int,
    val height: Int,
    val isSelected: Boolean = true
)

data class CompressImageItem(
    val uri: Uri,
    val originalName: String,
    val originalSizeBytes: Long,
    val originalWidth: Int,
    val originalHeight: Int,
    val originalBitmap: Bitmap? = null,
    val compressedSizeBytes: Long = 0L,
    val compressedBitmap: Bitmap? = null,
    val compressedUri: Uri? = null,
    val isProcessing: Boolean = false
)

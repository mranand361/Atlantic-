package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CompressImageItem
import com.example.model.ToolType
import com.example.ui.components.AppTopBar
import com.example.ui.components.OperationProgressDialog
import com.example.ui.components.SuccessResultCard
import com.example.ui.components.ToolHeaderCard
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.Indigo60
import com.example.utils.FileUtils
import com.example.utils.ImageUtils
import com.example.utils.PdfUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun JpgToPdfScreen(
    onBack: () -> Unit,
    onFileProcessed: (String, File, String, ToolType, String) -> Unit,
    onShareFile: (File, String) -> Unit,
    onOpenFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var imageItems = remember { mutableStateListOf<CompressImageItem>() }
    var pageSize by remember { mutableStateOf("A4") } // A4, Letter, Fit
    var orientation by remember { mutableStateOf("Portrait") } // Portrait, Landscape, Auto
    var marginSetting by remember { mutableStateOf("Standard (20pt)") } // None, Compact (10pt), Standard (20pt), Wide (36pt)
    var fitMode by remember { mutableStateOf("Fit") } // Fit, Fill

    var isProcessing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableFloatStateOf(0f) }
    var savedPdfFile by remember { mutableStateOf<File?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                isProcessing = true
                uris.forEach { uri ->
                    val name = FileUtils.getFileName(context, uri)
                    val size = FileUtils.getFileSize(context, uri)
                    val bmp = ImageUtils.decodeUriToBitmap(context, uri, maxDimension = 600)
                    imageItems.add(
                        CompressImageItem(
                            uri = uri,
                            originalName = name,
                            originalSizeBytes = size,
                            originalWidth = bmp?.width ?: 0,
                            originalHeight = bmp?.height ?: 0,
                            originalBitmap = bmp
                        )
                    )
                }
                withContext(Dispatchers.Main) {
                    isProcessing = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "JPG to PDF Converter",
                subtitle = if (imageItems.isNotEmpty()) "${imageItems.size} photo(s) selected" else "Create single PDF document",
                showBack = true,
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ToolHeaderCard(
                title = "Convert JPG & Photos to PDF",
                description = "Reorder images, choose page size & margins, and compile multiple photos into a clean PDF document.",
                icon = Icons.Default.PictureAsPdf,
                accentColor = Indigo60
            )

            // Select photos button
            if (imageItems.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Indigo60.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = Indigo60,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Select Images for PDF",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Select receipts, scans, notes or photos",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = Indigo60),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_jpg_for_pdf_button")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Images")
                        }
                    }
                }
            } else {
                // Image Reorder List
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Arrange Pages (${imageItems.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add More", fontSize = 12.sp)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    imageItems.forEachIndexed { idx, item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (item.originalBitmap != null) {
                                    Image(
                                        bitmap = item.originalBitmap.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Page ${idx + 1}: ${item.originalName}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = FileUtils.formatFileSize(item.originalSizeBytes),
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }

                                Row {
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val prev = imageItems[idx - 1]
                                                imageItems[idx - 1] = item
                                                imageItems[idx] = prev
                                            }
                                        },
                                        enabled = idx > 0
                                    ) {
                                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (idx < imageItems.size - 1) {
                                                val next = imageItems[idx + 1]
                                                imageItems[idx + 1] = item
                                                imageItems[idx] = next
                                            }
                                        },
                                        enabled = idx < imageItems.size - 1
                                    ) {
                                        Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { imageItems.removeAt(idx) }) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Page Layout Settings
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(text = "Page Size", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("A4", "Letter", "Fit").forEach { size ->
                                FilterChip(
                                    selected = pageSize == size,
                                    onClick = { pageSize = size },
                                    label = { Text(if (size == "Fit") "Fit to Photo" else size) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(text = "Page Orientation", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Portrait", "Landscape", "Auto").forEach { ori ->
                                FilterChip(
                                    selected = orientation == ori,
                                    onClick = { orientation = ori },
                                    label = { Text(ori) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(text = "Margins", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("No Margin", "Compact (10pt)", "Standard (20pt)").forEach { m ->
                                FilterChip(
                                    selected = marginSetting == m,
                                    onClick = { marginSetting = m },
                                    label = { Text(m.substringBefore(" ("), fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Generate PDF Button
                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            val outputFile = FileUtils.createCacheFile(
                                context,
                                FileUtils.generateTimestampName("photos_document", "pdf")
                            )

                            val margin = when (marginSetting) {
                                "No Margin" -> 0f
                                "Compact (10pt)" -> 10f
                                else -> 20f
                            }

                            val success = PdfUtils.convertImagesToPdf(
                                context = context,
                                imageUris = imageItems.map { it.uri },
                                pageSize = pageSize,
                                orientation = orientation,
                                marginPt = margin,
                                fitMode = fitMode,
                                outputFile = outputFile,
                                onProgress = { cur, total ->
                                    progressVal = cur.toFloat() / total.toFloat()
                                }
                            )

                            withContext(Dispatchers.Main) {
                                isProcessing = false
                                if (success) {
                                    savedPdfFile = outputFile
                                    onFileProcessed(
                                        outputFile.name,
                                        outputFile,
                                        "application/pdf",
                                        ToolType.JPG_TO_PDF,
                                        "${imageItems.size} photos combined"
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("generate_pdf_from_jpg_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Indigo60)
                ) {
                    Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate PDF (${imageItems.size} Pages)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                progress = progressVal,
                title = "Creating PDF Document...",
                subtitle = "Aligning photos & encoding pages"
            )

            if (savedPdfFile != null) {
                val file = savedPdfFile!!
                SuccessResultCard(
                    title = "PDF Generated Successfully!",
                    details = "${file.name} (${FileUtils.formatFileSize(file.length())})",
                    onShare = { onShareFile(file, "application/pdf") },
                    onOpen = { onOpenFile(file, "application/pdf") }
                )
            }
        }
    }
}

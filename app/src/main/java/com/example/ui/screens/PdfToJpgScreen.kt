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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.PdfPageThumbnail
import com.example.model.ToolType
import com.example.ui.components.AppTopBar
import com.example.ui.components.OperationProgressDialog
import com.example.ui.components.SuccessResultCard
import com.example.ui.components.ToolHeaderCard
import com.example.ui.components.ValueSliderRow
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.PurpleLight
import com.example.utils.FileUtils
import com.example.utils.PdfUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PdfToJpgScreen(
    onBack: () -> Unit,
    onFileProcessed: (String, File, String, ToolType, String) -> Unit,
    onShareFile: (File, String) -> Unit,
    onOpenFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfName by remember { mutableStateOf("") }
    var pageThumbnails = remember { mutableStateListOf<PdfPageThumbnail>() }

    var qualityPreset by remember { mutableStateOf("High (300 DPI)") } // Web (72 DPI), Standard (150 DPI), High (300 DPI)
    var imageFormat by remember { mutableStateOf("JPG") } // JPG, PNG
    var jpgQuality by remember { mutableFloatStateOf(90f) }

    var isProcessing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableFloatStateOf(0f) }
    var convertedFiles = remember { mutableStateListOf<File>() }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPdfUri = uri
            pdfName = FileUtils.getFileName(context, uri)
            pageThumbnails.clear()
            convertedFiles.clear()

            scope.launch(Dispatchers.IO) {
                isProcessing = true
                val list = PdfUtils.renderAllPageThumbnails(context, uri, maxPages = 50, targetWidth = 360)
                withContext(Dispatchers.Main) {
                    pageThumbnails.addAll(list)
                    isProcessing = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "PDF to JPG / PNG Converter",
                subtitle = if (pdfName.isNotEmpty()) "$pdfName (${pageThumbnails.size} pages)" else "Extract high-resolution images",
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
                title = "Convert PDF to JPG / PNG",
                description = "Render every page or selected pages of your PDF document into crisp, high-resolution image files.",
                icon = Icons.Default.Transform,
                accentColor = PurpleAccent
            )

            if (selectedPdfUri == null) {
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
                                .background(PurpleAccent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = PurpleAccent,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Select PDF Document",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Choose a PDF to extract pages as images",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { pdfPickerLauncher.launch("application/pdf") },
                            colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_pdf_for_jpg_button")
                        ) {
                            Icon(imageVector = Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose PDF File")
                        }
                    }
                }
            } else {
                // Settings Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Export Settings",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )

                        Text(text = "Resolution & DPI", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        val presets = listOf("Standard (150 DPI)", "High (300 DPI)", "Web (72 DPI)")
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            presets.forEach { preset ->
                                FilterChip(
                                    selected = qualityPreset == preset,
                                    onClick = { qualityPreset = preset },
                                    label = { Text(preset.substringBefore(" ("), fontSize = 12.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(text = "Output Image Format", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("JPG", "PNG").forEach { fmt ->
                                FilterChip(
                                    selected = imageFormat == fmt,
                                    onClick = { imageFormat = fmt },
                                    label = { Text(fmt) }
                                )
                            }
                        }

                        if (imageFormat == "JPG") {
                            ValueSliderRow(
                                title = "JPG Quality",
                                value = jpgQuality,
                                valueRange = 40f..100f,
                                displayValue = "${jpgQuality.roundToInt()}%",
                                onValueChange = { jpgQuality = it }
                            )
                        }
                    }
                }

                // Page Selection Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val selectedCount = pageThumbnails.count { it.isSelected }
                    Text(
                        text = "Pages to Convert ($selectedCount of ${pageThumbnails.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Row {
                        OutlinedButton(
                            onClick = {
                                val allSelected = pageThumbnails.all { it.isSelected }
                                for (i in pageThumbnails.indices) {
                                    pageThumbnails[i] = pageThumbnails[i].copy(isSelected = !allSelected)
                                }
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (pageThumbnails.all { it.isSelected }) "Deselect All" else "Select All", fontSize = 11.sp)
                        }
                    }
                }

                // Page Grid
                val chunkedPages = pageThumbnails.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunkedPages.forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { item ->
                                val idx = pageThumbnails.indexOf(item)
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.75f)
                                        .clickable {
                                            pageThumbnails[idx] = item.copy(isSelected = !item.isSelected)
                                        }
                                        .border(
                                            if (item.isSelected) 2.5.dp else 1.dp,
                                            if (item.isSelected) PurpleAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Image(
                                            bitmap = item.bitmap.asImageBitmap(),
                                            contentDescription = "Page ${item.pageIndex + 1}",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color.Black.copy(alpha = 0.6f)
                                        ) {
                                            Text(
                                                text = "P.${item.pageIndex + 1}",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (item.isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = PurpleAccent,
                                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowItems.size < 3) {
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Convert Button
                val selectedIndices = pageThumbnails.filter { it.isSelected }.map { it.pageIndex }
                Button(
                    onClick = {
                        val uri = selectedPdfUri ?: return@Button
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            convertedFiles.clear()

                            val scale = when (qualityPreset) {
                                "High (300 DPI)" -> 3.0f
                                "Web (72 DPI)" -> 1.0f
                                else -> 2.0f
                            }

                            val files = PdfUtils.convertPdfToJpgList(
                                context = context,
                                pdfUri = uri,
                                pageIndices = selectedIndices,
                                quality = jpgQuality.roundToInt(),
                                dpiScale = scale,
                                isPng = imageFormat == "PNG",
                                onProgress = { cur, total ->
                                    progressVal = cur.toFloat() / total.toFloat()
                                }
                            )

                            withContext(Dispatchers.Main) {
                                convertedFiles.addAll(files)
                                isProcessing = false
                                if (files.isNotEmpty()) {
                                    onFileProcessed(
                                        files.first().name,
                                        files.first(),
                                        if (imageFormat == "PNG") "image/png" else "image/jpeg",
                                        ToolType.PDF_TO_JPG,
                                        "${files.size} page images extracted"
                                    )
                                }
                            }
                        }
                    },
                    enabled = selectedIndices.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("convert_pdf_to_jpg_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent)
                ) {
                    Icon(imageVector = Icons.Default.Transform, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Convert ${selectedIndices.size} Pages to $imageFormat", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                progress = progressVal,
                title = "Converting PDF Pages...",
                subtitle = "Rendering high-resolution images"
            )

            if (convertedFiles.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PurpleLight.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Conversion Successful! (${convertedFiles.size} images created)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = PurpleAccent)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onShareFile(convertedFiles.first(), if (imageFormat == "PNG") "image/png" else "image/jpeg") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent)
                            ) {
                                Text("Share First Image")
                            }
                            OutlinedButton(
                                onClick = { onOpenFile(convertedFiles.first(), if (imageFormat == "PNG") "image/png" else "image/jpeg") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Open Image")
                            }
                        }
                    }
                }
            }
        }
    }
}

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyLight
import com.example.utils.FileUtils
import com.example.utils.PdfUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SplitPdfScreen(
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

    var splitMode by remember { mutableIntStateOf(0) } // 0 = Extract Selected, 1 = Range input, 2 = Delete Selected
    var rangeTextInput by remember { mutableStateOf("1-3") }

    var isProcessing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableFloatStateOf(0f) }
    var savedSplitFile by remember { mutableStateOf<File?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPdfUri = uri
            pdfName = FileUtils.getFileName(context, uri)
            pageThumbnails.clear()
            savedSplitFile = null

            scope.launch(Dispatchers.IO) {
                isProcessing = true
                val list = PdfUtils.renderAllPageThumbnails(context, uri, maxPages = 60, targetWidth = 360)
                withContext(Dispatchers.Main) {
                    pageThumbnails.addAll(list)
                    isProcessing = false
                }
            }
        }
    }

    fun parseRangeString(input: String, total: Int): List<Int> {
        val result = mutableSetOf<Int>()
        val parts = input.split(",")
        for (p in parts) {
            val trimmed = p.trim()
            if (trimmed.contains("-")) {
                val bounds = trimmed.split("-")
                val start = (bounds.getOrNull(0)?.trim()?.toIntOrNull() ?: 1) - 1
                val end = (bounds.getOrNull(1)?.trim()?.toIntOrNull() ?: total) - 1
                for (i in start.coerceAtLeast(0)..end.coerceAtMost(total - 1)) {
                    result.add(i)
                }
            } else {
                val single = trimmed.toIntOrNull()
                if (single != null && single in 1..total) {
                    result.add(single - 1)
                }
            }
        }
        return result.sorted()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Split PDF & Extract Pages",
                subtitle = if (pdfName.isNotEmpty()) "$pdfName (${pageThumbnails.size} pages)" else "Extract, split or remove pages",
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
                title = "Split & Extract PDF Pages",
                description = "Extract individual pages, split by page ranges, or remove unwanted pages to create a custom PDF.",
                icon = Icons.Default.CallSplit,
                accentColor = SkyBlue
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
                                .background(SkyBlue.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallSplit,
                                contentDescription = null,
                                tint = SkyBlue,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Select PDF Document",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Choose a PDF to split or extract pages from",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { pdfPickerLauncher.launch("application/pdf") },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_pdf_for_split_button")
                        ) {
                            Icon(imageVector = Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose PDF File")
                        }
                    }
                }
            } else {
                TabRow(
                    selectedTabIndex = splitMode,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = splitMode == 0,
                        onClick = { splitMode = 0 },
                        text = { Text("Extract Selected", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = splitMode == 1,
                        onClick = { splitMode = 1 },
                        text = { Text("By Range", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = splitMode == 2,
                        onClick = { splitMode = 2 },
                        text = { Text("Delete Pages", fontWeight = FontWeight.Bold) }
                    )
                }

                if (splitMode == 1) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Enter Page Range",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            OutlinedTextField(
                                value = rangeTextInput,
                                onValueChange = { rangeTextInput = it },
                                label = { Text("e.g. 1-3, 5, 7-10") },
                                modifier = Modifier.fillMaxWidth().testTag("split_range_input"),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                // Page Grid
                val selectedCount = pageThumbnails.count { it.isSelected }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (splitMode == 2) "Tap pages to DELETE (${pageThumbnails.size - selectedCount} selected for removal)"
                               else "Tap pages to EXTRACT ($selectedCount of ${pageThumbnails.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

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
                                            if (item.isSelected) SkyBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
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
                                                tint = SkyBlue,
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

                // Split Action Button
                Button(
                    onClick = {
                        val uri = selectedPdfUri ?: return@Button
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            val targetPages = when (splitMode) {
                                1 -> parseRangeString(rangeTextInput, pageThumbnails.size)
                                2 -> pageThumbnails.filter { it.isSelected }.map { it.pageIndex } // remaining kept
                                else -> pageThumbnails.filter { it.isSelected }.map { it.pageIndex }
                            }

                            val outputFile = FileUtils.createCacheFile(
                                context,
                                FileUtils.generateTimestampName("split_document", "pdf")
                            )

                            val success = PdfUtils.splitPdf(
                                context = context,
                                sourceUri = uri,
                                pageIndices = targetPages,
                                outputFile = outputFile,
                                onProgress = { cur, total ->
                                    progressVal = cur.toFloat() / total.toFloat()
                                }
                            )

                            withContext(Dispatchers.Main) {
                                isProcessing = false
                                if (success) {
                                    savedSplitFile = outputFile
                                    onFileProcessed(
                                        outputFile.name,
                                        outputFile,
                                        "application/pdf",
                                        ToolType.SPLIT_PDF,
                                        "${targetPages.size} pages extracted"
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("split_pdf_action_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlue)
                ) {
                    Icon(imageVector = Icons.Default.CallSplit, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Split & Create New PDF", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                progress = progressVal,
                title = "Splitting PDF Document...",
                subtitle = "Extracting selected pages"
            )

            if (savedSplitFile != null) {
                val file = savedSplitFile!!
                SuccessResultCard(
                    title = "PDF Split Successfully!",
                    details = "${file.name} (${FileUtils.formatFileSize(file.length())})",
                    onShare = { onShareFile(file, "application/pdf") },
                    onOpen = { onOpenFile(file, "application/pdf") }
                )
            }
        }
    }
}

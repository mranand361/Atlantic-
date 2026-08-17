package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ToolType
import com.example.ui.components.AppTopBar
import com.example.ui.components.OperationProgressDialog
import com.example.ui.components.SuccessResultCard
import com.example.ui.components.ToolHeaderCard
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberOrange
import com.example.utils.FileUtils
import com.example.utils.PdfUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PdfMergeItem(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val pageCount: Int
)

@Composable
fun MergePdfScreen(
    onBack: () -> Unit,
    onFileProcessed: (String, File, String, ToolType, String) -> Unit,
    onShareFile: (File, String) -> Unit,
    onOpenFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pdfList = remember { mutableStateListOf<PdfMergeItem>() }
    var isProcessing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableFloatStateOf(0f) }
    var mergedFile by remember { mutableStateOf<File?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            scope.launch(Dispatchers.IO) {
                isProcessing = true
                uris.forEach { uri ->
                    val name = FileUtils.getFileName(context, uri)
                    val size = FileUtils.getFileSize(context, uri)
                    val pages = PdfUtils.getPageCount(context, uri)
                    pdfList.add(
                        PdfMergeItem(
                            uri = uri,
                            name = name,
                            sizeBytes = size,
                            pageCount = pages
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
                title = "Merge PDF Files",
                subtitle = if (pdfList.isNotEmpty()) "${pdfList.size} PDF files loaded" else "Combine multiple documents into one",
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
                title = "Merge Multiple PDFs",
                description = "Select 2 or more PDF documents, reorder their sequence, and merge them seamlessly into a single consolidated file.",
                icon = Icons.Default.CallMerge,
                accentColor = AmberOrange
            )

            if (pdfList.isEmpty()) {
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
                                .background(AmberOrange.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallMerge,
                                contentDescription = null,
                                tint = AmberOrange,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Select PDF Files to Merge",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Pick 2 or more PDF files from your device",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { pdfPickerLauncher.launch("application/pdf") },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberOrange),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_pdfs_to_merge_button")
                        ) {
                            Icon(imageVector = Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Select PDF Files")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalPages = pdfList.sumOf { it.pageCount }
                    Text(
                        text = "PDF Sequence (${pdfList.size} files, $totalPages pages)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    OutlinedButton(
                        onClick = { pdfPickerLauncher.launch("application/pdf") },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add PDF", fontSize = 12.sp)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pdfList.forEachIndexed { idx, item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(AmberOrange.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontWeight = FontWeight.Bold,
                                        color = AmberOrange
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${item.pageCount} pages • ${FileUtils.formatFileSize(item.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }

                                Row {
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val prev = pdfList[idx - 1]
                                                pdfList[idx - 1] = item
                                                pdfList[idx] = prev
                                            }
                                        },
                                        enabled = idx > 0
                                    ) {
                                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (idx < pdfList.size - 1) {
                                                val next = pdfList[idx + 1]
                                                pdfList[idx + 1] = item
                                                pdfList[idx] = next
                                            }
                                        },
                                        enabled = idx < pdfList.size - 1
                                    ) {
                                        Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pdfList.removeAt(idx) }) {
                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            val outputFile = FileUtils.createCacheFile(
                                context,
                                FileUtils.generateTimestampName("merged_document", "pdf")
                            )

                            val success = PdfUtils.mergePdfFiles(
                                context = context,
                                pdfUris = pdfList.map { it.uri },
                                outputFile = outputFile,
                                onProgress = { cur, total ->
                                    progressVal = cur.toFloat() / total.toFloat()
                                }
                            )

                            withContext(Dispatchers.Main) {
                                isProcessing = false
                                if (success) {
                                    mergedFile = outputFile
                                    onFileProcessed(
                                        outputFile.name,
                                        outputFile,
                                        "application/pdf",
                                        ToolType.MERGE_PDF,
                                        "${pdfList.size} PDFs merged into 1"
                                    )
                                }
                            }
                        }
                    },
                    enabled = pdfList.size >= 2,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("merge_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberOrange)
                ) {
                    Icon(imageVector = Icons.Default.CallMerge, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Merge All ${pdfList.size} PDFs", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                progress = progressVal,
                title = "Merging PDF Files...",
                subtitle = "Concatenating document pages"
            )

            if (mergedFile != null) {
                val file = mergedFile!!
                SuccessResultCard(
                    title = "PDFs Merged Successfully!",
                    details = "${file.name} (${FileUtils.formatFileSize(file.length())})",
                    onShare = { onShareFile(file, "application/pdf") },
                    onOpen = { onOpenFile(file, "application/pdf") }
                )
            }
        }
    }
}

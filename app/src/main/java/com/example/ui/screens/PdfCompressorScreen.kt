package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.ui.components.ValueSliderRow
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldLight
import com.example.utils.FileUtils
import com.example.utils.PdfUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

data class CompressionPreset(
    val title: String,
    val description: String,
    val scale: Float,
    val quality: Int,
    val estSavings: String,
    val color: Color
)

@Composable
fun PdfCompressorScreen(
    onBack: () -> Unit,
    onFileProcessed: (String, File, String, ToolType, String) -> Unit,
    onShareFile: (File, String) -> Unit,
    onOpenFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfName by remember { mutableStateOf("") }
    var originalSizeBytes by remember { mutableLongStateOf(0L) }
    var totalPages by remember { mutableIntStateOf(0) }

    var selectedPresetIndex by remember { mutableIntStateOf(1) } // default Recommended

    var customDpiScale by remember { mutableFloatStateOf(1.2f) }
    var customQuality by remember { mutableFloatStateOf(70f) }

    var isProcessing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableFloatStateOf(0f) }
    var compressedOutputFile by remember { mutableStateOf<File?>(null) }

    val presets = listOf(
        CompressionPreset(
            title = "Extreme Compression",
            description = "Maximum size reduction for email & portals (< 200KB)",
            scale = 0.85f,
            quality = 50,
            estSavings = "-70% to -85%",
            color = Color(0xFFDC2626)
        ),
        CompressionPreset(
            title = "Recommended Compression",
            description = "Great balance of crisp text and small file size",
            scale = 1.3f,
            quality = 72,
            estSavings = "-50% to -70%",
            color = EmeraldGreen
        ),
        CompressionPreset(
            title = "High Quality",
            description = "Preserves high sharpness with mild compression",
            scale = 1.8f,
            quality = 85,
            estSavings = "-25% to -40%",
            color = Color(0xFF4338CA)
        )
    )

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPdfUri = uri
            pdfName = FileUtils.getFileName(context, uri)
            originalSizeBytes = FileUtils.getFileSize(context, uri)
            compressedOutputFile = null

            scope.launch(Dispatchers.IO) {
                totalPages = PdfUtils.getPageCount(context, uri)
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "PDF Compressor",
                subtitle = if (pdfName.isNotEmpty()) "$pdfName (${FileUtils.formatFileSize(originalSizeBytes)})" else "Reduce PDF document file size",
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
                title = "Compress PDF Document",
                description = "Shrink oversized PDFs without noticeable loss of readability so you can easily upload to government portals and email attachments.",
                icon = Icons.Default.Speed,
                accentColor = Color(0xFFEA580C)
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
                                .background(Color(0xFFEA580C).copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = Color(0xFFEA580C),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Select PDF to Compress",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Optimizes all pages & embedded images",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { pdfPickerLauncher.launch("application/pdf") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_pdf_to_compress_button")
                        ) {
                            Icon(imageVector = Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose PDF File")
                        }
                    }
                }
            } else {
                // PDF Details
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pdfName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                            Text(
                                text = "Original Size: ${FileUtils.formatFileSize(originalSizeBytes)} • $totalPages pages",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch("application/pdf") },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Change", fontSize = 12.sp)
                        }
                    }
                }

                // Presets
                Text(
                    text = "Compression Presets",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )

                presets.forEachIndexed { index, preset ->
                    val isSelected = selectedPresetIndex == index
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPresetIndex = index }
                            .border(
                                if (isSelected) 2.5.dp else 1.dp,
                                if (isSelected) preset.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(16.dp)
                            ),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) preset.color.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = preset.color.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = preset.estSavings,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(color = preset.color, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }
                }

                // Compress Action Button
                Button(
                    onClick = {
                        val uri = selectedPdfUri ?: return@Button
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            val preset = presets[selectedPresetIndex]
                            val outputFile = FileUtils.createCacheFile(
                                context,
                                FileUtils.generateTimestampName("compressed_document", "pdf")
                            )

                            val success = PdfUtils.compressPdf(
                                context = context,
                                sourceUri = uri,
                                resolutionScale = preset.scale,
                                jpegQuality = preset.quality,
                                outputFile = outputFile,
                                onProgress = { cur, total ->
                                    progressVal = cur.toFloat() / total.toFloat()
                                }
                            )

                            withContext(Dispatchers.Main) {
                                isProcessing = false
                                if (success) {
                                    compressedOutputFile = outputFile
                                    val savings = ((1f - (outputFile.length().toFloat() / originalSizeBytes.toFloat())) * 100).roundToInt()
                                    onFileProcessed(
                                        outputFile.name,
                                        outputFile,
                                        "application/pdf",
                                        ToolType.PDF_COMPRESSOR,
                                        "Saved ${FileUtils.formatFileSize(originalSizeBytes)} -> ${FileUtils.formatFileSize(outputFile.length())} (-$savings%)"
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("compress_pdf_action_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C))
                ) {
                    Icon(imageVector = Icons.Default.Speed, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compress PDF Now", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                progress = progressVal,
                title = "Compressing PDF Document...",
                subtitle = "Optimizing page raster & re-encoding streams"
            )

            if (compressedOutputFile != null) {
                val file = compressedOutputFile!!
                val reduction = ((1f - (file.length().toFloat() / originalSizeBytes.toFloat())) * 100).roundToInt().coerceAtLeast(0)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldLight.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Compression Successful!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldGreen)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = EmeraldGreen
                            ) {
                                Text(
                                    text = "-$reduction% REDUCTION",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Original: ${FileUtils.formatFileSize(originalSizeBytes)}  ➔  Compressed: ${FileUtils.formatFileSize(file.length())}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                SuccessResultCard(
                    title = "Saved Compressed PDF",
                    details = "${file.name} (${FileUtils.formatFileSize(file.length())})",
                    onShare = { onShareFile(file, "application/pdf") },
                    onOpen = { onOpenFile(file, "application/pdf") }
                )
            }
        }
    }
}

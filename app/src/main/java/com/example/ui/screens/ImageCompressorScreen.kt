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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.CompressImageItem
import com.example.model.ToolType
import com.example.ui.components.AppTopBar
import com.example.ui.components.OperationProgressDialog
import com.example.ui.components.SuccessResultCard
import com.example.ui.components.ToolHeaderCard
import com.example.ui.components.ValueSliderRow
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.Indigo60
import com.example.ui.theme.SkyBlue
import com.example.utils.FileUtils
import com.example.utils.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun ImageCompressorScreen(
    onBack: () -> Unit,
    onFileProcessed: (String, File, String, ToolType, String) -> Unit,
    onShareFile: (File, String) -> Unit,
    onOpenFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedImages = remember { mutableStateListOf<CompressImageItem>() }
    var selectedIndex by remember { mutableIntStateOf(0) }

    var compressionMode by remember { mutableIntStateOf(0) } // 0 = Target Size, 1 = Manual Sliders
    var targetKbPreset by remember { mutableStateOf("200") }
    var customKbInput by remember { mutableStateOf("150") }

    var qualityPercent by remember { mutableFloatStateOf(70f) }
    var resolutionPercent by remember { mutableFloatStateOf(75f) }
    var outputFormat by remember { mutableStateOf("JPEG") } // JPEG, WEBP, PNG

    var isProcessing by remember { mutableStateOf(false) }
    var progressVal by remember { mutableFloatStateOf(0f) }
    var lastSavedFile by remember { mutableStateOf<File?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            selectedImages.clear()
            lastSavedFile = null
            selectedIndex = 0

            scope.launch(Dispatchers.IO) {
                isProcessing = true
                uris.forEach { uri ->
                    val name = FileUtils.getFileName(context, uri)
                    val size = FileUtils.getFileSize(context, uri)
                    val bmp = ImageUtils.decodeUriToBitmap(context, uri, maxDimension = 1200)
                    selectedImages.add(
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
                title = "Image Compressor",
                subtitle = if (selectedImages.isNotEmpty()) "${selectedImages.size} image(s) selected" else "Smart size reduction without visible loss",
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
                title = "Smart Image Compressor",
                description = "Reduce image file size by up to 90% with target KB controls or custom quality & scale sliders.",
                icon = Icons.Default.Compress,
                accentColor = EmeraldGreen
            )

            // Select Image Section
            if (selectedImages.isEmpty()) {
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
                                .background(EmeraldGreen.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = EmeraldGreen,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Select Photo(s) to Compress",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Batch selection supported (JPG, PNG, WEBP)",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_images_button")
                        ) {
                            Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Images from Gallery")
                        }
                    }
                }
            } else {
                // Multi-image selection thumbnails carousel
                if (selectedImages.size > 1) {
                    Text(
                        text = "Selected Images (${selectedImages.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedImages.indices.toList()) { idx ->
                            val item = selectedImages[idx]
                            val isSelected = selectedIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        if (isSelected) 2.5.dp else 1.dp,
                                        if (isSelected) EmeraldGreen else Color.Transparent,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedIndex = idx }
                            ) {
                                if (item.originalBitmap != null) {
                                    Image(
                                        bitmap = item.originalBitmap.asImageBitmap(),
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Image Details Card
                val activeItem = selectedImages.getOrNull(selectedIndex)
                if (activeItem != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeItem.originalName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${activeItem.originalWidth} x ${activeItem.originalHeight} px • ${FileUtils.formatFileSize(activeItem.originalSizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }
                                OutlinedButton(
                                    onClick = { imagePickerLauncher.launch("image/*") },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Change", fontSize = 12.sp)
                                }
                            }

                            if (activeItem.originalBitmap != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = (activeItem.compressedBitmap ?: activeItem.originalBitmap).asImageBitmap(),
                                        contentDescription = "Image preview",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // Compression Mode Selector Tabs
                TabRow(
                    selectedTabIndex = compressionMode,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = compressionMode == 0,
                        onClick = { compressionMode = 0 },
                        text = { Text("Target File Size", fontWeight = FontWeight.Bold) }
                    )
                    Tab(
                        selected = compressionMode == 1,
                        onClick = { compressionMode = 1 },
                        text = { Text("Custom Sliders", fontWeight = FontWeight.Bold) }
                    )
                }

                // Controls based on Mode
                if (compressionMode == 0) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Choose Target File Size",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "The compression engine will automatically hit this exact file size.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )

                            val presets = listOf("50", "100", "200", "500", "1000")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { kb ->
                                    val isSelected = targetKbPreset == kb
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { targetKbPreset = kb },
                                        label = { Text(if (kb == "1000") "1 MB" else "$kb KB", fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldGreen,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = customKbInput,
                                    onValueChange = {
                                        customKbInput = it.filter { char -> char.isDigit() }
                                        targetKbPreset = "custom"
                                    },
                                    label = { Text("Custom Target (KB)") },
                                    modifier = Modifier.weight(1f).testTag("custom_target_kb_input"),
                                    shape = RoundedCornerShape(10.dp),
                                    singleLine = true
                                )
                                FilterChip(
                                    selected = targetKbPreset == "custom",
                                    onClick = { targetKbPreset = "custom" },
                                    label = { Text("Use Custom") }
                                )
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            ValueSliderRow(
                                title = "Compression Quality",
                                value = qualityPercent,
                                valueRange = 5f..100f,
                                displayValue = "${qualityPercent.roundToInt()}%",
                                onValueChange = { qualityPercent = it }
                            )

                            ValueSliderRow(
                                title = "Resolution Scale",
                                value = resolutionPercent,
                                valueRange = 10f..100f,
                                displayValue = "${resolutionPercent.roundToInt()}%",
                                onValueChange = { resolutionPercent = it }
                            )

                            Text(text = "Output Format", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("JPEG", "WEBP", "PNG").forEach { fmt ->
                                    FilterChip(
                                        selected = outputFormat == fmt,
                                        onClick = { outputFormat = fmt },
                                        label = { Text(fmt) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Compress Button
                Button(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            val compressFormat = when (outputFormat) {
                                "PNG" -> Bitmap.CompressFormat.PNG
                                "WEBP" -> Bitmap.CompressFormat.WEBP
                                else -> Bitmap.CompressFormat.JPEG
                            }
                            val ext = when (outputFormat) {
                                "PNG" -> "png"
                                "WEBP" -> "webp"
                                else -> "jpg"
                            }

                            val total = selectedImages.size
                            for ((idx, item) in selectedImages.withIndex()) {
                                val outputFile = FileUtils.createCacheFile(
                                    context,
                                    FileUtils.generateTimestampName("compressed_${item.originalName.substringBeforeLast('.')}", ext)
                                )

                                val targetKb = if (targetKbPreset == "custom") {
                                    customKbInput.toLongOrNull() ?: 200L
                                } else {
                                    targetKbPreset.toLongOrNull() ?: 200L
                                }

                                val finalSize = if (compressionMode == 0) {
                                    ImageUtils.compressToTargetKb(
                                        context = context,
                                        sourceUri = item.uri,
                                        targetKb = targetKb,
                                        format = compressFormat,
                                        outputFile = outputFile
                                    )
                                } else {
                                    ImageUtils.compressImage(
                                        context = context,
                                        sourceUri = item.uri,
                                        quality = qualityPercent.roundToInt(),
                                        scalePercent = resolutionPercent.roundToInt(),
                                        format = compressFormat,
                                        outputFile = outputFile
                                    )
                                }

                                val compressedBmp = ImageUtils.decodeUriToBitmap(context, Uri.fromFile(outputFile), 1200)
                                selectedImages[idx] = item.copy(
                                    compressedSizeBytes = finalSize,
                                    compressedBitmap = compressedBmp
                                )

                                lastSavedFile = outputFile
                                progressVal = (idx + 1).toFloat() / total.toFloat()

                                onFileProcessed(
                                    outputFile.name,
                                    outputFile,
                                    "image/$ext",
                                    ToolType.IMAGE_COMPRESSOR,
                                    "Saved ${FileUtils.formatFileSize(item.originalSizeBytes)} -> ${FileUtils.formatFileSize(finalSize)}"
                                )
                            }

                            withContext(Dispatchers.Main) {
                                isProcessing = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("compress_images_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Icon(imageVector = Icons.Default.Compress, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedImages.size > 1) "Compress All ${selectedImages.size} Images" else "Compress Image Now",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                progress = progressVal,
                title = "Compressing Images...",
                subtitle = "Applying loss-less & visual optimization"
            )

            // Result Card
            val active = selectedImages.getOrNull(selectedIndex)
            if (active != null && active.compressedSizeBytes > 0 && lastSavedFile != null) {
                val reduction = ((1f - (active.compressedSizeBytes.toFloat() / active.originalSizeBytes.toFloat())) * 100).roundToInt().coerceAtLeast(0)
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
                                text = "Compression Completed!",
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Original: ${FileUtils.formatFileSize(active.originalSizeBytes)}  ➔  Compressed: ${FileUtils.formatFileSize(active.compressedSizeBytes)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                SuccessResultCard(
                    title = "Saved to Device",
                    details = "${lastSavedFile!!.name} (${FileUtils.formatFileSize(lastSavedFile!!.length())})",
                    onShare = { onShareFile(lastSavedFile!!, "image/jpeg") },
                    onOpen = { onOpenFile(lastSavedFile!!, "image/jpeg") }
                )
            }
        }
    }
}

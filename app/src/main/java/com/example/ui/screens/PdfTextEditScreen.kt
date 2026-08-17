package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ProcessedFileItem
import com.example.model.TextAnnotation
import com.example.model.ToolType
import com.example.ui.components.AppTopBar
import com.example.ui.components.OperationProgressDialog
import com.example.ui.components.SuccessResultCard
import com.example.ui.components.ToolHeaderCard
import com.example.ui.components.ValueSliderRow
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.Indigo60
import com.example.ui.theme.PdfRed
import com.example.utils.FileUtils
import com.example.utils.PdfUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PdfTextEditScreen(
    onBack: () -> Unit,
    onFileProcessed: (String, File, String, ToolType, String) -> Unit,
    onShareFile: (File, String) -> Unit,
    onOpenFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfName by remember { mutableStateOf("") }
    var totalPages by remember { mutableIntStateOf(0) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var currentPageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Map of pageIndex -> List<TextAnnotation>
    val annotationsByPage = remember { mutableStateMapOf<Int, MutableList<TextAnnotation>>() }
    var selectedAnnotationId by remember { mutableStateOf<String?>(null) }

    // Current editing controls
    var editTextValue by remember { mutableStateOf("APPROVED") }
    var editFontSize by remember { mutableFloatStateOf(18f) }
    var editColor by remember { mutableStateOf(Color.Red) }
    var isBold by remember { mutableStateOf(true) }
    var isItalic by remember { mutableStateOf(false) }
    var hasBackground by remember { mutableStateOf(true) }
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var opacityValue by remember { mutableFloatStateOf(1.0f) }

    var isProcessing by remember { mutableStateOf(false) }
    var progressText by remember { mutableStateOf("") }
    var savedOutputFile by remember { mutableStateOf<File?>(null) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPdfUri = uri
            pdfName = FileUtils.getFileName(context, uri)
            savedOutputFile = null
            annotationsByPage.clear()
            selectedAnnotationId = null
            currentPageIndex = 0

            scope.launch(Dispatchers.IO) {
                isProcessing = true
                progressText = "Loading PDF pages..."
                totalPages = PdfUtils.getPageCount(context, uri)
                val bmp = PdfUtils.renderSinglePageBitmap(context, uri, 0, scale = 2.0f)
                withContext(Dispatchers.Main) {
                    currentPageBitmap = bmp
                    isProcessing = false
                }
            }
        }
    }

    // Load page bitmap when currentPageIndex changes
    fun loadPage(index: Int) {
        val uri = selectedPdfUri ?: return
        currentPageIndex = index.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        scope.launch(Dispatchers.IO) {
            val bmp = PdfUtils.renderSinglePageBitmap(context, uri, currentPageIndex, scale = 2.0f)
            withContext(Dispatchers.Main) {
                currentPageBitmap = bmp
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "PDF Text Edit & Stamps",
                subtitle = if (pdfName.isNotEmpty()) "$pdfName • Page ${currentPageIndex + 1}/$totalPages" else "Add text, stamps & watermarks",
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
                title = "Add & Edit Text on PDF",
                description = "Overlay custom text, stamps, signatures, or page watermarks directly onto your PDF pages.",
                icon = Icons.Default.Edit,
                accentColor = PdfRed
            )

            // Select PDF Button or Switch file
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
                                .background(PdfRed.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                tint = PdfRed,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Select a PDF to Edit",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Supports multi-page documents",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { pdfPickerLauncher.launch("application/pdf") },
                            colors = ButtonDefaults.buttonColors(containerColor = PdfRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_pdf_button")
                        ) {
                            Icon(imageVector = Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose PDF File")
                        }
                    }
                }
            } else {
                // PDF Viewer & Interactive Annotation Canvas
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Page navigation header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { loadPage(currentPageIndex - 1) },
                                    enabled = currentPageIndex > 0
                                ) {
                                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Prev Page")
                                }
                                Text(
                                    text = "Page ${currentPageIndex + 1} of $totalPages",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                IconButton(
                                    onClick = { loadPage(currentPageIndex + 1) },
                                    enabled = currentPageIndex < totalPages - 1
                                ) {
                                    Icon(imageVector = Icons.Default.ArrowForward, contentDescription = "Next Page")
                                }
                            }

                            OutlinedButton(
                                onClick = { pdfPickerLauncher.launch("application/pdf") },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Change PDF", fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Interactive Canvas Area
                        val currentList = annotationsByPage[currentPageIndex] ?: mutableListOf()
                        val bmp = currentPageBitmap

                        if (bmp != null) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            ) {
                                val boxWidth = maxWidth
                                val boxHeight = maxHeight

                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "PDF Page Preview",
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Render and handle Draggable Text Annotations
                                currentList.forEach { ann ->
                                    val isSelected = ann.id == selectedAnnotationId
                                    var offsetX by remember(ann.id) { mutableFloatStateOf(ann.xRatio) }
                                    var offsetY by remember(ann.id) { mutableFloatStateOf(ann.yRatio) }

                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    (offsetX * boxWidth.toPx()).roundToInt(),
                                                    (offsetY * boxHeight.toPx()).roundToInt()
                                                )
                                            }
                                            .rotate(ann.rotation)
                                            .pointerInput(ann.id) {
                                                detectDragGestures { change, dragAmount ->
                                                    change.consume()
                                                    val newX = (offsetX + (dragAmount.x / boxWidth.toPx())).coerceIn(0f, 0.95f)
                                                    val newY = (offsetY + (dragAmount.y / boxHeight.toPx())).coerceIn(0f, 0.95f)
                                                    offsetX = newX
                                                    offsetY = newY
                                                    // update model
                                                    val idx = currentList.indexOfFirst { it.id == ann.id }
                                                    if (idx != -1) {
                                                        currentList[idx] = ann.copy(xRatio = newX, yRatio = newY)
                                                        annotationsByPage[currentPageIndex] = currentList
                                                    }
                                                }
                                            }
                                            .background(
                                                if (ann.hasBackground) Color(ann.bgColor.toInt())
                                                else if (isSelected) Color(0x334338CA)
                                                else Color.Transparent,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .border(
                                                if (isSelected) 1.5.dp else 0.dp,
                                                if (isSelected) Indigo60 else Color.Transparent,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = ann.text,
                                            fontSize = (ann.fontSizeSp * (boxWidth.value / 360f)).sp,
                                            fontWeight = if (ann.isBold) FontWeight.Bold else FontWeight.Normal,
                                            fontStyle = if (ann.isItalic) FontStyle.Italic else FontStyle.Normal,
                                            color = Color(ann.textColor.toInt()).copy(alpha = ann.opacity)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "💡 Tip: Drag text overlay to position it on the document.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                // Quick Stamp Presets
                Text(
                    text = "Quick Stamp Presets",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = listOf(
                        Triple("APPROVED", Color(0xFF059669), 0f),
                        Triple("CONFIDENTIAL", Color(0xFFDC2626), -20f),
                        Triple("DRAFT", Color(0xFFD97706), -30f),
                        Triple("OFFICIAL COPY", Color(0xFF4338CA), 0f),
                        Triple("PAID & CLEARED", Color(0xFF0284C7), 0f),
                        Triple("Page ${currentPageIndex + 1} of $totalPages", Color.Black, 0f)
                    )
                    items(presets) { (presetText, presetColor, presetAngle) ->
                        OutlinedButton(
                            onClick = {
                                val list = annotationsByPage[currentPageIndex] ?: mutableListOf()
                                val newAnn = TextAnnotation(
                                    text = presetText,
                                    xRatio = 0.35f,
                                    yRatio = 0.45f,
                                    fontSizeSp = 22f,
                                    textColor = presetColor.value.toLong(),
                                    isBold = true,
                                    rotation = presetAngle,
                                    hasBackground = true,
                                    bgColor = presetColor.copy(alpha = 0.12f).value.toLong()
                                )
                                list.add(newAnn)
                                annotationsByPage[currentPageIndex] = list
                                selectedAnnotationId = newAnn.id
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(presetText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Text Formatting & Custom Add Panel
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Add Custom Text / Watermark",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )

                        OutlinedTextField(
                            value = editTextValue,
                            onValueChange = { editTextValue = it },
                            label = { Text("Text content") },
                            modifier = Modifier.fillMaxWidth().testTag("annotation_text_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ValueSliderRow(
                            title = "Font Size",
                            value = editFontSize,
                            valueRange = 10f..48f,
                            displayValue = "${editFontSize.roundToInt()} pt",
                            onValueChange = { editFontSize = it }
                        )

                        ValueSliderRow(
                            title = "Rotation Angle",
                            value = rotationAngle,
                            valueRange = -90f..90f,
                            displayValue = "${rotationAngle.roundToInt()}°",
                            onValueChange = { rotationAngle = it }
                        )

                        // Color selection row
                        Text(text = "Text Color", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                        val colorsList = listOf(
                            Color.Black, Color.Red, Color(0xFF059669), Color(0xFF4338CA),
                            Color(0xFF0284C7), Color(0xFFD97706), Color.White
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            colorsList.forEach { c ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            if (editColor == c) 2.5.dp else 1.dp,
                                            if (editColor == c) MaterialTheme.colorScheme.primary else Color.Gray,
                                            CircleShape
                                        )
                                        .pointerInput(c) {
                                            detectDragGestures { _, _ -> }
                                        }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (editColor == c) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = if (c == Color.White) Color.Black else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Style Toggles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = isBold,
                                onClick = { isBold = !isBold },
                                label = { Text("Bold") },
                                leadingIcon = { Icon(Icons.Default.FormatBold, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = isItalic,
                                onClick = { isItalic = !isItalic },
                                label = { Text("Italic") },
                                leadingIcon = { Icon(Icons.Default.FormatItalic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = hasBackground,
                                onClick = { hasBackground = !hasBackground },
                                label = { Text("Badge") },
                                leadingIcon = { Icon(Icons.Default.FormatColorFill, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Add Annotation Button
                        Button(
                            onClick = {
                                if (editTextValue.isNotBlank()) {
                                    val list = annotationsByPage[currentPageIndex] ?: mutableListOf()
                                    val newAnn = TextAnnotation(
                                        text = editTextValue,
                                        xRatio = 0.35f,
                                        yRatio = 0.45f,
                                        fontSizeSp = editFontSize,
                                        textColor = editColor.value.toLong(),
                                        isBold = isBold,
                                        isItalic = isItalic,
                                        rotation = rotationAngle,
                                        hasBackground = hasBackground,
                                        bgColor = editColor.copy(alpha = 0.15f).value.toLong(),
                                        opacity = opacityValue
                                    )
                                    list.add(newAnn)
                                    annotationsByPage[currentPageIndex] = list
                                    selectedAnnotationId = newAnn.id
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("add_text_layer_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Place Text on Page ${currentPageIndex + 1}")
                        }
                    }
                }

                // Active text list for this page
                val currentList = annotationsByPage[currentPageIndex] ?: mutableListOf()
                if (currentList.isNotEmpty()) {
                    Text(
                        text = "Placed Text on this Page (${currentList.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    currentList.forEachIndexed { idx, ann ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ann.text,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${ann.fontSizeSp.roundToInt()} pt • ${if (ann.rotation != 0f) "${ann.rotation.roundToInt()}° • " else ""}Pos: (${(ann.xRatio*100).roundToInt()}%, ${(ann.yRatio*100).roundToInt()}%)",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        currentList.removeAt(idx)
                                        annotationsByPage[currentPageIndex] = currentList
                                    }
                                ) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        }
                    }
                }

                // Save Document Button
                Button(
                    onClick = {
                        val uri = selectedPdfUri ?: return@Button
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            progressText = "Rendering & generating modified PDF..."
                            val outputFile = FileUtils.createCacheFile(
                                context,
                                FileUtils.generateTimestampName("edited_document", "pdf")
                            )

                            val success = PdfUtils.addAnnotationsAndSavePdf(
                                context = context,
                                sourceUri = uri,
                                annotationsMap = annotationsByPage,
                                outputFile = outputFile
                            )

                            withContext(Dispatchers.Main) {
                                isProcessing = false
                                if (success) {
                                    savedOutputFile = outputFile
                                    onFileProcessed(
                                        outputFile.name,
                                        outputFile,
                                        "application/pdf",
                                        ToolType.PDF_TEXT_EDIT,
                                        "${totalPages} pages"
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save & Export PDF Document", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                title = "Processing PDF Document",
                subtitle = progressText
            )

            if (savedOutputFile != null) {
                val file = savedOutputFile!!
                SuccessResultCard(
                    title = "PDF Edited & Saved Successfully!",
                    details = "${file.name} (${FileUtils.formatFileSize(file.length())})",
                    onShare = { onShareFile(file, "application/pdf") },
                    onOpen = { onOpenFile(file, "application/pdf") }
                )
            }
        }
    }
}

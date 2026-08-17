package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PassportPreset
import com.example.model.PassportPresets
import com.example.model.ToolType
import com.example.ui.components.AppTopBar
import com.example.ui.components.OperationProgressDialog
import com.example.ui.components.SuccessResultCard
import com.example.ui.components.ToolHeaderCard
import com.example.ui.components.ValueSliderRow
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyLight
import com.example.utils.FileUtils
import com.example.utils.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PassportPhotoScreen(
    onBack: () -> Unit,
    onFileProcessed: (String, File, String, ToolType, String) -> Unit,
    onShareFile: (File, String) -> Unit,
    onOpenFile: (File, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var processedPassportBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var selectedPreset by remember { mutableStateOf(PassportPresets.list.first()) }
    var showFaceGuide by remember { mutableStateOf(true) }

    // Customization tabs: 0 = Country Preset, 1 = Adjustments, 2 = Background & Border, 3 = Print Sheet
    var activeTab by remember { mutableIntStateOf(0) }

    // Color/Adjustment settings
    var brightnessVal by remember { mutableFloatStateOf(0f) }
    var contrastVal by remember { mutableFloatStateOf(1.0f) }
    var saturationVal by remember { mutableFloatStateOf(1.0f) }

    // Background color: null = white/original, or custom color
    var selectedBgName by remember { mutableStateOf("White") } // White, Light Blue, Off-White, Light Gray, None
    var hasBorder by remember { mutableStateOf(true) }

    // Print sheet options: "Single", "4x6", "5x7", "A4"
    var selectedSheetType by remember { mutableStateOf("4x6") }
    var exportFormat by remember { mutableStateOf("JPG") } // JPG or PDF

    var isProcessing by remember { mutableStateOf(false) }
    var savedResultFile by remember { mutableStateOf<File?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            savedResultFile = null

            scope.launch(Dispatchers.IO) {
                isProcessing = true
                val bmp = ImageUtils.decodeUriToBitmap(context, uri, maxDimension = 2000)
                withContext(Dispatchers.Main) {
                    originalBitmap = bmp
                    isProcessing = false
                }
            }
        }
    }

    // Function to re-render processed passport photo preview
    fun updatePassportPreview() {
        val orig = originalBitmap ?: return
        scope.launch(Dispatchers.IO) {
            val bgInt = when (selectedBgName) {
                "White" -> android.graphics.Color.WHITE
                "Light Blue" -> android.graphics.Color.rgb(224, 242, 254)
                "Off-White" -> android.graphics.Color.rgb(254, 252, 232)
                "Light Gray" -> android.graphics.Color.rgb(241, 245, 249)
                else -> null
            }

            val passportBmp = ImageUtils.createPassportCroppedPhoto(
                sourceBitmap = orig,
                preset = selectedPreset,
                bgColorInt = bgInt,
                brightness = brightnessVal,
                contrast = contrastVal,
                saturation = saturationVal,
                hasBorder = hasBorder,
                borderColorInt = android.graphics.Color.LTGRAY
            )

            withContext(Dispatchers.Main) {
                processedPassportBitmap = passportBmp
            }
        }
    }

    LaunchedEffect(originalBitmap, selectedPreset, brightnessVal, contrastVal, saturationVal, selectedBgName, hasBorder) {
        if (originalBitmap != null) {
            updatePassportPreview()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Passport & ID Photo Maker",
                subtitle = "${selectedPreset.flag} ${selectedPreset.name}",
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
                title = "Official Passport & Visa Photo",
                description = "Generate standard compliance passport photos with country presets, face position guide, and printable multi-photo sheets.",
                icon = Icons.Default.Person,
                accentColor = SkyBlue
            )

            if (originalBitmap == null) {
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
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = SkyBlue,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Choose Portrait Photo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Select a clear front-facing portrait or selfie",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("select_portrait_photo_button")
                        ) {
                            Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Photo")
                        }
                    }
                }
            } else {
                // Photo Preview with Face Guide Overlay
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedPreset.flag} ${selectedPreset.name}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            FilterChip(
                                selected = showFaceGuide,
                                onClick = { showFaceGuide = !showFaceGuide },
                                label = { Text("Face Guide", fontSize = 11.sp) }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val previewBmp = processedPassportBitmap ?: originalBitmap!!
                        val aspect = selectedPreset.widthMm / selectedPreset.heightMm

                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .aspectRatio(aspect)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .background(Color.White)
                        ) {
                            Image(
                                bitmap = previewBmp.asImageBitmap(),
                                contentDescription = "Passport Photo Preview",
                                modifier = Modifier.fillMaxSize()
                            )

                            if (showFaceGuide) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height

                                    // Head Oval Guide
                                    val ovalWidth = w * 0.55f
                                    val ovalHeight = h * 0.65f
                                    val ovalLeft = (w - ovalWidth) / 2
                                    val ovalTop = h * 0.15f

                                    drawOval(
                                        color = Color(0x992563EB),
                                        topLeft = Offset(ovalLeft, ovalTop),
                                        size = Size(ovalWidth, ovalHeight),
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                                        )
                                    )

                                    // Eye Level Guide Line
                                    val eyeY = h * 0.45f
                                    drawLine(
                                        color = Color(0x992563EB),
                                        start = Offset(w * 0.2f, eyeY),
                                        end = Offset(w * 0.8f, eyeY),
                                        strokeWidth = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                    )

                                    // Center Line
                                    drawLine(
                                        color = Color(0x662563EB),
                                        start = Offset(w / 2, h * 0.05f),
                                        end = Offset(w / 2, h * 0.95f),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${selectedPreset.widthMm.roundToInt()}x${selectedPreset.heightMm.roundToInt()} mm (${selectedPreset.widthInches}\" x ${selectedPreset.heightInches}\") • ${selectedPreset.description}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        )
                    }
                }

                // Control Tabs
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Country", fontSize = 12.sp) })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Adjust", fontSize = 12.sp) })
                    Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Matte", fontSize = 12.sp) })
                    Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("Print Sheet", fontSize = 12.sp) })
                }

                // Tab Content
                when (activeTab) {
                    0 -> {
                        // Country Presets
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = "Select Country & Visa Preset", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                PassportPresets.list.forEach { preset ->
                                    val isSelected = selectedPreset.id == preset.id
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedPreset = preset }
                                            .border(
                                                if (isSelected) 2.dp else 0.dp,
                                                if (isSelected) SkyBlue else Color.Transparent,
                                                RoundedCornerShape(10.dp)
                                            ),
                                        color = if (isSelected) SkyLight.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = preset.flag, fontSize = 24.sp)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = preset.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(text = preset.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (isSelected) {
                                                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = SkyBlue)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        // Image Adjustments
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(text = "Lighting & Color Adjustments", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))

                                ValueSliderRow(
                                    title = "Brightness",
                                    value = brightnessVal,
                                    valueRange = -50f..50f,
                                    displayValue = "${brightnessVal.roundToInt()}",
                                    onValueChange = { brightnessVal = it }
                                )

                                ValueSliderRow(
                                    title = "Contrast",
                                    value = contrastVal,
                                    valueRange = 0.6f..1.6f,
                                    displayValue = String.format("%.2fx", contrastVal),
                                    onValueChange = { contrastVal = it }
                                )

                                ValueSliderRow(
                                    title = "Saturation",
                                    value = saturationVal,
                                    valueRange = 0.4f..1.6f,
                                    displayValue = String.format("%.2fx", saturationVal),
                                    onValueChange = { saturationVal = it }
                                )

                                OutlinedButton(
                                    onClick = {
                                        brightnessVal = 0f
                                        contrastVal = 1.0f
                                        saturationVal = 1.0f
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Reset Adjustments")
                                }
                            }
                        }
                    }
                    2 -> {
                        // Background & Border
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(text = "Background Tint / Matte", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                val bgList = listOf("White", "Light Blue", "Light Gray", "Off-White", "Original")
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    bgList.forEach { bg ->
                                        FilterChip(
                                            selected = selectedBgName == bg,
                                            onClick = { selectedBgName = bg },
                                            label = { Text(bg, fontSize = 11.sp) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Text(text = "Cutting Guide Border", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FilterChip(
                                        selected = hasBorder,
                                        onClick = { hasBorder = true },
                                        label = { Text("Thin Border (For cutting)") }
                                    )
                                    FilterChip(
                                        selected = !hasBorder,
                                        onClick = { hasBorder = false },
                                        label = { Text("No Border") }
                                    )
                                }
                            }
                        }
                    }
                    3 -> {
                        // Print Sheet Settings
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(text = "Multi-Photo Print Sheet", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                val sheetOptions = listOf(
                                    Pair("Single", "1 Photo"),
                                    Pair("4x6", "8 Photos (4x6\")"),
                                    Pair("5x7", "9 Photos (5x7\")"),
                                    Pair("A4", "24 Photos (A4)")
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    sheetOptions.forEach { (type, label) ->
                                        FilterChip(
                                            selected = selectedSheetType == type,
                                            onClick = { selectedSheetType = type },
                                            label = { Text(label, fontSize = 11.sp) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                Text(text = "Export Document Format", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf("JPG", "PDF").forEach { fmt ->
                                        FilterChip(
                                            selected = exportFormat == fmt,
                                            onClick = { exportFormat = fmt },
                                            label = { Text(if (fmt == "PDF") "Printable PDF" else "High-Res JPG") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Generate / Export Button
                Button(
                    onClick = {
                        val passportBmp = processedPassportBitmap ?: return@Button
                        scope.launch(Dispatchers.IO) {
                            isProcessing = true
                            val isPdf = exportFormat == "PDF"
                            val ext = if (isPdf) "pdf" else "jpg"
                            val outputFile = FileUtils.createCacheFile(
                                context,
                                FileUtils.generateTimestampName("passport_photo_${selectedPreset.id}", ext)
                            )

                            if (selectedSheetType == "Single") {
                                if (isPdf) {
                                    ImageUtils.generatePrintSheet(passportBmp, "4x6", outputFile, exportAsPdf = true)
                                } else {
                                    java.io.FileOutputStream(outputFile).use { out ->
                                        passportBmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
                                    }
                                }
                            } else {
                                ImageUtils.generatePrintSheet(
                                    passportPhoto = passportBmp,
                                    sheetType = selectedSheetType,
                                    outputFile = outputFile,
                                    exportAsPdf = isPdf
                                )
                            }

                            withContext(Dispatchers.Main) {
                                isProcessing = false
                                savedResultFile = outputFile
                                onFileProcessed(
                                    outputFile.name,
                                    outputFile,
                                    if (isPdf) "application/pdf" else "image/jpeg",
                                    ToolType.PASSPORT_PHOTO,
                                    "${selectedPreset.country} ${selectedPreset.name} (${selectedSheetType})"
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_passport_photo_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlue)
                ) {
                    Icon(imageVector = Icons.Default.Print, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedSheetType == "Single") "Export Passport Photo" else "Generate $selectedSheetType Print Sheet ($exportFormat)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            OperationProgressDialog(
                isProcessing = isProcessing,
                title = "Generating Passport Photo...",
                subtitle = "Building high-resolution 300 DPI sheet"
            )

            if (savedResultFile != null) {
                val file = savedResultFile!!
                val isPdf = file.name.endsWith(".pdf")
                SuccessResultCard(
                    title = "Passport Photo Exported!",
                    details = "${file.name} (${FileUtils.formatFileSize(file.length())})",
                    onShare = { onShareFile(file, if (isPdf) "application/pdf" else "image/jpeg") },
                    onOpen = { onOpenFile(file, if (isPdf) "application/pdf" else "image/jpeg") }
                )
            }
        }
    }
}

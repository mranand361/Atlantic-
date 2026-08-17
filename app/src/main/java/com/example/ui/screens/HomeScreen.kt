package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PhotoSizeSelectSmall
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ProcessedFileItem
import com.example.model.ToolType
import com.example.ui.theme.MinimalBg
import com.example.ui.theme.MinimalBorder
import com.example.ui.theme.MinimalBorderSubtle
import com.example.ui.theme.MinimalNav
import com.example.ui.theme.MinimalSurface
import com.example.ui.theme.MinimalSurfaceVariant
import com.example.ui.theme.MinimalTextPrimary
import com.example.ui.theme.MinimalTextSecondary
import com.example.ui.theme.MinimalTextTertiary
import com.example.ui.theme.PastelBlueContainer
import com.example.ui.theme.PastelBlueText
import com.example.ui.theme.PastelCyanContainer
import com.example.ui.theme.PastelCyanText
import com.example.ui.theme.PastelPurpleContainer
import com.example.ui.theme.PastelPurpleText
import com.example.ui.theme.PastelRedContainer
import com.example.ui.theme.PastelRedText
import com.example.ui.theme.PdfRed
import com.example.ui.theme.PdfRedLight
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyLight
import com.example.utils.FileUtils

@Composable
fun HomeScreen(
    recentFiles: List<ProcessedFileItem>,
    onSelectTool: (ToolType) -> Unit,
    onOpenSavedFiles: () -> Unit,
    onOpenFile: (ProcessedFileItem) -> Unit,
    onShareFile: (ProcessedFileItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedNavTab by remember { mutableStateOf(0) } // 0 = Tools, 1 = Recents, 2 = Files

    Scaffold(
        containerColor = MinimalBg,
        bottomBar = {
            MinimalBottomNav(
                selectedTab = selectedNavTab,
                onTabSelect = { tabIndex ->
                    selectedNavTab = tabIndex
                    if (tabIndex == 1 || tabIndex == 2) {
                        onOpenSavedFiles()
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Clean Minimalism Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "UTILITY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MinimalTextSecondary,
                                letterSpacing = 1.5.sp,
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = "PDF Studio",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MinimalTextPrimary,
                                fontSize = 26.sp,
                                letterSpacing = (-0.5).sp
                            )
                        )
                    }

                    // Avatar / Folder Badge Action
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PastelBlueContainer)
                            .clickable { onOpenSavedFiles() }
                            .testTag("saved_files_top_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        BadgedBox(
                            badge = {
                                if (recentFiles.isNotEmpty()) {
                                    Badge(
                                        containerColor = PastelBlueText,
                                        contentColor = Color.White
                                    ) {
                                        Text("${recentFiles.size}", fontSize = 10.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = "Saved Documents",
                                tint = PastelBlueText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Minimalist Search Bar (Rounded pill with #EDF0F7 background)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MinimalSurfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MinimalTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MinimalTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(MinimalTextPrimary),
                            modifier = Modifier.weight(1f).testTag("home_search_input"),
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search tools or files...",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = MinimalTextSecondary,
                                            fontSize = 14.sp
                                        )
                                    )
                                }
                                innerTextField()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = MinimalTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Primary 2-Column Grid (Featuring the 4 primary pastel cards + 4 clean white border cards)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Row 1: Edit PDF Text (#D3E3FD) & Image to PDF (#E8DEF8)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TonalHeroCard(
                            title = "Edit PDF Text",
                            icon = Icons.Default.Edit,
                            containerColor = PastelBlueContainer,
                            contentColor = PastelBlueText,
                            onClick = { onSelectTool(ToolType.PDF_TEXT_EDIT) },
                            modifier = Modifier.weight(1f).testTag("tool_card_PDF_TEXT_EDIT")
                        )
                        TonalHeroCard(
                            title = "Image to PDF",
                            icon = Icons.Default.PhotoLibrary,
                            containerColor = PastelPurpleContainer,
                            contentColor = PastelPurpleText,
                            onClick = { onSelectTool(ToolType.JPG_TO_PDF) },
                            modifier = Modifier.weight(1f).testTag("tool_card_JPG_TO_PDF")
                        )
                    }

                    // Row 2: Passport Photo (#F9DEDC) & Compress PDF (#C2E7FF)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TonalHeroCard(
                            title = "Passport Photo",
                            icon = Icons.Default.Badge,
                            containerColor = PastelRedContainer,
                            contentColor = PastelRedText,
                            onClick = { onSelectTool(ToolType.PASSPORT_PHOTO) },
                            modifier = Modifier.weight(1f).testTag("tool_card_PASSPORT_PHOTO")
                        )
                        TonalHeroCard(
                            title = "Compress PDF",
                            icon = Icons.Default.Compress,
                            containerColor = PastelCyanContainer,
                            contentColor = PastelCyanText,
                            onClick = { onSelectTool(ToolType.PDF_COMPRESSOR) },
                            modifier = Modifier.weight(1f).testTag("tool_card_PDF_COMPRESSOR")
                        )
                    }

                    // Row 3: Merge PDF & Split PDF (Minimal white bordered cards)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MinimalOutlineCard(
                            title = "Merge PDF",
                            icon = Icons.Default.CallMerge,
                            onClick = { onSelectTool(ToolType.MERGE_PDF) },
                            modifier = Modifier.weight(1f).testTag("tool_card_MERGE_PDF")
                        )
                        MinimalOutlineCard(
                            title = "Split PDF",
                            icon = Icons.Default.CallSplit,
                            onClick = { onSelectTool(ToolType.SPLIT_PDF) },
                            modifier = Modifier.weight(1f).testTag("tool_card_SPLIT_PDF")
                        )
                    }

                    // Row 4: PDF to JPG & Image Shrink (Minimal white bordered cards)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MinimalOutlineCard(
                            title = "PDF to JPG",
                            icon = Icons.Default.Image,
                            onClick = { onSelectTool(ToolType.PDF_TO_JPG) },
                            modifier = Modifier.weight(1f).testTag("tool_card_PDF_TO_JPG")
                        )
                        MinimalOutlineCard(
                            title = "Image Shrink",
                            icon = Icons.Default.PhotoSizeSelectSmall,
                            onClick = { onSelectTool(ToolType.IMAGE_COMPRESSOR) },
                            modifier = Modifier.weight(1f).testTag("tool_card_IMAGE_COMPRESSOR")
                        )
                    }
                }
            }

            // Recent Output Files Section
            if (recentFiles.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Output Files",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MinimalTextPrimary,
                                fontSize = 17.sp
                            )
                        )
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier
                                .clickable { onOpenSavedFiles() }
                                .padding(4.dp)
                        )
                    }
                }

                items(recentFiles.take(4)) { fileItem ->
                    MinimalRecentFileCard(
                        item = fileItem,
                        onOpen = { onOpenFile(fileItem) },
                        onShare = { onShareFile(fileItem) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TonalHeroCard(
    title: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(132.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    fontSize = 15.sp,
                    lineHeight = 19.sp
                )
            )
        }
    }
}

@Composable
fun MinimalOutlineCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(112.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .border(1.dp, MinimalBorderSubtle, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MinimalSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MinimalTextSecondary,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MinimalTextPrimary,
                    fontSize = 14.sp
                )
            )
        }
    }
}

@Composable
fun MinimalRecentFileCard(
    item: ProcessedFileItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPdf = item.mimeType.contains("pdf")
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .border(1.dp, MinimalBorder.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MinimalSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isPdf) PastelRedContainer else PastelBlueContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                    contentDescription = null,
                    tint = if (isPdf) PastelRedText else PastelBlueText,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MinimalTextPrimary
                    ),
                    maxLines = 1
                )
                Text(
                    text = "${FileUtils.formatFileSize(item.sizeBytes)} • ${item.toolSource.title}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MinimalTextSecondary,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }

            IconButton(onClick = onShare) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = MinimalTextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun MinimalBottomNav(
    selectedTab: Int,
    onTabSelect: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MinimalNav,
        border = androidx.compose.foundation.BorderStroke(1.dp, MinimalBorder.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Pair(Icons.Default.GridView, "Tools"),
                Pair(Icons.Default.History, "Recents"),
                Pair(Icons.Default.FolderOpen, "Files"),
                Pair(Icons.Default.Settings, "Settings")
            )

            tabs.forEachIndexed { index, (icon, label) ->
                val isSelected = selectedTab == index
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTabSelect(index) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(PastelBlueContainer)
                                .padding(horizontal = 18.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = PastelBlueText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = MinimalTextSecondary.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) PastelBlueText else MinimalTextSecondary.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }
    }
}

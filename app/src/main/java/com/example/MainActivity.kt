package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.model.Screen
import com.example.model.ToolType
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageCompressorScreen
import com.example.ui.screens.JpgToPdfScreen
import com.example.ui.screens.MergePdfScreen
import com.example.ui.screens.PassportPhotoScreen
import com.example.ui.screens.PdfCompressorScreen
import com.example.ui.screens.PdfTextEditScreen
import com.example.ui.screens.PdfToJpgScreen
import com.example.ui.screens.SavedFilesScreen
import com.example.ui.screens.SplitPdfScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.FileUtils
import com.example.viewmodel.AppViewModel
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val context = LocalContext.current
                    val currentScreen by viewModel.currentScreen.collectAsState()
                    val savedFiles by viewModel.savedFiles.collectAsState()

                    BackHandler(enabled = currentScreen != Screen.Home) {
                        viewModel.navigateTo(Screen.Home)
                    }

                    when (val screen = currentScreen) {
                        is Screen.Home -> {
                            HomeScreen(
                                recentFiles = savedFiles,
                                onSelectTool = { tool ->
                                    viewModel.navigateTo(Screen.Tool(tool))
                                },
                                onOpenSavedFiles = {
                                    viewModel.navigateTo(Screen.SavedFiles)
                                },
                                onOpenFile = { fileItem ->
                                    val file = File(fileItem.filePath)
                                    FileUtils.openFile(context, file, fileItem.mimeType)
                                },
                                onShareFile = { fileItem ->
                                    val file = File(fileItem.filePath)
                                    FileUtils.shareFile(context, file, fileItem.mimeType)
                                }
                            )
                        }

                        is Screen.SavedFiles -> {
                            SavedFilesScreen(
                                files = savedFiles,
                                onBack = { viewModel.navigateTo(Screen.Home) },
                                onOpenFile = { item ->
                                    val file = File(item.filePath)
                                    FileUtils.openFile(context, file, item.mimeType)
                                },
                                onShareFile = { item ->
                                    val file = File(item.filePath)
                                    FileUtils.shareFile(context, file, item.mimeType)
                                },
                                onDeleteFile = { item ->
                                    viewModel.deleteFile(item)
                                },
                                onClearAll = {
                                    viewModel.clearAllFiles()
                                }
                            )
                        }

                        is Screen.Tool -> {
                            when (screen.toolType) {
                                ToolType.PDF_TEXT_EDIT -> {
                                    PdfTextEditScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }

                                ToolType.IMAGE_COMPRESSOR -> {
                                    ImageCompressorScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }

                                ToolType.PDF_TO_JPG -> {
                                    PdfToJpgScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }

                                ToolType.JPG_TO_PDF -> {
                                    JpgToPdfScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }

                                ToolType.MERGE_PDF -> {
                                    MergePdfScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }

                                ToolType.SPLIT_PDF -> {
                                    SplitPdfScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }

                                ToolType.PDF_COMPRESSOR -> {
                                    PdfCompressorScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }

                                ToolType.PASSPORT_PHOTO -> {
                                    PassportPhotoScreen(
                                        onBack = { viewModel.navigateTo(Screen.Home) },
                                        onFileProcessed = { name, file, mime, tool, desc ->
                                            viewModel.addProcessedFile(name, file, mime, tool, desc)
                                        },
                                        onShareFile = { file, mime ->
                                            FileUtils.shareFile(context, file, mime)
                                        },
                                        onOpenFile = { file, mime ->
                                            FileUtils.openFile(context, file, mime)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

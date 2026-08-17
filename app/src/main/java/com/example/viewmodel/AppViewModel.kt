package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.ProcessedFileItem
import com.example.model.Screen
import com.example.model.ToolType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _savedFiles = MutableStateFlow<List<ProcessedFileItem>>(emptyList())
    val savedFiles: StateFlow<List<ProcessedFileItem>> = _savedFiles.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun navigateBack(): Boolean {
        if (_currentScreen.value !is Screen.Home) {
            _currentScreen.value = Screen.Home
            return true
        }
        return false
    }

    fun addProcessedFile(
        name: String,
        file: File,
        mimeType: String,
        toolSource: ToolType,
        extraInfo: String = ""
    ) {
        val context = getApplication<Application>()
        val authority = "${context.packageName}.fileprovider"
        val uri = androidx.core.content.FileProvider.getUriForFile(context, authority, file)

        val item = ProcessedFileItem(
            name = name,
            filePath = file.absolutePath,
            uri = uri,
            mimeType = mimeType,
            sizeBytes = file.length(),
            createdAt = System.currentTimeMillis(),
            toolSource = toolSource,
            extraInfo = extraInfo
        )

        _savedFiles.value = listOf(item) + _savedFiles.value.filter { it.filePath != file.absolutePath }
        showToast("Saved: $name")
    }

    fun deleteFile(item: ProcessedFileItem) {
        _savedFiles.value = _savedFiles.value.filter { it.id != item.id }
        try {
            val f = File(item.filePath)
            if (f.exists()) {
                f.delete()
            }
        } catch (ignored: Exception) {}
        showToast("File deleted")
    }

    fun clearAllFiles() {
        _savedFiles.value.forEach { item ->
            try {
                val f = File(item.filePath)
                if (f.exists()) {
                    f.delete()
                }
            } catch (ignored: Exception) {}
        }
        _savedFiles.value = emptyList()
        showToast("All files cleared")
    }

    fun showToast(message: String) {
        viewModelScope.launch {
            _snackbarMessage.emit(message)
        }
    }
}

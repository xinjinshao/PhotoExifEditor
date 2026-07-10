package com.xinjinshao.photoexifeditor

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EditorState(
    val selectedUri: Uri? = null,
    val folderUri: Uri? = null,
    val folderImageCount: Int = 0,
    val data: ExifData = ExifData(),
    val loading: Boolean = false,
    val message: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val repository = ExifRepository(application)
    private val _state = MutableStateFlow(EditorState())
    val state = _state.asStateFlow()

    fun selectImage(uri: Uri) = load(uri)
    fun selectFolder(uri: Uri) = viewModelScope.launch {
        _state.value = EditorState(loading = true)
        repository.scanFolder(uri).fold(
            onSuccess = { scan ->
                if (scan.firstImage == null) {
                    _state.value = EditorState(message = app.getString(R.string.folder_empty))
                } else {
                    load(scan.firstImage, uri, scan.imageCount)
                }
            },
            onFailure = { _state.value = EditorState(message = app.getString(R.string.folder_read_failed, it.message.orEmpty())) },
        )
    }

    private fun load(uri: Uri, folderUri: Uri? = null, folderImageCount: Int = 0) = viewModelScope.launch {
        _state.value = EditorState(uri, folderUri, folderImageCount, loading = true)
        repository.read(uri).fold(
            onSuccess = { _state.value = EditorState(uri, folderUri, folderImageCount, it) },
            onFailure = { _state.value = EditorState(uri, folderUri, folderImageCount, message = app.getString(R.string.image_read_failed, it.message.orEmpty())) },
        )
    }

    fun update(data: ExifData) { _state.value = _state.value.copy(data = data, message = null) }
    fun save(applyToFolder: Boolean, selectedFields: Set<ExifField> = ExifField.entries.toSet()) = viewModelScope.launch {
        val snapshot = _state.value
        val targets = if (applyToFolder) {
            val treeUri = snapshot.folderUri ?: return@launch
            repository.imageUrisInFolder(treeUri).getOrElse {
                _state.value = snapshot.copy(message = app.getString(R.string.folder_read_failed, it.message.orEmpty()))
                return@launch
            }
        } else listOfNotNull(snapshot.selectedUri)
        if (targets.isEmpty()) return@launch
        _state.value = snapshot.copy(loading = true, message = null)
        var success = 0
        var lastError: Throwable? = null
        val fields = if (applyToFolder) selectedFields else ExifField.entries.toSet()
        targets.forEach { repository.write(it, snapshot.data, fields).onSuccess { success++ }.onFailure { error -> lastError = error } }
        _state.value = snapshot.copy(
            loading = false,
            message = if (success == targets.size) {
                app.getString(R.string.saved_photos, success)
            } else {
                app.getString(R.string.saved_photos_partial, success, targets.size, lastError?.message.orEmpty())
            },
        )
    }

    fun clearMessage() { _state.value = _state.value.copy(message = null) }
}

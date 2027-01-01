package com.tanyiqu.tanlist.ui.tags

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tanyiqu.tanlist.data.model.TagDto
import com.tanyiqu.tanlist.data.repository.TanListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TagManagerViewModel @Inject constructor(
    private val repository: TanListRepository,
) : ViewModel() {

    val tags: StateFlow<List<TagDto>> =
        repository.tagsFlow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var loading by mutableStateOf(true)
        private set

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            repository.refreshMeta()
            loading = false
        }
    }

    fun createTag(name: String, color: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.createTag(name.trim(), color)
            onDone(result.map { Unit })
        }
    }

    fun updateTag(id: Long, name: String, color: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.updateTag(id, name.trim(), color)
            onDone(result.map { Unit })
        }
    }

    fun deleteTag(id: Long, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteTag(id)
            onDone(result)
        }
    }
}

package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MultipartBody

data class SourcesListData(
    val items: List<SourceDto>,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
)

class SourcesViewModel(
    private val sourceRepository: SourceRepository,
    autoLoad: Boolean = true
) : ViewModel() {

    private val _listState = MutableStateFlow<UiState<SourcesListData>>(UiState.Loading)
    val listState: StateFlow<UiState<SourcesListData>> = _listState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedType = MutableStateFlow<String?>(null)
    val selectedType: StateFlow<String?> = _selectedType.asStateFlow()

    private val _detailState = MutableStateFlow<UiState<SourceDto>>(UiState.Loading)
    val detailState: StateFlow<UiState<SourceDto>> = _detailState.asStateFlow()

    private val _actionState = MutableStateFlow<UiState<SourceDto>?>(null)
    val actionState: StateFlow<UiState<SourceDto>?> = _actionState.asStateFlow()

    private val _deleteState = MutableStateFlow<UiState<Unit>?>(null)
    val deleteState: StateFlow<UiState<Unit>?> = _deleteState.asStateFlow()

    private var searchJob: Job? = null
    private var hasLoaded = false

    init {
        if (autoLoad) {
            loadSources()
        }
    }

    fun ensureLoaded() {
        if (!hasLoaded || _listState.value is UiState.Error) {
            loadSources()
        }
    }

    fun resetState() {
        searchJob?.cancel()
        hasLoaded = false
        _searchQuery.value = ""
        _selectedType.value = null
        _listState.value = UiState.Loading
        _detailState.value = UiState.Loading
        _actionState.value = null
        _deleteState.value = null
    }

    fun loadSources() {
        hasLoaded = true
        viewModelScope.launch {
            _listState.value = UiState.Loading
            val result = sourceRepository.getSources(
                search = _searchQuery.value,
                type = _selectedType.value,
                cursor = null,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    if (page.data.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(
                            SourcesListData(
                                items = page.data,
                                nextCursor = page.nextCursor
                            )
                        )
                    }
                }
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun loadMoreSources() {
        val current = (_listState.value as? UiState.Success)?.data ?: return
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _listState.value = UiState.Success(current.copy(isLoadingMore = true))
            val result = sourceRepository.getSources(
                search = _searchQuery.value,
                type = _selectedType.value,
                cursor = cursor,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    UiState.Success(
                        SourcesListData(
                            items = current.items + page.data,
                            nextCursor = page.nextCursor,
                            isLoadingMore = false
                        )
                    )
                }
                is ApiResult.Error -> UiState.Success(current.copy(isLoadingMore = false))
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadSources()
        }
    }

    fun onTypeFilterChange(type: String?) {
        if (_selectedType.value == type) return
        _selectedType.value = type
        loadSources()
    }

    fun loadSourceDetail(id: Long) {
        viewModelScope.launch {
            _detailState.value = UiState.Loading
            _detailState.value = when (val result = sourceRepository.getSource(id)) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun uploadFile(filePart: MultipartBody.Part) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            _actionState.value = when (val result = sourceRepository.uploadSourceFile(filePart)) {
                is ApiResult.Success -> {
                    _detailState.value = UiState.Success(result.data)
                    UiState.Success(result.data)
                }
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun createLink(sourceUrl: String) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            _actionState.value = when (val result = sourceRepository.createSourceLink(sourceUrl)) {
                is ApiResult.Success -> {
                    _detailState.value = UiState.Success(result.data)
                    UiState.Success(result.data)
                }
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun renameSource(id: Long, newName: String) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            _actionState.value = when (val result = sourceRepository.renameSource(id, newName)) {
                is ApiResult.Success -> {
                    _detailState.value = UiState.Success(result.data)
                    UiState.Success(result.data)
                }
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun deleteSource(id: Long) {
        viewModelScope.launch {
            _deleteState.value = UiState.Loading
            _deleteState.value = when (val result = sourceRepository.deleteSource(id)) {
                is ApiResult.Success -> UiState.Success(Unit)
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun clearActionState() {
        _actionState.value = null
    }

    fun clearDeleteState() {
        _deleteState.value = null
    }

    companion object {
        private const val PAGE_SIZE = 20
        private const val SEARCH_DEBOUNCE_MS = 350L

        fun factory(
            container: AppContainer,
            autoLoad: Boolean = false
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SourcesViewModel(
                        sourceRepository = container.sourceRepository,
                        autoLoad = autoLoad
                    ) as T
                }
            }
        }
    }
}

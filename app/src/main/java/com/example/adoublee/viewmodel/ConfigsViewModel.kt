package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.ConfigRepository
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ConfigsListData(
    val items: List<ConfigDto>,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
)

class ConfigsViewModel(
    private val configRepository: ConfigRepository,
    private val sourceRepository: SourceRepository,
    autoLoad: Boolean = true
) : ViewModel() {

    private val _listState = MutableStateFlow<UiState<ConfigsListData>>(UiState.Loading)
    val listState: StateFlow<UiState<ConfigsListData>> = _listState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _availableSources = MutableStateFlow<List<SourceDto>>(emptyList())
    val availableSources: StateFlow<List<SourceDto>> = _availableSources.asStateFlow()

    private val _editingConfig = MutableStateFlow<ConfigDto?>(null)
    val editingConfig: StateFlow<ConfigDto?> = _editingConfig.asStateFlow()

    private val _saveState = MutableStateFlow<UiState<ConfigDto>?>(null)
    val saveState: StateFlow<UiState<ConfigDto>?> = _saveState.asStateFlow()

    private val _deleteState = MutableStateFlow<UiState<Unit>?>(null)
    val deleteState: StateFlow<UiState<Unit>?> = _deleteState.asStateFlow()

    private var searchJob: Job? = null
    private var hasLoaded = false

    init {
        if (autoLoad) {
            loadConfigs()
        }
    }

    fun ensureLoaded() {
        if (!hasLoaded || _listState.value is UiState.Error) {
            loadConfigs()
        }
    }

    fun resetState() {
        searchJob?.cancel()
        hasLoaded = false
        _searchQuery.value = ""
        _listState.value = UiState.Loading
        _availableSources.value = emptyList()
        _editingConfig.value = null
        _saveState.value = null
        _deleteState.value = null
    }

    fun loadConfigs() {
        hasLoaded = true
        viewModelScope.launch {
            _listState.value = UiState.Loading
            val result = configRepository.getConfigs(
                search = _searchQuery.value,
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
                            ConfigsListData(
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

    fun loadMoreConfigs() {
        val current = (_listState.value as? UiState.Success)?.data ?: return
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _listState.value = UiState.Success(current.copy(isLoadingMore = true))
            val result = configRepository.getConfigs(
                search = _searchQuery.value,
                cursor = cursor,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    UiState.Success(
                        ConfigsListData(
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
            loadConfigs()
        }
    }

    fun loadAvailableSources() {
        viewModelScope.launch {
            val result = sourceRepository.getSources(perPage = SOURCES_LIMIT)
            if (result is ApiResult.Success) {
                _availableSources.value = result.data.data
            }
        }
    }

    fun prepareCreate() {
        _editingConfig.value = null
        _saveState.value = null
        loadAvailableSources()
    }

    fun prepareEdit(configId: Long) {
        _saveState.value = null
        loadAvailableSources()
        val cached = (_listState.value as? UiState.Success)?.data?.items
            ?.firstOrNull { it.id == configId }
        _editingConfig.value = cached
        if (cached != null) return

        viewModelScope.launch {
            when (val result = configRepository.getConfig(configId)) {
                is ApiResult.Success -> _editingConfig.value = result.data
                is ApiResult.Error -> _saveState.value = UiState.Error(result.message)
            }
        }
    }

    fun saveConfig(
        id: Long?,
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ) {
        viewModelScope.launch {
            _saveState.value = UiState.Loading
            val result = if (id == null) {
                configRepository.createConfig(
                    name = name,
                    keyColumns = keyColumns,
                    normalizeCase = normalizeCase,
                    normalizeTrim = normalizeTrim
                )
            } else {
                configRepository.updateConfig(
                    id = id,
                    name = name,
                    keyColumns = keyColumns,
                    normalizeCase = normalizeCase,
                    normalizeTrim = normalizeTrim
                )
            }
            _saveState.value = when (result) {
                is ApiResult.Success -> UiState.Success(result.data)
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun deleteConfig(id: Long) {
        viewModelScope.launch {
            _deleteState.value = UiState.Loading
            _deleteState.value = when (val result = configRepository.deleteConfig(id)) {
                is ApiResult.Success -> UiState.Success(Unit)
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun clearSaveState() {
        _saveState.value = null
    }

    fun clearDeleteState() {
        _deleteState.value = null
    }

    companion object {
        private const val PAGE_SIZE = 20
        private const val SOURCES_LIMIT = 50
        private const val SEARCH_DEBOUNCE_MS = 350L

        fun factory(
            container: AppContainer,
            autoLoad: Boolean = false
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ConfigsViewModel(
                        configRepository = container.configRepository,
                        sourceRepository = container.sourceRepository,
                        autoLoad = autoLoad
                    ) as T
                }
            }
        }
    }
}

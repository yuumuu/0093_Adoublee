package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.AnalysisRepository
import com.example.adoublee.data.repository.ConfigRepository
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AnalysesListData(
    val items: List<AnalysisDto>,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
)

class AnalysesViewModel(
    private val analysisRepository: AnalysisRepository,
    private val sourceRepository: SourceRepository,
    private val configRepository: ConfigRepository,
    autoLoad: Boolean = true,
    private val pollIntervalMs: Long = DEFAULT_POLL_INTERVAL_MS
) : ViewModel() {

    private val _listState = MutableStateFlow<UiState<AnalysesListData>>(UiState.Loading)
    val listState: StateFlow<UiState<AnalysesListData>> = _listState.asStateFlow()

    private val _selectedStatus = MutableStateFlow<String?>(null)
    val selectedStatus: StateFlow<String?> = _selectedStatus.asStateFlow()

    private val _availableSources = MutableStateFlow<List<SourceDto>>(emptyList())
    val availableSources: StateFlow<List<SourceDto>> = _availableSources.asStateFlow()

    private val _availableConfigs = MutableStateFlow<List<ConfigDto>>(emptyList())
    val availableConfigs: StateFlow<List<ConfigDto>> = _availableConfigs.asStateFlow()

    private val _detailState = MutableStateFlow<UiState<AnalysisDto>>(UiState.Loading)
    val detailState: StateFlow<UiState<AnalysisDto>> = _detailState.asStateFlow()

    private val _isPolling = MutableStateFlow(false)
    val isPolling: StateFlow<Boolean> = _isPolling.asStateFlow()

    private val _actionState = MutableStateFlow<UiState<AnalysisDto>?>(null)
    val actionState: StateFlow<UiState<AnalysisDto>?> = _actionState.asStateFlow()

    private val _deleteState = MutableStateFlow<UiState<Unit>?>(null)
    val deleteState: StateFlow<UiState<Unit>?> = _deleteState.asStateFlow()

    private var pollingJob: Job? = null
    private var hasLoaded = false

    init {
        if (autoLoad) {
            loadAnalyses()
        }
    }

    fun ensureLoaded() {
        if (!hasLoaded || _listState.value is UiState.Error) {
            loadAnalyses()
        }
    }

    fun resetState() {
        stopPolling()
        hasLoaded = false
        _selectedStatus.value = null
        _listState.value = UiState.Loading
        _availableSources.value = emptyList()
        _availableConfigs.value = emptyList()
        _detailState.value = UiState.Loading
        _actionState.value = null
        _deleteState.value = null
    }

    fun loadAnalyses() {
        hasLoaded = true
        viewModelScope.launch {
            _listState.value = UiState.Loading
            val result = analysisRepository.getAnalyses(
                status = _selectedStatus.value,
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
                            AnalysesListData(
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

    fun loadMoreAnalyses() {
        val current = (_listState.value as? UiState.Success)?.data ?: return
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _listState.value = UiState.Success(current.copy(isLoadingMore = true))
            val result = analysisRepository.getAnalyses(
                status = _selectedStatus.value,
                cursor = cursor,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    UiState.Success(
                        AnalysesListData(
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

    fun onStatusFilterChange(status: String?) {
        if (_selectedStatus.value == status) return
        _selectedStatus.value = status
        loadAnalyses()
    }

    fun loadFormOptions() {
        viewModelScope.launch {
            val sourcesDeferred = async { sourceRepository.getSources(perPage = OPTIONS_LIMIT) }
            val configsDeferred = async { configRepository.getConfigs(perPage = OPTIONS_LIMIT) }
            val sourcesResult = sourcesDeferred.await()
            val configsResult = configsDeferred.await()

            if (sourcesResult is ApiResult.Success) {
                _availableSources.value = sourcesResult.data.data
            }
            if (configsResult is ApiResult.Success) {
                _availableConfigs.value = configsResult.data.data
            }
        }
    }

    fun createAnalysis(sourceId: Long, configId: Long, context: String? = null) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            val result = analysisRepository.createAnalysis(
                sourceId = sourceId,
                configId = configId,
                aiConsent = true,
                context = context
            )
            _actionState.value = when (result) {
                is ApiResult.Success -> {
                    _detailState.value = UiState.Success(result.data)
                    UiState.Success(result.data)
                }
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    /**
     * Memeriksa status analisis setiap 3 detik selama status masih queued/processing
     * atau ringkasan AI masih pending. Berhenti otomatis saat layar ditutup.
     */
    fun startPolling(analysisId: Long) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            _isPolling.value = true
            try {
                if (_detailState.value !is UiState.Success ||
                    (_detailState.value as? UiState.Success)?.data?.id != analysisId
                ) {
                    _detailState.value = UiState.Loading
                }

                var result = analysisRepository.getAnalysis(analysisId)
                when (result) {
                    is ApiResult.Success -> _detailState.value = UiState.Success(result.data)
                    is ApiResult.Error -> {
                        _detailState.value = UiState.Error(result.message)
                        return@launch
                    }
                }

                var latest = (result as ApiResult.Success).data
                while (isActive && latest.shouldKeepPolling) {
                    delay(pollIntervalMs)
                    result = analysisRepository.getAnalysis(analysisId)
                    when (result) {
                        is ApiResult.Success -> {
                            latest = result.data
                            _detailState.value = UiState.Success(latest)
                        }
                        is ApiResult.Error -> {
                            _detailState.value = UiState.Error(result.message)
                            return@launch
                        }
                    }
                }
            } finally {
                _isPolling.value = false
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        _isPolling.value = false
    }

    fun retryAnalysis(id: Long) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            when (val result = analysisRepository.retryAnalysis(id)) {
                is ApiResult.Success -> {
                    _detailState.value = UiState.Success(result.data)
                    _actionState.value = UiState.Success(result.data)
                    startPolling(id)
                }
                is ApiResult.Error -> _actionState.value = UiState.Error(result.message)
            }
        }
    }

    fun updateAnalysis(id: Long, label: String?, configId: Long?) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            when (val result = analysisRepository.updateAnalysis(id, label, configId)) {
                is ApiResult.Success -> {
                    _detailState.value = UiState.Success(result.data)
                    _actionState.value = UiState.Success(result.data)
                    if (result.data.shouldKeepPolling) {
                        startPolling(id)
                    }
                }
                is ApiResult.Error -> _actionState.value = UiState.Error(result.message)
            }
        }
    }

    fun deleteAnalysis(id: Long) {
        stopPolling()
        viewModelScope.launch {
            _deleteState.value = UiState.Loading
            _deleteState.value = when (val result = analysisRepository.deleteAnalysis(id)) {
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

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    companion object {
        const val DEFAULT_POLL_INTERVAL_MS = 3_000L
        private const val PAGE_SIZE = 20
        private const val OPTIONS_LIMIT = 50

        fun factory(
            container: AppContainer,
            autoLoad: Boolean = false
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AnalysesViewModel(
                        analysisRepository = container.analysisRepository,
                        sourceRepository = container.sourceRepository,
                        configRepository = container.configRepository,
                        autoLoad = autoLoad
                    ) as T
                }
            }
        }
    }
}

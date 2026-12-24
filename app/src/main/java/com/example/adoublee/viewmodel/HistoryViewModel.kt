package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.repository.HistoryRepository
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class HistoryDatePreset {
    ALL,
    LAST_7_DAYS,
    LAST_30_DAYS,
    CUSTOM
}

data class HistoryListData(
    val allItems: List<AnalysisDto>,
    val visibleItems: List<AnalysisDto>,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
)

class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    autoLoad: Boolean = true
) : ViewModel() {

    private val _listState = MutableStateFlow<UiState<HistoryListData>>(UiState.Loading)
    val listState: StateFlow<UiState<HistoryListData>> = _listState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _datePreset = MutableStateFlow(HistoryDatePreset.ALL)
    val datePreset: StateFlow<HistoryDatePreset> = _datePreset.asStateFlow()

    private val _fromDate = MutableStateFlow<String?>(null)
    val fromDate: StateFlow<String?> = _fromDate.asStateFlow()

    private val _toDate = MutableStateFlow<String?>(null)
    val toDate: StateFlow<String?> = _toDate.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var hasLoaded = false

    init {
        if (autoLoad) {
            loadHistory()
        }
    }

    fun ensureLoaded() {
        if (!hasLoaded || _listState.value is UiState.Error) {
            loadHistory()
        }
    }

    fun resetState() {
        hasLoaded = false
        _searchQuery.value = ""
        _datePreset.value = HistoryDatePreset.ALL
        _fromDate.value = null
        _toDate.value = null
        _listState.value = UiState.Loading
        _actionMessage.value = null
    }

    fun loadHistory() {
        hasLoaded = true
        viewModelScope.launch {
            _listState.value = UiState.Loading
            val result = historyRepository.getHistory(
                from = _fromDate.value,
                to = _toDate.value,
                cursor = null,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val items = result.data.data
                    if (items.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(
                            HistoryListData(
                                allItems = items,
                                visibleItems = filterItems(items, _searchQuery.value),
                                nextCursor = result.data.nextCursor
                            )
                        )
                    }
                }
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun loadMoreHistory() {
        val current = (_listState.value as? UiState.Success)?.data ?: return
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _listState.value = UiState.Success(current.copy(isLoadingMore = true))
            val result = historyRepository.getHistory(
                from = _fromDate.value,
                to = _toDate.value,
                cursor = cursor,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val combined = current.allItems + result.data.data
                    UiState.Success(
                        HistoryListData(
                            allItems = combined,
                            visibleItems = filterItems(combined, _searchQuery.value),
                            nextCursor = result.data.nextCursor,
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
        val current = (_listState.value as? UiState.Success)?.data ?: return
        _listState.value = UiState.Success(
            current.copy(visibleItems = filterItems(current.allItems, query))
        )
    }

    fun onDatePresetChange(preset: HistoryDatePreset) {
        _datePreset.value = preset
        val today = LocalDate.now()
        when (preset) {
            HistoryDatePreset.ALL -> {
                _fromDate.value = null
                _toDate.value = null
                loadHistory()
            }
            HistoryDatePreset.LAST_7_DAYS -> {
                _fromDate.value = today.minusDays(6).toString()
                _toDate.value = today.toString()
                loadHistory()
            }
            HistoryDatePreset.LAST_30_DAYS -> {
                _fromDate.value = today.minusDays(29).toString()
                _toDate.value = today.toString()
                loadHistory()
            }
            HistoryDatePreset.CUSTOM -> Unit
        }
    }

    fun applyCustomDateRange(from: String?, to: String?) {
        _datePreset.value = HistoryDatePreset.CUSTOM
        _fromDate.value = from?.trim()?.takeIf { it.isNotEmpty() }
        _toDate.value = to?.trim()?.takeIf { it.isNotEmpty() }
        loadHistory()
    }

    fun hideHistoryItem(analysisId: Long) {
        viewModelScope.launch {
            _actionMessage.value = null
            when (val result = historyRepository.hideHistoryItem(analysisId)) {
                is ApiResult.Success -> {
                    val current = (_listState.value as? UiState.Success)?.data ?: return@launch
                    val remaining = current.allItems.filterNot { it.id == analysisId }
                    _listState.value = if (remaining.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(
                            current.copy(
                                allItems = remaining,
                                visibleItems = filterItems(remaining, _searchQuery.value)
                            )
                        )
                    }
                }
                is ApiResult.Error -> _actionMessage.value = result.message
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    private fun filterItems(items: List<AnalysisDto>, query: String): List<AnalysisDto> {
        val keyword = query.trim().lowercase()
        if (keyword.isEmpty()) return items
        return items.filter { item ->
            val labelText = item.label?.lowercase().orEmpty()
            val fallbackText = "analisis #${item.id}"
            val statusText = item.status.lowercase()
            labelText.contains(keyword) ||
                fallbackText.contains(keyword) ||
                statusText.contains(keyword)
        }
    }

    companion object {
        private const val PAGE_SIZE = 20

        fun factory(
            container: AppContainer,
            autoLoad: Boolean = false
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(
                        historyRepository = container.historyRepository,
                        autoLoad = autoLoad
                    ) as T
                }
            }
        }
    }
}

package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ShareDto
import com.example.adoublee.data.repository.DefaultShareRepository
import com.example.adoublee.data.repository.ReportRepository
import com.example.adoublee.data.repository.ShareRepository
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ShareSuccessType {
    EXPIRY_UPDATED,
    REVOKED
}

data class SharesListData(
    val items: List<ShareDto>,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
)

class SharesViewModel(
    private val shareRepository: ShareRepository,
    private val reportRepository: ReportRepository,
    autoLoad: Boolean = true
) : ViewModel() {

    private val _listState = MutableStateFlow<UiState<SharesListData>>(UiState.Loading)
    val listState: StateFlow<UiState<SharesListData>> = _listState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedStatus = MutableStateFlow<String?>(null)
    val selectedStatus: StateFlow<String?> = _selectedStatus.asStateFlow()

    private val _availableReports = MutableStateFlow<List<ReportDto>>(emptyList())
    val availableReports: StateFlow<List<ReportDto>> = _availableReports.asStateFlow()

    private val _createdShare = MutableStateFlow<CreatedShareResponseDto?>(null)
    val createdShare: StateFlow<CreatedShareResponseDto?> = _createdShare.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _successEvent = MutableStateFlow<ShareSuccessType?>(null)
    val successEvent: StateFlow<ShareSuccessType?> = _successEvent.asStateFlow()

    private var searchJob: Job? = null
    private var hasLoaded = false

    init {
        if (autoLoad) {
            loadAvailableReports()
            loadShares()
        }
    }

    fun ensureLoaded() {
        loadAvailableReports()
        if (!hasLoaded || _listState.value is UiState.Error) {
            loadShares()
        }
    }

    fun resetState() {
        searchJob?.cancel()
        hasLoaded = false
        _searchQuery.value = ""
        _selectedStatus.value = null
        _availableReports.value = emptyList()
        _listState.value = UiState.Loading
        _createdShare.value = null
        _isSubmitting.value = false
        _actionMessage.value = null
        _successEvent.value = null
    }

    fun loadShares() {
        hasLoaded = true
        viewModelScope.launch {
            _listState.value = UiState.Loading
            val result = shareRepository.getShares(
                search = _searchQuery.value,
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
                            SharesListData(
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

    fun loadMoreShares() {
        val current = (_listState.value as? UiState.Success)?.data ?: return
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _listState.value = UiState.Success(current.copy(isLoadingMore = true))
            val result = shareRepository.getShares(
                search = _searchQuery.value,
                status = _selectedStatus.value,
                cursor = cursor,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    UiState.Success(
                        SharesListData(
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

    fun loadAvailableReports() {
        viewModelScope.launch {
            val result = reportRepository.getReports(
                cursor = null,
                perPage = REPORT_PICKER_PAGE_SIZE
            )
            if (result is ApiResult.Success) {
                _availableReports.value = result.data.data
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            loadShares()
        }
    }

    fun onStatusFilterChange(status: String?) {
        if (_selectedStatus.value == status) return
        _selectedStatus.value = status
        loadShares()
    }

    fun createShare(reportId: Long, expiresInDays: Int) {
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionMessage.value = null
            when (val result = shareRepository.createShare(reportId, expiresInDays)) {
                is ApiResult.Success -> {
                    _createdShare.value = result.data
                    loadShares()
                }
                is ApiResult.Error -> {
                    _actionMessage.value = result.message
                }
            }
            _isSubmitting.value = false
        }
    }

    fun updateShareExpiry(id: Long, expiresInDays: Int) {
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionMessage.value = null
            when (val result = shareRepository.updateShare(id, expiresInDays)) {
                is ApiResult.Success -> {
                    replaceItemInList(result.data)
                    _successEvent.value = ShareSuccessType.EXPIRY_UPDATED
                }
                is ApiResult.Error -> _actionMessage.value = result.message
            }
            _isSubmitting.value = false
        }
    }

    fun revokeShare(id: Long) {
        viewModelScope.launch {
            _isSubmitting.value = true
            _actionMessage.value = null
            when (val result = shareRepository.revokeShare(id)) {
                is ApiResult.Success -> {
                    replaceItemInList(result.data)
                    _successEvent.value = ShareSuccessType.REVOKED
                }
                is ApiResult.Error -> _actionMessage.value = result.message
            }
            _isSubmitting.value = false
        }
    }

    fun dismissCreatedShare() {
        _createdShare.value = null
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearSuccessEvent() {
        _successEvent.value = null
    }

    private fun replaceItemInList(updated: ShareDto) {
        val current = (_listState.value as? UiState.Success)?.data ?: return
        val statusFilter = _selectedStatus.value
        val updatedItems = current.items
            .map { item -> if (item.id == updated.id) updated else item }
            .filter { item -> statusFilter == null || item.statusKey == statusFilter }
        _listState.value = if (updatedItems.isEmpty()) {
            UiState.Empty
        } else {
            UiState.Success(current.copy(items = updatedItems))
        }
    }

    companion object {
        val ALLOWED_EXPIRY_DAYS: List<Int> = DefaultShareRepository.ALLOWED_EXPIRY_DAYS
        private const val PAGE_SIZE = 20
        private const val REPORT_PICKER_PAGE_SIZE = 50
        private const val SEARCH_DEBOUNCE_MS = 350L

        fun factory(
            container: AppContainer,
            autoLoad: Boolean = false
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SharesViewModel(
                        shareRepository = container.shareRepository,
                        reportRepository = container.reportRepository,
                        autoLoad = autoLoad
                    ) as T
                }
            }
        }
    }
}

package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.repository.ReportRepository
import com.example.adoublee.data.storage.ExportedCsvFile
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class OfflineCsvPreviewState(
    val fileName: String,
    val rows: List<List<String>> = emptyList(),
    val isLoading: Boolean = false
)

data class ReportsListData(
    val items: List<ReportDto>,
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
)

data class ReportDetailData(
    val report: ReportDto,
    val groups: List<ReportGroupDto>,
    val nextGroupCursor: String? = null,
    val isLoadingMoreGroups: Boolean = false
)

class ReportsViewModel(
    private val reportRepository: ReportRepository,
    autoLoad: Boolean = true,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _listState = MutableStateFlow<UiState<ReportsListData>>(UiState.Loading)
    val listState: StateFlow<UiState<ReportsListData>> = _listState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _detailState = MutableStateFlow<UiState<ReportDetailData>>(UiState.Loading)
    val detailState: StateFlow<UiState<ReportDetailData>> = _detailState.asStateFlow()

    private val _exportedFiles = MutableStateFlow<List<ExportedCsvFile>>(emptyList())
    val exportedFiles: StateFlow<List<ExportedCsvFile>> = _exportedFiles.asStateFlow()

    private val _lastExportedFile = MutableStateFlow<ExportedCsvFile?>(null)
    val lastExportedFile: StateFlow<ExportedCsvFile?> = _lastExportedFile.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _exportError = MutableStateFlow<String?>(null)
    val exportError: StateFlow<String?> = _exportError.asStateFlow()

    private val _offlinePreviewState = MutableStateFlow<OfflineCsvPreviewState?>(null)
    val offlinePreviewState: StateFlow<OfflineCsvPreviewState?> = _offlinePreviewState.asStateFlow()

    private val _actionState = MutableStateFlow<UiState<ReportDto>?>(null)
    val actionState: StateFlow<UiState<ReportDto>?> = _actionState.asStateFlow()

    private val _deleteState = MutableStateFlow<UiState<Unit>?>(null)
    val deleteState: StateFlow<UiState<Unit>?> = _deleteState.asStateFlow()

    private var searchJob: Job? = null
    private var hasLoaded = false

    init {
        if (autoLoad) {
            loadReports()
            loadLocalExports()
        }
    }

    fun ensureLoaded() {
        loadLocalExports()
        if (!hasLoaded || _listState.value is UiState.Error) {
            loadReports()
        }
    }

    fun resetState() {
        searchJob?.cancel()
        hasLoaded = false
        _searchQuery.value = ""
        _listState.value = UiState.Loading
        _detailState.value = UiState.Loading
        _lastExportedFile.value = null
        _isExporting.value = false
        _exportError.value = null
        _offlinePreviewState.value = null
        _actionState.value = null
        _deleteState.value = null
    }

    fun loadReports() {
        hasLoaded = true
        viewModelScope.launch {
            _listState.value = UiState.Loading
            val result = reportRepository.getReports(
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
                            ReportsListData(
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

    fun loadMoreReports() {
        val current = (_listState.value as? UiState.Success)?.data ?: return
        val cursor = current.nextCursor ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _listState.value = UiState.Success(current.copy(isLoadingMore = true))
            val result = reportRepository.getReports(
                search = _searchQuery.value,
                cursor = cursor,
                perPage = PAGE_SIZE
            )
            _listState.value = when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    UiState.Success(
                        ReportsListData(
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
            loadReports()
        }
    }

    fun loadReportDetail(reportId: Long) {
        viewModelScope.launch {
            _detailState.value = UiState.Loading
            val reportDeferred = async { reportRepository.getReport(reportId) }
            val groupsDeferred = async { reportRepository.getReportGroups(reportId, cursor = null, perPage = PAGE_SIZE) }

            val reportResult = reportDeferred.await()
            val groupsResult = groupsDeferred.await()

            _detailState.value = when (reportResult) {
                is ApiResult.Success -> {
                    val groupsPage = (groupsResult as? ApiResult.Success)?.data
                    UiState.Success(
                        ReportDetailData(
                            report = reportResult.data,
                            groups = groupsPage?.data.orEmpty(),
                            nextGroupCursor = groupsPage?.nextCursor
                        )
                    )
                }
                is ApiResult.Error -> UiState.Error(reportResult.message)
            }
        }
    }

    fun loadMoreGroups(reportId: Long) {
        val current = (_detailState.value as? UiState.Success)?.data ?: return
        val cursor = current.nextGroupCursor ?: return
        if (current.isLoadingMoreGroups) return

        viewModelScope.launch {
            _detailState.value = UiState.Success(current.copy(isLoadingMoreGroups = true))
            val result = reportRepository.getReportGroups(reportId, cursor = cursor, perPage = PAGE_SIZE)
            _detailState.value = when (result) {
                is ApiResult.Success -> {
                    val page = result.data
                    UiState.Success(
                        current.copy(
                            groups = current.groups + page.data,
                            nextGroupCursor = page.nextCursor,
                            isLoadingMoreGroups = false
                        )
                    )
                }
                is ApiResult.Error -> UiState.Success(current.copy(isLoadingMoreGroups = false))
            }
        }
    }

    fun updateReport(id: Long, title: String?, notes: String?) {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            when (val result = reportRepository.updateReport(id, title, notes)) {
                is ApiResult.Success -> {
                    val current = (_detailState.value as? UiState.Success)?.data
                    if (current != null) {
                        _detailState.value = UiState.Success(current.copy(report = result.data))
                    }
                    _actionState.value = UiState.Success(result.data)
                }
                is ApiResult.Error -> _actionState.value = UiState.Error(result.message)
            }
        }
    }

    fun deleteReport(id: Long) {
        viewModelScope.launch {
            _deleteState.value = UiState.Loading
            _deleteState.value = when (val result = reportRepository.deleteReport(id)) {
                is ApiResult.Success -> UiState.Success(Unit)
                is ApiResult.Error -> UiState.Error(result.message)
            }
        }
    }

    fun exportReportCsv(reportId: Long, reportTitle: String) {
        viewModelScope.launch {
            _isExporting.value = true
            _exportError.value = null
            when (val result = reportRepository.exportReportCsv(reportId, reportTitle)) {
                is ApiResult.Success -> {
                    _lastExportedFile.value = result.data
                    loadLocalExports()
                }
                is ApiResult.Error -> _exportError.value = result.message
            }
            _isExporting.value = false
        }
    }

    fun loadLocalExports() {
        _exportedFiles.value = reportRepository.listLocalExports()
    }

    fun readLocalCsvRows(fileName: String): List<List<String>> {
        return reportRepository.readLocalCsvRows(fileName)
    }

    fun openLocalCsvPreview(fileName: String) {
        viewModelScope.launch {
            _offlinePreviewState.value = OfflineCsvPreviewState(
                fileName = fileName,
                isLoading = true
            )
            val rows = withContext(ioDispatcher) {
                reportRepository.readLocalCsvRows(fileName)
            }
            _offlinePreviewState.value = OfflineCsvPreviewState(
                fileName = fileName,
                rows = rows,
                isLoading = false
            )
        }
    }

    fun closeLocalCsvPreview() {
        _offlinePreviewState.value = null
    }

    suspend fun findReportIdByAnalysisId(analysisId: Long): Long? {
        val cached = (_listState.value as? UiState.Success)
            ?.data
            ?.items
            ?.firstOrNull { it.analysisId == analysisId }
            ?.id
        if (cached != null) return cached

        val result = reportRepository.getReports(cursor = null, perPage = 50)
        return (result as? ApiResult.Success)
            ?.data
            ?.data
            ?.firstOrNull { it.analysisId == analysisId }
            ?.id
    }

    fun deleteLocalExport(fileName: String) {
        reportRepository.deleteLocalExport(fileName)
        loadLocalExports()
    }

    fun getLocalExportFile(fileName: String): File? {
        return reportRepository.getLocalExportFile(fileName)
    }

    fun clearExportEvent() {
        _lastExportedFile.value = null
        _exportError.value = null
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
                    return ReportsViewModel(
                        reportRepository = container.reportRepository,
                        autoLoad = autoLoad
                    ) as T
                }
            }
        }
    }
}

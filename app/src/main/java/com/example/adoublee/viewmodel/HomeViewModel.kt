package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.api.ReportApi
import com.example.adoublee.data.api.safeApiCall
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

data class HomeData(
    val recentSources: List<SourceDto>,
    val recentReports: List<ReportDto>
)

class HomeViewModel(
    private val sourceRepository: SourceRepository,
    private val reportApi: ReportApi,
    private val json: Json = ApiClient.defaultJson
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<HomeData>>(UiState.Loading)
    val uiState: StateFlow<UiState<HomeData>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        loadHome(isRefresh = false)
    }

    fun loadHome(isRefresh: Boolean = true) {
        viewModelScope.launch {
            if (isRefresh) {
                _isRefreshing.value = true
            } else {
                _uiState.value = UiState.Loading
            }

            val sourcesDeferred = async { sourceRepository.getSources(perPage = RECENT_LIMIT) }
            val reportsDeferred = async {
                safeApiCall(json) { reportApi.getReports(perPage = RECENT_LIMIT) }
            }

            val sourcesResult = sourcesDeferred.await()
            val reportsResult = reportsDeferred.await()

            val sources = (sourcesResult as? ApiResult.Success)?.data?.data.orEmpty()
            val reports = (reportsResult as? ApiResult.Success)?.data?.data.orEmpty()

            _uiState.value = when {
                sourcesResult is ApiResult.Error && reportsResult is ApiResult.Error -> {
                    UiState.Error(sourcesResult.message)
                }
                sources.isEmpty() && reports.isEmpty() -> {
                    UiState.Empty
                }
                else -> {
                    UiState.Success(
                        HomeData(
                            recentSources = sources,
                            recentReports = reports
                        )
                    )
                }
            }
            _isRefreshing.value = false
        }
    }

    companion object {
        private const val RECENT_LIMIT = 5

        fun factory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(
                        sourceRepository = container.sourceRepository,
                        reportApi = container.apiClient.reportApi,
                        json = container.apiClient.json
                    ) as T
                }
            }
        }
    }
}

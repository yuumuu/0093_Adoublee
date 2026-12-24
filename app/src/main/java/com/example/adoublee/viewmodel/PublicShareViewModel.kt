package com.example.adoublee.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.PublicShareDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.data.repository.ShareRepository
import com.example.adoublee.di.AppContainer
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PublicShareData(
    val report: PublicShareDto,
    val groups: List<ReportGroupDto>,
    val nextGroupCursor: String? = null,
    val isLoadingMoreGroups: Boolean = false
)

sealed interface PublicShareUiState {
    data object Loading : PublicShareUiState
    data object NotAvailable : PublicShareUiState
    data class Error(val message: String) : PublicShareUiState
    data class Success(val data: PublicShareData) : PublicShareUiState
}

class PublicShareViewModel(
    private val shareRepository: ShareRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<PublicShareUiState>(PublicShareUiState.Loading)
    val uiState: StateFlow<PublicShareUiState> = _uiState.asStateFlow()

    fun loadPublicShare(token: String) {
        val cleanedToken = token.trim()
        if (cleanedToken.isEmpty()) {
            _uiState.value = PublicShareUiState.NotAvailable
            return
        }

        viewModelScope.launch {
            _uiState.value = PublicShareUiState.Loading
            val reportDeferred = async { shareRepository.getPublicShare(cleanedToken) }
            val groupsDeferred = async {
                shareRepository.getPublicShareGroups(
                    token = cleanedToken,
                    cursor = null,
                    perPage = PAGE_SIZE
                )
            }

            val reportResult = reportDeferred.await()
            val groupsResult = groupsDeferred.await()

            _uiState.value = when (reportResult) {
                is ApiResult.Success -> {
                    val report = reportResult.data
                    val page = (groupsResult as? ApiResult.Success)?.data
                    val groups = page?.data ?: report.groups
                    PublicShareUiState.Success(
                        PublicShareData(
                            report = report,
                            groups = groups,
                            nextGroupCursor = page?.nextCursor
                        )
                    )
                }
                is ApiResult.Error -> {
                    if (reportResult.httpStatus == 404 || reportResult.code == CODE_NOT_AVAILABLE) {
                        PublicShareUiState.NotAvailable
                    } else {
                        PublicShareUiState.Error(reportResult.message)
                    }
                }
            }
        }
    }

    fun loadMoreGroups(token: String) {
        val current = (_uiState.value as? PublicShareUiState.Success)?.data ?: return
        val cursor = current.nextGroupCursor ?: return
        if (current.isLoadingMoreGroups) return

        viewModelScope.launch {
            _uiState.value = PublicShareUiState.Success(current.copy(isLoadingMoreGroups = true))
            val result = shareRepository.getPublicShareGroups(
                token = token.trim(),
                cursor = cursor,
                perPage = PAGE_SIZE
            )
            _uiState.value = when (result) {
                is ApiResult.Success -> PublicShareUiState.Success(
                    current.copy(
                        groups = current.groups + result.data.data,
                        nextGroupCursor = result.data.nextCursor,
                        isLoadingMoreGroups = false
                    )
                )
                is ApiResult.Error -> PublicShareUiState.Success(current.copy(isLoadingMoreGroups = false))
            }
        }
    }

    companion object {
        private const val PAGE_SIZE = 20
        private const val CODE_NOT_AVAILABLE = "SHARE_NOT_AVAILABLE"

        fun factory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PublicShareViewModel(
                        shareRepository = container.shareRepository
                    ) as T
                }
            }
        }
    }
}

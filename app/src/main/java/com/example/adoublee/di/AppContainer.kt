package com.example.adoublee.di

import android.content.Context
import com.example.adoublee.BuildConfig
import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ServerEndpointManager
import com.example.adoublee.data.repository.AnalysisRepository
import com.example.adoublee.data.repository.AuthRepository
import com.example.adoublee.data.repository.ConfigRepository
import com.example.adoublee.data.repository.DefaultAnalysisRepository
import com.example.adoublee.data.repository.DefaultAuthRepository
import com.example.adoublee.data.repository.DefaultConfigRepository
import com.example.adoublee.data.repository.DefaultHistoryRepository
import com.example.adoublee.data.repository.DefaultReportRepository
import com.example.adoublee.data.repository.DefaultShareRepository
import com.example.adoublee.data.repository.DefaultSourceRepository
import com.example.adoublee.data.repository.HistoryRepository
import com.example.adoublee.data.repository.ReportRepository
import com.example.adoublee.data.repository.ShareRepository
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.data.storage.AppPreferencesStore
import com.example.adoublee.data.storage.CryptoManager
import com.example.adoublee.data.storage.CsvFileStore
import com.example.adoublee.data.storage.DataStoreAppPreferences
import com.example.adoublee.data.storage.EncryptedTokenStorage
import com.example.adoublee.data.storage.LocalCsvStorage
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.TokenStore

/**
 * Container Manual DI untuk mengelola seluruh dependensi inti aplikasi:
 * enkripsi token Android Keystore, preferensi DataStore, penyimpanan CSV offline,
 * `ApiClient` (Retrofit + OkHttp), serta seluruh repository fitur.
 */
class AppContainer(
    val applicationContext: Context,
    val baseUrl: String = BuildConfig.BASE_URL
) {
    val cryptoManager: CryptoManager by lazy {
        CryptoManager()
    }

    val tokenStore: TokenStore by lazy {
        EncryptedTokenStorage(
            context = applicationContext,
            cryptoManager = cryptoManager
        )
    }

    val sessionManager: SessionManager by lazy {
        SessionManager()
    }

    val serverEndpointManager: ServerEndpointManager by lazy {
        ServerEndpointManager(
            cloudBaseUrl = BuildConfig.CLOUD_BASE_URL,
            localEmulatorBaseUrl = BuildConfig.LOCAL_EMULATOR_BASE_URL,
            localDeviceBaseUrl = BuildConfig.LOCAL_DEVICE_BASE_URL
        )
    }

    val apiClient: ApiClient by lazy {
        ApiClient(
            baseUrl = baseUrl,
            tokenStore = tokenStore,
            sessionManager = sessionManager,
            baseUrlProvider = { serverEndpointManager.currentBaseUrl() }
        )
    }

    val authRepository: AuthRepository by lazy {
        DefaultAuthRepository(
            authApi = apiClient.authApi,
            tokenStore = tokenStore,
            sessionManager = sessionManager,
            json = apiClient.json
        )
    }

    val sourceRepository: SourceRepository by lazy {
        DefaultSourceRepository(
            sourceApi = apiClient.sourceApi,
            json = apiClient.json
        )
    }

    val configRepository: ConfigRepository by lazy {
        DefaultConfigRepository(
            configApi = apiClient.configApi,
            json = apiClient.json
        )
    }

    val analysisRepository: AnalysisRepository by lazy {
        DefaultAnalysisRepository(
            analysisApi = apiClient.analysisApi,
            json = apiClient.json
        )
    }

    val csvFileStore: CsvFileStore by lazy {
        LocalCsvStorage(applicationContext)
    }

    val reportRepository: ReportRepository by lazy {
        DefaultReportRepository(
            reportApi = apiClient.reportApi,
            csvFileStore = csvFileStore,
            json = apiClient.json
        )
    }

    val shareRepository: ShareRepository by lazy {
        DefaultShareRepository(
            shareApi = apiClient.shareApi,
            publicShareApi = apiClient.publicShareApi,
            json = apiClient.json
        )
    }

    val historyRepository: HistoryRepository by lazy {
        DefaultHistoryRepository(
            historyApi = apiClient.historyApi,
            json = apiClient.json
        )
    }

    val appPreferences: AppPreferencesStore by lazy {
        DataStoreAppPreferences(applicationContext)
    }
}

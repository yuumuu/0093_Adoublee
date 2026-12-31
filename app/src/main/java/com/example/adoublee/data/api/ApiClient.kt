package com.example.adoublee.data.api

import com.example.adoublee.BuildConfig
import com.example.adoublee.data.dto.RefreshRequestDto
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.TokenStore
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient(
    baseUrl: String,
    tokenStore: TokenStore,
    sessionManager: SessionManager,
    val json: Json = defaultJson,
    private val baseUrlProvider: (() -> String)? = null
) {
    private val normalizedBaseUrl = if (baseUrl.endsWith('/')) baseUrl else "$baseUrl/"
    private val jsonMediaType = "application/json; charset=UTF8".toMediaType()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Hanya level BASIC saat debug agar token JWT & kata sandi tidak pernah tertulis di log.
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    // Client polos khusus untuk POST /auth/refresh agar tidak memicu loop interceptor/authenticator.
    private val refreshClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .apply {
            baseUrlProvider?.let { addInterceptor(DynamicBaseUrlInterceptor(it)) }
        }
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(loggingInterceptor)
        .build()

    private val publicRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl(normalizedBaseUrl)
        .client(refreshClient)
        .addConverterFactory(json.asConverterFactory(jsonMediaType))
        .build()

    private val refreshApi: AuthApi = publicRetrofit.create(AuthApi::class.java)

    private val authenticator = TokenRefreshAuthenticator(
        tokenStore = tokenStore,
        refreshCall = { refreshToken ->
            refreshApi.refresh(RefreshRequestDto(refreshToken = refreshToken))
        },
        onSessionExpired = {
            sessionManager.onSessionExpired()
        }
    )

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .apply {
            baseUrlProvider?.let { addInterceptor(DynamicBaseUrlInterceptor(it)) }
        }
        .addInterceptor(AuthInterceptor(tokenStore))
        .authenticator(authenticator)
        .addInterceptor(loggingInterceptor)
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(normalizedBaseUrl)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory(jsonMediaType))
        .build()

    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val sourceApi: SourceApi = retrofit.create(SourceApi::class.java)
    val configApi: ConfigApi = retrofit.create(ConfigApi::class.java)
    val analysisApi: AnalysisApi = retrofit.create(AnalysisApi::class.java)
    val reportApi: ReportApi = retrofit.create(ReportApi::class.java)
    val shareApi: ShareApi = retrofit.create(ShareApi::class.java)
    val historyApi: HistoryApi = retrofit.create(HistoryApi::class.java)
    val publicShareApi: PublicShareApi = publicRetrofit.create(PublicShareApi::class.java)

    companion object {
        private const val CONNECT_TIMEOUT_SECONDS = 30L
        private const val READ_TIMEOUT_SECONDS = 90L
        private const val WRITE_TIMEOUT_SECONDS = 60L

        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
            coerceInputValues = true
        }
    }
}

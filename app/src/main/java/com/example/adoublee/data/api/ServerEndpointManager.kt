package com.example.adoublee.data.api

import android.os.Build
import com.example.adoublee.BuildConfig
import com.example.adoublee.data.storage.ServerMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Mengelola pemilihan Base URL API secara dinamis antara server lokal
 * (`10.0.2.2:8000` untuk emulator / `127.0.0.1:8000` untuk HP via ADB reverse)
 * dan server produksi Wasmer Edge (`https://adoublee.wasmer.app/api/v1/`).
 */
class ServerEndpointManager(
    cloudBaseUrl: String,
    localEmulatorBaseUrl: String,
    localDeviceBaseUrl: String,
    private val allowLocalInAuto: Boolean = BuildConfig.DEBUG,
    private val isEmulator: () -> Boolean = ::isAndroidEmulator,
    private val tcpProbe: (host: String, port: Int, timeoutMs: Int) -> Boolean = ::probeTcpSocket,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val cloudUrl = normalizeBaseUrl(cloudBaseUrl)
    private val emulatorUrl = normalizeBaseUrl(localEmulatorBaseUrl)
    private val deviceUrl = normalizeBaseUrl(localDeviceBaseUrl)

    private val _activeBaseUrl = MutableStateFlow(cloudUrl)
    val activeBaseUrl: StateFlow<String> = _activeBaseUrl.asStateFlow()

    private val _isLocalActive = MutableStateFlow(false)
    val isLocalActive: StateFlow<Boolean> = _isLocalActive.asStateFlow()

    fun currentBaseUrl(): String = _activeBaseUrl.value

    suspend fun resolve(mode: ServerMode): String = withContext(ioDispatcher) {
        val candidates = if (isEmulator()) {
            listOf(emulatorUrl, deviceUrl)
        } else {
            listOf(deviceUrl)
        }

        val (selectedUrl, isLocal) = when (mode) {
            ServerMode.CLOUD -> cloudUrl to false
            ServerMode.LOCAL -> {
                val reachable = candidates.firstOrNull { isReachable(it) }
                (reachable ?: candidates.first()) to true
            }
            ServerMode.AUTO -> {
                if (!allowLocalInAuto) {
                    cloudUrl to false
                } else {
                    val reachable = candidates.firstOrNull { isReachable(it) }
                    if (reachable != null) {
                        reachable to true
                    } else {
                        cloudUrl to false
                    }
                }
            }
        }

        _activeBaseUrl.value = selectedUrl
        _isLocalActive.value = isLocal
        selectedUrl
    }

    private fun isReachable(baseUrl: String): Boolean {
        val parsed = baseUrl.toHttpUrlOrNull() ?: return false
        return tcpProbe(parsed.host, parsed.port, PROBE_TIMEOUT_MS)
    }

    companion object {
        private const val PROBE_TIMEOUT_MS = 450

        fun normalizeBaseUrl(url: String): String {
            return if (url.endsWith('/')) url else "$url/"
        }
    }
}

/**
 * Mengarahkan ulang scheme, host, dan port setiap request OkHttp ke URL aktif
 * dari [ServerEndpointManager] tanpa perlu membuat ulang instance Retrofit.
 */
class DynamicBaseUrlInterceptor(
    private val baseUrlProvider: () -> String
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val targetBase = baseUrlProvider().toHttpUrlOrNull() ?: return chain.proceed(original)

        val updatedUrl = original.url.newBuilder()
            .scheme(targetBase.scheme)
            .host(targetBase.host)
            .port(targetBase.port)
            .build()

        val updatedRequest = original.newBuilder()
            .url(updatedUrl)
            .build()

        return chain.proceed(updatedRequest)
    }
}

private fun probeTcpSocket(host: String, port: Int, timeoutMs: Int): Boolean {
    return try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), timeoutMs)
        }
        true
    } catch (_: Exception) {
        false
    }
}

private fun isAndroidEmulator(): Boolean {
    return Build.FINGERPRINT.startsWith("generic") ||
        Build.FINGERPRINT.startsWith("unknown") ||
        Build.MODEL.contains("google_sdk") ||
        Build.MODEL.contains("Emulator") ||
        Build.MODEL.contains("Android SDK built for x86") ||
        Build.MANUFACTURER.contains("Genymotion") ||
        (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
        Build.PRODUCT == "google_sdk" ||
        Build.PRODUCT.startsWith("sdk_gphone")
}

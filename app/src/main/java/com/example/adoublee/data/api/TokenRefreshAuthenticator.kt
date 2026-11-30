package com.example.adoublee.data.api

import com.example.adoublee.data.dto.TokenResponseDto
import com.example.adoublee.data.storage.TokenStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * Memperbarui access token secara otomatis saat menerima HTTP 401.
 * Menggunakan Mutex (single-flight) agar beberapa request paralel hanya memicu
 * SATU panggilan `POST /auth/refresh` (karena refresh token bersifat sekali pakai).
 */
class TokenRefreshAuthenticator(
    private val tokenStore: TokenStore,
    private val refreshCall: suspend (refreshToken: String) -> TokenResponseDto?,
    private val onSessionExpired: () -> Unit
) : Authenticator {

    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (EXCLUDED_PATH_MARKERS.any { marker -> path.contains(marker) }) {
            return null
        }

        // Hindari loop tanpa batas jika request hasil retry tetap 401
        if (responseCount(response) >= MAX_RETRY_RESPONSES) {
            return null
        }

        return runBlocking {
            mutex.withLock {
                val failedToken = response.request.header("Authorization")
                    ?.removePrefix("Bearer ")
                    ?.trim()

                val latestAccessToken = tokenStore.getAccessToken()
                if (!latestAccessToken.isNullOrBlank() && latestAccessToken != failedToken) {
                    // Request lain sudah berhasil memperbarui token; langsung pakai token terbaru.
                    return@withLock response.request.newBuilder()
                        .header("Authorization", "Bearer $latestAccessToken")
                        .build()
                }

                val refreshToken = tokenStore.getRefreshToken()
                if (refreshToken.isNullOrBlank()) {
                    tokenStore.clearTokens()
                    onSessionExpired()
                    return@withLock null
                }

                val refreshed = runCatching { refreshCall(refreshToken) }.getOrNull()
                if (refreshed == null || refreshed.accessToken.isBlank()) {
                    tokenStore.clearTokens()
                    onSessionExpired()
                    return@withLock null
                }

                tokenStore.saveTokens(
                    accessToken = refreshed.accessToken,
                    refreshToken = refreshed.refreshToken
                )

                response.request.newBuilder()
                    .header("Authorization", "Bearer ${refreshed.accessToken}")
                    .build()
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var current = response.priorResponse
        while (current != null) {
            count++
            current = current.priorResponse
        }
        return count
    }

    companion object {
        private const val MAX_RETRY_RESPONSES = 2
        private val EXCLUDED_PATH_MARKERS = listOf(
            "/auth/login",
            "/auth/register",
            "/auth/refresh",
            "/auth/logout",
            "/public/shares/"
        )
    }
}

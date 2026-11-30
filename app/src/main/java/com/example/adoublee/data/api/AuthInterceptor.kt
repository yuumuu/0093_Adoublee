package com.example.adoublee.data.api

import com.example.adoublee.data.storage.TokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Menambahkan header `Accept: application/json` dan `Authorization: Bearer <token>`
 * pada seluruh endpoint yang memerlukan autentikasi.
 */
class AuthInterceptor(
    private val tokenStore: TokenStore
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath

        val builder = original.newBuilder()
            .header("Accept", "application/json")

        val shouldSkipAuth = PUBLIC_PATH_MARKERS.any { marker -> path.contains(marker) }
        if (!shouldSkipAuth && original.header("Authorization") == null) {
            val accessToken = runBlocking { tokenStore.getAccessToken() }
            if (!accessToken.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $accessToken")
            }
        }

        return chain.proceed(builder.build())
    }

    companion object {
        val PUBLIC_PATH_MARKERS = listOf(
            "/auth/login",
            "/auth/register",
            "/auth/refresh",
            "/public/shares/"
        )
    }
}

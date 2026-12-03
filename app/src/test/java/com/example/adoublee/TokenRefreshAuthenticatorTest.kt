package com.example.adoublee

import com.example.adoublee.data.api.AuthInterceptor
import com.example.adoublee.data.api.TokenRefreshAuthenticator
import com.example.adoublee.data.dto.TokenResponseDto
import com.example.adoublee.data.storage.TokenStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

private class FakeTokenStore(
    @Volatile var accessToken: String? = null,
    @Volatile var refreshToken: String? = null
) : TokenStore {
    override suspend fun getAccessToken(): String? = accessToken
    override suspend fun getRefreshToken(): String? = refreshToken
    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        this.accessToken = accessToken
        this.refreshToken = refreshToken
    }

    override suspend fun clearTokens() {
        accessToken = null
        refreshToken = null
    }
}

class TokenRefreshAuthenticatorTest {

    private lateinit var server: MockWebServer

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun concurrent401_triggersSingleRefreshOnly() {
        val tokenStore = FakeTokenStore(
            accessToken = "old-access",
            refreshToken = "old-refresh"
        )
        val refreshCount = AtomicInteger(0)
        val sessionExpired = AtomicBoolean(false)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val auth = request.getHeader("Authorization")
                return if (auth == "Bearer new-access") {
                    MockResponse().setResponseCode(200).setBody("""{"data":"ok"}""")
                } else {
                    MockResponse().setResponseCode(401).setBody("""{"status":401}""")
                }
            }
        }

        val authenticator = TokenRefreshAuthenticator(
            tokenStore = tokenStore,
            refreshCall = {
                refreshCount.incrementAndGet()
                delay(120)
                TokenResponseDto(
                    accessToken = "new-access",
                    refreshToken = "new-refresh"
                )
            },
            onSessionExpired = { sessionExpired.set(true) }
        )

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore))
            .authenticator(authenticator)
            .build()

        val executor = Executors.newFixedThreadPool(2)
        val url = server.url("/api/v1/sources")
        val tasks = listOf(
            Callable { client.newCall(Request.Builder().url(url).build()).execute().use { it.code } },
            Callable { client.newCall(Request.Builder().url(url).build()).execute().use { it.code } }
        )

        val codes = executor.invokeAll(tasks).map { it.get() }
        executor.shutdown()

        assertEquals(listOf(200, 200), codes)
        assertEquals(1, refreshCount.get())
        assertEquals("new-access", tokenStore.accessToken)
        assertEquals("new-refresh", tokenStore.refreshToken)
        assertTrue(!sessionExpired.get())
    }

    @Test
    fun refreshFailure_clearsTokensAndNotifiesSessionExpired() {
        val tokenStore = FakeTokenStore(
            accessToken = "expired-access",
            refreshToken = "revoked-refresh"
        )
        val sessionExpired = AtomicBoolean(false)

        server.enqueue(MockResponse().setResponseCode(401))

        val authenticator = TokenRefreshAuthenticator(
            tokenStore = tokenStore,
            refreshCall = { null },
            onSessionExpired = { sessionExpired.set(true) }
        )

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore))
            .authenticator(authenticator)
            .build()

        val code = client.newCall(
            Request.Builder().url(server.url("/api/v1/me")).build()
        ).execute().use { it.code }

        assertEquals(401, code)
        assertNull(runBlocking { tokenStore.getAccessToken() })
        assertNull(runBlocking { tokenStore.getRefreshToken() })
        assertTrue(sessionExpired.get())
    }

    @Test
    fun login401_doesNotTriggerRefresh() {
        val tokenStore = FakeTokenStore(
            accessToken = "old-access",
            refreshToken = "old-refresh"
        )
        val refreshCount = AtomicInteger(0)

        server.enqueue(MockResponse().setResponseCode(401))

        val authenticator = TokenRefreshAuthenticator(
            tokenStore = tokenStore,
            refreshCall = {
                refreshCount.incrementAndGet()
                TokenResponseDto(accessToken = "new-access", refreshToken = "new-refresh")
            },
            onSessionExpired = {}
        )

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore))
            .authenticator(authenticator)
            .build()

        val code = client.newCall(
            Request.Builder().url(server.url("/api/v1/auth/login")).build()
        ).execute().use { it.code }

        assertEquals(401, code)
        assertEquals(0, refreshCount.get())
    }
}

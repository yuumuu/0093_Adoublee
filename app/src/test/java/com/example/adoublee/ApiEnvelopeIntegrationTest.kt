package com.example.adoublee

import com.example.adoublee.data.api.ApiClient
import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.repository.DefaultAnalysisRepository
import com.example.adoublee.data.repository.DefaultAuthRepository
import com.example.adoublee.data.repository.DefaultHistoryRepository
import com.example.adoublee.data.repository.DefaultReportRepository
import com.example.adoublee.data.repository.DefaultShareRepository
import com.example.adoublee.data.storage.LocalCsvStorage
import com.example.adoublee.data.storage.SessionManager
import com.example.adoublee.data.storage.TokenStore
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private class IntegrationTokenStore(
    var access: String? = "active_access_token",
    var refresh: String? = "active_refresh_token"
) : TokenStore {
    override suspend fun getAccessToken(): String? = access
    override suspend fun getRefreshToken(): String? = refresh
    override suspend fun saveTokens(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
    }

    override suspend fun clearTokens() {
        access = null
        refresh = null
    }
}

class ApiEnvelopeIntegrationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var tokenStore: IntegrationTokenStore
    private lateinit var sessionManager: SessionManager
    private lateinit var apiClient: ApiClient

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        tokenStore = IntegrationTokenStore()
        sessionManager = SessionManager()
        apiClient = ApiClient(
            baseUrl = server.url("/api/v1/").toString(),
            tokenStore = tokenStore,
            sessionManager = sessionManager
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun createShare_parsesFlatJsonAndSendsBearerToken() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "token": "flat_token_abc123",
                      "url": "https://adoublee.test/api/v1/public/shares/flat_token_abc123",
                      "expires_at": "2026-12-30T10:00:00Z",
                      "share": {
                        "id": 7,
                        "report_id": 12,
                        "expires_at": "2026-12-30T10:00:00Z",
                        "revoked_at": null,
                        "is_active": true
                      }
                    }
                    """.trimIndent()
                )
        )

        val repo = DefaultShareRepository(apiClient.shareApi, apiClient.publicShareApi, apiClient.json)
        val result = repo.createShare(reportId = 12L, expiresInDays = 7)

        assertTrue(result is ApiResult.Success)
        val created = (result as ApiResult.Success).data
        assertEquals("flat_token_abc123", created.token)
        assertEquals("adoublee://share/flat_token_abc123", created.deepLinkUrl)
        assertEquals(7L, created.share.id)

        val recorded = server.takeRequest()
        assertEquals("POST", recorded.method)
        assertEquals("/api/v1/shares", recorded.path)
        assertEquals("Bearer active_access_token", recorded.getHeader("Authorization"))
    }

    @Test
    fun updateAndRevokeShare_parseWrappedDataEnvelope() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "data": {
                        "id": 7,
                        "report_id": 12,
                        "expires_at": "2027-01-20T10:00:00Z",
                        "revoked_at": null,
                        "is_active": true
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "data": {
                        "id": 7,
                        "report_id": 12,
                        "expires_at": "2027-01-20T10:00:00Z",
                        "revoked_at": "2026-12-28T10:00:00Z",
                        "is_active": false
                      }
                    }
                    """.trimIndent()
                )
        )

        val repo = DefaultShareRepository(apiClient.shareApi, apiClient.publicShareApi, apiClient.json)
        val updated = repo.updateShare(id = 7L, expiresInDays = 30)
        assertTrue(updated is ApiResult.Success)
        assertEquals("2027-01-20T10:00:00Z", (updated as ApiResult.Success).data.expiresAt)

        val revoked = repo.revokeShare(id = 7L)
        assertTrue(revoked is ApiResult.Success)
        assertEquals("revoked", (revoked as ApiResult.Success).data.statusKey)
    }

    @Test
    fun getReports_parsesLaravelCursorPaginator() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "data": [
                        {
                          "id": 10,
                          "analysis_id": 5,
                          "title": "Audit Pelanggan Q4",
                          "duplicate_group_count": 3,
                          "affected_row_count": 8
                        }
                      ],
                      "per_page": 20,
                      "next_cursor": "eyJpZCI6MTB9",
                      "prev_cursor": null
                    }
                    """.trimIndent()
                )
        )

        val storage = LocalCsvStorage(tempFolder.newFolder("integration_csv"))
        val repo = DefaultReportRepository(apiClient.reportApi, storage, apiClient.json)
        val result = repo.getReports(search = "Pelanggan", perPage = 20)

        assertTrue(result is ApiResult.Success)
        val page = (result as ApiResult.Success).data
        assertEquals(1, page.data.size)
        assertEquals("Audit Pelanggan Q4", page.data.first().title)
        assertEquals("eyJpZCI6MTB9", page.nextCursor)
        assertEquals(20, page.perPage)
    }

    @Test
    fun publicShareApi_doesNotSendAuthorizationHeaderEvenWhenLoggedIn() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "title": "Laporan Publik Tamu",
                      "summary": "Terdapat 2 baris duplikat.",
                      "ai_generated": true,
                      "duplicate_group_count": 1,
                      "affected_row_count": 2,
                      "groups": [
                        {
                          "key_value": "dup@example.com",
                          "row_numbers": [2, 5],
                          "row_count": 2
                        }
                      ],
                      "notes": "Read-only"
                    }
                    """.trimIndent()
                )
        )

        val repo = DefaultShareRepository(apiClient.shareApi, apiClient.publicShareApi, apiClient.json)
        val result = repo.getPublicShare("guest_token_999")

        assertTrue(result is ApiResult.Success)
        val payload = (result as ApiResult.Success).data
        assertEquals("Laporan Publik Tamu", payload.title)
        assertEquals(1, payload.groups.size)

        val recorded = server.takeRequest()
        assertEquals("/api/v1/public/shares/guest_token_999", recorded.path)
        assertNull(recorded.getHeader("Authorization"))
    }

    @Test
    fun publicShareApi_404ParsesProblemDetailsWithoutRefreshingToken() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .addHeader("Content-Type", "application/problem+json")
                .setBody(
                    """
                    {
                      "type": "https://adoublee.api/problems/share-not-available",
                      "title": "Not found",
                      "status": 404,
                      "detail": "Tautan tidak tersedia.",
                      "code": "SHARE_NOT_AVAILABLE"
                    }
                    """.trimIndent()
                )
        )

        val repo = DefaultShareRepository(apiClient.shareApi, apiClient.publicShareApi, apiClient.json)
        val result = repo.getPublicShare("invalid_token")

        assertTrue(result is ApiResult.Error)
        val error = result as ApiResult.Error
        assertEquals(404, error.httpStatus)
        assertEquals("SHARE_NOT_AVAILABLE", error.code)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun deleteHistory204AndDeleteAccount409_handleVoidResponsesProperly() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(
            MockResponse()
                .setResponseCode(409)
                .addHeader("Content-Type", "application/problem+json")
                .setBody(
                    """
                    {
                      "type": "https://adoublee.api/problems/conflict",
                      "title": "Conflict",
                      "status": 409,
                      "detail": "Tidak dapat menghapus akun karena masih ada analisis yang berjalan.",
                      "code": "CONFLICT"
                    }
                    """.trimIndent()
                )
        )

        val historyRepo = DefaultHistoryRepository(apiClient.historyApi, apiClient.json)
        val hideResult = historyRepo.hideHistoryItem(42L)
        assertTrue(hideResult is ApiResult.Success)

        val authRepo = DefaultAuthRepository(apiClient.authApi, tokenStore, sessionManager, apiClient.json)
        val deleteResult = authRepo.deleteAccount("password123")
        assertTrue(deleteResult is ApiResult.Error)
        val error = deleteResult as ApiResult.Error
        assertEquals(409, error.httpStatus)
        assertTrue(error.message.contains("analisis yang berjalan", ignoreCase = true))
        assertEquals("active_access_token", tokenStore.access)
    }

    @Test
    fun createAnalysis_serializesAiConsentTrueOnTheWire() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(202)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": 99,
                      "source_id": 1,
                      "config_id": 2,
                      "status": "queued",
                      "ai_status": "pending"
                    }
                    """.trimIndent()
                )
        )

        val repo = DefaultAnalysisRepository(apiClient.analysisApi, apiClient.json)
        val result = repo.createAnalysis(sourceId = 1L, configId = 2L, aiConsent = true)
        assertTrue(result is ApiResult.Success)

        val recorded = server.takeRequest()
        val body = recorded.body.readUtf8()
        assertEquals("POST", recorded.method)
        assertEquals("/api/v1/analyses", recorded.path)
        assertTrue(body.contains("\"source_id\":1"))
        assertTrue(body.contains("\"config_id\":2"))
        assertTrue(body.contains("\"ai_consent\":true"))
    }

    @Test
    fun updateReport_omitsNullTitleEvenWithEncodeDefaults() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "data": {
                        "id": 10,
                        "analysis_id": 5,
                        "title": "Judul Tetap",
                        "notes": "Catatan baru"
                      }
                    }
                    """.trimIndent()
                )
        )

        val storage = LocalCsvStorage(tempFolder.newFolder("patch_report_csv"))
        val repo = DefaultReportRepository(apiClient.reportApi, storage, apiClient.json)
        val result = repo.updateReport(id = 10L, title = null, notes = "Catatan baru")
        assertTrue(result is ApiResult.Success)

        val body = server.takeRequest().body.readUtf8()
        assertTrue(!body.contains("\"title\""))
        assertTrue(body.contains("\"notes\":\"Catatan baru\""))
    }

    @Test
    fun createAnalysis_serializesContextWhenProvidedAndOmitsWhenNull() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(202)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": 100,
                      "source_id": 1,
                      "config_id": 2,
                      "context": "Cari ide yang mirip",
                      "status": "queued",
                      "ai_status": "pending"
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(202)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "id": 101,
                      "source_id": 1,
                      "config_id": 2,
                      "status": "queued",
                      "ai_status": "pending"
                    }
                    """.trimIndent()
                )
        )

        val repo = DefaultAnalysisRepository(apiClient.analysisApi, apiClient.json)
        val withCtx = repo.createAnalysis(sourceId = 1L, configId = 2L, aiConsent = true, context = "  Cari ide yang mirip  ")
        assertTrue(withCtx is ApiResult.Success)
        assertEquals("Cari ide yang mirip", (withCtx as ApiResult.Success).data.context)
        val bodyWithCtx = server.takeRequest().body.readUtf8()
        assertTrue(bodyWithCtx.contains("\"context\":\"Cari ide yang mirip\""))

        val withoutCtx = repo.createAnalysis(sourceId = 1L, configId = 2L, aiConsent = true, context = "   ")
        assertTrue(withoutCtx is ApiResult.Success)
        val bodyWithoutCtx = server.takeRequest().body.readUtf8()
        assertTrue(!bodyWithoutCtx.contains("\"context\""))
    }

    @Test
    fun getReportGroups_parsesAiSimilarMatchTypeAndDefaultsExact() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "data": [
                        {
                          "id": 1,
                          "key_value": "UMYFind",
                          "row_numbers": [51, 54],
                          "row_count": 2
                        },
                        {
                          "id": 2,
                          "key_value": "Penitipan & Grooming Kucing",
                          "row_numbers": [32, 75],
                          "row_count": 2,
                          "match_type": "ai_similar",
                          "reason": "Kedua ide sama-sama fokus pada layanan penitipan dan grooming kucing."
                        }
                      ],
                      "per_page": 20,
                      "next_cursor": null,
                      "prev_cursor": null
                    }
                    """.trimIndent()
                )
        )

        val storage = LocalCsvStorage(tempFolder.newFolder("groups_hybrid_csv"))
        val repo = DefaultReportRepository(apiClient.reportApi, storage, apiClient.json)
        val result = repo.getReportGroups(reportId = 5L)

        assertTrue(result is ApiResult.Success)
        val items = (result as ApiResult.Success).data.data
        assertEquals(2, items.size)
        assertEquals("exact", items[0].matchType)
        assertEquals(false, items[0].isAiSimilar)
        assertEquals("ai_similar", items[1].matchType)
        assertEquals(true, items[1].isAiSimilar)
        assertEquals("Kedua ide sama-sama fokus pada layanan penitipan dan grooming kucing.", items[1].reason)
    }
}

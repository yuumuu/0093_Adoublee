package com.example.adoublee

import com.example.adoublee.data.api.ApiResult
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.data.dto.CursorPageDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.data.repository.AnalysisRepository
import com.example.adoublee.data.repository.ConfigRepository
import com.example.adoublee.data.repository.SourceRepository
import com.example.adoublee.viewmodel.AnalysesViewModel
import com.example.adoublee.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MultipartBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeAnalysisRepository : AnalysisRepository {
    val statusSequence = ArrayDeque<AnalysisDto>()
    var getAnalysesCalls = 0
    var getAnalysisCalls = 0
    var lastContext: String? = null
    var retryResult: ApiResult<AnalysisDto> = ApiResult.Success(
        AnalysisDto(id = 1L, status = "queued", aiStatus = "pending")
    )

    override suspend fun getAnalyses(
        status: String?,
        sourceId: Long?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ): ApiResult<CursorPageDto<AnalysisDto>> {
        getAnalysesCalls++
        return ApiResult.Success(CursorPageDto())
    }

    override suspend fun getAnalysis(id: Long): ApiResult<AnalysisDto> {
        getAnalysisCalls++
        val next = if (statusSequence.isNotEmpty()) {
            statusSequence.removeFirst()
        } else {
            AnalysisDto(id = id, status = "done", aiStatus = "ok")
        }
        return ApiResult.Success(next)
    }

    override suspend fun createAnalysis(
        sourceId: Long,
        configId: Long,
        aiConsent: Boolean,
        context: String?
    ): ApiResult<AnalysisDto> {
        lastContext = context
        return ApiResult.Success(
            AnalysisDto(
                id = 7L,
                sourceId = sourceId,
                configId = configId,
                context = context,
                status = "queued"
            )
        )
    }

    override suspend fun updateAnalysis(
        id: Long,
        label: String?,
        configId: Long?
    ): ApiResult<AnalysisDto> {
        return ApiResult.Success(AnalysisDto(id = id, label = label, configId = configId, status = "done", aiStatus = "ok"))
    }

    override suspend fun deleteAnalysis(id: Long): ApiResult<Unit> = ApiResult.Success(Unit)
    override suspend fun retryAnalysis(id: Long): ApiResult<AnalysisDto> = retryResult
}

private class EmptySourceRepo : SourceRepository {
    override suspend fun getSources(
        search: String?,
        type: String?,
        from: String?,
        to: String?,
        cursor: String?,
        perPage: Int
    ) = ApiResult.Success(CursorPageDto<SourceDto>())

    override suspend fun getSource(id: Long) = throw NotImplementedError()
    override suspend fun uploadSourceFile(filePart: MultipartBody.Part) = throw NotImplementedError()
    override suspend fun createSourceLink(sourceUrl: String) = throw NotImplementedError()
    override suspend fun renameSource(id: Long, newName: String) = throw NotImplementedError()
    override suspend fun deleteSource(id: Long) = throw NotImplementedError()
}

private class EmptyConfigRepo : ConfigRepository {
    override suspend fun getConfigs(search: String?, cursor: String?, perPage: Int) =
        ApiResult.Success(CursorPageDto<ConfigDto>())

    override suspend fun getConfig(id: Long) = throw NotImplementedError()
    override suspend fun createConfig(
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ) = throw NotImplementedError()

    override suspend fun updateConfig(
        id: Long,
        name: String,
        keyColumns: List<String>,
        normalizeCase: Boolean,
        normalizeTrim: Boolean
    ) = throw NotImplementedError()

    override suspend fun deleteConfig(id: Long) = throw NotImplementedError()
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnalysesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun autoLoadFalse_doesNotFetchUntilEnsureLoaded() = runTest {
        val repo = FakeAnalysisRepository()
        val vm = AnalysesViewModel(repo, EmptySourceRepo(), EmptyConfigRepo(), autoLoad = false)
        advanceUntilIdle()
        assertEquals(0, repo.getAnalysesCalls)

        vm.ensureLoaded()
        advanceUntilIdle()
        assertEquals(1, repo.getAnalysesCalls)
    }

    @Test
    fun polling_transitionsFromQueuedToDoneAndStops() = runTest {
        val repo = FakeAnalysisRepository().apply {
            statusSequence.add(AnalysisDto(id = 1L, status = "queued", aiStatus = "pending"))
            statusSequence.add(AnalysisDto(id = 1L, status = "processing", aiStatus = "pending"))
            statusSequence.add(AnalysisDto(id = 1L, status = "done", aiStatus = "ok"))
        }
        val vm = AnalysesViewModel(
            repo,
            EmptySourceRepo(),
            EmptyConfigRepo(),
            autoLoad = false,
            pollIntervalMs = 3_000L
        )

        vm.startPolling(1L)
        runCurrent()
        assertEquals("queued", (vm.detailState.value as UiState.Success).data.status)
        assertTrue(vm.isPolling.value)

        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals("processing", (vm.detailState.value as UiState.Success).data.status)
        assertTrue(vm.isPolling.value)

        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals("done", (vm.detailState.value as UiState.Success).data.status)
        assertFalse(vm.isPolling.value)
        assertEquals(3, repo.getAnalysisCalls)
    }

    @Test
    fun stopPolling_cancelsFutureRequests() = runTest {
        val repo = FakeAnalysisRepository().apply {
            repeat(5) {
                statusSequence.add(AnalysisDto(id = 1L, status = "processing", aiStatus = "pending"))
            }
        }
        val vm = AnalysesViewModel(
            repo,
            EmptySourceRepo(),
            EmptyConfigRepo(),
            autoLoad = false,
            pollIntervalMs = 3_000L
        )

        vm.startPolling(1L)
        runCurrent()
        assertEquals(1, repo.getAnalysisCalls)

        vm.stopPolling()
        assertFalse(vm.isPolling.value)

        advanceTimeBy(9_000L)
        runCurrent()
        assertEquals(1, repo.getAnalysisCalls)
    }

    @Test
    fun retryAnalysis_restartsPollingUntilDone() = runTest {
        val repo = FakeAnalysisRepository().apply {
            statusSequence.add(AnalysisDto(id = 1L, status = "done", aiStatus = "ok"))
        }
        val vm = AnalysesViewModel(
            repo,
            EmptySourceRepo(),
            EmptyConfigRepo(),
            autoLoad = false,
            pollIntervalMs = 1_000L
        )

        vm.retryAnalysis(1L)
        advanceUntilIdle()

        assertEquals("done", (vm.detailState.value as UiState.Success).data.status)
        assertFalse(vm.isPolling.value)
    }

    @Test
    fun createAnalysis_forwardsContextToRepository() = runTest {
        val repo = FakeAnalysisRepository()
        val vm = AnalysesViewModel(repo, EmptySourceRepo(), EmptyConfigRepo(), autoLoad = false)

        vm.createAnalysis(sourceId = 3L, configId = 5L, context = "Cari ide tugas akhir yang mirip")
        advanceUntilIdle()

        assertEquals("Cari ide tugas akhir yang mirip", repo.lastContext)
        assertEquals(
            "Cari ide tugas akhir yang mirip",
            (vm.actionState.value as UiState.Success).data.context
        )
    }
}

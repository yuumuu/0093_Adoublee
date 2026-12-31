package com.example.adoublee

import com.example.adoublee.data.api.DynamicBaseUrlInterceptor
import com.example.adoublee.data.api.ServerEndpointManager
import com.example.adoublee.data.storage.ServerMode
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerEndpointManagerTest {

    private val cloudUrl = "https://adoublee.wasmer.app/api/v1/"
    private val emulatorUrl = "http://10.0.2.2:8000/api/v1/"
    private val deviceUrl = "http://127.0.0.1:8000/api/v1/"

    @Test
    fun autoMode_usesLocalWhenLocalServerIsReachable() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val manager = ServerEndpointManager(
            cloudBaseUrl = cloudUrl,
            localEmulatorBaseUrl = emulatorUrl,
            localDeviceBaseUrl = deviceUrl,
            allowLocalInAuto = true,
            isEmulator = { false },
            tcpProbe = { host, port, _ -> host == "127.0.0.1" && port == 8000 },
            ioDispatcher = dispatcher
        )

        val resolved = manager.resolve(ServerMode.AUTO)

        assertEquals(deviceUrl, resolved)
        assertEquals(deviceUrl, manager.currentBaseUrl())
        assertTrue(manager.isLocalActive.value)
    }

    @Test
    fun autoMode_fallsBackToWasmerCloudWhenLocalServerIsOffline() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val manager = ServerEndpointManager(
            cloudBaseUrl = cloudUrl,
            localEmulatorBaseUrl = emulatorUrl,
            localDeviceBaseUrl = deviceUrl,
            allowLocalInAuto = true,
            isEmulator = { false },
            tcpProbe = { _, _, _ -> false },
            ioDispatcher = dispatcher
        )

        val resolved = manager.resolve(ServerMode.AUTO)

        assertEquals(cloudUrl, resolved)
        assertEquals(cloudUrl, manager.currentBaseUrl())
        assertFalse(manager.isLocalActive.value)
    }

    @Test
    fun autoMode_usesCloudDirectlyWhenLocalDisabledForRelease() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var probed = false
        val manager = ServerEndpointManager(
            cloudBaseUrl = cloudUrl,
            localEmulatorBaseUrl = emulatorUrl,
            localDeviceBaseUrl = deviceUrl,
            allowLocalInAuto = false,
            isEmulator = { true },
            tcpProbe = { _, _, _ ->
                probed = true
                true
            },
            ioDispatcher = dispatcher
        )

        val resolved = manager.resolve(ServerMode.AUTO)

        assertEquals(cloudUrl, resolved)
        assertFalse(manager.isLocalActive.value)
        assertFalse(probed)
    }

    @Test
    fun cloudMode_alwaysSelectsCloudEvenIfLocalReachable() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val manager = ServerEndpointManager(
            cloudBaseUrl = cloudUrl,
            localEmulatorBaseUrl = emulatorUrl,
            localDeviceBaseUrl = deviceUrl,
            allowLocalInAuto = true,
            isEmulator = { true },
            tcpProbe = { _, _, _ -> true },
            ioDispatcher = dispatcher
        )

        val resolved = manager.resolve(ServerMode.CLOUD)

        assertEquals(cloudUrl, resolved)
        assertFalse(manager.isLocalActive.value)
    }

    @Test
    fun dynamicBaseUrlInterceptor_routesRequestsToUpdatedServerAtRuntime() {
        val serverA = MockWebServer()
        val serverB = MockWebServer()
        serverA.start()
        serverB.start()

        try {
            serverA.enqueue(MockResponse().setResponseCode(200).setBody("from-A"))
            serverB.enqueue(MockResponse().setResponseCode(200).setBody("from-B"))

            var activeUrl = serverA.url("/api/v1/").toString()
            val client = OkHttpClient.Builder()
                .addInterceptor(DynamicBaseUrlInterceptor { activeUrl })
                .build()

            val firstRequest = Request.Builder()
                .url("https://placeholder.local/api/v1/sources?per_page=20")
                .build()
            val firstBody = client.newCall(firstRequest).execute().use { it.body?.string() }
            assertEquals("from-A", firstBody)
            assertEquals("/api/v1/sources?per_page=20", serverA.takeRequest().path)

            activeUrl = serverB.url("/api/v1/").toString()
            val secondBody = client.newCall(firstRequest).execute().use { it.body?.string() }
            assertEquals("from-B", secondBody)
            assertEquals("/api/v1/sources?per_page=20", serverB.takeRequest().path)
        } finally {
            serverA.shutdown()
            serverB.shutdown()
        }
    }
}
